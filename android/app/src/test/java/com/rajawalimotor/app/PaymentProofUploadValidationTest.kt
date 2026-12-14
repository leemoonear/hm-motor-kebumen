package com.rajawalimotor.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PaymentProofUploadValidationTest {
    private val customerId = "11111111-1111-4111-8111-111111111111"
    private val proofId = "22222222-2222-4222-8222-222222222222"
    private val proposalId = "33333333-3333-4333-8333-333333333333"

    @Test
    fun usesDatabaseCompatiblePathAndNormalizedExtension() {
        assertEquals(
            "$customerId/$proofId.jpg",
            paymentProofObjectPath(customerId, proofId, "image/jpeg")
        )
        assertEquals(
            "$customerId/$proofId.png",
            paymentProofObjectPath(customerId, proofId, "image/png")
        )
        assertEquals(
            "$customerId/$proofId.pdf",
            paymentProofObjectPath(customerId, proofId, "application/pdf")
        )
        assertEquals(
            "$customerId/$proposalId/$proofId.png",
            billingProposalProofObjectPath(customerId, proposalId, proofId, "image/png")
        )
        assertEquals(
            "$customerId/$proofId.pdf",
            paymentReceiptObjectPath(customerId, proofId, "application/pdf")
        )
        assertEquals(5 * 1024 * 1024, PAYMENT_PROOF_MAX_BYTES)
    }

    @Test
    fun acceptsAllowedMimeTypesAndInfersGenericMimeFromExtension() {
        assertEquals("image/jpeg", paymentProofContentType("image/jpeg", "proof.jpeg"))
        assertEquals("image/png", paymentProofContentType("application/octet-stream", "proof.png"))
        assertEquals("application/pdf", paymentProofContentType("", "proof.pdf"))
    }

    @Test
    fun rejectsUnsupportedProofTypesAndObjectPathMimeTypes() {
        assertThrows(IllegalArgumentException::class.java) {
            paymentProofContentType("image/gif", "proof.gif")
        }
        assertThrows(IllegalArgumentException::class.java) {
            paymentProofObjectPath(customerId, proofId, "image/gif")
        }
    }

    @Test
    fun hidesVerifiedProofFromSeparateHistoryWhenLedgerEntryExists() {
        val invoiceId = "44444444-4444-4444-8444-444444444444"
        val proof = PaymentProofRecord(
            id = proofId,
            invoiceId = invoiceId,
            customerId = customerId,
            objectPath = "$customerId/$proofId.jpg",
            amount = 125000.0,
            paymentMethod = "qris",
            transactionAt = "2026-12-05T10:00:00Z",
            status = "verified",
            createdAt = "2026-12-05T10:01:00Z"
        )
        val payment = InvoicePaymentRecord(
            id = "55555555-5555-4555-8555-555555555555",
            invoiceId = invoiceId,
            amount = proof.amount,
            paymentMethod = proof.paymentMethod,
            status = "paid",
            reference = "payment-proof:$proofId",
            createdAt = "2026-12-05T10:02:00Z"
        )
        val unrelatedPayment = payment.copy(reference = "cash-receipt")

        assertEquals(true, isPaymentProofLinkedToLedger(proof, listOf(payment)))
        assertEquals(false, isPaymentProofLinkedToLedger(proof, listOf(unrelatedPayment)))
    }
}
