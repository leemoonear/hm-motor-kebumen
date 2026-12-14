import { createClient } from "npm:@supabase/supabase-js@2.49.1";

type MidtransNotification = {
  order_id: string;
  status_code: string;
  gross_amount: string;
  signature_key: string;
  transaction_status: string;
  transaction_id?: string;
  payment_type?: string;
  fraud_status?: string;
};

async function sha512(value: string) {
  const digest = await crypto.subtle.digest("SHA-512", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, "0")).join("");
}

function constantTimeEqual(left: string, right: string) {
  if (left.length !== right.length) return false;
  let difference = 0;
  for (let index = 0; index < left.length; index += 1) {
    difference |= left.charCodeAt(index) ^ right.charCodeAt(index);
  }
  return difference === 0;
}

function paymentMethodForType(type: string | undefined) {
  if (["bank_transfer", "echannel", "permata"].includes(type ?? "")) return "bank_transfer";
  if (type === "qris") return "qris";
  if (type === "credit_card") return "credit_card";
  if (["gopay", "shopeepay", "akulaku", "kredivo", "cstore"].includes(type ?? "")) return "e_wallet";
  return "other";
}

Deno.serve(async (request) => {
  if (request.method !== "POST") return new Response("Method not allowed", { status: 405 });

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const serverKey = Deno.env.get("MIDTRANS_SERVER_KEY");
  if (!supabaseUrl || !serviceKey || !serverKey) {
    return new Response("Payment configuration is incomplete", { status: 500 });
  }

  let notification: MidtransNotification;
  try {
    notification = await request.json();
  } catch {
    return new Response("Invalid JSON", { status: 400 });
  }

  if (
    typeof notification.order_id !== "string" ||
    typeof notification.status_code !== "string" ||
    typeof notification.gross_amount !== "string" ||
    typeof notification.signature_key !== "string" ||
    typeof notification.transaction_status !== "string"
  ) {
    return new Response("Incomplete notification", { status: 400 });
  }

  const expectedSignature = await sha512(
    `${notification.order_id}${notification.status_code}${notification.gross_amount}${serverKey}`,
  );
  if (!constantTimeEqual(expectedSignature, notification.signature_key.toLowerCase())) {
    return new Response("Invalid signature", { status: 403 });
  }

  const notifiedAmount = Number(notification.gross_amount);
  if (!Number.isSafeInteger(notifiedAmount) || notifiedAmount <= 0) {
    return new Response("Invalid transaction amount", { status: 400 });
  }

  let paymentStatus: "pending" | "paid" | "failed" | "refunded";
  if (notification.transaction_status === "settlement") {
    paymentStatus = "paid";
  } else if (notification.transaction_status === "capture") {
    paymentStatus = notification.fraud_status === "accept" ? "paid" : "pending";
  } else if (notification.transaction_status === "pending") {
    paymentStatus = "pending";
  } else if (["deny", "cancel", "failure", "expire"].includes(notification.transaction_status)) {
    paymentStatus = "failed";
  } else if (notification.transaction_status === "refund") {
    paymentStatus = "refunded";
  } else {
    return new Response("Unsupported transaction status", { status: 422 });
  }

  const serviceClient = createClient(supabaseUrl, serviceKey);
  const { data: payment, error: paymentLookupError } = await serviceClient
    .from("invoice_payments")
    .select("id,amount,status")
    .eq("provider", "midtrans")
    .eq("provider_transaction_id", notification.order_id)
    .maybeSingle();

  if (paymentLookupError) return new Response(paymentLookupError.message, { status: 500 });
  if (!payment) return new Response("Payment order not found", { status: 404 });
  if (Number(payment.amount) !== notifiedAmount) {
    return new Response("Transaction amount does not match the invoice payment", { status: 409 });
  }

  // Idempotent status transitions: a replayed or out-of-order notification
  // must never regress a settled payment. "paid" is terminal except for a
  // genuine refund; "refunded" is fully terminal; a late "pending" after a
  // failure is ignored. Ignored notifications still return 200 so Midtrans
  // stops retrying them.
  const currentStatus = payment.status as string;
  if (currentStatus === "refunded") {
    return new Response("OK (payment already refunded)", { status: 200 });
  }
  if (currentStatus === "paid" && paymentStatus !== "paid" && paymentStatus !== "refunded") {
    return new Response("OK (stale notification ignored)", { status: 200 });
  }
  if (currentStatus === "failed" && paymentStatus === "pending") {
    return new Response("OK (stale notification ignored)", { status: 200 });
  }

  const { error: updateError } = await serviceClient
    .from("invoice_payments")
    .update({
      status: paymentStatus,
      payment_method: paymentMethodForType(notification.payment_type),
      reference: notification.transaction_id ?? notification.payment_type ?? null,
    })
    .eq("id", payment.id);

  if (updateError) return new Response(updateError.message, { status: 409 });
  return new Response("OK", { status: 200 });
});
