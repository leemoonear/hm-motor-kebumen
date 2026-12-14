package com.hmmotor.app

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.time.Instant
import java.time.ZoneId

fun printInvoicePdf(
    context: Context,
    invoice: InvoiceRecord,
    booking: BookingRecord?,
    items: List<InvoiceItemRecord>,
    paidAmount: Double
) {
    val printManager = context.getSystemService(PrintManager::class.java)
    if (printManager == null) {
        Toast.makeText(context, "Layanan cetak tidak tersedia di perangkat ini.", Toast.LENGTH_LONG).show()
        return
    }
    val itemRows = items.joinToString("") { item ->
        "<tr><td>${htmlEscape(item.description)}</td><td class=\"number\">${item.quantity}</td>" +
            "<td class=\"number\">${htmlEscape(formatRupiah(item.unitPrice))}</td>" +
            "<td class=\"number\">${htmlEscape(formatRupiah(item.lineTotal))}</td></tr>"
    }
    val html = """
        <!doctype html>
        <html lang="id">
        <head>
          <meta charset="utf-8">
          <style>
            body { font-family: sans-serif; color: #17202a; padding: 28px; }
            h1 { margin: 0; color: #b4232f; font-size: 24px; }
            .subtle { color: #59636e; font-size: 12px; }
            .row { display: flex; justify-content: space-between; gap: 20px; margin: 22px 0; }
            .block { flex: 1; }
            table { width: 100%; border-collapse: collapse; margin-top: 20px; }
            th, td { padding: 9px 6px; border-bottom: 1px solid #d9dee4; text-align: left; }
            th { background: #f2f4f6; }
            .number { text-align: right; white-space: nowrap; }
            .totals { margin: 20px 0 0 auto; width: 60%; }
            .totals div { display: flex; justify-content: space-between; padding: 5px 0; }
            .grand { border-top: 2px solid #17202a; font-weight: bold; font-size: 17px; }
          </style>
        </head>
        <body>
          <h1>NEW RAJAWALI MOTOR</h1>
          <div class="subtle">Bengkel Profesional · Kebumen</div>
          <div class="row">
            <div class="block"><strong>INVOICE</strong><br>${htmlEscape(invoice.invoiceNumber)}<br>
              <span class="subtle">Tanggal: ${htmlEscape(formatDate(invoice.createdAt.take(10)))}</span></div>
            <div class="block"><strong>Pelanggan</strong><br>${htmlEscape(booking?.name ?: "Pelanggan")}<br>
              ${htmlEscape(booking?.phone ?: "")}<br>
              ${htmlEscape(listOfNotNull(booking?.brand, booking?.model).joinToString(" "))} ${htmlEscape(booking?.plate ?: "")}</div>
          </div>
          <p>${htmlEscape(invoice.description)}</p>
          <table><thead><tr><th>Rincian</th><th class="number">Jumlah</th><th class="number">Harga</th><th class="number">Total</th></tr></thead>
            <tbody>$itemRows</tbody></table>
          <div class="totals">
            <div><span>Total invoice</span><strong>${htmlEscape(formatRupiah(invoice.amount))}</strong></div>
            <div><span>Sudah dibayar</span><span>${htmlEscape(formatRupiah(paidAmount))}</span></div>
            <div class="grand"><span>Sisa tagihan</span><span>${htmlEscape(formatRupiah((invoice.amount - paidAmount).coerceAtLeast(0.0)))}</span></div>
            <div><span>Status</span><span>${htmlEscape(invoice.paymentStatus)}</span></div>
            ${invoice.dueAt?.let { "<div><span>Jatuh tempo</span><span>${htmlEscape(formatDate(it.take(10)))}</span></div>" }.orEmpty()}
          </div>
          <p class="subtle">Terima kasih telah menggunakan layanan NEW RAJAWALI MOTOR.</p>
        </body></html>
    """.trimIndent()
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    var printStarted = false
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            if (printStarted) return
            printStarted = true
            try {
                val adapter = view.createPrintDocumentAdapter(invoice.invoiceNumber)
                val attributes = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setResolution(PrintAttributes.Resolution("rajawali-motor-invoice", "NEW RAJAWALI MOTOR Invoice", 300, 300))
                    .setMinMargins(PrintAttributes.Margins(300, 300, 300, 300))
                    .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                    .build()
                printManager.print(invoice.invoiceNumber, adapter, attributes)
            } catch (error: Exception) {
                Log.e("HmMotor", "Could not start invoice print job.", error)
                Toast.makeText(context, "Invoice gagal dibuka untuk dicetak.", Toast.LENGTH_LONG).show()
                view.destroy()
            }
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

fun printFinancialReportPdf(
    context: Context,
    startDate: String,
    endDate: String,
    dailyRows: List<DailyFinancialSummaryRecord>,
    payments: List<InvoicePaymentRecord>,
    invoices: List<InvoiceRecord>,
    bookings: List<BookingRecord>,
    expenses: List<ExpenseRecord>
) {
    val zone = ZoneId.of("Asia/Jakarta")
    fun reportDate(value: String): String? =
        runCatching { Instant.parse(value).atZone(zone).toLocalDate().toString() }.getOrNull()
    fun inRange(value: String): Boolean =
        reportDate(value)?.let { it >= startDate && it <= endDate } == true

    val paidPayments = payments.filter { it.status == "paid" && inRange(it.createdAt) }
    val incomeRows = buildList {
        paidPayments.forEach { payment ->
            add(
                Triple(
                    payment.createdAt,
                    invoices.firstOrNull { it.id == payment.invoiceId },
                    payment.amount to payment.paymentMethod
                )
            )
        }
        invoices.filter { invoice ->
            payments.none { it.invoiceId == invoice.id && it.status == "paid" } &&
                inRange(invoice.createdAt) &&
                (if (invoice.paymentStatus == "Dibayar") invoice.amount else invoice.depositAmount) > 0
        }.forEach { invoice ->
            add(
                Triple(
                    invoice.createdAt,
                    invoice,
                    (if (invoice.paymentStatus == "Dibayar") invoice.amount else invoice.depositAmount) to "Pembayaran historis"
                )
            )
        }
    }.sortedBy { it.first }
    val expenseRows = expenses.filter { inRange(it.incurredAt) }.sortedBy { it.incurredAt }
    val incomeTotal = dailyRows.sumOf(DailyFinancialSummaryRecord::incomeTotal)
    val expenseTotal = dailyRows.sumOf(DailyFinancialSummaryRecord::expenseTotal)
    val incomeHtml = incomeRows.joinToString("") { (date, invoice, payment) ->
        val (amount, method) = payment
        val booking = invoice?.bookingId?.let { id -> bookings.firstOrNull { it.id == id } }
        val dateLabel = reportDate(date)?.let(::formatDate) ?: date.take(10)
        "<tr><td>${htmlEscape(dateLabel)}</td>" +
            "<td>${htmlEscape(invoice?.invoiceNumber ?: invoice?.description ?: "Pembayaran historis")}</td>" +
            "<td>${htmlEscape(booking?.name.orEmpty())}</td><td>${htmlEscape(method)}</td>" +
            "<td class=\"number\">${htmlEscape(formatRupiah(amount))}</td></tr>"
    }
    val expenseHtml = expenseRows.joinToString("") { expense ->
        val dateLabel = reportDate(expense.incurredAt)?.let(::formatDate) ?: expense.incurredAt.take(10)
        "<tr><td>${htmlEscape(dateLabel)}</td>" +
            "<td>${htmlEscape(expense.category)}</td><td>${htmlEscape(expense.description)}</td>" +
            "<td>${htmlEscape(expense.paymentMethod)}</td><td class=\"number\">${htmlEscape(formatRupiah(expense.amount))}</td></tr>"
    }
    val dailyHtml = dailyRows.joinToString("") { row ->
        "<tr><td>${htmlEscape(formatDate(row.reportDate))}</td>" +
            "<td class=\"number\">${htmlEscape(formatRupiah(row.incomeTotal))}</td>" +
            "<td class=\"number\">${row.incomeCount}</td>" +
            "<td class=\"number\">${htmlEscape(formatRupiah(row.expenseTotal))}</td>" +
            "<td class=\"number\">${row.expenseCount}</td>" +
            "<td class=\"number\">${htmlEscape(formatRupiah(row.netTotal))}</td></tr>"
    }
    val printManager = context.getSystemService(PrintManager::class.java)
    if (printManager == null) {
        Toast.makeText(context, "Layanan cetak tidak tersedia di perangkat ini.", Toast.LENGTH_LONG).show()
        return
    }
    val html = """
        <!doctype html>
        <html lang="id">
        <head><meta charset="utf-8"><style>
          body { font-family: sans-serif; color: #17202a; padding: 28px; }
          h1 { margin: 0; color: #b4232f; font-size: 24px; }
          h2 { margin: 24px 0 8px; font-size: 16px; }
          .subtle { color: #59636e; font-size: 12px; }
          .totals { display: flex; gap: 12px; margin: 20px 0; }
          .totals div { flex: 1; padding: 12px; border: 1px solid #d9dee4; }
          .totals span, .totals strong { display: block; }
          .totals span { color: #59636e; font-size: 11px; }
          table { width: 100%; border-collapse: collapse; margin-top: 8px; }
          th, td { padding: 7px 5px; border: 1px solid #d9dee4; text-align: left; font-size: 10px; }
          th { background: #f2f4f6; }
          .number { text-align: right; white-space: nowrap; }
          tr { break-inside: avoid; }
        </style></head>
        <body>
          <h1>NEW RAJAWALI MOTOR · LAPORAN KEUANGAN</h1>
          <p class="subtle">Periode ${htmlEscape(formatDate(startDate))} – ${htmlEscape(formatDate(endDate))} · Asia/Jakarta</p>
          <div class="totals">
            <div><span>Pemasukan tercatat</span><strong>${htmlEscape(formatRupiah(incomeTotal))}</strong></div>
            <div><span>Pengeluaran tercatat</span><strong>${htmlEscape(formatRupiah(expenseTotal))}</strong></div>
            <div><span>Arus kas bersih</span><strong>${htmlEscape(formatRupiah(incomeTotal - expenseTotal))}</strong></div>
          </div>
          <h2>Ringkasan harian</h2>
          <table><thead><tr><th>Tanggal</th><th>Pemasukan</th><th>Transaksi</th><th>Pengeluaran</th><th>Transaksi</th><th>Bersih</th></tr></thead><tbody>$dailyHtml</tbody></table>
          <h2>Rincian pemasukan terverifikasi</h2>
          <table><thead><tr><th>Tanggal</th><th>Invoice</th><th>Pelanggan</th><th>Metode</th><th>Nominal</th></tr></thead><tbody>$incomeHtml</tbody></table>
          <h2>Rincian pengeluaran, gaji, dan belanja yang dicatat</h2>
          <table><thead><tr><th>Tanggal</th><th>Kategori</th><th>Uraian</th><th>Metode</th><th>Nominal</th></tr></thead><tbody>$expenseHtml</tbody></table>
          <p class="subtle">Gaji karyawan, pembelian, dan pengeluaran lain harus dicatat melalui formulir pengeluaran dengan kategori yang sesuai.</p>
        </body></html>
    """.trimIndent()
    val webView = WebView(context)
    webView.settings.javaScriptEnabled = false
    var printStarted = false
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            if (printStarted) return
            printStarted = true
            try {
                val adapter = view.createPrintDocumentAdapter("Laporan Keuangan")
                val attributes = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setResolution(PrintAttributes.Resolution("rajawali-motor-finance", "NEW RAJAWALI MOTOR Laporan Keuangan", 300, 300))
                    .setMinMargins(PrintAttributes.Margins(250, 250, 250, 250))
                    .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                    .build()
                printManager.print("Laporan Keuangan", adapter, attributes)
            } catch (error: Exception) {
                Log.e("HmMotorFinance", "Could not start financial report print job.", error)
                Toast.makeText(context, "Laporan keuangan gagal dibuka untuk dicetak.", Toast.LENGTH_LONG).show()
                view.destroy()
            }
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

private fun htmlEscape(value: String): String =
    value.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")
