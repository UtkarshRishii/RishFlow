# Hover Music — Supabase, Clerk, Gram UPI & Premium Architecture

Project: `com.ogrishi.hovermusic` (Hover Music)  
Supabase Project: `sdawgpshvjneofodcwxn` (`https://sdawgpshvjneofodcwxn.supabase.co`)  
Clerk Issuer: `https://apt-gopher-2514.clerk.accounts.dev`  
Gram UPI Gateway Base URL: `https://gateway.anujbots.in/`  
Future Admin Portal Domain: `https://ogmusic.hovermusic.space`

---

## 1. Security & Secrets Rules

1. **Android client holds ONLY:**
   - `SUPABASE_URL`: `https://sdawgpshvjneofodcwxn.supabase.co`
   - `SUPABASE_ANON_KEY`: Supabase publishable key (`sb_publishable_...`)
   - `Clerk Publishable Key`: initialized in `App.kt`
2. **Server-Only Edge Function Secrets (Supabase Vault / Edge Secrets, NEVER in APK or Git):**
   - `GRAM_API_KEY` *(Important: rotate the test/shared Gram key in Gram Dashboard before production)*
   - `GRAM_WEBHOOK_SECRET` *(HMAC-SHA256 webhook verification secret from Gram Dashboard)*
   - `COUPON_HASH_SECRET` *(random 32-byte hex secret used to HMAC-SHA256 normalize & hash coupon codes)*
   - `WEBHOOK_WORKER_SECRET` *(random bearer/header secret for scheduled recovery sweeps)*
   - `CLERK_ISSUER` = `https://apt-gopher-2514.clerk.accounts.dev`
   - `CLERK_JWKS_URL` = `https://apt-gopher-2514.clerk.accounts.dev/.well-known/jwks.json`
   - `SUPABASE_URL` & `SUPABASE_SERVICE_ROLE_KEY` / `SUPABASE_SECRET_KEY` (auto-provided by Supabase Edge Runtime)

---

## 2. Database Migrations

1. `supabase/migrations/202612150001_hover_music_backend.sql`
   - Releases, downloads telemetry, user profiles, registered Android devices, `avatars` Storage bucket, Listen Together real-time chat (`listen_together_messages`), and live admin broadcasts (`app_broadcasts`, `broadcast_dismissals`).
2. `supabase/migrations/202612150002_hover_premium_gram_payments.sql`
   - `hover_premium_plans`: `premium_1m` (4900 paise / ₹49), `premium_3m` (12900 paise / ₹129), `premium_6m` (24900 paise / ₹249), `premium_12m` (39900 paise / ₹399).
   - `hover_payment_orders`: idempotent `(clerk_user_id, client_request_id)`, unique `gateway_order_id`, server-enforced amounts in integer paise.
   - `hover_subscriptions`: prepaid, non-auto-renewing plans (`payment`, `trial`, `coupon`, `admin_grant`), unique `payment_order_id`, Realtime-enabled.
   - `hover_trial_claims`: `clerk_user_id` primary key (strictly one initial 7-day trial per account) + optional `device_id`.
   - `hover_coupons` & `hover_coupon_redemptions`: HMAC-SHA256 `code_hash`, limit & expiry guards, one-time-per-user enforcement.
   - `hover_gram_webhook_events`: unique `delivery_id` durable webhook inbox + exponential retry scheduling.
   - Server-only `SECURITY DEFINER` RPCs (`service_role` ONLY): `settle_gram_payment_order`, `claim_hover_free_trial`, `redeem_hover_coupon`, `hover_admin_billing_overview`.

---

## 3. Supabase Edge Functions API Reference

All user-facing Edge Functions require:
- `apikey: <SUPABASE_PUBLISHABLE_KEY>`
- `Authorization: Bearer <CLERK_SESSION_JWT>` (cryptographically verified via Clerk RS256 JWKS inside each function)

