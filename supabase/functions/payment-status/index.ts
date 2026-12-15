import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { requireVerifiedClerkUser } from "../_shared/clerkAuth.ts";
import { corsHeaders, jsonResponse } from "../_shared/cors.ts";
import { verifyGramOrderStatus } from "../_shared/gramGateway.ts";
import { createAdminClient, redactSecrets } from "../_shared/supabaseAdmin.ts";

const VERIFY_COOLDOWN_MS = 5_000;

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "GET") {
    return jsonResponse({ error: "Method not allowed." }, 405);
  }

  let clerkUserId = "";
  try {
    const verified = await requireVerifiedClerkUser(req);
    clerkUserId = verified.userId;
  } catch (err) {
    return jsonResponse(
      { error: err instanceof Error ? err.message : "Unauthorized" },
      401,
    );
  }

  const reqUrl = new URL(req.url);
  const orderId = (reqUrl.searchParams.get("id") ?? "").trim();
  if (!orderId) {
    return jsonResponse({ error: "Missing id query parameter." }, 400);
  }

  const adminClient = createAdminClient();
  const { data: order, error: orderErr } = await adminClient
    .from("hover_payment_orders")
    .select("*")
    .eq("id", orderId)
    .eq("clerk_user_id", clerkUserId)
    .maybeSingle();

  if (orderErr) {
    return jsonResponse({ error: "Failed to load payment status." }, 500);
  }
  if (!order) {
    return jsonResponse({ error: "Payment order not found." }, 404);
  }

  if (order.status === "paid" || order.status === "failed" || order.status === "expired") {
    return jsonResponse({
      status: order.status,
      gateway_order_id: order.gateway_order_id,
      amount_paise: order.amount_paise,
      expires_at: order.expires_at,
      paid_at: order.paid_at,
    });
  }

  // Rate limit autoverify.php polling to once every 5 seconds per order
  const nowMs = Date.now();
  const lastVerifiedMs = order.last_verified_at
    ? new Date(order.last_verified_at).getTime()
    : 0;
  const isOrderExpiredByClock = order.expires_at
    ? new Date(order.expires_at).getTime() <= nowMs
    : false;

  if (
    order.gateway_order_id &&
    (nowMs - lastVerifiedMs >= VERIFY_COOLDOWN_MS || isOrderExpiredByClock)
  ) {
    try {
      const verified = await verifyGramOrderStatus(order.gateway_order_id);
      const verifiedNowIso = new Date().toISOString();

      if (verified.status === "PAID") {
        if (
          verified.orderId === order.gateway_order_id &&
          verified.amountPaise === order.amount_paise
        ) {
          await adminClient.rpc("settle_gram_payment_order", {
            p_order_id: order.id,
            p_gateway_order_id: order.gateway_order_id,
            p_verified_amount_paise: verified.amountPaise,
            p_utr: verified.utr,
            p_gateway_name: verified.gateway,
            p_paid_at: verified.paidAtIso,
          });
          return jsonResponse({
            status: "paid",
            gateway_order_id: order.gateway_order_id,
            amount_paise: order.amount_paise,
            expires_at: order.expires_at,
            paid_at: verified.paidAtIso ?? verifiedNowIso,
          });
        }

        await adminClient
          .from("hover_payment_orders")
          .update({
            status: "failed",
            gateway_amount_paise: verified.amountPaise,
            last_verified_at: verifiedNowIso,
            failure_reason: "amount_or_order_mismatch",
            updated_at: verifiedNowIso,
          })
          .eq("id", order.id)
          .in("status", ["creating", "pending"]);

        return jsonResponse({
          status: "failed",
          gateway_order_id: order.gateway_order_id,
          amount_paise: order.amount_paise,
        });
      }

      if (verified.status === "EXPIRED" || isOrderExpiredByClock) {
        await adminClient
          .from("hover_payment_orders")
          .update({
            status: "expired",
            last_verified_at: verifiedNowIso,
            updated_at: verifiedNowIso,
          })
          .eq("id", order.id)
          .in("status", ["creating", "pending"]);

        return jsonResponse({
          status: "expired",
          gateway_order_id: order.gateway_order_id,
          amount_paise: order.amount_paise,
          expires_at: order.expires_at,
        });
      }

      await adminClient
        .from("hover_payment_orders")
        .update({
          last_verified_at: verifiedNowIso,
          updated_at: verifiedNowIso,
        })
        .eq("id", order.id);
    } catch (err) {
      console.warn(
        "payment-status recovery poll deferred:",
        redactSecrets(err instanceof Error ? err.message : String(err)),
      );
      if (isOrderExpiredByClock) {
        await adminClient
          .from("hover_payment_orders")
          .update({
            status: "expired",
            updated_at: new Date().toISOString(),
          })
          .eq("id", order.id)
          .in("status", ["creating", "pending"]);
        return jsonResponse({
          status: "expired",
          gateway_order_id: order.gateway_order_id,
          amount_paise: order.amount_paise,
          expires_at: order.expires_at,
        });
      }
    }
  }

  return jsonResponse({
    status: order.status,
    gateway_order_id: order.gateway_order_id,
    amount_paise: order.amount_paise,
    expires_at: order.expires_at,
  });
});
