export type OpsAction =
  | { action: "summary" }
  | { action: "list_bookings" }
  | { action: "list_inventory" }
  | { action: "financial_summary"; start_date: string; end_date: string }
  | { action: "list_pending_payment_proofs" }
  | { action: "update_booking_status"; booking_id: string; status: string }
  | {
    action: "create_billing_proposal";
    booking_id: string;
    description: string;
    item_description: string;
    amount: number;
    due_at: string | null;
    payment_method: "bank_transfer" | "qris";
  }
  | { action: "issue_invoice"; proposal_id: string }
  | {
    action: "review_billing_proposal_payment";
    proposal_id: string;
    decision: "verified" | "rejected";
    note: string | null;
  }
  | {
    action: "review_payment_proof";
    proof_id: string;
    decision: "verified" | "rejected";
    note: string | null;
  }
  | { action: "confirm_manual_payment"; payment_id: string }
  | { action: "invite_staff"; email: string; role: "admin" | "manager" | "cashier" | "mechanic" };

export const bookingStatuses = [
  "Menunggu konfirmasi",
  "Dikonfirmasi",
  "Dijadwalkan",
  "Kendaraan masuk",
  "Sedang diperbaiki",
  "Dikerjakan",
  "Menunggu sparepart",
  "Selesai",
  "Dibatalkan",
];

const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const text = (value: unknown, maxLength: number): value is string =>
  typeof value === "string" && value.trim().length > 0 && value.length <= maxLength;

export function parseOpsAction(value: unknown): OpsAction | null {
  if (!value || typeof value !== "object" || Array.isArray(value)) return null;
  const plan = value as Record<string, unknown>;

  if (plan.action === "summary" || plan.action === "list_bookings") {
    return { action: plan.action };
  }
  if (plan.action === "list_inventory" || plan.action === "list_pending_payment_proofs") {
    return { action: plan.action };
  }
  if (
    plan.action === "financial_summary" &&
    typeof plan.start_date === "string" &&
    typeof plan.end_date === "string" &&
    /^\d{4}-\d{2}-\d{2}$/.test(plan.start_date) &&
    /^\d{4}-\d{2}-\d{2}$/.test(plan.end_date) &&
    Number.isFinite(Date.parse(plan.start_date)) &&
    Number.isFinite(Date.parse(plan.end_date)) &&
    plan.start_date <= plan.end_date
  ) {
    return { action: "financial_summary", start_date: plan.start_date, end_date: plan.end_date };
  }
  if (
    plan.action === "update_booking_status" &&
    text(plan.booking_id, 100) &&
    typeof plan.status === "string" &&
    bookingStatuses.includes(plan.status)
  ) {
    return {
      action: "update_booking_status",
      booking_id: plan.booking_id.trim(),
      status: plan.status,
    };
  }
  if (
    plan.action === "create_billing_proposal" &&
    text(plan.booking_id, 100) &&
    text(plan.description, 500) &&
    text(plan.item_description, 250) &&
    typeof plan.amount === "number" &&
    Number.isSafeInteger(plan.amount) &&
    plan.amount > 0 &&
    plan.amount <= 1_000_000_000 &&
    (plan.due_at === null ||
      (typeof plan.due_at === "string" && Number.isFinite(Date.parse(plan.due_at)))) &&
    (plan.payment_method === "bank_transfer" || plan.payment_method === "qris")
  ) {
    return {
      action: "create_billing_proposal",
      booking_id: plan.booking_id.trim(),
      description: plan.description.trim(),
      item_description: plan.item_description.trim(),
      amount: plan.amount,
      due_at: plan.due_at as string | null,
      payment_method: plan.payment_method,
    };
  }
  if (
    plan.action === "issue_invoice" &&
    typeof plan.proposal_id === "string" &&
    uuidPattern.test(plan.proposal_id)
  ) {
    return { action: "issue_invoice", proposal_id: plan.proposal_id };
  }
  if (
    (plan.action === "review_billing_proposal_payment" || plan.action === "review_payment_proof") &&
    typeof (plan.action === "review_billing_proposal_payment" ? plan.proposal_id : plan.proof_id) === "string" &&
    uuidPattern.test(String(plan.action === "review_billing_proposal_payment" ? plan.proposal_id : plan.proof_id)) &&
    (plan.decision === "verified" || plan.decision === "rejected") &&
    (plan.note === null || text(plan.note, 500)) &&
    (plan.decision !== "rejected" || text(plan.note, 500))
  ) {
    if (plan.action === "review_billing_proposal_payment") {
      return {
        action: plan.action,
        proposal_id: plan.proposal_id as string,
        decision: plan.decision,
        note: (plan.note as string | null)?.trim() ?? null,
      };
    }
    return {
      action: plan.action,
      proof_id: plan.proof_id as string,
      decision: plan.decision,
      note: (plan.note as string | null)?.trim() ?? null,
    };
  }
  if (
    plan.action === "confirm_manual_payment" &&
    typeof plan.payment_id === "string" &&
    uuidPattern.test(plan.payment_id)
  ) {
    return { action: "confirm_manual_payment", payment_id: plan.payment_id };
  }
  if (
    plan.action === "invite_staff" &&
    typeof plan.email === "string" &&
    plan.email.length <= 254 &&
    emailPattern.test(plan.email.trim()) &&
    (plan.role === "admin" || plan.role === "manager" || plan.role === "cashier" || plan.role === "mechanic")
  ) {
    return {
      action: "invite_staff",
      email: plan.email.trim().toLowerCase(),
      role: plan.role,
    };
  }
  return null;
}

export function actionPreview(action: OpsAction): string {
  switch (action.action) {
    case "list_inventory":
      return "Tampilkan ringkasan stok dan barang dengan stok rendah.";
    case "financial_summary":
      return `Tampilkan ringkasan keuangan ${action.start_date} sampai ${action.end_date}.`;
    case "list_pending_payment_proofs":
      return "Tampilkan bukti pembayaran yang menunggu verifikasi.";
    case "update_booking_status":
      return `Ubah status booking ${action.booking_id} menjadi “${action.status}”.`;
    case "create_billing_proposal":
      return `Buat penawaran untuk booking ${action.booking_id}:\n${action.description}\n${action.item_description} — Rp${action.amount.toLocaleString("id-ID")}\nMetode: ${action.payment_method === "qris" ? "QRIS" : "transfer bank"}\nJatuh tempo: ${action.due_at ?? "tidak ditentukan"}.`;
    case "issue_invoice":
      return `Terbitkan invoice resmi dari penawaran ${action.proposal_id}.`;
    case "review_billing_proposal_payment":
      return `${action.decision === "verified" ? "Verifikasi" : "Tolak"} bukti pembayaran penawaran ${action.proposal_id}${action.note ? `\nCatatan: ${action.note}` : ""}.`;
    case "review_payment_proof":
      return `${action.decision === "verified" ? "Verifikasi" : "Tolak"} bukti pembayaran invoice ${action.proof_id}${action.note ? `\nCatatan: ${action.note}` : ""}.`;
    case "confirm_manual_payment":
      return `Konfirmasi pembayaran manual ${action.payment_id} sebagai sudah dibayar.`;
    case "invite_staff":
      return `Undang ${action.email} sebagai staf ${action.role}.`;
    default:
      return "Permintaan operasional.";
  }
}
