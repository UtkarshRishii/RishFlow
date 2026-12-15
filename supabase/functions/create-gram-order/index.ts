import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { requireVerifiedClerkUser } from "../_shared/clerkAuth.ts";
import { corsHeaders, jsonResponse } from "../_shared/cors.ts";
import { createGramQrOrder, formatPaiseToInr } from "../_shared/gramGateway.ts";
import { createAdminClient, redactSecrets } from "../_shared/supabaseAdmin.ts";

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "POST") {
    return jsonResponse({ success: false, error: "Method not allowed." }, 405);
  }

  let clerkUserId = "";
  try {
    const verified = await requireVerifiedClerkUser(req);
    clerkUserId = verified.userId;
  } catch (err) {
    return jsonResponse(
      { success: false, error: err instanceof Error ? err.message : "Unauthorized" },
      401,
    );
  }

  let payload: { plan_code?: string; client_request_id?: string };
  try {
    payload = await req.json();
  } catch {
    return jsonResponse({ success: false, error: "Invalid JSON request body." }, 400);
  }

  const planCode = String(payload.plan_code ?? "").trim();
  const clientRequestId = String(payload.client_request_id ?? "").trim();
  if (!planCode || !clientRequestId || clientRequestId.length > 128) {
    return jsonResponse(
      { success: false, error: "plan_code and client_request_id are required." },
      400,
    );
  }

  const adminClient = createAdminClient();
  const nowIso = new Date().toISOString();

  // 1. Validate active plan & authoritative price
  const { data: plan, error: planErr } = await adminClient
    .from("hover_premium_plans")
    .select("code, name, duration_months, price_paise, currency, is_active")
    .eq("code", planCode)
    .maybeSingle();

  if (planErr || !plan || !plan.is_active) {
    return jsonResponse({ success: false, error: "Selected Premium plan is not available." }, 404);
  }

  // 2. Idempotency check for same (clerk_user_id, client_request_id)
  const { data: existingIdempotent } = await adminClient
    .from("hover_payment_orders")
    .select("*")
    .eq("clerk_user_id", clerkUserId)
    .eq("client_request_id", clientRequestId)
    .maybeSingle();

  if (existingIdempotent) {
    const isStillValid =
      existingIdempotent.status === "paid" ||
      (existingIdempotent.status === "pending" &&
        existingIdempotent.expires_at &&
        new Date(existingIdempotent.expires_at).getTime() > Date.now());

    if (isStillValid) {
      return jsonResponse({
        success: true,
        payment_order_id: existingIdempotent.id,
        gateway_order_id: existingIdempotent.gateway_order_id,
        amount_paise: existingIdempotent.amount_paise,
        amount: formatPaiseToInr(existingIdempotent.amount_paise),
        qr_url: existingIdempotent.qr_url,
        payment_url: existingIdempotent.payment_url,
        upi_id: existingIdempotent.upi_id,
        intent_phonepe: existingIdempotent.intent_phonepe,
        intent_paytm: existingIdempotent.intent_paytm,
        expires_at: existingIdempotent.expires_at,
        status: existingIdempotent.status,
      });
    }
    if (existingIdempotent.status === "failed" || existingIdempotent.status === "expired") {
      return jsonResponse(
        {
          success: false,
          error: existingIdempotent.failure_reason ?? "Order expired or failed. Start a new checkout.",
          payment_order_id: existingIdempotent.id,
          status: existingIdempotent.status,
        },
        409,
      );
    }
  }

  // 3. Reclaim expired pending orders & prevent multiple active checkouts for same user
  await adminClient
    .from("hover_payment_orders")
    .update({ status: "expired", updated_at: nowIso })
    .eq("clerk_user_id", clerkUserId)
    .eq("status", "pending")
    .lte("expires_at", nowIso);

  const { data: activeOrder } = await adminClient
    .from("hover_payment_orders")
    .select("*")
    .eq("clerk_user_id", clerkUserId)
    .eq("status", "pending")
    .gt("expires_at", nowIso)
    .order("created_at", { ascending: false })
    .limit(1)
    .maybeSingle();

  if (activeOrder && activeOrder.plan_code === plan.code) {
    return jsonResponse({
      success: true,
      payment_order_id: activeOrder.id,
      gateway_order_id: activeOrder.gateway_order_id,
      amount_paise: activeOrder.amount_paise,
      amount: formatPaiseToInr(activeOrder.amount_paise),
      qr_url: activeOrder.qr_url,
      payment_url: activeOrder.payment_url,
      upi_id: activeOrder.upi_id,
      intent_phonepe: activeOrder.intent_phonepe,
      intent_paytm: activeOrder.intent_paytm,
      expires_at: activeOrder.expires_at,
      status: activeOrder.status,
    });
  }

  if (activeOrder && activeOrder.plan_code !== plan.code) {
    // Expire previous pending order for a different plan cleanly before creating new one
    await adminClient
      .from("hover_payment_orders")
      .update({
        status: "expired",
        failure_reason: "superseded_by_new_plan",
        updated_at: nowIso,
      })
      .eq("id", activeOrder.id)
      .eq("status", "pending");
  }

  // 4. Create internal 'creating' order row
  const { data: createdOrder, error: insertErr } = await adminClient
    .from("hover_payment_orders")
    .insert({
      clerk_user_id: clerkUserId,
      plan_code: plan.code,
      amount_paise: plan.price_paise,
      currency: plan.currency,
      gateway: "gram_upi",
      client_request_id: clientRequestId,
      status: "creating",
    })
    .select("id")
    .single();

  if (insertErr || !createdOrder) {
    return jsonResponse(
      { success: false, error: "Could not initialize payment order. Please retry." },
      500,
    );
  }

  // Softly load customer display metadata if available
  const { data: userProfile } = await adminClient
    .from("user_profiles")
    .select("username, display_name")
    .eq("user_id", clerkUserId)
    .maybeSingle();

  const customerName =
    userProfile?.display_name || userProfile?.username || "Hover Music Listener";

  try {
    const gramOrder = await createGramQrOrder({
      expectedAmountPaise: plan.price_paise,
      customerName,
      note: `Hover Music ${plan.name} (${createdOrder.id.slice(0, 8)})`,
    });

    const expiresAtIso = new Date(Date.now() + gramOrder.validSeconds * 1000).toISOString();

    const { error: updateErr } = await adminClient
      .from("hover_payment_orders")
      .update({
        status: "pending",
        gateway_order_id: gramOrder.orderId,
        qr_url: gramOrder.qrUrl,
        payment_url: gramOrder.paymentUrl,
        upi_id: gramOrder.upiId,
        intent_phonepe: gramOrder.intentPhonePe,
        intent_paytm: gramOrder.intentPaytm,
        gateway_amount_paise: gramOrder.amountPaise,
        gateway_name: gramOrder.gateway,
        expires_at: expiresAtIso,
        updated_at: new Date().toISOString(),
      })
      .eq("id", createdOrder.id);

    if (updateErr) {
      throw new Error(`Order persistence failed: ${updateErr.message}`);
    }

    return jsonResponse({
      success: true,
      payment_order_id: createdOrder.id,
      gateway_order_id: gramOrder.orderId,
      amount_paise: gramOrder.amountPaise,
      amount: gramOrder.amountFormatted,
      qr_url: gramOrder.qrUrl,
      payment_url: gramOrder.paymentUrl,
      upi_id: gramOrder.upiId,
      intent_phonepe: gramOrder.intentPhonePe,
      intent_paytm: gramOrder.intentPaytm,
      expires_at: expiresAtIso,
      status: "pending",
    });
  } catch (err) {
    const safeMsg = redactSecrets(err instanceof Error ? err.message : String(err));
    console.error("create-gram-order failure:", safeMsg);
    await adminClient
      .from("hover_payment_orders")
      .update({
        status: "failed",
        failure_reason: safeMsg.slice(0, 200),
        updated_at: new Date().toISOString(),
      })
      .eq("id", createdOrder.id);

    return jsonResponse(
      {
        success: false,
        payment_order_id: createdOrder.id,
        error: "Unable to generate UPI QR right now. Please try again.",
      },
      502,
    );
  }
});
