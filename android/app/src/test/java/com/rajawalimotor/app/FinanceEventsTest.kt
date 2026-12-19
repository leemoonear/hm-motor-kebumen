package com.rajawalimotor.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceEventsTest {
    private fun invoice(
        id: String = "inv-1",
        number: String = "INV-001",
        status: String = "Belum Bayar",
        amount: Double = 100_000.0,
        deposit: Double = 0.0,
        createdAt: String = "2026-12-10T03:00:00Z"
    ) = InvoiceRecord(
        id = id,
        invoiceNumber = number,
        amount = amount,
        depositAmount = deposit,
        paymentStatus = status,
        createdAt = createdAt,
        customerNameSnapshot = "Budi"
    )

    private fun payment(
        invoiceId: String = "inv-1",
        amount: Double = 50_000.0,
        reference: String? = null,
        paidAt: String = "2026-12-11T03:00:00Z"
    ) = InvoicePaymentRecord(
        id = "pay-1",
        invoiceId = invoiceId,
        amount = amount,
        paymentMethod = "bank_transfer",
        status = "paid",
        reference = reference,
        createdAt = paidAt,
        paidAt = paidAt
    )

    private fun expense(
        id: String = "exp-1",
        status: String? = "recorded",
        paymentStatus: String? = "paid",
        paidAt: String? = "2026-12-06T03:00:00Z"
    ) = ExpenseRecord(
        id = id,
        category = "Operasional",
        description = "Beli oli",
        amount = 25_000.0,
        paymentMethod = "cash",
        incurredAt = "2026-12-05T03:00:00Z",
        paidAt = paidAt,
        status = status,
        paymentStatus = paymentStatus
    )

    @Test
    fun normalPaidPaymentBecomesOneIncomeEvent() {
        val events = normalizeIncomeEvents(listOf(payment()), listOf(invoice()))
        assertEquals(1, events.size)
        assertEquals("payment", events[0].source)
        assertEquals(50_000.0, events[0].amount, 0.0)
        assertEquals("INV-001", events[0].invoiceNumber)
    }

    @Test
    fun legacyFullyPaidInvoiceWithoutLedgerUsesAmount() {
        val events = normalizeIncomeEvents(emptyList(), listOf(invoice(status = "Dibayar")))
        assertEquals(1, events.size)
        assertEquals("legacy", events[0].source)
        assertEquals(100_000.0, events[0].amount, 0.0)
        assertEquals("other", events[0].method)
        assertEquals("2026-12-10T03:00:00Z", events[0].date)
    }

    @Test
    fun legacyPartiallyPaidInvoiceUsesDeposit() {
        val events = normalizeIncomeEvents(emptyList(), listOf(invoice(status = "Sebagian", deposit = 30_000.0)))
        assertEquals(1, events.size)
        assertEquals(30_000.0, events[0].amount, 0.0)
    }

    @Test
    fun invoiceWithPaymentRecordIsNotDuplicated() {
        val events = normalizeIncomeEvents(listOf(payment()), listOf(invoice(status = "Dibayar")))
        assertEquals(1, events.size)
        assertEquals("payment", events[0].source)
    }

    @Test
    fun cancelledAndDraftInvoicesAreExcluded() {
        assertTrue(normalizeIncomeEvents(emptyList(), listOf(invoice(status = "Dibatalkan"))).isEmpty())
        assertTrue(normalizeIncomeEvents(emptyList(), listOf(invoice(status = "Draft", deposit = 10_000.0))).isEmpty())
    }

    @Test
    fun unpaidExpenseIsLiabilityNotCashOutflow() {
        val (paid, unpaid) = splitExpenses(listOf(expense(paymentStatus = "unpaid", paidAt = null)))
        assertTrue(paid.isEmpty())
        assertEquals(1, unpaid.size)
    }

    @Test
    fun paidExpenseIsCashOutflowAndVoidedIsExcluded() {
        val (paid, unpaid) = splitExpenses(listOf(expense(), expense(id = "exp-2", status = "voided")))
        assertEquals(1, paid.size)
        assertTrue(unpaid.isEmpty())
    }

    @Test
    fun periodRangeUsesJakartaDay() {
        // 2026-12-01T18:00:00Z = 2 Des 2026 01:00 WIB.
        assertFalse(inReportRange("2026-12-01T18:00:00Z", "2026-12-01", "2026-12-01"))
        assertTrue(inReportRange("2026-12-01T18:00:00Z", "2026-12-02", "2026-12-02"))
    }

    @Test
    fun reconciliationUsesClosingMinusIncomePlusExpense() {
        val rows = listOf<List<Any?>>(
            listOf("Pemasukan", "", "", "", "", "", "", "Terbayar", 200_000.0, ""),
            listOf("Pengeluaran", "", "", "", "", "", "", "Terbayar", 50_000.0, ""),
            listOf("Utang belum dibayar", "", "", "", "", "", "", "Belum dibayar", 25_000.0, ""),
        )
        val (opening, income, expense) = reconciliationFor(rows, 8, 1_000_000.0)
        assertEquals(850_000.0, opening, 0.0)
        assertEquals(200_000.0, income, 0.0)
        assertEquals(50_000.0, expense, 0.0)
        assertEquals(1_000_000.0, opening + income - expense, 0.0)
    }

    private fun manualTransaction(
        id: String = "mtx-1",
        kind: String = "income",
        status: String = "recorded",
        total: Double = 300_000.0,
        paid: Double = 100_000.0,
        paymentStatus: String = "partial"
    ) = ManualTransactionRecord(
        id = id,
        transactionNumber = "RJW-MAN-IN-202612-00001",
        kind = kind,
        status = status,
        customerName = "Walk-in Budi",
        description = "Servis berkala",
        totalAmount = total,
        paidAmount = paid,
        paymentStatus = paymentStatus,
        createdAt = "2026-12-09T03:00:00Z"
    )

    private fun manualPayment(
        id: String = "mp-1",
        transactionId: String = "mtx-1",
        amount: Double = 100_000.0,
        status: String = "paid"
    ) = ManualTransactionPaymentRecord(
        id = id,
        transactionId = transactionId,
        amount = amount,
        paymentMethod = "cash",
        status = status,
        paidAt = "2026-12-09T04:00:00Z"
    )

    @Test
    fun manualIncomeOnlyCountsReceivedPayments() {
        val events = manualIncomeEvents(listOf(manualTransaction()), listOf(manualPayment()))
        assertEquals(1, events.size)
        assertEquals(100_000.0, events[0].amount, 0.0)
        assertEquals("manual", events[0].source)
    }

    @Test
    fun manualVoidedPaymentOrTransactionIsExcluded() {
        assertTrue(
            manualIncomeEvents(
                listOf(manualTransaction()),
                listOf(manualPayment(status = "voided"))
            ).isEmpty()
        )
        assertTrue(
            manualIncomeEvents(
                listOf(manualTransaction(status = "voided")),
                listOf(manualPayment())
            ).isEmpty()
        )
    }

    @Test
    fun manualUnpaidExpenseStaysLiabilityNotCash() {
        val transaction = manualTransaction(kind = "expense", paid = 0.0, paymentStatus = "unpaid")
        assertTrue(manualExpenseCash(listOf(transaction), emptyList()).isEmpty())
        val liabilities = manualUnpaidExpenses(listOf(transaction))
        assertEquals(1, liabilities.size)
        val (paid, unpaid) = splitExpenses(liabilities)
        assertTrue(paid.isEmpty())
        assertEquals(1, unpaid.size)
    }
}
