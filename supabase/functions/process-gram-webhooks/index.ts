import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { jsonResponse } from "../_shared/cors.ts";
import { processWebhookEventRow, verifyGramOrderStatus } from "../_shared/gramGateway.ts";
import { createAdminClient, redactSecrets } from "../_shared/supabaseAdmin.ts";

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed." }, 405);
  }

  const workerSecret = (Deno.env.get("WEBHOOK_WORKER_SECRET") ?? "").trim();
  const serviceKey =
    (Deno.env.get("SUPABASE_SECRET_KEY") ?? Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "").trim();
  const authHeader = (req.headers.get("Authorization") ?? "").trim();
  const headerSecret = (req.headers.get("x-worker-secret") ?? "").trim();

  const authorized =
    (workerSecret && headerSecret === workerSecret) ||
    (serviceKey && authHeader === `Bearer ${serviceKey}`);

  if (!authorized) {
    return jsonResponse({ error: "Forbidden." }, 403);
  }

  const adminClient = createAdminClient();
  const nowIso = new Date().toISOString();

  // 1. Process retry/pending webhook inbox items
  const { data: pendingEvents } = await adminClient
    .from("hover_gram_webhook_events")
    .select("id, delivery_id, gateway_order_id, event_type, attempt_count")
    .in("processing_status", ["pending", "retry"])
    .lte("next_retry_at", nowIso)
    .order("received_at", { ascending: true })
    .limit(25);

  let processedCount = 0;
  for (const row of pendingEvents ?? []) {
    try {
      await processWebhookEventRow(adminClient, row);
      processedCount++;
    } catch (err) {
      const msg = redactSecrets(err instanceof Error ? err.message : String(err));
      await adminClient
        .from("hover_gram_webhook_events")
        .update({
          processing_status: row.attempt_count + 1 >= 8 ? "failed" : "retry",
          attempt_count: row.attempt_count + 1,
          next_retry_at: new Date(Date.now() + 60_000).toISOString(),
          last_error: msg.slice(0, 240),
        })
        .eq("id", row.id);
    }
  }

  // 2. Recover any pending orders that passed expiry without webhook delivery
  const { data: staleOrders } = await adminClient
    .from("hover_payment_orders")
    .select("id, gateway_order_id, amount_paise, status")
    .eq("status", "pending")
    .lte("expires_at", nowIso)
    .limit(20);

  let recoveredOrders = 0;
  let expiredOrders = 0;
  for (const order of staleOrders ?? []) {
    if (!order.gateway_order_id) {
      await adminClient
        .from("hover_payment_orders")
        .update({ status: "expired", updated_at: nowIso })
        .eq("id", order.id)
        .eq("status", "pending");
      expiredOrders++;
      continue;
    }

    try {
      const verified = await verifyGramOrderStatus(order.gateway_order_id);
      if (verified.status === "PAID" && verified.amountPaise === order.amount_paise) {
        await adminClient.rpc("settle_gram_payment_order", {
          p_order_id: order.id,
          p_gateway_order_id: order.gateway_order_id,
          p_verified_amount_paise: verified.amountPaise,
          p_utr: verified.utr,
          p_gateway_name: verified.gateway,
          p_paid_at: verified.paidAtIso,
        });
        recoveredOrders++;
      } else {
        await adminClient
          .from("hover_payment_orders")
          .update({
            status: "expired",
            last_verified_at: new Date().toISOString(),
            updated_at: new Date().toISOString(),
          })
          .eq("id", order.id)
          .eq("status", "pending");
        expiredOrders++;
      }
    } catch {
      // Leave for next recovery sweep
    }
  }

  return jsonResponse({
    ok: true,
    processed_webhooks: processedCount,
    recovered_orders: recoveredOrders,
    expired_orders: expiredOrders,
  });
});
