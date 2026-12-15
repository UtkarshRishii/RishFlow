-- =============================================================================
-- Hover Music (com.ogrishi.hovermusic) — Premium, Subscription, Coupon & Gram UPI
-- Additive Migration on Supabase Project: sdawgpshvjneofodcwxn
--
-- Security design:
--   - Clerk user IDs are TEXT (`user_...`), never UUID.
--   - All currency values stored in integer paise (INR).
--   - Server timestamps are UTC `timestamptz`.
--   - Client roles (`anon`, `authenticated`) have ZERO write privileges on
--     plans, payment orders, subscriptions, trial claims, coupons, or webhooks.
--   - Critical settlement/trial/coupon RPCs use SECURITY DEFINER + fixed
--     search_path + FOR UPDATE + advisory locks, and are restricted EXCLUSIVELY
--     to `service_role`.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Authoritative Premium Plans (1m=₹49, 3m=₹129, 6m=₹249, 12m=₹399)
-- -----------------------------------------------------------------------------
create table if not exists public.hover_premium_plans (
  code text primary key,
  name text not null,
  duration_months integer not null check (duration_months > 0),
  price_paise integer not null check (price_paise > 0),
  currency text not null default 'INR' check (currency = 'INR'),
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

insert into public.hover_premium_plans (code, name, duration_months, price_paise, currency, is_active)
values
  ('premium_1m', '1 Month Premium', 1, 4900, 'INR', true),
  ('premium_3m', '3 Months Premium', 3, 12900, 'INR', true),
  ('premium_6m', '6 Months Premium', 6, 24900, 'INR', true),
  ('premium_12m', '12 Months Premium', 12, 39900, 'INR', true)
on conflict (code) do update
  set name = excluded.name,
      duration_months = excluded.duration_months,
      price_paise = excluded.price_paise,
      currency = excluded.currency,
      is_active = excluded.is_active;

alter table public.hover_premium_plans enable row level security;
revoke all on public.hover_premium_plans from anon, authenticated;
grant select on public.hover_premium_plans to anon, authenticated;

drop policy if exists "Active plans readable by all" on public.hover_premium_plans;
create policy "Active plans readable by all"
  on public.hover_premium_plans for select
  to anon, authenticated
  using (is_active = true);

-- -----------------------------------------------------------------------------
-- 2. Gram UPI Payment Orders
-- -----------------------------------------------------------------------------
create table if not exists public.hover_payment_orders (
  id uuid primary key default gen_random_uuid(),
  clerk_user_id text not null check (char_length(trim(clerk_user_id)) > 0),
  plan_code text not null references public.hover_premium_plans(code) on delete restrict,
  amount_paise integer not null check (amount_paise > 0),
  currency text not null default 'INR' check (currency = 'INR'),
  gateway text not null default 'gram_upi' check (gateway = 'gram_upi'),
  gateway_order_id text unique,
  client_request_id text not null check (char_length(trim(client_request_id)) > 0),
  status text not null default 'creating' check (status in ('creating', 'pending', 'paid', 'expired', 'failed')),
  qr_url text,
  payment_url text,
  upi_id text,
  intent_phonepe text,
  intent_paytm text,
  gateway_amount_paise integer,
  gateway_name text,
  utr text,
  expires_at timestamptz,
  last_verified_at timestamptz,
  paid_at timestamptz,
  failure_reason text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (clerk_user_id, client_request_id)
);

create index if not exists hover_payment_orders_user_created_idx
  on public.hover_payment_orders (clerk_user_id, created_at desc);
create index if not exists hover_payment_orders_status_expires_idx
  on public.hover_payment_orders (status, expires_at)
  where status in ('creating', 'pending');

alter table public.hover_payment_orders enable row level security;
revoke all on public.hover_payment_orders from anon, authenticated;
grant select on public.hover_payment_orders to authenticated;

drop policy if exists "Users read own payment orders" on public.hover_payment_orders;
create policy "Users read own payment orders"
  on public.hover_payment_orders for select
  to authenticated
  using ((select auth.jwt() ->> 'sub') = clerk_user_id);

-- -----------------------------------------------------------------------------
-- 3. Coupons & Coupon Redemptions
-- -----------------------------------------------------------------------------
create table if not exists public.hover_coupons (
  id uuid primary key default gen_random_uuid(),
  code_hash text not null unique check (code_hash ~ '^[a-f0-9]{64}$'),
  label text,
  premium_days integer not null check (premium_days > 0),
  max_redemptions integer check (max_redemptions is null or max_redemptions > 0),
  redemption_count integer not null default 0 check (redemption_count >= 0),
  allow_repeat_per_user boolean not null default false,
  expires_at timestamptz,
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

alter table public.hover_coupons enable row level security;
revoke all on public.hover_coupons from anon, authenticated;

-- -----------------------------------------------------------------------------
-- 4. Hover Subscriptions (Prepaid, non-auto-renewing)
-- -----------------------------------------------------------------------------
create table if not exists public.hover_subscriptions (
  id uuid primary key default gen_random_uuid(),
  clerk_user_id text not null check (char_length(trim(clerk_user_id)) > 0),
  plan_code text not null,
  source text not null check (source in ('payment', 'trial', 'coupon', 'admin_grant')),
  status text not null default 'active' check (status in ('active', 'expired', 'revoked')),
  payment_order_id uuid unique references public.hover_payment_orders(id) on delete restrict,
  coupon_id uuid references public.hover_coupons(id) on delete restrict,
  starts_at timestamptz not null,
  expires_at timestamptz not null,
  created_at timestamptz not null default now(),
  check (expires_at > starts_at)
);

create index if not exists hover_subscriptions_user_active_idx
  on public.hover_subscriptions (clerk_user_id, expires_at desc)
  where status = 'active';
create index if not exists hover_subscriptions_source_status_idx
  on public.hover_subscriptions (source, status, expires_at desc);

alter table public.hover_subscriptions enable row level security;
alter table public.hover_subscriptions replica identity full;
revoke all on public.hover_subscriptions from anon, authenticated;
grant select on public.hover_subscriptions to authenticated;

drop policy if exists "Users read own hover subscriptions" on public.hover_subscriptions;
create policy "Users read own hover subscriptions"
  on public.hover_subscriptions for select
  to authenticated
  using ((select auth.jwt() ->> 'sub') = clerk_user_id);

do $$
begin
  if not exists (
    select 1 from pg_publication_tables
    where pubname = 'supabase_realtime'
      and schemaname = 'public'
      and tablename = 'hover_subscriptions'
  ) then
    alter publication supabase_realtime add table public.hover_subscriptions;
  end if;
end $$;

-- -----------------------------------------------------------------------------
-- 5. Initial 7-Day Free Trial Claims (strictly once per Clerk user)
-- -----------------------------------------------------------------------------
create table if not exists public.hover_trial_claims (
  clerk_user_id text primary key check (char_length(trim(clerk_user_id)) > 0),
  subscription_id uuid not null unique references public.hover_subscriptions(id) on delete restrict,
  device_id text,
  claimed_at timestamptz not null default now()
);
create index if not exists hover_trial_claims_device_idx on public.hover_trial_claims (device_id)
  where device_id is not null;

alter table public.hover_trial_claims enable row level security;
revoke all on public.hover_trial_claims from anon, authenticated;
grant select on public.hover_trial_claims to authenticated;

drop policy if exists "Users read own trial claim" on public.hover_trial_claims;
create policy "Users read own trial claim"
  on public.hover_trial_claims for select
  to authenticated
  using ((select auth.jwt() ->> 'sub') = clerk_user_id);

-- -----------------------------------------------------------------------------
-- 6. Coupon Redemptions History
-- -----------------------------------------------------------------------------
create table if not exists public.hover_coupon_redemptions (
  id uuid primary key default gen_random_uuid(),
  coupon_id uuid not null references public.hover_coupons(id) on delete restrict,
  clerk_user_id text not null check (char_length(trim(clerk_user_id)) > 0),
  subscription_id uuid not null unique references public.hover_subscriptions(id) on delete restrict,
  redeemed_at timestamptz not null default now()
);
create index if not exists hover_coupon_redemptions_coupon_user_idx
  on public.hover_coupon_redemptions (coupon_id, clerk_user_id);

alter table public.hover_coupon_redemptions enable row level security;
revoke all on public.hover_coupon_redemptions from anon, authenticated;
grant select on public.hover_coupon_redemptions to authenticated;

drop policy if exists "Users read own coupon redemptions" on public.hover_coupon_redemptions;
create policy "Users read own coupon redemptions"
  on public.hover_coupon_redemptions for select
  to authenticated
  using ((select auth.jwt() ->> 'sub') = clerk_user_id);

-- -----------------------------------------------------------------------------
-- 7. Durable Gram Webhook Inbox
-- -----------------------------------------------------------------------------
create table if not exists public.hover_gram_webhook_events (
  id uuid primary key default gen_random_uuid(),
  delivery_id text not null unique check (char_length(trim(delivery_id)) > 0),
  gateway_order_id text,
  event_type text not null,
  amount_paise integer,
  utr text,
  payload jsonb not null default '{}'::jsonb,
  signature_verified boolean not null default false,
  processing_status text not null default 'pending' check (processing_status in ('pending', 'processing', 'processed', 'retry', 'ignored', 'failed')),
  attempt_count integer not null default 0 check (attempt_count >= 0),
  next_retry_at timestamptz not null default now(),
  last_error text,
  received_at timestamptz not null default now(),
  processed_at timestamptz
);
create index if not exists hover_gram_webhook_pending_idx
  on public.hover_gram_webhook_events (processing_status, next_retry_at asc)
  where processing_status in ('pending', 'retry');
create index if not exists hover_gram_webhook_gateway_order_idx
  on public.hover_gram_webhook_events (gateway_order_id)
  where gateway_order_id is not null;

alter table public.hover_gram_webhook_events enable row level security;
revoke all on public.hover_gram_webhook_events from anon, authenticated;

-- -----------------------------------------------------------------------------
-- 8. Server-Only Atomic Transactional RPCs (`service_role` ONLY)
-- -----------------------------------------------------------------------------

-- A. Atomic Gram payment settlement + subscription activation / calendar extension
create or replace function public.settle_gram_payment_order(
  p_order_id uuid,
  p_gateway_order_id text,
  p_verified_amount_paise integer,
  p_utr text default null,
  p_gateway_name text default null,
  p_paid_at timestamptz default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_order public.hover_payment_orders%rowtype;
  v_plan public.hover_premium_plans%rowtype;
  v_existing_sub public.hover_subscriptions%rowtype;
  v_active_expires timestamptz;
  v_starts_at timestamptz;
  v_expires_at timestamptz;
  v_new_sub_id uuid;
  v_now timestamptz := now();
begin
  select * into v_order
  from public.hover_payment_orders
  where id = p_order_id
  for update;

  if not found then
    raise exception 'payment_order_not_found';
  end if;

  -- Serialize all subscription mutations for this user
  perform pg_advisory_xact_lock(hashtext('hover_sub_' || v_order.clerk_user_id));

  -- Idempotency: if already settled, return existing subscription cleanly
  if v_order.status = 'paid' then
    select * into v_existing_sub
    from public.hover_subscriptions
    where payment_order_id = v_order.id
    limit 1;

    return jsonb_build_object(
      'already_settled', true,
      'payment_order_id', v_order.id,
      'subscription_id', v_existing_sub.id,
      'plan_code', coalesce(v_existing_sub.plan_code, v_order.plan_code),
      'starts_at', v_existing_sub.starts_at,
      'expires_at', v_existing_sub.expires_at
    );
  end if;

  if v_order.gateway_order_id is null or v_order.gateway_order_id <> p_gateway_order_id then
    raise exception 'gateway_order_id_mismatch';
  end if;

  if p_verified_amount_paise is null or p_verified_amount_paise <> v_order.amount_paise then
    update public.hover_payment_orders
       set status = 'failed',
           gateway_amount_paise = p_verified_amount_paise,
           last_verified_at = v_now,
           failure_reason = 'amount_mismatch',
           updated_at = v_now
     where id = v_order.id;
    raise exception 'amount_mismatch: expected %, got %', v_order.amount_paise, p_verified_amount_paise;
  end if;

  select * into v_plan
  from public.hover_premium_plans
  where code = v_order.plan_code;

  if not found then
    raise exception 'plan_not_found';
  end if;

  -- Extend seamlessly from existing active subscription expiry, or start now (UTC)
  select max(s.expires_at) into v_active_expires
  from public.hover_subscriptions s
  where s.clerk_user_id = v_order.clerk_user_id
    and s.status = 'active'
    and s.expires_at > v_now;

  v_starts_at := greatest(v_now, coalesce(v_active_expires, v_now));
  v_expires_at := v_starts_at + make_interval(months => v_plan.duration_months);

  insert into public.hover_subscriptions (
    clerk_user_id, plan_code, source, status, payment_order_id, starts_at, expires_at
  )
  values (
    v_order.clerk_user_id, v_plan.code, 'payment', 'active', v_order.id, v_starts_at, v_expires_at
  )
  on conflict (payment_order_id) do nothing
  returning id into v_new_sub_id;

  if v_new_sub_id is null then
    select id, starts_at, expires_at into v_new_sub_id, v_starts_at, v_expires_at
    from public.hover_subscriptions
    where payment_order_id = v_order.id
    limit 1;
  end if;

  update public.hover_payment_orders
     set status = 'paid',
         gateway_amount_paise = p_verified_amount_paise,
         gateway_name = coalesce(nullif(trim(p_gateway_name), ''), gateway_name),
         utr = coalesce(nullif(trim(p_utr), ''), utr),
         last_verified_at = v_now,
         paid_at = coalesce(p_paid_at, paid_at, v_now),
         failure_reason = null,
         updated_at = v_now
   where id = v_order.id;

  insert into public.admin_audit_events (actor, action, subject, metadata)
  values (
    'system:gram_settlement',
    'payment_settled',
    v_order.clerk_user_id,
    jsonb_build_object(
      'payment_order_id', v_order.id,
      'gateway_order_id', p_gateway_order_id,
      'plan_code', v_plan.code,
      'amount_paise', v_order.amount_paise,
      'subscription_id', v_new_sub_id
    )
  );

  return jsonb_build_object(
    'already_settled', false,
    'payment_order_id', v_order.id,
    'subscription_id', v_new_sub_id,
    'plan_code', v_plan.code,
    'starts_at', v_starts_at,
    'expires_at', v_expires_at
  );
end;
$$;

-- B. Atomic 7-Day Free Trial Claim (strictly once per Clerk user)
create or replace function public.claim_hover_free_trial(
  p_clerk_user_id text,
  p_device_id text default null
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid text := trim(coalesce(p_clerk_user_id, ''));
  v_existing_claim public.hover_trial_claims%rowtype;
  v_active_expires timestamptz;
  v_starts_at timestamptz;
  v_expires_at timestamptz;
  v_sub_id uuid;
  v_now timestamptz := now();
begin
  if v_uid = '' then
    raise exception 'clerk_user_id_required';
  end if;

  perform pg_advisory_xact_lock(hashtext('hover_sub_' || v_uid));

  select * into v_existing_claim
  from public.hover_trial_claims
  where clerk_user_id = v_uid
  for update;

  if found then
    return jsonb_build_object(
      'claimed', false,
      'reason', 'trial_already_claimed',
      'claimed_at', v_existing_claim.claimed_at
    );
  end if;

  select max(s.expires_at) into v_active_expires
  from public.hover_subscriptions s
  where s.clerk_user_id = v_uid
    and s.status = 'active'
    and s.expires_at > v_now;

  v_starts_at := greatest(v_now, coalesce(v_active_expires, v_now));
  v_expires_at := v_starts_at + interval '7 days';

  insert into public.hover_subscriptions (
    clerk_user_id, plan_code, source, status, starts_at, expires_at
  )
  values (
    v_uid, 'trial_7d', 'trial', 'active', v_starts_at, v_expires_at
  )
  returning id into v_sub_id;

  insert into public.hover_trial_claims (clerk_user_id, subscription_id, device_id, claimed_at)
  values (v_uid, v_sub_id, nullif(trim(coalesce(p_device_id, '')), ''), v_now);

  return jsonb_build_object(
    'claimed', true,
    'subscription_id', v_sub_id,
    'plan_code', 'trial_7d',
    'starts_at', v_starts_at,
    'expires_at', v_expires_at
  );
end;
$$;

-- C. Atomic Coupon Redemption (concurrent safe + limit enforced + repeat guard)
create or replace function public.redeem_hover_coupon(
  p_clerk_user_id text,
  p_code_hash text
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  v_uid text := trim(coalesce(p_clerk_user_id, ''));
  v_hash text := lower(trim(coalesce(p_code_hash, '')));
  v_coupon public.hover_coupons%rowtype;
  v_prior_count integer;
  v_active_expires timestamptz;
  v_starts_at timestamptz;
  v_expires_at timestamptz;
  v_sub_id uuid;
  v_now timestamptz := now();
begin
  if v_uid = '' or v_hash = '' then
    raise exception 'invalid_coupon_input';
  end if;

  perform pg_advisory_xact_lock(hashtext('hover_sub_' || v_uid));

  select * into v_coupon
  from public.hover_coupons
  where code_hash = v_hash
  for update;

  if not found or not v_coupon.is_active then
    return jsonb_build_object('redeemed', false, 'error', 'Invalid or inactive coupon code.');
  end if;

  if v_coupon.expires_at is not null and v_coupon.expires_at <= v_now then
    return jsonb_build_object('redeemed', false, 'error', 'This coupon has expired.');
  end if;

  if v_coupon.max_redemptions is not null and v_coupon.redemption_count >= v_coupon.max_redemptions then
    return jsonb_build_object('redeemed', false, 'error', 'This coupon has reached its maximum redemptions.');
  end if;

  if not v_coupon.allow_repeat_per_user then
    select count(*) into v_prior_count
    from public.hover_coupon_redemptions
    where coupon_id = v_coupon.id
      and clerk_user_id = v_uid;

    if v_prior_count > 0 then
      return jsonb_build_object('redeemed', false, 'error', 'You have already redeemed this coupon.');
    end if;
  end if;

  update public.hover_coupons
     set redemption_count = redemption_count + 1
   where id = v_coupon.id;

  select max(s.expires_at) into v_active_expires
  from public.hover_subscriptions s
  where s.clerk_user_id = v_uid
    and s.status = 'active'
    and s.expires_at > v_now;

  v_starts_at := greatest(v_now, coalesce(v_active_expires, v_now));
  v_expires_at := v_starts_at + make_interval(days => v_coupon.premium_days);

  insert into public.hover_subscriptions (
    clerk_user_id, plan_code, source, status, coupon_id, starts_at, expires_at
  )
  values (
    v_uid, 'coupon_' || v_coupon.premium_days || 'd', 'coupon', 'active', v_coupon.id, v_starts_at, v_expires_at
  )
  returning id into v_sub_id;

  insert into public.hover_coupon_redemptions (coupon_id, clerk_user_id, subscription_id, redeemed_at)
  values (v_coupon.id, v_uid, v_sub_id, v_now);

  return jsonb_build_object(
    'redeemed', true,
    'subscription_id', v_sub_id,
    'premium_days', v_coupon.premium_days,
    'starts_at', v_starts_at,
    'expires_at', v_expires_at
  );
end;
$$;

-- D. Admin Overview Metric Snapshot for https://ogmusic.hovermusic.space (service_role ONLY)
create or replace function public.hover_admin_billing_overview()
returns jsonb
language sql
security definer
set search_path = public
as $$
  select jsonb_build_object(
    'successful_transactions', (select count(*) from public.hover_payment_orders where status = 'paid'),
    'verified_revenue_paise', (select coalesce(sum(amount_paise), 0) from public.hover_payment_orders where status = 'paid'),
    'active_premium_users', (
      select count(distinct clerk_user_id)
      from public.hover_subscriptions
      where status = 'active' and expires_at > now()
    ),
    'trial_users_total', (select count(*) from public.hover_trial_claims),
    'expired_subscriptions', (
      select count(*)
      from public.hover_subscriptions
      where status = 'expired' or (status = 'active' and expires_at <= now())
    ),
    'failed_orders', (select count(*) from public.hover_payment_orders where status in ('failed', 'expired')),
    'coupon_redemptions', (select count(*) from public.hover_coupon_redemptions)
  );
$$;

-- Strictly revoke public execution; allow ONLY service_role (Edge Functions & Admin Server)
revoke all on function public.settle_gram_payment_order(uuid, text, integer, text, text, timestamptz) from public, anon, authenticated;
revoke all on function public.claim_hover_free_trial(text, text) from public, anon, authenticated;
revoke all on function public.redeem_hover_coupon(text, text) from public, anon, authenticated;
revoke all on function public.hover_admin_billing_overview() from public, anon, authenticated;

grant execute on function public.settle_gram_payment_order(uuid, text, integer, text, text, timestamptz) to service_role;
grant execute on function public.claim_hover_free_trial(text, text) to service_role;
grant execute on function public.redeem_hover_coupon(text, text) to service_role;
grant execute on function public.hover_admin_billing_overview() to service_role;
