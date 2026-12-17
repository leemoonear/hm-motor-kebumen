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

// Shared print stylesheet for invoice & financial report PDFs. Mirrors the
// web @media print rules in src/index.css (same fonts, sizes, spacing) so
// documents look identical whichever platform prints them. Manrope is
// embedded from res/raw so the WebView does not fall back to system fonts.
private fun sharedPrintCss(context: Context): String {
    val fontBytes = runCatching {
        context.resources.openRawResource(R.raw.manrope).use { it.readBytes() }
    }.getOrNull()
    val fontFace = if (fontBytes != null) {
        "@font-face{font-family:'Manrope';src:url(data:font/ttf;base64,${
            android.util.Base64.encodeToString(fontBytes, android.util.Base64.NO_WRAP)
        }) format('truetype');font-weight:200 800;font-style:normal;}"
    } else {
        ""
    }
    return fontFace + """
        *{ -webkit-print-color-adjust:exact; print-color-adjust:exact; }
        body{ font-family:'Manrope',Arial,sans-serif; color:#17202a; font-size:10.5pt; line-height:1.45; margin:0; padding:0; }
        /* Kop: logo di kiri, teks tepat di tengah halaman (sama dengan web). */
        .brandrow{ position:relative; display:flex; justify-content:center; align-items:center; width:100%; min-height:84px; box-sizing:border-box; padding-bottom:14px; border-bottom:3px solid #C40023; }
        .logo{ position:absolute; left:0; top:0; height:80px; width:auto; }
        .brandrow>div{ display:flex; flex-direction:column; align-items:center; text-align:center; width:100%; }
        h1{ margin:0; color:#C40023; font-size:11pt; font-weight:800; letter-spacing:.3px; line-height:1.1; }
        .brandrow .subtle{ font-size:7.5pt; }
        h2{ margin:22px 0 8px; font-size:13pt; font-weight:800; color:#17202a; break-after:avoid; }
        p{ margin:10px 0; }
        .subtle{ color:#59636e; font-size:9.5pt; line-height:1.55; }
        .row{ display:flex; justify-content:space-between; gap:24px; margin:18px 0 6px; }
        .block{ flex:1; font-size:10.5pt; line-height:1.5; }
        .block>strong{ display:block; color:#7a828c; font-size:8.5pt; font-weight:700; letter-spacing:.8px; text-transform:uppercase; margin-bottom:2px; }
        .bignum{ font-size:12pt; font-weight:800; }
        table{ width:100%; border-collapse:collapse; margin:14px 0 18px; }
        th,td{ padding:7px 9px; border-bottom:1px solid #d9dee4; text-align:left; vertical-align:top; }
        th{ background:#17202a; color:#fff; font-size:9pt; font-weight:800; letter-spacing:.4px; text-transform:uppercase; }
        td{ font-size:9.5pt; overflow-wrap:anywhere; }
        tbody tr:nth-child(even) td{ background:#f5f6f8; }
        td .subtle{ display:block; font-size:9pt; margin-top:2px; }
        .number{ text-align:right; white-space:nowrap; font-variant-numeric:tabular-nums; }
        thead{ display:table-header-group; }
        tr{ break-inside:avoid; }
        .totals,.payments,.summarycards,.signature{ break-inside:avoid; }
        .signature{ display:flex; justify-content:space-between; margin-top:28px; font-size:10pt; color:#17202a; text-align:center; }
        .signature span{ width:200px; padding-bottom:60px; border-bottom:1px solid #17202a; }
        .totals{ width:340px; max-width:60%; margin:16px 0 0 auto; }
        .totals>div{ display:flex; justify-content:space-between; padding:5px 0; font-size:11pt; }
        .totals>div.grand{ border-top:2px solid #17202a; margin-top:6px; padding-top:9px; font-size:13.5pt; font-weight:800; }
        .payments{ margin-top:18px; background:#edf1f5; border-radius:8px; padding:12px 14px; font-size:10pt; }
        .payments>strong{ display:block; font-size:10.5pt; font-weight:800; margin-bottom:6px; }
        .payments div{ padding:3px 0; }
        .summarycards{ display:flex; gap:12px; margin:16px 0; flex-wrap:wrap; }
        .summarycards>div{ flex:1; min-width:150px; border:1px solid #d9dee4; border-radius:8px; padding:10px 12px; }
        .summarycards span{ display:block; color:#59636e; font-size:8.5pt; font-weight:700; letter-spacing:.6px; text-transform:uppercase; margin-bottom:3px; }
        .summarycards strong{ font-size:14pt; font-weight:800; }
        .footer-note{ margin-top:22px; padding-top:12px; border-top:1px solid #d9dee4; color:#59636e; font-size:9.5pt; line-height:1.55; }
    """.trimIndent()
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
    val printCss = sharedPrintCss(context)
    val html = """
        <!doctype html>
        <html lang="id">
        <head>
          <meta charset="utf-8">
          <style>$printCss</style>
        </head>
        <body>
          <div class="brandrow"><img class="logo" src="$logoUri" alt="NEW RAJAWALI MOTOR"><div><h1>NEW RAJAWALI MOTOR</h1>
          <div class="subtle">Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia<br>WhatsApp 0812-1342-9736</div></div></div>
          <div class="row">
            <div class="block"><strong>INVOICE</strong><div class="bignum">${htmlEscape(invoice.invoiceNumber)}</div>
              <span class="subtle">Tanggal: ${htmlEscape(formatDate(invoice.createdAt.take(10)))}</span></div>
            <div class="block"><strong>Pelanggan</strong>${htmlEscape(invoice.customerNameSnapshot ?: booking?.name ?: "Pelanggan")}<br>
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
          <div class="signature"><span>Pelanggan</span><span>Hormat kami</span></div>
          <p class="footer-note">Terima kasih telah menggunakan layanan NEW RAJAWALI MOTOR. Hubungi WhatsApp 0812-1342-9736 untuk bantuan pembayaran.</p>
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
                    .setMinMargins(PrintAttributes.Margins(550, 550, 550, 550))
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

    // Basis kas sama dengan get_daily_financial_summary: created_at pembayaran.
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
    val expenseRows = expenses
        .filter { (it.status ?: "recorded") == "recorded" && (it.paymentStatus ?: "paid") == "paid" && inRange(it.incurredAt) }
        .sortedBy { it.incurredAt }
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
    val printCss = sharedPrintCss(context)
    val html = """
        <!doctype html>
        <html lang="id">
        <head><meta charset="utf-8"><style>@page{size:A4 landscape;margin:12mm;}$printCss</style></head>
        <body>
          <div class="brandrow"><img class="logo" src="$logoUri" alt="NEW RAJAWALI MOTOR"><div><h1>NEW RAJAWALI MOTOR · LAPORAN KEUANGAN</h1>
          <div class="subtle">Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia · WhatsApp 0812-1342-9736</div></div></div>
          <p class="subtle">Periode ${htmlEscape(formatDate(startDate))} – ${htmlEscape(formatDate(endDate))} · Asia/Jakarta</p>
          <div class="summarycards">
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
          <div class="signature"><span>Dibuat oleh</span><span>Disetujui oleh</span></div>
          <p class="footer-note">Gaji karyawan, pembelian, dan pengeluaran lain harus dicatat melalui formulir pengeluaran dengan kategori yang sesuai.</p>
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
                // A4 landscape (11693 x 8268 mils), sama dengan @page laporan di web.
                val landscapeA4 = PrintAttributes.MediaSize("ISO_A4_LANDSCAPE", "ISO A4 Landscape", 11693, 8268)
                val attributes = PrintAttributes.Builder()
                    .setMediaSize(landscapeA4)
                    .setResolution(PrintAttributes.Resolution("rajawali-motor-finance", "NEW RAJAWALI MOTOR Laporan Keuangan", 300, 300))
                    .setMinMargins(PrintAttributes.Margins(550, 550, 550, 550))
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
