import { createClient } from "npm:@supabase/supabase-js@2.49.1";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });

const dataAdminRoles = new Set(["super_admin", "owner"]);
const storageChunkSize = 100;

function chunk(values: string[], size: number): string[][] {
  const chunks: string[][] = [];
  for (let i = 0; i < values.length; i += size) {
    chunks.push(values.slice(i, i + size));
  }
  return chunks;
}

function parseOptionalTimestamp(value: unknown): string | null | undefined {
  if (value === undefined || value === null) return null;
  if (typeof value !== "string" || value.trim() === "") return undefined;
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) return undefined;
  return parsed.toISOString();
}

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (request.method !== "POST") return json({ error: "Method not allowed" }, 405);

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !anonKey || !serviceKey) {
    return json({ error: "Data management is not configured" }, 500);
  }

  const authorization = request.headers.get("Authorization");
  if (!authorization?.startsWith("Bearer ")) return json({ error: "Unauthorized" }, 401);

  const userClient = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authorization } },
  });
  const { data: userData, error: userError } = await userClient.auth.getUser();
  if (userError || !userData.user) return json({ error: "Unauthorized" }, 401);

  const serviceClient = createClient(supabaseUrl, serviceKey);
  const { data: currentStaff, error: roleError } = await serviceClient
    .from("staff_roles")
    .select("role")
    .eq("user_id", userData.user.id)
    .maybeSingle();
  if (roleError) return json({ error: "Staff authorization could not be checked" }, 500);
  if (!currentStaff?.role || !dataAdminRoles.has(currentStaff.role)) {
    return json({ error: "Data admin access required" }, 403);
  }

  let body: {
    categories?: unknown;
    date_from?: unknown;
    date_to?: unknown;
    status?: unknown;
    restart_sequences?: unknown;
  };
  try {
    const rawBody = await request.text();
    if (new TextEncoder().encode(rawBody).byteLength > 16_384) {
      return json({ error: "Request is too large" }, 413);
    }
    body = JSON.parse(rawBody);
  } catch {
    return json({ error: "Invalid request body" }, 400);
  }

  const categories = body.categories;
  if (
    !Array.isArray(categories) ||
    categories.length < 1 ||
    categories.length > 20 ||
    categories.some((c) => typeof c !== "string" || c.trim() === "" || c.length > 64)
  ) {
    return json({ error: "Enter a valid list of categories" }, 400);
  }

  const dateFrom = parseOptionalTimestamp(body.date_from);
  const dateTo = parseOptionalTimestamp(body.date_to);
  if (dateFrom === undefined || dateTo === undefined) {
    return json({ error: "Enter valid date_from and date_to values" }, 400);
  }

  let status: string | null = null;
  if (body.status !== undefined && body.status !== null) {
    if (typeof body.status !== "string" || body.status.length > 80) {
      return json({ error: "Enter a valid status filter" }, 400);
    }
    status = body.status === "" ? null : body.status;
  }

  let restartSequences = false;
  if (body.restart_sequences !== undefined && body.restart_sequences !== null) {
    if (typeof body.restart_sequences !== "boolean") {
      return json({ error: "restart_sequences must be a boolean" }, 400);
    }
    restartSequences = body.restart_sequences;
  }

  // The RPC runs with the caller's own JWT so auth.uid() inside
  // reset_operational_data is the data admin, not the service role.
  const { data: resetResult, error: rpcError } = await userClient.rpc(
    "reset_operational_data",
    {
      p_categories: categories,
      p_date_from: dateFrom,
      p_date_to: dateTo,
      p_status: status,
      p_restart_sequences: restartSequences,
    },
  );
  if (rpcError) {
    console.error("Operational data reset failed", rpcError.code, rpcError.message);
    if (rpcError.code === "42501") return json({ error: "Data admin access required" }, 403);
    if (rpcError.code === "22023") return json({ error: rpcError.message }, 400);
    return json({ error: rpcError.message ?? "Operational data reset failed" }, 500);
  }

  const result = (resetResult ?? {}) as {
    deleted?: unknown;
    storage_paths?: Record<string, string[]>;
    audit_id?: unknown;
  };
  const storagePaths = result.storage_paths ?? {};
  const bucketEntries = Object.entries(storagePaths)
    .map(([bucket, paths]) => ({
      bucket,
      paths: Array.isArray(paths) ? paths.filter((p) => typeof p === "string" && p !== "") : [],
    }))
    .filter((entry) => entry.paths.length > 0);

  let storageDeleted = 0;
  let storageErrors = 0;
  let storagePathsCount = 0;

  for (const { bucket, paths } of bucketEntries) {
    storagePathsCount += paths.length;
    for (const batch of chunk(paths, storageChunkSize)) {
      const { data: removed, error: removeError } = await serviceClient.storage
        .from(bucket)
        .remove(batch);
      if (removeError) {
        console.error("Storage cleanup failed", bucket, removeError.message);
        storageErrors += batch.length;
      } else {
        storageDeleted += removed?.length ?? batch.length;
      }
    }
  }

  return json({
    deleted: result.deleted ?? {},
    storage_deleted: storageDeleted,
    storage_errors: storageErrors,
    storage_paths_count: storagePathsCount,
    audit_id: result.audit_id ?? null,
  });
});
