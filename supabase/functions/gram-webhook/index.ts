import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { jsonResponse } from "../_shared/cors.ts";
import {
  parseInrAmountToPaise,
  processWebhookEventRow,
  verifyGramWebhookSignature,
} from "../_shared/gramGateway.ts";
import { createAdminClient, redactSecrets } from "../_shared/supabaseAdmin.ts";

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return jsonResponse({ received: false, error: "Method not allowed." }, 405);
  }

  const webhookSecret = (Deno.env.get("GRAM_WEBHOOK_SECRET") ?? "").trim();
  if (!webhookSecret) {
    console.error("GRAM_WEBHOOK_SECRET is not configured.");
    return jsonResponse({ received: false, error: "Webhook verification not configured." }, 500);
  }

  // 1. Read exact raw body BEFORE any JSON parse/reserialize
  const rawBody = await req.text();
  const eventHeader = (req.headers.get("X-Gram-Event") ?? "").trim();
  const timestampHeader = req.headers.get("X-Gram-Timestamp");
  const signatureHeader = req.headers.get("X-Gram-Signature");
  const deliveryHeader = (req.headers.get("X-Gram-Delivery") ?? "").trim();

  // 2. Verify timestamp freshness & constant-time HMAC-SHA256
  const sigCheck = await verifyGramWebhookSignature(
    timestampHeader,
    signatureHeader,
    rawBody,
    webhookSecret,
  );
  if (!sigCheck.valid) {
    console.warn("Rejected Gram webhook:", sigCheck.reason);
    return jsonResponse({ received: false, error: "Invalid webhook signature." }, 401);
  }

  let bodyObj: Record<string, unknown>;
  try {
    bodyObj = JSON.parse(rawBody);
  } catch {
    return jsonResponse({ received: false, error: "Invalid JSON payload." }, 400);
  }

  const dataObj =
    bodyObj.data && typeof bodyObj.data === "object" && !Array.isArray(bodyObj.data)
      ? (bodyObj.data as Record<string, unknown>)
      : bodyObj;

  const eventType = eventHeader || String(bodyObj.event ?? "").trim();
  const deliveryId = deliveryHeader || String(bodyObj.delivery_id ?? "").trim();
  const gatewayOrderId = String(dataObj.order_id ?? bodyObj.order_id ?? "").trim() || null;
  const amountPaise = parseInrAmountToPaise(dataObj.amount ?? bodyObj.amount);
  const utr = dataObj.utr ? String(dataObj.utr).trim() : null;

  if (!eventType || !deliveryId) {
    return jsonResponse({ received: false, error: "Missing required webhook headers." }, 400);
  }

  const adminClient = createAdminClient();

  // 3. Persist durably in inbox with unique delivery_id for idempotency
  const sanitizedPayload = {
    event: eventType,
    order_id: gatewayOrderId,
    amount_paise: amountPaise,
    utr,
    status: dataObj.status ?? null,
  };

  const { data: insertedEvent, error: insertErr } = await adminClient
    .from("hover_gram_webhook_events")
    .insert({
      delivery_id: deliveryId,
      gateway_order_id: gatewayOrderId,
      event_type: eventType,
      amount_paise: amountPaise,
      utr,
      payload: sanitizedPayload,
      signature_verified: true,
      processing_status: "pending",
    })
    .select("id, delivery_id, gateway_order_id, event_type, attempt_count")
    .single();

  if (insertErr) {
    if (insertErr.code === "23505") {
      // Duplicate delivery ID — idempotent 200 OK
      return jsonResponse({ received: true, duplicate: true, delivery_id: deliveryId }, 200);
    }
    console.error("Failed persisting Gram webhook:", insertErr.message);
    return jsonResponse({ received: false, error: "Inbox persistence failed." }, 500);
  }

  // 4. Trigger verification & atomic settlement immediately; retry state remains durable if gateway hiccups
  try {
    const result = await processWebhookEventRow(adminClient, insertedEvent);
    return jsonResponse(
      { received: true, delivery_id: deliveryId, processing_status: result.status },
      200,
    );
  } catch (err) {
    const msg = redactSecrets(err instanceof Error ? err.message : String(err));
    console.error("Deferred Gram webhook processing error:", msg);
    await adminClient
      .from("hover_gram_webhook_events")
      .update({
        processing_status: "retry",
        attempt_count: insertedEvent.attempt_count + 1,
        next_retry_at: new Date(Date.now() + 20_000).toISOString(),
        last_error: msg.slice(0, 240),
      })
      .eq("id", insertedEvent.id);

    // Event is safely persisted in durable inbox, so acknowledge 200 and let worker recover
    return jsonResponse(
      { received: true, delivery_id: deliveryId, processing_status: "retry" },
      200,
    );
  }
});
