import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { requireVerifiedClerkUser } from "../_shared/clerkAuth.ts";
import { corsHeaders, jsonResponse } from "../_shared/cors.ts";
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

  let deviceId: string | null = null;
  try {
    const body = await req.json();
    if (body && typeof body.device_id === "string" && body.device_id.trim()) {
      deviceId = body.device_id.trim().slice(0, 128);
    }
  } catch {
    // Optional body
  }

  const adminClient = createAdminClient();
  const { data, error } = await adminClient.rpc("claim_hover_free_trial", {
    p_clerk_user_id: clerkUserId,
    p_device_id: deviceId,
  });

  if (error) {
    console.error("start-free-trial error:", error.message);
    return jsonResponse({ success: false, error: "Unable to start free trial." }, 500);
  }

  const result = (data ?? {}) as Record<string, unknown>;
  if (result.claimed !== true) {
    return jsonResponse(
      {
        success: false,
        claimed: false,
        reason: result.reason ?? "trial_already_claimed",
        error: "You have already used your 7-day free trial.",
      },
      409,
    );
  }

  return jsonResponse({
    success: true,
    claimed: true,
    subscription_id: result.subscription_id,
    plan_code: result.plan_code,
    starts_at: result.starts_at,
    expires_at: result.expires_at,
  });
});
