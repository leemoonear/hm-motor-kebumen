package com.rajawalimotor.app

import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Aturan pemasukan/pengeluaran yang SAMA dengan view database
 * finance_income_events / finance_expense_events dan versi web
 * (src/lib/financial-events.ts). Dipakai PDF, Excel, dan Word admin supaya
 * ketiga format tidak pernah berbeda angka.
 */
data class FinanceIncomeEvent(
    val source: String, // "payment" | "legacy"
    val date: String,
    val amount: Double,
    val method: String,
    val invoiceId: String,
    val invoiceNumber: String,
    val customer: String,
    val reference: String,
    val notes: String,
)

/** Status invoice yang tidak dihitung sebagai pemasukan (sama dengan view DB). */
val NON_REVENUE_INVOICE_STATUSES = setOf("Draft", "Dibatalkan", "Gagal", "Refund")

/** Tanggal kas keluar; sama dengan COALESCE(paid_at, incurred_at) di view DB. */
fun expenseEventDate(expense: ExpenseRecord): String = expense.paidAt ?: expense.incurredAt

/**
 * Pemasukan kas: semua invoice_payments berstatus paid + invoice lama yang
 * belum punya baris pembayaran paid, persis seperti finance_income_events.
 * Invoice yang sudah punya pembayaran paid tidak pernah dihitung dua kali.
 */
fun normalizeIncomeEvents(
    payments: List<InvoicePaymentRecord>,
    invoices: List<InvoiceRecord>,
    customerName: (InvoiceRecord?) -> String = { invoice ->
        invoice?.customerNameSnapshot?.takeIf { it.isNotBlank() } ?: "-"
    },
): List<FinanceIncomeEvent> {
    val invoiceById = invoices.associateBy { it.id }
    val paidInvoiceIds = mutableSetOf<String>()
    val events = mutableListOf<FinanceIncomeEvent>()

    for (payment in payments) {
        if (payment.status != "paid") continue
        paidInvoiceIds += payment.invoiceId
        val invoice = invoiceById[payment.invoiceId]
        events += FinanceIncomeEvent(
            source = "payment",
            date = payment.paidAt ?: payment.createdAt,
            amount = payment.amount,
            method = payment.paymentMethod,
            invoiceId = payment.invoiceId,
            invoiceNumber = invoice?.invoiceNumber.orEmpty(),
            customer = customerName(invoice),
            reference = payment.transactionNumber ?: payment.reference.orEmpty(),
            notes = payment.notes ?: payment.reference.orEmpty(),
        )
    }

    for (invoice in invoices) {
        if (invoice.paymentStatus in NON_REVENUE_INVOICE_STATUSES) continue
        if (invoice.id in paidInvoiceIds) continue
        val amount = if (invoice.paymentStatus == "Dibayar") invoice.amount else invoice.depositAmount
        if (!(amount > 0)) continue
        events += FinanceIncomeEvent(
            source = "legacy",
            date = invoice.createdAt,
            amount = amount,
            method = "other",
            invoiceId = invoice.id,
            invoiceNumber = invoice.invoiceNumber,
            customer = customerName(invoice),
            reference = "",
            notes = "Invoice lama tanpa catatan pembayaran",
        )
    }
    return events
}

/** Pengeluaran aktif dipisah: (terbayar = kas keluar, belum dibayar = utang). */
fun splitExpenses(expenses: List<ExpenseRecord>): Pair<List<ExpenseRecord>, List<ExpenseRecord>> {
    val active = expenses.filter { it.status != "voided" }
    return active.filter { (it.paymentStatus ?: "paid") == "paid" } to
        active.filter { it.paymentStatus == "unpaid" }
}

/**
 * Pembayaran transaksi manual yang benar-benar diterima -> baris pemasukan.
 * Sama dengan cabang manual pada view finance_income_events.
 */
