import { createClient } from "npm:@supabase/supabase-js@2.49.1";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-internal-secret",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });

// Internal push sender (Phase 3). Firebase project
// feisty-current-515506-b9 is configured and FIREBASE_SERVICE_ACCOUNT_JSON
// + PUSH_INTERNAL_SECRET are set as Supabase Edge secrets (verified by
// probe: wrong secret -> 401, not 503); end-to-end delivery to a physical
// device is still unverified — see docs/FIREBASE-SETUP.md. If the secrets
// are ever removed, every call fails closed with
// 503 { error: "push_not_configured" } instead of crashing.
//
// Auth: header `x-internal-secret` must equal env PUSH_INTERNAL_SECRET
// (config.toml sets verify_jwt=false because there is no user JWT here;
// the shared secret is the credential — keep it long/random and rotate it).
// Callers must scope the send with user_ids and/or app_kind; an unscoped
// broadcast is rejected.

function timingSafeEqual(a: string, b: string): boolean {
  const encoder = new TextEncoder();
  const x = encoder.encode(a);
  const y = encoder.encode(b);
  let diff = x.length ^ y.length;
  const len = Math.max(x.length, y.length);
  for (let i = 0; i < len; i++) {
    diff |= (x[i % Math.max(x.length, 1)] ?? 0) ^ (y[i % Math.max(y.length, 1)] ?? 0);
  }
  return diff === 0;
}

function base64UrlEncode(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function base64UrlJson(value: unknown): string {
  return base64UrlEncode(new TextEncoder().encode(JSON.stringify(value)));
}

function pemToDer(pem: string): Uint8Array {
  const body = pem
    .replace(/-----BEGIN [^-]+-----/g, "")
    .replace(/-----END [^-]+-----/g, "")
    .replace(/\s+/g, "");
  const binary = atob(body);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

// Mint a Google OAuth2 access token for FCM HTTP v1 using a service-account
// key, signing the JWT assertion with WebCrypto RS256 (no dependencies).
async function mintAccessToken(serviceAccount: {
  client_email: string;
  private_key: string;
}): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const unsigned = `${base64UrlJson({ alg: "RS256", typ: "JWT" })}.${base64UrlJson({
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  })}`;
  const pem = serviceAccount.private_key.replace(/\\n/g, "\n");
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToDer(pem) as BufferSource,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    key,
    new TextEncoder().encode(unsigned),
  );
  const assertion = `${unsigned}.${base64UrlEncode(new Uint8Array(signature))}`;

  const tokenResponse = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });
  if (!tokenResponse.ok) throw new Error("oauth token request failed");
  const tokenBody = (await tokenResponse.json()) as { access_token?: unknown };
  if (typeof tokenBody.access_token !== "string" || tokenBody.access_token === "") {
    throw new Error("oauth token response missing access_token");
  }
  return tokenBody.access_token;
}

