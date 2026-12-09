import { actionPreview, parseOpsAction } from "./agent.ts";

Deno.test("parser allows only a defined read-only operation", () => {
  if (parseOpsAction({ action: "summary" })?.action !== "summary") {
    throw new Error("summary should be accepted");
  }
  if (parseOpsAction({ action: "delete_everything" }) !== null) {
    throw new Error("unknown operations must be rejected");
  }
});

Deno.test("parser rejects unsafe or incomplete mutations", () => {
  if (
    parseOpsAction({
      action: "update_booking_status",
      booking_id: "BK-100",
      status: "Dibayar",
    }) !== null
  ) {
    throw new Error("an unsupported booking status must be rejected");
  }
  if (
    parseOpsAction({
      action: "create_billing_proposal",
      booking_id: "BK-100",
      description: "Servis",
      item_description: "Oli mesin",
      amount: 10.5,
      due_at: null,
      payment_method: "qris",
    }) !== null
  ) {
    throw new Error("a fractional amount must be rejected");
  }
  if (
    parseOpsAction({
      action: "review_payment_proof",
      proof_id: "123",
      decision: "verified",
      note: null,
    }) !== null
  ) {
    throw new Error("malformed proof identifiers must be rejected");
  }
});

Deno.test("mutation preview states the exact requested booking change", () => {
  const action = parseOpsAction({
    action: "update_booking_status",
    booking_id: "BK-100",
    status: "Dijadwalkan",
  });
  if (!action || action.action !== "update_booking_status") {
    throw new Error("valid booking status update should be accepted");
  }
  if (!actionPreview(action).includes("Dijadwalkan")) {
    throw new Error("approval preview must include the resulting status");
  }
});

Deno.test("stored audit metadata does not change a validated operation", () => {
  const action = parseOpsAction({
    action: "update_booking_status",
    booking_id: "BK-100",
    status: "Dijadwalkan",
    audit: {
      presented: "Ubah status booking BK-100.",
      queued_at: "2026-12-06T00:00:00.000Z",
    },
  });
  if (!action || action.action !== "update_booking_status" || action.status !== "Dijadwalkan") {
    throw new Error("audit metadata must not change the validated action");
  }
});

Deno.test("read-only operational actions are allowed", () => {
  if (parseOpsAction({ action: "list_inventory" })?.action !== "list_inventory") {
    throw new Error("inventory read should be accepted");
  }
  if (parseOpsAction({ action: "list_pending_payment_proofs" })?.action !== "list_pending_payment_proofs") {
    throw new Error("pending proof read should be accepted");
  }
  const finance = parseOpsAction({
    action: "financial_summary",
    start_date: "2026-12-01",
    end_date: "2026-12-06",
  });
  if (!finance || finance.action !== "financial_summary") {
    throw new Error("valid financial summary range should be accepted");
  }
  if (parseOpsAction({
    action: "financial_summary",
    start_date: "2026-12-06",
    end_date: "2026-12-01",
  }) !== null) {
    throw new Error("reversed financial summary range must be rejected");
  }
});
