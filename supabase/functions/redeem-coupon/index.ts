import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { requireVerifiedClerkUser } from "../_shared/clerkAuth.ts";
import { corsHeaders, jsonResponse } from "../_shared/cors.ts";
import { hmacSha256Hex } from "../_shared/gramGateway.ts";
import { createAdminClient } from "../_shared/supabaseAdmin.ts";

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

  const couponSecret = (Deno.env.get("COUPON_HASH_SECRET") ?? "").trim();
  if (!couponSecret) {
    return jsonResponse(
      { success: false, error: "Coupon hashing service is not configured yet." },
      500,
    );
  }

  let body: { coupon_code?: string };
  try {
    body = await req.json();
  } catch {
    return jsonResponse({ success: false, error: "Invalid JSON body." }, 400);
  }

  const normalizedCode = String(body.coupon_code ?? "")
    .trim()
    .replace(/\s+/g, "")
    .toUpperCase();

  if (normalizedCode.length < 3 || normalizedCode.length > 64) {
    return jsonResponse({ success: false, error: "Enter a valid coupon code." }, 400);
  }

  const codeHash = await hmacSha256Hex(couponSecret, normalizedCode);
  const adminClient = createAdminClient();
  const { data, error } = await adminClient.rpc("redeem_hover_coupon", {
    p_clerk_user_id: clerkUserId,
    p_code_hash: codeHash,
  });

  if (error) {
    console.error("redeem-coupon error:", error.message);
    return jsonResponse({ success: false, error: "Unable to redeem coupon right now." }, 500);
  }

  const result = (data ?? {}) as Record<string, unknown>;
  if (result.redeemed !== true) {
    return jsonResponse(
      {
        success: false,
        redeemed: false,
        error: String(result.error ?? "Invalid or expired coupon code."),
      },
      400,
    );
  }

  return jsonResponse({
    success: true,
    redeemed: true,
    subscription_id: result.subscription_id,
    premium_days: result.premium_days,
    starts_at: result.starts_at,
    expires_at: result.expires_at,
  });
});
