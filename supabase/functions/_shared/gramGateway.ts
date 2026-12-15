import type { SupabaseClient } from "npm:@supabase/supabase-js@2.49.1";
import { redactSecrets } from "./supabaseAdmin.ts";

export const GRAM_BASE_URL = "https://gateway.anujbots.in/";
export const QR_MAX_VALIDITY_SECONDS = 300;
const WEBHOOK_MAX_DRIFT_SECONDS = 300;

export interface GramQrOrderResult {
  orderId: string;
  qrUrl: string;
  upiId: string | null;
  gateway: string | null;
  amountPaise: number;
  amountFormatted: string;
  paymentUrl: string;
  intentPhonePe: string | null;
  intentPaytm: string | null;
  validSeconds: number;
}

export interface GramVerifyResult {
  status: "PAID" | "PENDING" | "EXPIRED" | "UNKNOWN";
  orderId: string;
  amountPaise: number | null;
  utr: string | null;
  gateway: string | null;
  paidAtIso: string | null;
}

export function formatPaiseToInr(paise: number): string {
  return (paise / 100).toFixed(2);
}

export function parseInrAmountToPaise(raw: unknown): number | null {
  if (typeof raw === "number") {
    if (!Number.isFinite(raw) || raw <= 0) return null;
    return Math.round(raw * 100);
  }
  if (typeof raw !== "string") return null;
  const cleaned = raw.trim().replace(/,/g, "");
  const match = cleaned.match(/^(\d+)(?:\.(\d{1,2}))?$/);
  if (!match) return null;
  const rupees = Number.parseInt(match[1], 10);
  const frac = (match[2] ?? "").padEnd(2, "0");
  const paise = rupees * 100 + Number.parseInt(frac, 10);
  return paise > 0 ? paise : null;
}

function timingSafeEqualBytes(a: Uint8Array, b: Uint8Array): boolean {
  if (a.length !== b.length || a.length === 0) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a[i] ^ b[i];
  }
  return diff === 0;
}

function hexToBytes(hex: string): Uint8Array | null {
  const normalized = hex.trim().toLowerCase();
  if (!/^[a-f0-9]+$/.test(normalized) || normalized.length % 2 !== 0) {
    return null;
  }
  const out = new Uint8Array(normalized.length / 2);
  for (let i = 0; i < out.length; i++) {
    out[i] = Number.parseInt(normalized.slice(i * 2, i * 2 + 2), 16);
  }
  return out;
}

