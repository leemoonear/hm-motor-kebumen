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

// Account deletion (Phase 3, NOT YET VERIFIED against a live database).
//
// Flow for action "request":
//   1. Insert an account_deletion_requests row (audit trail).
//   2. Check every ON DELETE RESTRICT foreign key to auth.users. If any
//      blocking row exists (invoices, payment proofs, billing proposals,
//      expenses, suppliers/inventory recorded by this user), the auth user
//      CANNOT be deleted yet: anonymize the profile rows, remove avatar
//      files, keep all transaction/history rows, and return
//      { status: "pending_review" } with the request left "processing"
//      for manual owner completion.
//   3. If nothing blocks deletion: delete own vehicles/profiles/device
//      tokens and avatar storage objects, mark the request completed, then
//      delete the auth user and return { status: "completed" }.
//
// Invoices, payments, payment proofs, billing proposals and bookings are
// NEVER deleted here. Bookings keep their rows; their customer_id becomes
// NULL automatically (ON DELETE SET NULL) when the auth user is deleted.
// The client must signOut() after either outcome.

type TableColumn = { table: string; column: string };

// All auth.users references with ON DELETE RESTRICT (verified against
// supabase/migrations). Deleting auth.users while any of these rows exist
// would fail, so any positive count means "pending_review".
const restrictChecks: TableColumn[] = [
  { table: "invoices", column: "customer_id" },
  { table: "payment_proofs", column: "customer_id" },
  { table: "billing_proposals", column: "customer_id" },
  { table: "billing_proposals", column: "admin_payment_confirmed_by" },
  { table: "billing_proposals", column: "created_by" },
  { table: "expenses", column: "recorded_by" },
  { table: "suppliers", column: "created_by" },
  { table: "inventory_items", column: "created_by" },
  { table: "inventory_movements", column: "recorded_by" },
];

