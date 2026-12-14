package com.rajawalimotor.app

internal enum class AdminPaymentFilter(val label: String) {
    ALL("Semua"),
    PENDING("Menunggu"),
    PAID("Lunas")
}

internal fun filterAdminPayments(
    payments: List<InvoicePaymentRecord>,
    invoices: List<InvoiceRecord>,
    query: String,
    filter: AdminPaymentFilter
): List<InvoicePaymentRecord> = payments.filter { payment ->
    val statusMatches = when (filter) {
        AdminPaymentFilter.ALL -> true
        AdminPaymentFilter.PENDING -> payment.status == "pending"
        AdminPaymentFilter.PAID -> payment.status == "paid"
    }
    val invoice = invoices.find { it.id == payment.invoiceId }

    payment.status != "voided" && statusMatches && matchesAdminSearch(
        query,
        invoice?.invoiceNumber.orEmpty(),
        payment.paymentMethod,
        payment.status,
        payment.reference.orEmpty(),
        payment.amount.toLong().toString(),
        payment.createdAt
    )
}