### `POST /functions/v1/create-gram-order`
Request:
```json
{ "plan_code": "premium_3m", "client_request_id": "550e8400-e29b-41d4-a716-446655440000" }
```
Response:
```json
{
  "success": true,
  "payment_order_id": "uuid",
  "gateway_order_id": "GRAM_ORD_...",
  "amount_paise": 12900,
  "amount": "129.00",
  "qr_url": "https://gateway.anujbots.in/qr_codes/...",
  "payment_url": "https://gateway.anujbots.in/?pay=...",
  "upi_id": "...",
  "intent_phonepe": "phonepe://...",
  "intent_paytm": "paytmmp://...",
  "expires_at": "2026-12-15T12:05:00.000Z",
  "status": "pending"
}
```

### `GET /functions/v1/payment-status?id=<INTERNAL_ORDER_UUID>`
Response:
```json
{ "status": "pending", "gateway_order_id": "GRAM_ORD_...", "amount_paise": 12900, "expires_at": "..." }
```
Statuses: `creating`, `pending`, `paid`, `expired`, `failed`. Rate-limits Gram `autoverify.php` checks to max once per 5 seconds per order.

### `POST /functions/v1/gram-webhook`
Webhook Receiver URL: `https://sdawgpshvjneofodcwxn.supabase.co/functions/v1/gram-webhook`
- Validates headers `X-Gram-Event`, `X-Gram-Timestamp` (<= 300s drift), `X-Gram-Signature` (`sha256=<HEX>`), `X-Gram-Delivery`.
- Verifies constant-time HMAC-SHA256 over `timestamp + "." + raw_body`.
- Persists durably in `hover_gram_webhook_events` (deduped by `delivery_id`), verifies `autoverify.php` `data.status == "PAID"`, confirms `amount_paise`, and calls atomic `settle_gram_payment_order`.

### `POST /functions/v1/process-gram-webhooks`
Recovery worker protected by `x-worker-secret: <WEBHOOK_WORKER_SECRET>` or `Authorization: Bearer <SUPABASE_SERVICE_ROLE_KEY>`. Drains retryable inbox rows and reconciles expired orders.

### `POST /functions/v1/start-free-trial`
Request: `{ "device_id": "uuid-optional" }`  
Atomically inserts a 7-day trial once per Clerk `user_...` ID.

### `POST /functions/v1/redeem-coupon`
Request: `{ "coupon_code": "OGFRIEND" }`  
Normalizes uppercase, hashes with `COUPON_HASH_SECRET`, and atomically grants `premium_days`.

### `GET /functions/v1/my-entitlement`
Returns server-authoritative entitlement state, remaining days, trial claim status, and active plans.

---

## 4. Production Deployment Checklist

1. **Rotate API Key**: Log in to your Gram UPI dashboard and rotate the `FAM_...` API key shared earlier.
2. **Set Edge Function Secrets** in Supabase Dashboard (`Settings -> Edge Functions -> Secrets`):
   - `GRAM_API_KEY` (rotated key)
   - `GRAM_WEBHOOK_SECRET`
   - `COUPON_HASH_SECRET` (e.g. `openssl rand -hex 32`)
   - `WEBHOOK_WORKER_SECRET` (e.g. `openssl rand -hex 32`)
3. **Configure Gram Webhook URL**:
   `https://sdawgpshvjneofodcwxn.supabase.co/functions/v1/gram-webhook`
4. **Enable Clerk Third-Party Auth in Supabase Dashboard** (optional for direct client PostgREST RLS):
   - In Clerk Dashboard (`apt-gopher-2514.clerk.accounts.dev`), enable the Supabase integration so session tokens include `"role": "authenticated"`.
   - In Supabase Dashboard (`Authentication -> Third-Party Auth`), add **Clerk** with domain `apt-gopher-2514.clerk.accounts.dev`.
5. **Schedule Recovery Worker** (optional): call `POST /functions/v1/process-gram-webhooks` every 1-2 minutes with header `x-worker-secret`.