fun manualIncomeEvents(
    transactions: List<ManualTransactionRecord>,
    payments: List<ManualTransactionPaymentRecord>,
): List<FinanceIncomeEvent> {
    val byId = transactions.associateBy { it.id }
    return payments.filter { it.status == "paid" }.mapNotNull { payment ->
        val transaction = byId[payment.transactionId] ?: return@mapNotNull null
        if (transaction.status != "recorded" || transaction.kind != "income") return@mapNotNull null
        FinanceIncomeEvent(
            source = "manual",
            date = payment.paidAt,
            amount = payment.amount,
            method = payment.paymentMethod,
            invoiceId = "",
            invoiceNumber = transaction.transactionNumber,
            customer = transaction.customerName ?: "-",
            reference = payment.reference ?: transaction.transactionNumber,
            notes = listOfNotNull(transaction.description, payment.notes)
                .filter(String::isNotBlank).joinToString(" · "),
        )
    }
}

/** Pembayaran transaksi manual untuk pengeluaran -> bentuk ExpenseRecord (kas keluar). */
fun manualExpenseCash(
    transactions: List<ManualTransactionRecord>,
    payments: List<ManualTransactionPaymentRecord>,
): List<ExpenseRecord> {
    val byId = transactions.associateBy { it.id }
    return payments.filter { it.status == "paid" }.mapNotNull { payment ->
        val transaction = byId[payment.transactionId] ?: return@mapNotNull null
        if (transaction.status != "recorded" || transaction.kind != "expense") return@mapNotNull null
        ExpenseRecord(
            id = payment.id,
            category = transaction.category ?: "Lainnya",
            description = transaction.description,
            amount = payment.amount,
            paymentMethod = payment.paymentMethod,
            incurredAt = payment.paidAt,
            paidAt = payment.paidAt,
            transactionNumber = transaction.transactionNumber,
            recipientName = transaction.customerName,
            status = "recorded",
            paymentStatus = "paid",
            notes = payment.notes,
        )
    }
}

/** Sisa transaksi manual pengeluaran yang belum dibayar -> utang, bukan kas keluar. */
fun manualUnpaidExpenses(transactions: List<ManualTransactionRecord>): List<ExpenseRecord> =
    transactions
        .filter { it.kind == "expense" && it.status == "recorded" && it.paymentStatus != "paid" }
        .map { transaction ->
            ExpenseRecord(
                id = transaction.id,
                category = transaction.category ?: "Lainnya",
                description = transaction.description,
                amount = transaction.remaining,
                paymentMethod = "other",
                incurredAt = transaction.createdAt,
                paidAt = null,
                transactionNumber = transaction.transactionNumber,
                recipientName = transaction.customerName,
                status = "recorded",
                paymentStatus = "unpaid",
                notes = transaction.notes,
            )
        }
        .filter { it.amount > 0 }

private val WIB: ZoneId = ZoneId.of("Asia/Jakarta")
private val STAMP_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/** Tanggal WIB (yyyy-MM-dd) dari timestamp ISO; null bila tidak bisa dibaca. */
fun wibDay(value: String): String? =
    runCatching { OffsetDateTime.parse(value).atZoneSameInstant(WIB).toLocalDate().toString() }.getOrNull()

fun inReportRange(value: String, start: String, end: String): Boolean {
    val day = wibDay(value) ?: return false
    return day in start..end
}

fun wibStamp(value: String): String =
    runCatching { OffsetDateTime.parse(value).atZoneSameInstant(WIB).format(STAMP_FORMAT) }.getOrDefault(value)

/**
 * Rekonsiliasi saldo yang sama dengan PDF/Excel/Word web:
 * saldo akhir - pemasukan + pengeluaran = saldo awal.
 * Mengembalikan Triple(saldo awal, pemasukan, pengeluaran).
 */
fun reconciliationFor(
    rows: List<List<Any?>>,
    amountColumnIndex: Int,
    closing: Double,
): Triple<Double, Double, Double> {
    fun total(kind: String): Double = rows.sumOf { row ->
        val value = row.getOrNull(amountColumnIndex)
        if (row.firstOrNull() == kind && value is Number) value.toDouble() else 0.0
    }
    val income = total("Pemasukan")
    val expense = total("Pengeluaran")
    return Triple(closing - income + expense, income, expense)
}
