import { createClient } from "npm:@supabase/supabase-js@2.49.1";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type, x-retry-count, traceparent, tracestate, baggage",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });

const paymentMethods: Record<string, string[]> = {
  all: ["credit_card", "bca_va", "bni_va", "bri_va", "other_va", "gopay", "qris", "shopeepay"],
  bank_transfer: ["bca_va", "bni_va", "bri_va", "other_va"],
  qris: ["qris"],
  e_wallet: ["gopay", "shopeepay"],
  credit_card: ["credit_card"],
};

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (request.method !== "POST") return json({ error: "Method not allowed" }, 405);

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const serverKey = Deno.env.get("MIDTRANS_SERVER_KEY");
  if (!supabaseUrl || !anonKey || !serviceKey || !serverKey) {
    return json({ error: "Payment configuration is incomplete" }, 500);
  }

  const authHeader = request.headers.get("Authorization") ?? "";
  const userClient = createClient(supabaseUrl, anonKey, {
    global: { headers: { Authorization: authHeader } },
  });
  const { data: userData, error: userError } = await userClient.auth.getUser();
  if (userError || !userData.user) return json({ error: "Unauthorized" }, 401);

  let invoiceId: string;
  let paymentMethod: string;
  try {
    const body = await request.json();
    invoiceId = body.invoice_id;
    paymentMethod = body.payment_method ?? "all";
  } catch {
    return json({ error: "Invalid request body" }, 400);
  }
  if (typeof invoiceId !== "string" || !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(invoiceId)) {
    return json({ error: "A valid invoice_id is required" }, 400);
  }
  if (typeof paymentMethod !== "string" || !Object.hasOwn(paymentMethods, paymentMethod)) {
    return json({ error: "Unsupported payment method" }, 400);
  }

  const serviceClient = createClient(supabaseUrl, serviceKey);
  const { data: invoice, error: invoiceError } = await serviceClient
    .from("invoices")
    .select("id,invoice_number,amount,deposit_amount,payment_status,customer_id,payment_order_id,payment_method,snap_redirect_url,description")
    .eq("id", invoiceId)
    .eq("customer_id", userData.user.id)
    .maybeSingle();

  if (invoiceError) return json({ error: invoiceError.message }, 400);
  if (!invoice) return json({ error: "Invoice not found" }, 404);
  if (invoice.payment_status === "Dibayar") return json({ error: "Invoice already paid" }, 409);

  const { data: paymentSettings, error: settingsError } = await serviceClient
    .from("payment_settings")
    .select("enabled_methods")
    .eq("id", true)
    .maybeSingle();
  if (settingsError) return json({ error: "Payment settings could not be checked" }, 500);
  if (!paymentSettings?.enabled_methods?.includes("midtrans")) {
    return json({ error: "Online payment is not currently available" }, 409);
  }

  const { data: payments, error: paymentsError } = await serviceClient
    .from("invoice_payments")
    .select("id,amount,status,provider,provider_transaction_id,reference,expires_at")
    .eq("invoice_id", invoice.id);
  if (paymentsError) return json({ error: paymentsError.message }, 500);
  const { data: paymentProofs, error: paymentProofsError } = await serviceClient
    .from("payment_proofs")
    .select("amount")
    .eq("invoice_id", invoice.id)
    .eq("status", "pending");
  if (paymentProofsError) return json({ error: paymentProofsError.message }, 500);

  const now = Date.now();
  const expiredPending = (payments ?? []).filter((entry) =>
    entry.provider === "midtrans" &&
    entry.status === "pending" &&
    entry.expires_at &&
    new Date(entry.expires_at).getTime() <= now
  );
  for (const entry of expiredPending) {
    const { error } = await serviceClient
      .from("invoice_payments")
      .update({ status: "failed" })
      .eq("id", entry.id)
      .eq("status", "pending");
    if (error) return json({ error: error.message }, 500);
  }

  const manualPending = (payments ?? []).find((entry) =>
    entry.status === "pending" && entry.provider !== "midtrans"
  );
  if (manualPending) {
    return json({ error: "A manual payment is already waiting for admin verification" }, 409);
  }

  const activePending = (payments ?? []).find((entry) =>
    entry.provider === "midtrans" &&
    entry.status === "pending" &&
    entry.expires_at &&
    new Date(entry.expires_at).getTime() > now
  );
  if (activePending) {
    if (activePending.reference !== paymentMethod) {
      return json({ error: "Checkout sebelumnya masih aktif. Selesaikan atau tunggu kedaluwarsa sebelum mengganti metode." }, 409);
    }
    if (invoice.snap_redirect_url && invoice.payment_order_id === activePending.provider_transaction_id) {
      return json({ redirect_url: invoice.snap_redirect_url, order_id: invoice.payment_order_id });
    }
    return json({ error: "Checkout sedang disiapkan. Coba kembali beberapa saat lagi." }, 409);
  }

  const reservedAmount = (payments ?? []).reduce(
    (sum, entry) => sum + (entry.status === "paid" || entry.status === "pending" ? Number(entry.amount) : 0),
    0,
  ) + (paymentProofs ?? []).reduce((sum, entry) => sum + Number(entry.amount), 0);
  const outstanding = Number(invoice.amount) - Number(invoice.deposit_amount) - reservedAmount;
  const grossAmount = Math.round(outstanding);
  if (!Number.isSafeInteger(grossAmount) || grossAmount <= 0) {
    return json({ error: "Invoice has no outstanding balance" }, 409);
  }
  if (grossAmount !== outstanding) {
    return json({ error: "Invoice balance must be a whole amount in rupiah" }, 409);
  }

  const orderId = `${invoice.invoice_number}-${Date.now()}-${crypto.randomUUID().slice(0, 8)}`;
  const expiresAt = new Date(now + 24 * 60 * 60 * 1000).toISOString();
  const { error: pendingInsertError } = await serviceClient
    .from("invoice_payments")
    .insert({
      invoice_id: invoice.id,
      amount: grossAmount,
      payment_method: "other",
      status: "pending",
      provider: "midtrans",
      provider_transaction_id: orderId,
      reference: paymentMethod,
      expires_at: expiresAt,
    });
  if (pendingInsertError) {
    if (pendingInsertError.code === "23505") {
      return json({ error: "Checkout lain sedang dibuat untuk invoice ini. Coba kembali beberapa saat lagi." }, 409);
    }
    return json({ error: pendingInsertError.message }, 500);
  }

  let midtransResponse: Response;
  try {
    midtransResponse = await fetch(
      Deno.env.get("MIDTRANS_IS_PRODUCTION") === "true"
        ? "https://app.midtrans.com/snap/v1/transactions"
        : "https://app.sandbox.midtrans.com/snap/v1/transactions",
      {
          method: "POST",
          headers: {
            Accept: "application/json",
            "Content-Type": "application/json",
            Authorization: `Basic ${btoa(`${serverKey}:`)}`,
          },
          body: JSON.stringify({
            transaction_details: {
              order_id: orderId,
              gross_amount: grossAmount,
            },
            customer_details: {
              first_name: userData.user.user_metadata?.full_name || userData.user.email || "Pelanggan",
              email: userData.user.email,
            },
            item_details: [{
              id: invoice.invoice_number,
              name: invoice.description?.trim().slice(0, 50) || "Servis NEW RAJAWALI MOTOR",
              price: grossAmount,
              quantity: 1,
            }],
            enabled_payments: paymentMethods[paymentMethod],
          }),
      },
    );
  } catch {
    await serviceClient
      .from("invoice_payments")
      .update({ status: "failed" })
      .eq("provider", "midtrans")
      .eq("provider_transaction_id", orderId);
    return json({ error: "Midtrans is unavailable. Try again shortly." }, 502);
  }

  let payment: { redirect_url?: string; error_messages?: string[] };
  try {
    payment = await midtransResponse.json();
  } catch {
    await serviceClient
      .from("invoice_payments")
      .update({ status: "failed" })
      .eq("provider", "midtrans")
      .eq("provider_transaction_id", orderId);
    return json({ error: "Midtrans returned an invalid response." }, 502);
  }
  if (!midtransResponse.ok) {
    await serviceClient
      .from("invoice_payments")
      .update({ status: "failed" })
      .eq("provider", "midtrans")
      .eq("provider_transaction_id", orderId);
    return json({ error: payment.error_messages?.join(", ") || "Midtrans request failed" }, 502);
  }
  if (!payment.redirect_url) {
    await serviceClient
      .from("invoice_payments")
      .update({ status: "failed" })
      .eq("provider", "midtrans")
      .eq("provider_transaction_id", orderId);
    return json({ error: "Midtrans did not return a checkout URL." }, 502);
  }

  const { error: updateError } = await serviceClient
    .from("invoices")
    .update({
      payment_order_id: orderId,
      payment_provider: "midtrans",
      payment_method: paymentMethod,
      provider_reference: orderId,
      snap_redirect_url: payment.redirect_url,
      updated_at: new Date().toISOString(),
    })
    .eq("id", invoice.id);

  if (updateError) {
    await serviceClient
      .from("invoice_payments")
      .update({ status: "failed" })
      .eq("provider", "midtrans")
      .eq("provider_transaction_id", orderId);
    return json({ error: updateError.message }, 500);
  }
  return json({ redirect_url: payment.redirect_url, order_id: orderId });
});
