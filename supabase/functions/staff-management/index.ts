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

// Staff onboarding is manual (owner creates the Auth user and inserts the
// staff_roles row via SQL/Dashboard). This function only returns the staff
// directory to a super_admin; the former `invite` action was removed.

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (request.method !== "POST") return json({ error: "Method not allowed" }, 405);

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !anonKey || !serviceKey) {
    return json({ error: "Staff management is not configured" }, 500);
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
  if (currentStaff?.role !== "super_admin") return json({ error: "Super admin access required" }, 403);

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

  if (body.action !== "list") return json({ error: "Unsupported action" }, 400);

  const [{ data: staff, error: staffError }, { data: users, error: usersError }] = await Promise.all([
    serviceClient.from("staff_roles").select("user_id, role").order("role"),
    serviceClient.auth.admin.listUsers({ page: 1, perPage: 200 }),
  ]);
  if (staffError || usersError) {
    console.error("Could not load staff directory", staffError?.code, usersError?.message);
    return json({ error: "Staff directory could not be loaded" }, 500);
  }

  const emails = new Map((users.users ?? []).map((user) => [user.id, user.email ?? ""]));
  return json({
    staff: (staff ?? []).map((member) => ({
      user_id: member.user_id,
      role: member.role,
      email: emails.get(member.user_id) ?? "",
    })),
  });
});
