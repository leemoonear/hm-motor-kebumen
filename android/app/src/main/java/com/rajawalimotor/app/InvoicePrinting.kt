package com.rajawalimotor.app

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.time.Instant
import java.time.ZoneId

private fun logoDataUri(context: Context): String {
    val bytes = runCatching {
        context.resources.openRawResource(R.raw.rajawali_logo).use { it.readBytes() }
    }.getOrNull() ?: return ""
    return "data:image/png;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
}

fun printInvoicePdf(
    context: Context,
    invoice: InvoiceRecord,
    booking: BookingRecord?,
    items: List<InvoiceItemRecord>,
    paidAmount: Double,
    payments: List<InvoicePaymentRecord> = emptyList(),
    bankLabel: String = "",
    instructions: String = "",
    issuerName: String = ""
) {
    val printManager = context.getSystemService(PrintManager::class.java)
    if (printManager == null) {
        if (BuildConfig.APP_KIND != "admin") Toast.makeText(context, "Layanan cetak tidak tersedia di perangkat ini.", Toast.LENGTH_LONG).show()
        return
    }
    val itemRows = items.joinToString("") { item ->
        "<tr><td>${htmlEscape(item.description)}<br><span class=\"subtle\">${htmlEscape(item.itemType)}</span></td>" +
            "<td>${htmlEscape(item.category ?: "—")}</td><td>${htmlEscape(item.unit ?: "—")}</td>" +
            "<td class=\"number\">${item.quantity}</td>" +
            "<td class=\"number\">${htmlEscape(formatRupiah(item.unitPrice))}</td>" +
            "<td class=\"number\">${htmlEscape(formatRupiah(item.lineTotal))}</td></tr>"
    }
    val subtotal = items.filter { it.itemType != "discount" && it.itemType != "tax" }.sumOf { it.lineTotal }
    val discountTotal = kotlin.math.abs(items.filter { it.itemType == "discount" }.sumOf { it.lineTotal })
    val taxTotal = items.filter { it.itemType == "tax" }.sumOf { it.lineTotal }
    val paidLedger = payments.filter { it.status == "paid" }.sumOf { it.amount }
    val paymentsHtml = payments.filter { it.status == "paid" }.joinToString("") { payment ->
        "<div>${htmlEscape(formatDate((payment.paidAt ?: payment.createdAt).take(10)))} · " +
            "${htmlEscape(payment.transactionNumber ?: "")} ${htmlEscape(formatRupiah(payment.amount))} · ${htmlEscape(payment.paymentMethod)}" +
            "${payment.reference?.let { " · ${htmlEscape(it)}" }.orEmpty()}${payment.notes?.let { " · ${htmlEscape(it)}" }.orEmpty()}</div>"
    }
    val logoUri = logoDataUri(context)
    val html = """
        <!doctype html>
        <html lang="id">
        <head>
          <meta charset="utf-8">
          <style>
            body { font-family: sans-serif; color: #17202a; padding: 28px; }
            h1 { margin: 0; color: #C40023; font-size: 24px; }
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
            .brandrow { display: flex; align-items: center; gap: 14px; }
            .logo { height: 34px; width: auto; flex: none; }
            .payments div { padding: 3px 0; border-bottom: 1px solid #eef1f4; }
          </style>
        </head>
        <body>
          <div class="brandrow"><img class="logo" src="$logoUri" alt="NEW RAJAWALI MOTOR"><div><h1>NEW RAJAWALI MOTOR</h1>
          <div class="subtle">Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia<br>WhatsApp 0812-1342-9736</div></div></div>
          <div class="row">
            <div class="block"><strong>INVOICE</strong><br>${htmlEscape(invoice.invoiceNumber)}<br>
              <span class="subtle">Tanggal: ${htmlEscape(formatDate(invoice.createdAt.take(10)))}</span></div>
            <div class="block"><strong>Pelanggan</strong><br>${htmlEscape(invoice.customerNameSnapshot ?: booking?.name ?: "Pelanggan")}<br>
              ${htmlEscape(invoice.customerPhoneSnapshot ?: booking?.phone ?: "")}<br>
              ${htmlEscape(invoice.customerAddressSnapshot ?: "")}<br>
              ${htmlEscape(listOfNotNull(invoice.vehicleBrandSnapshot ?: booking?.brand, invoice.vehicleModelSnapshot ?: booking?.model).joinToString(" "))} ${htmlEscape(invoice.vehiclePlateSnapshot ?: booking?.plate ?: "")}<br>
              <span class="subtle">Booking: ${htmlEscape(booking?.id ?: invoice.bookingId ?: "-")}</span></div>
          </div>
          <p>${htmlEscape(invoice.description)}</p>
          <table><thead><tr><th>Rincian</th><th>Kategori</th><th>Satuan</th><th class="number">Jumlah</th><th class="number">Harga satuan</th><th class="number">Total</th></tr></thead>
            <tbody>$itemRows</tbody></table>
          <div class="totals">
            <div><span>Subtotal</span><span>${htmlEscape(formatRupiah(subtotal))}</span></div>
            <div><span>Diskon</span><span>-${htmlEscape(formatRupiah(discountTotal))}</span></div>
            <div><span>Pajak</span><span>${htmlEscape(formatRupiah(taxTotal))}</span></div>
            <div><span>Total tagihan</span><strong>${htmlEscape(formatRupiah(invoice.amount))}</strong></div>
            <div><span>Uang muka</span><span>${htmlEscape(formatRupiah(invoice.depositAmount))}</span></div>
            ${if (payments.isNotEmpty()) "<div><span>Pembayaran tercatat</span><span>${htmlEscape(formatRupiah(paidLedger))}</span></div>" else ""}
            <div><span>Sudah dibayar</span><span>${htmlEscape(formatRupiah(paidAmount))}</span></div>
            <div class="grand"><span>Sisa tagihan</span><span>${htmlEscape(formatRupiah((invoice.amount - paidAmount).coerceAtLeast(0.0)))}</span></div>
            <div><span>Status</span><span>${htmlEscape(invoice.paymentStatus)}</span></div>
            ${invoice.dueAt?.let { "<div><span>Jatuh tempo</span><span>${htmlEscape(formatDate(it.take(10)))}</span></div>" }.orEmpty()}
          </div>
          ${if (payments.isNotEmpty()) "<div class=\"payments\"><strong>Riwayat pembayaran</strong>$paymentsHtml</div>" else ""}
          ${if (bankLabel.isNotBlank()) "<p class=\"subtle\">Pembayaran: ${htmlEscape(bankLabel)}</p>" else ""}
          ${if (instructions.isNotBlank()) "<p class=\"subtle\">${htmlEscape(instructions)}</p>" else ""}
          ${if (issuerName.isNotBlank()) "<p class=\"subtle\">Diterbitkan oleh: ${htmlEscape(issuerName)}</p>" else ""}
          <p class="subtle">Terima kasih telah menggunakan layanan NEW RAJAWALI MOTOR. Hubungi WhatsApp 0812-1342-9736 untuk bantuan pembayaran.</p>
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
                Log.e("RajawaliMotor", "Could not start invoice print job.", error)
                if (BuildConfig.APP_KIND != "admin") Toast.makeText(context, "Invoice gagal dibuka untuk dicetak.", Toast.LENGTH_LONG).show()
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
    val logoUri = logoDataUri(context)
    val zone = ZoneId.of("Asia/Jakarta")
    fun reportDate(value: String): String? =
        runCatching { Instant.parse(value).atZone(zone).toLocalDate().toString() }.getOrNull()
    fun inRange(value: String): Boolean =
        reportDate(value)?.let { it >= startDate && it <= endDate } == true

    val paidPayments = payments.filter { it.status == "paid" && inRange(it.paidAt ?: it.createdAt) }
    val incomeRows = buildList {
        paidPayments.forEach { payment ->
            add(
                Triple(
                    (payment.paidAt ?: payment.createdAt),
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
        if (BuildConfig.APP_KIND != "admin") Toast.makeText(context, "Layanan cetak tidak tersedia di perangkat ini.", Toast.LENGTH_LONG).show()
        return
    }
    val html = """
        <!doctype html>
        <html lang="id">
        <head><meta charset="utf-8"><style>
          body { font-family: sans-serif; color: #17202a; padding: 28px; }
          .brandrow { display: flex; align-items: center; gap: 14px; }
          .logo { height: 34px; width: auto; flex: none; }
          h1 { margin: 0; color: #C40023; font-size: 24px; }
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
          <div class="brandrow"><img class="logo" src="$logoUri" alt="NEW RAJAWALI MOTOR"><div><h1>NEW RAJAWALI MOTOR · LAPORAN KEUANGAN</h1>
          <div class="subtle">Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia · WhatsApp 0812-1342-9736</div></div></div>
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
                Log.e("RajawaliMotorFinance", "Could not start financial report print job.", error)
                if (BuildConfig.APP_KIND != "admin") Toast.makeText(context, "Laporan keuangan gagal dibuka untuk dicetak.", Toast.LENGTH_LONG).show()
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
