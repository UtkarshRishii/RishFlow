import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { requireVerifiedClerkUser } from "../_shared/clerkAuth.ts";
import { corsHeaders, jsonResponse } from "../_shared/cors.ts";
import { createAdminClient } from "../_shared/supabaseAdmin.ts";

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

  const adminClient = createAdminClient();
  const nowMs = Date.now();
  const nowIso = new Date(nowMs).toISOString();

  // Auto-mark elapsed active subscriptions as expired cleanly
  await adminClient
    .from("hover_subscriptions")
    .update({ status: "expired" })
    .eq("clerk_user_id", clerkUserId)
    .eq("status", "active")
    .lte("expires_at", nowIso);

  const [{ data: activeSubs }, { data: latestAnySub }, { data: trialClaim }, { data: plans }] =
    await Promise.all([
      adminClient
        .from("hover_subscriptions")
        .select("id, plan_code, source, status, starts_at, expires_at")
        .eq("clerk_user_id", clerkUserId)
        .eq("status", "active")
        .gt("expires_at", nowIso)
        .order("expires_at", { ascending: false }),
      adminClient
        .from("hover_subscriptions")
        .select("id, plan_code, source, status, starts_at, expires_at")
        .eq("clerk_user_id", clerkUserId)
        .order("expires_at", { ascending: false })
        .limit(1)
        .maybeSingle(),
      adminClient
        .from("hover_trial_claims")
        .select("claimed_at")
        .eq("clerk_user_id", clerkUserId)
        .maybeSingle(),
      adminClient
        .from("hover_premium_plans")
        .select("code, name, duration_months, price_paise, currency")
        .eq("is_active", true)
        .order("duration_months", { ascending: true }),
    ]);

  const activeList = activeSubs ?? [];
  if (activeList.length > 0) {
    const furthest = activeList[0];
    const earliestStart = activeList.reduce(
      (minIso, row) => (row.starts_at < minIso ? row.starts_at : minIso),
      furthest.starts_at,
    );
    const expiresMs = new Date(furthest.expires_at).getTime();
    const daysRemaining = Math.max(1, Math.ceil((expiresMs - nowMs) / 86_400_000));

    return jsonResponse({
      is_premium: true,
      subscription_status: "active",
      plan_code: furthest.plan_code,
      source: furthest.source,
      starts_at: earliestStart,
      expires_at: furthest.expires_at,
      days_remaining: daysRemaining,
      trial_claimed: Boolean(trialClaim),
      plans: plans ?? [],
    });
  }

  return jsonResponse({
    is_premium: false,
    subscription_status: latestAnySub?.status ?? "inactive",
    plan_code: latestAnySub?.plan_code ?? null,
    source: latestAnySub?.source ?? null,
    starts_at: latestAnySub?.starts_at ?? null,
    expires_at: latestAnySub?.expires_at ?? null,
    days_remaining: 0,
    trial_claimed: Boolean(trialClaim),
    plans: plans ?? [],
  });
});
