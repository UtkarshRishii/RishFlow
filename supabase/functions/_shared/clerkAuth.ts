import { createRemoteJWKSet, jwtVerify } from "npm:jose@5.9.6";

export interface VerifiedClerkUser {
  userId: string;
  sessionId?: string;
}

const DEFAULT_CLERK_ISSUER = "https://apt-gopher-2514.clerk.accounts.dev";
const DEFAULT_CLERK_JWKS_URL = `${DEFAULT_CLERK_ISSUER}/.well-known/jwks.json`;

let cachedJwksUrl = "";
let cachedJwks: ReturnType<typeof createRemoteJWKSet> | null = null;

function getJwks(jwksUrl: string) {
  if (!cachedJwks || cachedJwksUrl !== jwksUrl) {
    cachedJwksUrl = jwksUrl;
    cachedJwks = createRemoteJWKSet(new URL(jwksUrl));
  }
  return cachedJwks;
}

export async function requireVerifiedClerkUser(req: Request): Promise<VerifiedClerkUser> {
  const authHeader = req.headers.get("Authorization") ?? "";
  const match = authHeader.match(/^Bearer\s+(.+)$/i);
  const token = match?.[1]?.trim() ?? "";

  if (!token || token.startsWith("sb_")) {
    throw new Error("Missing authenticated Clerk bearer token.");
  }

  const issuer = (Deno.env.get("CLERK_ISSUER") ?? DEFAULT_CLERK_ISSUER).replace(/\/+$/, "");
  const jwksUrl = Deno.env.get("CLERK_JWKS_URL") ?? `${issuer}/.well-known/jwks.json` ?? DEFAULT_CLERK_JWKS_URL;

  const { payload } = await jwtVerify(token, getJwks(jwksUrl), {
    issuer,
    clockTolerance: 15,
  });

  const sub = typeof payload.sub === "string" ? payload.sub.trim() : "";
  if (!sub || !sub.startsWith("user_")) {
    throw new Error("Invalid Clerk subject claim.");
  }

  return {
    userId: sub,
    sessionId: typeof payload.sid === "string" ? payload.sid : undefined,
  };
}
