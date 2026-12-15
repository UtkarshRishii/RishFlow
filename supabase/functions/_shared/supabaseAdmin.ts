import { createClient, type SupabaseClient } from "npm:@supabase/supabase-js@2.49.1";

export function createAdminClient(): SupabaseClient {
  const url = Deno.env.get("SUPABASE_URL")?.trim() ?? "";
  const secretKey =
    (Deno.env.get("SUPABASE_SECRET_KEY") ?? Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "").trim();

  if (!url || !secretKey) {
    throw new Error("Server Supabase admin configuration is incomplete.");
  }

  return createClient(url, secretKey, {
    auth: {
      persistSession: false,
      autoRefreshToken: false,
    },
  });
}

export function redactSecrets(input: string): string {
  return input
    .replace(/([?&]api_key=)[^&\s]+/gi, "$1[REDACTED]")
    .replace(/(Bearer\s+)[A-Za-z0-9._-]+/gi, "$1[REDACTED]")
    .replace(/(FAM_[A-Za-z0-9_]+)/g, "[REDACTED_GRAM_KEY]")
    .replace(/(sb_secret_[A-Za-z0-9_-]+)/g, "[REDACTED_SB_SECRET]");
}