export function bytesToHex(bytes: Uint8Array): string {
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

export async function hmacSha256Hex(secret: string, message: string): Promise<string> {
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    enc.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const sig = await crypto.subtle.sign("HMAC", key, enc.encode(message));
  return bytesToHex(new Uint8Array(sig));
}

export async function verifyGramWebhookSignature(
  timestampHeader: string | null,
  signatureHeader: string | null,
  rawBody: string,
  secret: string,
): Promise<{ valid: boolean; reason?: string }> {
  const tsRaw = (timestampHeader ?? "").trim();
  const sigRaw = (signatureHeader ?? "").trim();
  if (!tsRaw || !sigRaw || !secret) {
    return { valid: false, reason: "missing_signature_headers" };
  }

  const tsNum = Number(tsRaw);
  if (!Number.isFinite(tsNum) || tsNum <= 0) {
    return { valid: false, reason: "invalid_timestamp" };
  }
  const tsSeconds = tsRaw.length >= 13 ? Math.floor(tsNum / 1000) : Math.floor(tsNum);
  const nowSeconds = Math.floor(Date.now() / 1000);
  if (Math.abs(nowSeconds - tsSeconds) > WEBHOOK_MAX_DRIFT_SECONDS) {
    return { valid: false, reason: "stale_timestamp" };
  }

  const sigMatch = sigRaw.match(/^sha256=([a-fA-F0-9]{64})$/);
  if (!sigMatch) {
    return { valid: false, reason: "invalid_signature_format" };
  }

  const expectedHex = await hmacSha256Hex(secret, `${tsRaw}.${rawBody}`);
  const actualBytes = hexToBytes(sigMatch[1]);
  const expectedBytes = hexToBytes(expectedHex);
  if (!actualBytes || !expectedBytes || !timingSafeEqualBytes(actualBytes, expectedBytes)) {
    return { valid: false, reason: "signature_mismatch" };
  }

  return { valid: true };
}

function getGramApiKey(): string {
  const key = (Deno.env.get("GRAM_API_KEY") ?? "").trim();
  if (!key) {
    throw new Error("GRAM_API_KEY is not configured in Supabase Edge Function secrets.");
  }
  return key;
}

export async function createGramQrOrder(params: {
  expectedAmountPaise: number;
  customerName: string;
  customerPhone?: string;
  note: string;
}): Promise<GramQrOrderResult> {
  const apiKey = getGramApiKey();
  const expectedAmount = formatPaiseToInr(params.expectedAmountPaise);

  const url = new URL("autoqr.php", GRAM_BASE_URL);
  const search = new URLSearchParams();
  search.set("api_key", apiKey);
  search.set("amount", expectedAmount);
  if (params.customerName.trim()) {
    search.set("customer_name", params.customerName.trim().slice(0, 64));
  }
  if (params.customerPhone && params.customerPhone.trim()) {
    search.set("customer_phone", params.customerPhone.trim().slice(0, 20));
  }
  if (params.note.trim()) {
    search.set("note", params.note.trim().slice(0, 120));
  }
  url.search = search.toString();

  let res: Response;
  try {
    res = await fetch(url.toString(), {
      method: "GET",
      headers: { Accept: "application/json" },
      signal: AbortSignal.timeout(15_000),
    });
  } catch (err) {
    throw new Error(redactSecrets(`Gram autoqr request failed: ${err instanceof Error ? err.message : String(err)}`));
  }

  const rawText = await res.text();
  if (!res.ok) {
    throw new Error(redactSecrets(`Gram autoqr HTTP ${res.status}: ${rawText.slice(0, 200)}`));
  }

  let parsed: Record<string, unknown>;
  try {
    parsed = JSON.parse(rawText);
  } catch {
    throw new Error("Gram autoqr returned non-JSON payload.");
  }

  const container =
    parsed.data && typeof parsed.data === "object" && !Array.isArray(parsed.data)
      ? (parsed.data as Record<string, unknown>)
      : parsed;

  const orderId = String(container.order_id ?? parsed.order_id ?? "").trim();
  const qrUrl = String(container.qr_url ?? parsed.qr_url ?? "").trim();
  const paymentUrl = String(container.payment_url ?? parsed.payment_url ?? "").trim();
  const upiId = container.upi_id ? String(container.upi_id).trim() : null;
  const gateway = container.gateway ? String(container.gateway).trim() : null;
  const returnedPaise = parseInrAmountToPaise(container.amount ?? parsed.amount ?? expectedAmount);

  if (!orderId || (!qrUrl && !paymentUrl)) {
    throw new Error("Gram autoqr response missing required order_id or qr_url/payment_url.");
  }
  if (returnedPaise === null || returnedPaise !== params.expectedAmountPaise) {
    throw new Error(
      `Gram amount mismatch: expected ${params.expectedAmountPaise} paise, received ${returnedPaise ?? "null"}.`,
    );
  }

  const rawValidSeconds = Number(container.valid_seconds ?? parsed.valid_seconds ?? QR_MAX_VALIDITY_SECONDS);
  const validSeconds = Number.isFinite(rawValidSeconds) && rawValidSeconds > 0
    ? Math.min(Math.floor(rawValidSeconds), QR_MAX_VALIDITY_SECONDS)
    : QR_MAX_VALIDITY_SECONDS;

  const intentObj =
    (container.intent && typeof container.intent === "object"
      ? (container.intent as Record<string, unknown>)
      : parsed.intent && typeof parsed.intent === "object"
      ? (parsed.intent as Record<string, unknown>)
      : null);

  return {
    orderId,
    qrUrl,
    upiId,
    gateway,
    amountPaise: returnedPaise,
    amountFormatted: formatPaiseToInr(returnedPaise),
    paymentUrl,
    intentPhonePe: intentObj?.phonepe ? String(intentObj.phonepe).trim() : null,
    intentPaytm: intentObj?.paytm ? String(intentObj.paytm).trim() : null,
    validSeconds,
  };
}

export async function verifyGramOrderStatus(gatewayOrderId: string): Promise<GramVerifyResult> {
  const apiKey = getGramApiKey();
  const url = new URL("autoverify.php", GRAM_BASE_URL);
  const search = new URLSearchParams();
  search.set("api_key", apiKey);
  search.set("order_id", gatewayOrderId);
  url.search = search.toString();

  let res: Response;
  try {
    res = await fetch(url.toString(), {
      method: "GET",
      headers: { Accept: "application/json" },
      signal: AbortSignal.timeout(12_000),
    });
  } catch (err) {
    throw new Error(redactSecrets(`Gram autoverify failed: ${err instanceof Error ? err.message : String(err)}`));
  }

  const rawText = await res.text();
  if (!res.ok) {
    throw new Error(redactSecrets(`Gram autoverify HTTP ${res.status}: ${rawText.slice(0, 200)}`));
  }

  let parsed: Record<string, unknown>;
  try {
    parsed = JSON.parse(rawText);
  } catch {
    throw new Error("Gram autoverify returned non-JSON response.");
  }

  // Strictly read data.status, never merely top-level HTTP/wrapper status
  const data =
    parsed.data && typeof parsed.data === "object" && !Array.isArray(parsed.data)
      ? (parsed.data as Record<string, unknown>)
      : null;

  const dataStatus = String(data?.status ?? "").trim().toUpperCase();
  const normalizedStatus: GramVerifyResult["status"] =
    dataStatus === "PAID" || dataStatus === "PENDING" || dataStatus === "EXPIRED"
      ? dataStatus
      : "UNKNOWN";

  const returnedOrderId = String(data?.order_id ?? gatewayOrderId).trim();
  const amountPaise = parseInrAmountToPaise(data?.amount ?? parsed.amount);
  const utr = data?.utr ? String(data.utr).trim() : parsed.utr ? String(parsed.utr).trim() : null;
  const gateway = data?.gateway ? String(data.gateway).trim() : null;
  const paidAtIso = data?.paid_at ? String(data.paid_at).trim() : null;

  return {
    status: normalizedStatus,
    orderId: returnedOrderId,
    amountPaise,
    utr,
    gateway,
    paidAtIso,
  };
}

export async function processWebhookEventRow(
  adminClient: SupabaseClient,
  eventRow: {
    id: string;
    delivery_id: string;
    gateway_order_id: string | null;
    event_type: string;
    attempt_count: number;
  },
): Promise<{ status: string; settled?: boolean }> {
  const eventType = eventRow.event_type.trim().toLowerCase();

  if (eventType.includes("test")) {
    await adminClient
      .from("hover_gram_webhook_events")
      .update({
        processing_status: "ignored",
        processed_at: new Date().toISOString(),
        last_error: "test_event_recorded",
      })
      .eq("id", eventRow.id);
    return { status: "ignored" };
  }

  const gatewayOrderId = (eventRow.gateway_order_id ?? "").trim();
  if (!gatewayOrderId) {
    await adminClient
      .from("hover_gram_webhook_events")
      .update({
        processing_status: "failed",
        processed_at: new Date().toISOString(),
        last_error: "missing_gateway_order_id",
      })
      .eq("id", eventRow.id);
    return { status: "failed" };
  }

  const { data: order, error: orderErr } = await adminClient
    .from("hover_payment_orders")
    .select("id, clerk_user_id, plan_code, amount_paise, currency, gateway_order_id, status")
    .eq("gateway_order_id", gatewayOrderId)
    .maybeSingle();

  if (orderErr) {
    throw new Error(`Order lookup failed: ${orderErr.message}`);
  }
  if (!order) {
    await adminClient
      .from("hover_gram_webhook_events")
      .update({
        processing_status: "failed",
        processed_at: new Date().toISOString(),
        last_error: "unknown_gateway_order",
      })
      .eq("id", eventRow.id);
    return { status: "failed" };
  }

  if (eventType === "payment.expired") {
    if (order.status === "creating" || order.status === "pending") {
      await adminClient
        .from("hover_payment_orders")
        .update({
          status: "expired",
          updated_at: new Date().toISOString(),
          failure_reason: "gateway_expired",
        })
        .eq("id", order.id)
        .in("status", ["creating", "pending"]);
    }
    await adminClient
      .from("hover_gram_webhook_events")
      .update({
        processing_status: "processed",
        processed_at: new Date().toISOString(),
        last_error: null,
      })
      .eq("id", eventRow.id);
    return { status: "processed" };
  }

  if (eventType === "payment.success") {
    if (order.status === "paid") {
      await adminClient
        .from("hover_gram_webhook_events")
        .update({
          processing_status: "processed",
          processed_at: new Date().toISOString(),
          last_error: null,
        })
        .eq("id", eventRow.id);
      return { status: "processed", settled: false };
    }

    let verified: GramVerifyResult;
    try {
      verified = await verifyGramOrderStatus(gatewayOrderId);
    } catch (err) {
      const nextAttempt = eventRow.attempt_count + 1;
      const delaySec = Math.min(30 * Math.pow(2, nextAttempt), 900);
      await adminClient
        .from("hover_gram_webhook_events")
        .update({
          processing_status: nextAttempt >= 8 ? "failed" : "retry",
          attempt_count: nextAttempt,
          next_retry_at: new Date(Date.now() + delaySec * 1000).toISOString(),
          last_error: redactSecrets(err instanceof Error ? err.message : String(err)).slice(0, 240),
        })
        .eq("id", eventRow.id);
      return { status: "retry" };
    }

    if (verified.status === "EXPIRED") {
      await adminClient
        .from("hover_payment_orders")
        .update({
          status: "expired",
          last_verified_at: new Date().toISOString(),
          updated_at: new Date().toISOString(),
        })
        .eq("id", order.id)
        .in("status", ["creating", "pending"]);
      await adminClient
        .from("hover_gram_webhook_events")
        .update({
          processing_status: "processed",
          processed_at: new Date().toISOString(),
          last_error: "gateway_reported_expired",
        })
        .eq("id", eventRow.id);
      return { status: "processed" };
    }

    if (verified.status !== "PAID") {
      const nextAttempt = eventRow.attempt_count + 1;
      await adminClient
        .from("hover_gram_webhook_events")
        .update({
          processing_status: nextAttempt >= 8 ? "failed" : "retry",
          attempt_count: nextAttempt,
          next_retry_at: new Date(Date.now() + 15_000).toISOString(),
          last_error: `autoverify_status_${verified.status}`,
        })
        .eq("id", eventRow.id);
      return { status: "retry" };
    }

    if (verified.orderId !== gatewayOrderId) {
      await adminClient
        .from("hover_gram_webhook_events")
        .update({
          processing_status: "failed",
          processed_at: new Date().toISOString(),
          last_error: "verified_order_id_mismatch",
        })
        .eq("id", eventRow.id);
      return { status: "failed" };
    }

    if (verified.amountPaise === null || verified.amountPaise !== order.amount_paise) {
      await adminClient
        .from("hover_payment_orders")
        .update({
          status: "failed",
          gateway_amount_paise: verified.amountPaise,
          last_verified_at: new Date().toISOString(),
          failure_reason: "amount_mismatch",
          updated_at: new Date().toISOString(),
        })
        .eq("id", order.id)
        .in("status", ["creating", "pending"]);

      await adminClient
        .from("hover_gram_webhook_events")
        .update({
          processing_status: "failed",
          processed_at: new Date().toISOString(),
          last_error: `amount_mismatch_expected_${order.amount_paise}_got_${verified.amountPaise}`,
        })
        .eq("id", eventRow.id);
      return { status: "failed" };
    }

    const { error: settleErr } = await adminClient.rpc("settle_gram_payment_order", {
      p_order_id: order.id,
      p_gateway_order_id: gatewayOrderId,
      p_verified_amount_paise: verified.amountPaise,
      p_utr: verified.utr,
      p_gateway_name: verified.gateway,
      p_paid_at: verified.paidAtIso,
    });

    if (settleErr) {
      throw new Error(`Atomic settlement failed: ${settleErr.message}`);
    }

    await adminClient
      .from("hover_gram_webhook_events")
      .update({
        processing_status: "processed",
        processed_at: new Date().toISOString(),
        last_error: null,
      })
      .eq("id", eventRow.id);

    return { status: "processed", settled: true };
  }

  await adminClient
    .from("hover_gram_webhook_events")
    .update({
      processing_status: "ignored",
      processed_at: new Date().toISOString(),
      last_error: `unhandled_event_${eventType}`,
    })
    .eq("id", eventRow.id);

  return { status: "ignored" };
}