function emailHint(email: string | undefined): string | null {
  if (!email) return null;
  const [local, domain] = email.split("@");
  if (!domain) return "***";
  return `${local?.charAt(0) ?? "*"}***@${domain}`;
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
    return json({ error: "Account deletion is not configured" }, 500);
  }

  const authorization = request.headers.get("Authorization");
  if (!authorization?.startsWith("Bearer ")) return json({ error: "Unauthorized" }, 401);

  const userClient = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authorization } },
  });
  const { data: userData, error: userError } = await userClient.auth.getUser();
  if (userError || !userData.user) return json({ error: "Unauthorized" }, 401);

  const userId = userData.user.id;
  const serviceClient = createClient(supabaseUrl, serviceKey);

  let body: { action?: unknown };
  try {
    const rawBody = await request.text();
    if (new TextEncoder().encode(rawBody).byteLength > 4_000) {
      return json({ error: "Request is too large" }, 413);
    }
    body = JSON.parse(rawBody);
  } catch {
    return json({ error: "Invalid request body" }, 400);
  }

  if (body.action === "status") {
    const { data, error } = await serviceClient
      .from("account_deletion_requests")
      .select("id, status, requested_at, processed_at, notes")
      .eq("user_id", userId)
      .order("requested_at", { ascending: false })
      .limit(1)
      .maybeSingle();
    if (error) {
      console.error("Account deletion status lookup failed", error.code);
      return json({ error: "Account deletion status could not be loaded" }, 500);
    }
    return json({
      status: data?.status ?? null,
      request_id: data?.id ?? null,
      requested_at: data?.requested_at ?? null,
      processed_at: data?.processed_at ?? null,
    });
  }

  if (body.action !== "request") return json({ error: "Unsupported action" }, 400);

  // 1) Audit row first.
  const { data: inserted, error: insertError } = await serviceClient
    .from("account_deletion_requests")
    .insert({
      user_id: userId,
      email_hint: emailHint(userData.user.email),
      status: "pending",
    })
    .select("id")
    .maybeSingle();
  if (insertError || !inserted) {
    console.error("Account deletion request insert failed", insertError?.code);
    return json({ error: "Account deletion request could not be created" }, 500);
  }
  const requestId = inserted.id as string;

  // 2) Collect avatar object paths before any profile change (best effort).
  const avatarPaths = new Set<string>();
  for (const table of ["customer_profiles", "staff_profiles"]) {
    const { data } = await serviceClient
      .from(table)
      .select("avatar_path")
      .eq("user_id", userId)
      .maybeSingle();
    const path = (data as { avatar_path?: unknown } | null)?.avatar_path;
    if (typeof path === "string" && path.trim() !== "") avatarPaths.add(path);
  }
  // Also list the user's own profile-avatars folder (own folder only).
  const { data: folderObjects } = await serviceClient.storage
    .from("profile-avatars")
    .list(userId, { limit: 100 });
  for (const obj of folderObjects ?? []) {
    if (obj.name) avatarPaths.add(`${userId}/${obj.name}`);
  }

  const removeAvatarObjects = async () => {
    if (avatarPaths.size === 0) return;
    const { error } = await serviceClient.storage
      .from("profile-avatars")
      .remove([...avatarPaths]);
    if (error) console.error("Avatar cleanup failed", error.message);
  };

  // 3) Blocking RESTRICT rows?
  let blocked = false;
  for (const { table, column } of restrictChecks) {
    const { count, error } = await serviceClient
      .from(table)
      .select("id", { count: "exact", head: true })
      .eq(column, userId);
    if (error) {
      console.error("Account deletion restrict check failed", table, column, error.code);
      return json({ error: "Account deletion could not be verified" }, 500);
    }
    if ((count ?? 0) > 0) {
      blocked = true;
      break;
    }
  }

  if (blocked) {
    // Anonymize profiles; transaction/history rows are retained (see the
    // Privacy Policy retention section). The owner completes deletion
    // manually after review — this function never deletes those rows.
    const { error: customerError } = await serviceClient
      .from("customer_profiles")
      .update({ full_name: "Pengguna Terhapus", phone: null, avatar_path: null })
      .eq("user_id", userId);
    if (customerError) console.error("Customer profile anonymization failed", customerError.code);
    const { error: staffError } = await serviceClient
      .from("staff_profiles")
      .update({ full_name: "Pengguna Terhapus", avatar_path: null })
      .eq("user_id", userId);
    if (staffError) console.error("Staff profile anonymization failed", staffError.code);

    await removeAvatarObjects();

    const { error: updateError } = await serviceClient
      .from("account_deletion_requests")
      .update({
        status: "processing",
        notes: "Anonymized; retained transaction rows block auth deletion. Owner review required.",
      })
      .eq("id", requestId);
    if (updateError) console.error("Account deletion request update failed", updateError.code);

    return json({ status: "pending_review", request_id: requestId });
  }

  // 4) Nothing blocks deletion: remove own deletable data, then the auth user.
  // Vehicles, profiles and device tokens would also cascade, but delete
  // explicitly so the intent is clear and independent of FK actions.
  for (const step of [
    () => serviceClient.from("vehicles").delete().eq("owner_id", userId),
    () => serviceClient.from("customer_profiles").delete().eq("user_id", userId),
    () => serviceClient.from("staff_profiles").delete().eq("user_id", userId),
    () => serviceClient.from("device_tokens").delete().eq("user_id", userId),
  ]) {
    const { error } = await step();
    if (error) console.error("Account deletion cleanup step failed", error.code);
  }
  await removeAvatarObjects();

  const { error: completeError } = await serviceClient
    .from("account_deletion_requests")
    .update({
      status: "completed",
      processed_at: new Date().toISOString(),
      notes: "Account deleted after RESTRICT check passed.",
    })
    .eq("id", requestId);
  if (completeError) console.error("Account deletion completion update failed", completeError.code);

  const { error: deleteError } = await serviceClient.auth.admin.deleteUser(userId);
  if (deleteError) {
    console.error("Auth user deletion failed", deleteError.status, deleteError.code);
    await serviceClient
      .from("account_deletion_requests")
      .update({ status: "pending", processed_at: null, notes: "Auth deletion failed; owner review required." })
      .eq("id", requestId);
    return json({ error: "Account could not be deleted. Please contact customer service." }, 500);
  }

  return json({ status: "completed", request_id: requestId });
});