type PushBody = {
  user_ids?: unknown;
  app_kind?: unknown;
  title?: unknown;
  body?: unknown;
  route?: unknown;
  entity_id?: unknown;
};

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (request.method !== "POST") return json({ error: "Method not allowed" }, 405);

  const internalSecret = Deno.env.get("PUSH_INTERNAL_SECRET");
  const firebaseJson = Deno.env.get("FIREBASE_SERVICE_ACCOUNT_JSON");
  if (!internalSecret || !firebaseJson) {
    return json({ error: "push_not_configured" }, 503);
  }

  const providedSecret = request.headers.get("x-internal-secret") ?? "";
  if (!timingSafeEqual(providedSecret, internalSecret)) {
    return json({ error: "Unauthorized" }, 401);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !serviceKey) {
    return json({ error: "push_not_configured" }, 503);
  }

  let serviceAccount: { project_id?: unknown; client_email?: unknown; private_key?: unknown };
  try {
    serviceAccount = JSON.parse(firebaseJson);
  } catch {
    return json({ error: "push_not_configured" }, 503);
  }
  if (
    typeof serviceAccount.project_id !== "string" ||
    typeof serviceAccount.client_email !== "string" ||
    typeof serviceAccount.private_key !== "string"
  ) {
    return json({ error: "push_not_configured" }, 503);
  }

  let body: PushBody;
  try {
    const rawBody = await request.text();
    if (new TextEncoder().encode(rawBody).byteLength > 32_768) {
      return json({ error: "Request is too large" }, 413);
    }
    body = JSON.parse(rawBody);
  } catch {
    return json({ error: "Invalid request body" }, 400);
  }

  if (
    typeof body.title !== "string" ||
    body.title.trim() === "" ||
    body.title.length > 200 ||
    typeof body.body !== "string" ||
    body.body.trim() === "" ||
    body.body.length > 1_000
  ) {
    return json({ error: "Enter a valid title and body" }, 400);
  }
  const appKind =
    body.app_kind === undefined || body.app_kind === null
      ? null
      : body.app_kind === "customer" || body.app_kind === "admin"
        ? body.app_kind
        : undefined;
  if (appKind === undefined) return json({ error: "Invalid app_kind" }, 400);

  let userIds: string[] | null = null;
  if (body.user_ids !== undefined && body.user_ids !== null) {
    if (
      !Array.isArray(body.user_ids) ||
      body.user_ids.length === 0 ||
      body.user_ids.length > 1_000 ||
      body.user_ids.some((id) => typeof id !== "string" || id.length > 64)
    ) {
      return json({ error: "Enter a valid user_ids list" }, 400);
    }
    userIds = body.user_ids as string[];
  }
  if (!userIds && !appKind) {
    return json({ error: "Scope the send with user_ids and/or app_kind" }, 400);
  }
  if (body.route !== undefined && body.route !== null && (typeof body.route !== "string" || body.route.length > 500)) {
    return json({ error: "Invalid route" }, 400);
  }
  if (
    body.entity_id !== undefined &&
    body.entity_id !== null &&
    (typeof body.entity_id !== "string" || body.entity_id.length > 200)
  ) {
    return json({ error: "Invalid entity_id" }, 400);
  }

  const serviceClient = createClient(supabaseUrl, serviceKey);
  let query = serviceClient
    .from("device_tokens")
    .select("token, user_id, app_kind")
    .limit(1_000);
  if (userIds) query = query.in("user_id", userIds);
  if (appKind) query = query.eq("app_kind", appKind);
  const { data: tokenRows, error: tokenError } = await query;
  if (tokenError) {
    console.error("device_tokens lookup failed", tokenError.code);
    return json({ error: "Device tokens could not be loaded" }, 500);
  }

  const tokens = (tokenRows ?? [])
    .map((row) => (row as { token?: unknown }).token)
    .filter((t): t is string => typeof t === "string" && t !== "");
  if (tokens.length === 0) {
    return json({ sent: 0, failed: 0, pruned: 0, total: 0 });
  }

  let accessToken: string;
  try {
    accessToken = await mintAccessToken({
      client_email: serviceAccount.client_email as string,
      private_key: serviceAccount.private_key as string,
    });
  } catch (error) {
    console.error("FCM OAuth minting failed", error instanceof Error ? error.message : "unknown");
    return json({ error: "push_send_failed" }, 502);
  }

  const data: Record<string, string> = {};
  if (typeof body.route === "string" && body.route !== "") data.route = body.route;
  if (typeof body.entity_id === "string" && body.entity_id !== "") data.entity_id = body.entity_id;

  let sent = 0;
  let failed = 0;
  let pruned = 0;
  for (const token of tokens) {
    try {
      const response = await fetch(
        `https://fcm.googleapis.com/v1/projects/${serviceAccount.project_id}/messages:send`,
        {
          method: "POST",
          headers: {
            Authorization: `Bearer ${accessToken}`,
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            message: {
              token,
              notification: { title: body.title, body: body.body },
              ...(Object.keys(data).length > 0 ? { data } : {}),
              android: { priority: "high" },
            },
          }),
        },
      );
      if (response.ok) {
        sent += 1;
        continue;
      }
      const errorBody = (await response.json().catch(() => null)) as {
        error?: { status?: unknown; message?: unknown };
      } | null;
      const status = typeof errorBody?.error?.status === "string" ? errorBody.error.status : "";
      const message = typeof errorBody?.error?.message === "string" ? errorBody.error.message : "";
      if (status === "UNREGISTERED" || message.includes("UNREGISTERED")) {
        const { error: deleteError } = await serviceClient
          .from("device_tokens")
          .delete()
          .eq("token", token);
        if (deleteError) console.error("Stale device token prune failed", deleteError.code);
        else pruned += 1;
      } else {
        console.error("FCM send failed", response.status, status);
      }
      failed += 1;
    } catch (error) {
      console.error("FCM send threw", error instanceof Error ? error.message : "unknown");
      failed += 1;
    }
  }

  return json({ sent, failed, pruned, total: tokens.length });
});
