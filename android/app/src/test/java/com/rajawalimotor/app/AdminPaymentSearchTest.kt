package com.rajawalimotor.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminPaymentSearchTest {
    @Test
    fun filtersPaymentHistoryByStatusAndOmitsVoidedRows() {
        val payments = listOf(
            payment("pending", "pending"),
            payment("paid", "paid"),
            payment("voided", "voided")
        )

        assertEquals(
            listOf("pending", "paid"),
            filterAdminPayments(payments, emptyList(), "", AdminPaymentFilter.ALL).map(InvoicePaymentRecord::id)
        )
        assertEquals(
            listOf("pending"),
            filterAdminPayments(payments, emptyList(), "", AdminPaymentFilter.PENDING).map(InvoicePaymentRecord::id)
        )
        assertEquals(
            listOf("paid"),
            filterAdminPayments(payments, emptyList(), "", AdminPaymentFilter.PAID).map(InvoicePaymentRecord::id)
        )
    }

    @Test
    fun searchesPaymentReferenceMethodInvoiceAndAmount() {
        val invoices = listOf(invoice("INV-2026-001"))
        val payments = listOf(payment("pay-1", "paid", "TRX-123"))

        listOf("INV-2026-001", "trx-123", "bank_transfer", "125000").forEach { query ->
            assertEquals(
                listOf("pay-1"),
                filterAdminPayments(payments, invoices, query, AdminPaymentFilter.ALL).map(InvoicePaymentRecord::id)
            )
        }
        assertTrue(filterAdminPayments(payments, invoices, "missing", AdminPaymentFilter.ALL).isEmpty())
    }

    private fun payment(id: String, status: String, reference: String? = null) = InvoicePaymentRecord(
        id = id,
        invoiceId = "invoice-1",
        amount = 125000.0,
        paymentMethod = "bank_transfer",
        status = status,
        reference = reference,
        createdAt = "2026-12-01T10:00:00Z"
    )

    private fun invoice(id: String) = InvoiceRecord(
        id = "invoice-1",
        invoiceNumber = id,
        amount = 125000.0,
        depositAmount = 0.0,
        paymentStatus = "Belum dibayar",
        createdAt = "2026-12-01T10:00:00Z"
    )
}
