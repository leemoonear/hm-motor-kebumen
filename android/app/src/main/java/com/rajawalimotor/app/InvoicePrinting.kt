package com.rajawalimotor.app

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.time.ZoneId
import java.util.Locale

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

        body.fin{ font-family:Arial,Helvetica,'Liberation Sans',sans-serif; font-size:9pt; line-height:1.4; word-spacing:.08em; }
        body.fin *{ font-family:inherit; }
        .lh{ display:flex; justify-content:space-between; align-items:center; gap:18px; }
        .lh-brand{ display:flex; align-items:center; gap:14px; }
        .lh-logo{ height:46px; width:auto; flex:none; object-fit:contain; padding-right:14px; border-right:1px solid #b6bec8; }
        .lh-co strong{ display:block; font-size:13pt; font-weight:700; letter-spacing:.3px; color:#17202a; line-height:1.2; margin-bottom:2px; }
        .lh-co span,.lh-doc span{ display:block; font-size:8pt; color:#4a5560; line-height:1.45; }
        .lh-doc{ text-align:right; flex:none; white-space:nowrap; }
        .lh-co{ min-width:0; }
        table.rpt td.c{ white-space:nowrap; }
        .lh-doc .lh-kind{ font-size:14pt; font-weight:700; color:#C40023; letter-spacing:.6px; line-height:1.2; margin-bottom:2px; }
        .lh-rule{ height:0; border-top:2pt solid #17202a; border-bottom:.75pt solid #C40023; padding-top:1.5pt; margin:9px 0 10px; }
        table.meta{ table-layout:fixed; width:100%; border-collapse:collapse; margin:0 0 10px; }
        table.meta td{ border:0; padding:1.5px 0; font-size:8.5pt; vertical-align:top; }
        table.meta td:first-child{ width:20%; color:#4a5560; }
        table.meta td:nth-child(2){ width:2%; color:#4a5560; text-align:center; }
        .kpi{ display:flex; gap:8px; margin:0 0 4px; }
        .kpi>div{ flex:1; border:.75pt solid #b6bec8; border-left:3pt solid #17202a; padding:6px 9px; break-inside:avoid; }
        .kpi>div.pos{ border-left-color:#1b7f4b; } .kpi>div.neg{ border-left-color:#C40023; }
        .kpi span{ display:block; font-size:7pt; font-weight:600; letter-spacing:.5px; text-transform:uppercase; color:#4a5560; margin-bottom:2px; }
        .kpi strong{ display:block; font-size:12pt; font-weight:700; color:#17202a; font-variant-numeric:tabular-nums; }
        body.fin h2{ margin:14px 0 5px; padding:0 0 3px 7px; border-left:3pt solid #C40023; border-bottom:.5pt solid #b6bec8; font-size:9.5pt; font-weight:700; letter-spacing:.4px; text-transform:uppercase; color:#17202a; line-height:1.3; break-after:avoid; }
        table.rpt{ table-layout:fixed; width:100%; border-collapse:collapse; border:1pt solid #1f2d3d; margin:0 0 8px; }
        table.rpt th,table.rpt td{ border:.5pt solid #b6bec8; padding:4px 6px; vertical-align:middle; text-align:left; font-size:8.5pt; font-weight:400; line-height:1.3; overflow-wrap:anywhere; color:#17202a; }
        table.rpt th{ background:#1f2d3d; border-color:#3b4b5d; color:#fff; font-size:7pt; font-weight:600; letter-spacing:.5px; text-transform:uppercase; text-align:center; padding:5px 4px; line-height:1.25; }
        table.rpt tbody tr:nth-child(even){ background:#f5f7f9; }
        table.rpt tr.total td{ background:#e6eaee; font-weight:700; border-top:1pt solid #1f2d3d; border-bottom:1pt solid #1f2d3d; }
        table.rpt tr.total td.lbl{ text-align:right; letter-spacing:.3px; }
        table.rpt td.empty{ text-align:center; color:#4a5560; font-style:italic; padding:10px 8px; }
        table.rpt .num{ text-align:right; white-space:nowrap; font-variant-numeric:tabular-nums; }
        table.rpt .c{ text-align:center; }
        table.rpt small{ display:block; font-size:7pt; margin-top:1px; color:#4a5560; line-height:1.3; }
        table.keep{ break-inside:avoid; }
        .neg-text{ color:#B00020; } .zero{ color:#8a949e; }
        .endblock{ break-inside:avoid; margin-top:18px; }
        .signplace{ text-align:right; font-size:8.5pt; color:#17202a; break-after:avoid; }
        .signrow{ display:flex; justify-content:space-between; gap:26px; margin-top:6px; break-inside:avoid; }
        .signrow>div{ flex:1; text-align:center; }
        .signrow span{ display:block; font-size:8.5pt; font-weight:700; color:#17202a; }
        .signrow i{ display:block; height:46px; border-bottom:.75pt solid #17202a; }
        .signrow strong{ display:block; margin-top:3px; font-size:7.5pt; font-weight:400; color:#4a5560; }
        .repfoot{ margin-top:12px; padding-top:6px; border-top:.5pt solid #b6bec8; color:#4a5560; font-size:7pt; line-height:1.5; }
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

private fun reportMethodLabel(method: String): String = when (method) {
    "cash" -> "Tunai"
    "bank_transfer" -> "Transfer bank"
    "credit_card" -> "Kartu kredit"
    "qris" -> "QRIS"
    "e_wallet" -> "E-wallet"
    "other" -> "Lainnya"
    else -> method
}

fun printFinancialReportPdf(
    context: Context,
    startDate: String,
    endDate: String,
    payments: List<InvoicePaymentRecord>,
    invoices: List<InvoiceRecord>,
    bookings: List<BookingRecord>,
    expenses: List<ExpenseRecord>,
    dashboard: FinancialDashboardRecord? = null,
    issuerName: String = ""
) {
    val logoUri = logoDataUri(context)
    val zone = ZoneId.of("Asia/Jakarta")
    fun reportDate(value: String): String? =
        runCatching { java.time.OffsetDateTime.parse(value).atZoneSameInstant(zone).toLocalDate().toString() }.getOrNull()
    fun inRange(value: String): Boolean =
        reportDate(value)?.let { it >= startDate && it <= endDate } == true

    // Satu sumber data: semua angka (kartu ringkasan, ringkasan harian, rincian, rekap, rekonsiliasi)
    // dihitung dari baris rincian yang sama, sehingga selalu cocok satu sama lain.
    class IncomeLine(val day: String, val txn: String, val invoiceNo: String, val customer: String, val method: String, val amount: Double)
    class ExpenseLine(val day: String, val code: String, val category: String, val description: String, val recipient: String, val method: String, val amount: Double)

    val incomeLines = buildList {
        payments.filter { it.status == "paid" && inRange(it.paidAt ?: it.createdAt) }.forEach { payment ->
            val invoice = invoices.firstOrNull { it.id == payment.invoiceId }
            val booking = invoice?.bookingId?.let { id -> bookings.firstOrNull { it.id == id } }
            add(IncomeLine(
                day = reportDate(payment.paidAt ?: payment.createdAt).orEmpty(),
                txn = payment.transactionNumber.orEmpty(),
                invoiceNo = invoice?.invoiceNumber ?: invoice?.description ?: "-",
                customer = invoice?.customerNameSnapshot?.takeIf { it.isNotBlank() } ?: booking?.name?.takeIf { it.isNotBlank() } ?: "-",
                method = reportMethodLabel(payment.paymentMethod),
                amount = payment.amount
            ))
        }
        invoices.filter { invoice ->
            invoice.paymentStatus !in setOf("Draft", "Dibatalkan", "Gagal", "Refund") &&
                payments.none { it.invoiceId == invoice.id && it.status == "paid" } &&
                inRange(invoice.createdAt) &&
                (if (invoice.paymentStatus == "Dibayar") invoice.amount else invoice.depositAmount) > 0
        }.forEach { invoice ->
            val booking = invoice.bookingId?.let { id -> bookings.firstOrNull { it.id == id } }
            add(IncomeLine(
                day = reportDate(invoice.createdAt).orEmpty(),
                txn = "",
                invoiceNo = invoice.invoiceNumber,
                customer = invoice.customerNameSnapshot?.takeIf { it.isNotBlank() } ?: booking?.name?.takeIf { it.isNotBlank() } ?: "-",
                method = "Pembayaran historis",
                amount = if (invoice.paymentStatus == "Dibayar") invoice.amount else invoice.depositAmount
            ))
        }
    }.sortedBy { it.day }

    // Kas keluar dicatat pada tanggal bayar; utang yang belum lunas memakai tanggal tagihan.
    fun cashAt(e: ExpenseRecord) = e.paidAt ?: e.incurredAt
    fun toLine(e: ExpenseRecord, at: String) = ExpenseLine(
        day = reportDate(at).orEmpty(),
        code = e.transactionNumber.orEmpty(),
        category = e.category,
        description = e.description,
        recipient = e.recipientName.orEmpty(),
        method = reportMethodLabel(e.paymentMethod),
        amount = e.amount
    )
    val live = expenses.filter { it.status != "voided" }
    val paidExpenseLines = live.filter { (it.paymentStatus ?: "paid") == "paid" && inRange(cashAt(it)) }
        .map { toLine(it, cashAt(it)) }.sortedBy { it.day }
    val unpaidExpenseLines = live.filter { it.paymentStatus == "unpaid" && inRange(it.incurredAt) }
        .map { toLine(it, it.incurredAt) }.sortedBy { it.day }

    val incomeTotal = incomeLines.sumOf { it.amount }
    val expenseTotal = paidExpenseLines.sumOf { it.amount }
    val unpaidTotal = unpaidExpenseLines.sumOf { it.amount }
    val netTotal = incomeTotal - expenseTotal

    fun plain(value: Double) = htmlEscape(formatRupiah(Math.abs(value)).removePrefix("Rp").trim())
    fun plainSigned(value: Double) = if (value < 0) "<span class=\"neg-text\">(${plain(value)})</span>" else plain(value)
    fun plainCell(value: Double) = if (value == 0.0) "<span class=\"zero\">-</span>" else plain(value)
    fun rp(value: Double) = htmlEscape(formatRupiah(value))
    fun rpn(value: Double) = if (value < 0) "<span class=\"neg-text\">(${rp(-value)})</span>" else rp(value)
    fun day(value: String) = htmlEscape(if (value.isBlank()) "-" else formatDate(value))
    fun th(label: String) = "<th>${htmlEscape(label)}</th>"
    fun empty(cols: Int, text: String) = "<tr><td class=\"empty\" colspan=\"$cols\">${htmlEscape(text)}</td></tr>"
    fun cols(vararg widths: Int) = "<colgroup>" + widths.joinToString("") { "<col style=\"width:$it%\">" } + "</colgroup>"
    fun sub(value: String) = if (value.isBlank()) "" else "<small>${htmlEscape(value)}</small>"

    // Judul bagian bernomor huruf berurutan; bagian opsional tidak meninggalkan celah huruf.
    val sectionTitles: Map<String, String> = run {
        val order = listOf(
            Triple("daily", "Ringkasan harian", true),
            Triple("income", "Rincian pemasukan terverifikasi", true),
            Triple("expense", "Rincian pengeluaran, gaji, dan belanja", true),
            Triple("unpaid", "Pengeluaran belum dibayar (utang, tidak masuk arus kas)", unpaidExpenseLines.isNotEmpty()),
            Triple("category", "Rekap pengeluaran per kategori", true),
            Triple("method", "Rekap pemasukan per metode pembayaran", true),
            Triple("reconcile", "Rekonsiliasi saldo kas", dashboard != null),
            Triple("position", "Posisi keuangan per ${formatDate(endDate)}", dashboard != null)
        )
        var index = 0
        order.filter { it.third }.associate { (key, title, _) -> key to "${'A' + index++}. $title" }
    }

    // A. Ringkasan harian
    val days = (incomeLines.map { it.day } + paidExpenseLines.map { it.day }).filter { it.isNotBlank() }.distinct().sorted()
    val dailyBody = if (days.isEmpty()) empty(6, "Tidak ada transaksi pada periode ini.") else days.joinToString("") { d ->
        val inc = incomeLines.filter { it.day == d }
        val exp = paidExpenseLines.filter { it.day == d }
        "<tr><td class=\"c\">${day(d)}</td><td class=\"num\">${plainCell(inc.sumOf { it.amount })}</td><td class=\"c\">${plainCell(inc.size.toDouble())}</td>" +
            "<td class=\"num\">${plainCell(exp.sumOf { it.amount })}</td><td class=\"c\">${plainCell(exp.size.toDouble())}</td>" +
            "<td class=\"num\"><strong>${plainSigned(inc.sumOf { it.amount } - exp.sumOf { it.amount })}</strong></td></tr>"
    } + "<tr class=\"total\"><td class=\"c\">TOTAL</td><td class=\"num\">${plain(incomeTotal)}</td><td class=\"c\">${incomeLines.size}</td>" +
        "<td class=\"num\">${plain(expenseTotal)}</td><td class=\"c\">${paidExpenseLines.size}</td><td class=\"num\">${plainSigned(netTotal)}</td></tr>"

    // B. Pemasukan
    val incomeBody = if (incomeLines.isEmpty()) empty(6, "Tidak ada pemasukan terverifikasi pada periode ini.") else
        incomeLines.mapIndexed { index, l ->
            "<tr><td class=\"c\">${index + 1}</td><td class=\"c\">${day(l.day)}</td><td>${htmlEscape(l.invoiceNo)}${sub(l.txn)}</td>" +
                "<td>${htmlEscape(l.customer)}</td><td class=\"c\">${htmlEscape(l.method)}</td><td class=\"num\">${plain(l.amount)}</td></tr>"
        }.joinToString("") + "<tr class=\"total\"><td class=\"lbl\" colspan=\"5\">TOTAL PEMASUKAN</td><td class=\"num\">${plain(incomeTotal)}</td></tr>"

    // C. Pengeluaran (+ utang)
    fun expenseTable(lines: List<ExpenseLine>, total: Double, emptyText: String, totalLabel: String) =
        if (lines.isEmpty()) empty(6, emptyText) else
            lines.mapIndexed { index, l ->
                "<tr><td class=\"c\">${index + 1}</td><td class=\"c\">${day(l.day)}</td><td>${htmlEscape(l.category)}</td>" +
                    "<td>${htmlEscape(l.description)}${sub(listOf(l.recipient, l.code).filter { it.isNotBlank() }.joinToString(" · "))}</td>" +
                    "<td class=\"c\">${htmlEscape(l.method)}</td><td class=\"num\">${plain(l.amount)}</td></tr>"
            }.joinToString("") + "<tr class=\"total\"><td class=\"lbl\" colspan=\"5\">$totalLabel</td><td class=\"num\">${plain(total)}</td></tr>"
    val expenseBody = expenseTable(paidExpenseLines, expenseTotal, "Tidak ada pengeluaran terbayar pada periode ini.", "TOTAL PENGELUARAN")
    val unpaidSection = if (unpaidExpenseLines.isEmpty()) "" else """
          <h2>${htmlEscape(sectionTitles.getValue("unpaid"))}</h2>
          <table class="rpt keep">${cols(5, 18, 16, 27, 13, 21)}<thead><tr>${th("No")}${th("Tanggal tagihan")}${th("Kategori")}${th("Uraian / Penerima")}${th("Metode rencana")}${th("Nominal (Rp)")}</tr></thead>
          <tbody>${expenseTable(unpaidExpenseLines, unpaidTotal, "", "TOTAL BELUM DIBAYAR")}</tbody></table>"""

    // D/E. Rekap kategori & metode
    val categoryGroups = paidExpenseLines.groupBy { it.category }.map { (name, list) -> Triple(name, list.size, list.sumOf { it.amount }) }.sortedByDescending { it.third }
    val categoryBody = if (categoryGroups.isEmpty()) empty(4, "Belum ada pengeluaran terbayar.") else
        categoryGroups.joinToString("") { (name, count, amount) ->
            val share = if (expenseTotal > 0) amount / expenseTotal * 100 else 0.0
            "<tr><td>${htmlEscape(name)}</td><td class=\"c\">$count</td><td class=\"num\">${plain(amount)}</td><td class=\"c\">${String.format(Locale.US, "%.1f", share)}%</td></tr>"
        } + "<tr class=\"total\"><td>TOTAL</td><td class=\"c\">${paidExpenseLines.size}</td><td class=\"num\">${plain(expenseTotal)}</td><td class=\"c\">100.0%</td></tr>"
    val methodGroups = incomeLines.groupBy { it.method }.map { (name, list) -> Triple(name, list.size, list.sumOf { it.amount }) }.sortedByDescending { it.third }
    val methodBody = if (methodGroups.isEmpty()) empty(3, "Belum ada pemasukan.") else
        methodGroups.joinToString("") { (name, count, amount) ->
            "<tr><td>${htmlEscape(name)}</td><td class=\"c\">$count</td><td class=\"num\">${plain(amount)}</td></tr>"
        } + "<tr class=\"total\"><td>TOTAL</td><td class=\"c\">${incomeLines.size}</td><td class=\"num\">${plain(incomeTotal)}</td></tr>"

    // Rekonsiliasi saldo + posisi keuangan (saldo per tanggal akhir, termasuk saldo awal)
    val positionSection = if (dashboard == null) "" else {
        val gap = Math.round(dashboard.openingBalanceTotal + netTotal - dashboard.closingBalanceTotal).toDouble()
        """
          <h2>${htmlEscape(sectionTitles.getValue("reconcile"))}</h2>
          <table class="rpt keep">${cols(66, 34)}<thead><tr>${th("Uraian")}${th("Nominal (Rp)")}</tr></thead><tbody>
            <tr><td>Saldo awal periode (${htmlEscape(formatDate(startDate))})</td><td class="num">${plainSigned(dashboard.openingBalanceTotal)}</td></tr>
            <tr><td>Ditambah: total pemasukan</td><td class="num">${plain(incomeTotal)}</td></tr>
            <tr><td>Dikurangi: total pengeluaran terbayar</td><td class="num">${plainSigned(-expenseTotal)}</td></tr>
            <tr class="total"><td>SALDO AKHIR PERIODE (${htmlEscape(formatDate(endDate))})</td><td class="num">${plainSigned(dashboard.closingBalanceTotal)}</td></tr>
            ${if (gap != 0.0) "<tr><td class=\"neg-text\">Selisih rekonsiliasi (perlu diperiksa)</td><td class=\"num neg-text\">${plainSigned(gap)}</td></tr>" else ""}
          </tbody></table>
          <h2>${htmlEscape(sectionTitles.getValue("position"))}</h2>
          <table class="rpt keep">${cols(66, 34)}<thead><tr>${th("Pos")}${th("Nominal (Rp)")}</tr></thead><tbody>
            <tr><td>Saldo kas (tunai)</td><td class="num">${plainSigned(dashboard.cashBalance)}</td></tr>
            <tr><td>Saldo bank (transfer / kartu)</td><td class="num">${plainSigned(dashboard.bankBalance)}</td></tr>
            <tr><td>Saldo QRIS</td><td class="num">${plainSigned(dashboard.qrisBalance)}</td></tr>
            <tr><td>Saldo e-wallet</td><td class="num">${plainSigned(dashboard.ewalletBalance)}</td></tr>
            <tr><td>Saldo lainnya</td><td class="num">${plainSigned(dashboard.otherBalance)}</td></tr>
            <tr class="total"><td>TOTAL SALDO</td><td class="num">${plainSigned(dashboard.closingBalanceTotal)}</td></tr>
            <tr><td>Piutang pelanggan (tagihan belum lunas)</td><td class="num">${plain(dashboard.receivableTotal)}</td></tr>
            <tr><td>Utang belum dibayar</td><td class="num">${plain(dashboard.payableTotal)}</td></tr>
          </tbody></table>"""
    }

    val printedOn = formatDate(java.time.LocalDate.now(zone).toString())
    val docNumber = "LK/${startDate.replace("-", "")}-${endDate.replace("-", "")}"
    val printManager = context.getSystemService(PrintManager::class.java)
    if (printManager == null) {
        if (BuildConfig.APP_KIND != "admin") Toast.makeText(context, "Layanan cetak tidak tersedia di perangkat ini.", Toast.LENGTH_LONG).show()
        return
    }
    val printCss = sharedPrintCss(context)
    val html = """
        <!doctype html>
        <html lang="id">
        <head><meta charset="utf-8"><style>$printCss</style></head>
        <body class="fin">
          <div class="lh">
            <div class="lh-brand"><img class="lh-logo" src="$logoUri" alt="NEW RAJAWALI MOTOR">
              <div class="lh-co"><strong>NEW RAJAWALI MOTOR</strong><span>Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia</span><span>WhatsApp 0812-1342-9736</span></div></div>
            <div class="lh-doc"><span class="lh-kind">LAPORAN KEUANGAN</span><span>No. Dokumen: ${htmlEscape(docNumber)}</span><span>Mata uang: Rupiah (IDR)</span></div>
          </div>
          <div class="lh-rule"></div>
          <table class="meta">
            <tr><td>Periode laporan</td><td>:</td><td><strong>${htmlEscape(formatDate(startDate))} s/d ${htmlEscape(formatDate(endDate))}</strong></td></tr>
            <tr><td>Dasar pencatatan</td><td>:</td><td>Kas (pembayaran terverifikasi dan pengeluaran yang sudah dibayar)</td></tr>
            <tr><td>Zona waktu</td><td>:</td><td>Asia/Jakarta (WIB)</td></tr>
            <tr><td>Dicetak pada</td><td>:</td><td>${htmlEscape(printedOn)}${if (issuerName.isNotBlank()) " oleh ${htmlEscape(issuerName)}" else ""}</td></tr>
          </table>
          <div class="kpi">
            <div class="pos"><span>Total pemasukan</span><strong>${rp(incomeTotal)}</strong></div>
            <div class="neg"><span>Total pengeluaran</span><strong>${rp(expenseTotal)}</strong></div>
            <div class="${if (netTotal >= 0) "pos" else "neg"}"><span>${if (netTotal >= 0) "Laba kas periode" else "Rugi kas periode"}</span><strong>${rpn(netTotal)}</strong></div>
          </div>
          <h2>${htmlEscape(sectionTitles.getValue("daily"))}</h2>
          <table class="rpt">${cols(22, 20, 8, 20, 8, 22)}<thead><tr>${th("Tanggal")}${th("Pemasukan (Rp)")}${th("Trx")}${th("Pengeluaran (Rp)")}${th("Trx")}${th("Bersih (Rp)")}</tr></thead><tbody>$dailyBody</tbody></table>
          <h2>${htmlEscape(sectionTitles.getValue("income"))}</h2>
          <table class="rpt">${cols(5, 18, 22, 20, 13, 22)}<thead><tr>${th("No")}${th("Tanggal")}${th("Invoice / No. transaksi")}${th("Pelanggan")}${th("Metode")}${th("Nominal (Rp)")}</tr></thead><tbody>$incomeBody</tbody></table>
          <h2>${htmlEscape(sectionTitles.getValue("expense"))}</h2>
          <table class="rpt">${cols(5, 18, 16, 27, 13, 21)}<thead><tr>${th("No")}${th("Tanggal bayar")}${th("Kategori")}${th("Uraian / Penerima")}${th("Metode")}${th("Nominal (Rp)")}</tr></thead><tbody>$expenseBody</tbody></table>
          $unpaidSection
          <h2>${htmlEscape(sectionTitles.getValue("category"))}</h2>
          <table class="rpt keep">${cols(46, 12, 26, 16)}<thead><tr>${th("Kategori")}${th("Trx")}${th("Nominal (Rp)")}${th("Porsi")}</tr></thead><tbody>$categoryBody</tbody></table>
          <h2>${htmlEscape(sectionTitles.getValue("method"))}</h2>
          <table class="rpt keep">${cols(52, 14, 34)}<thead><tr>${th("Metode")}${th("Trx")}${th("Nominal (Rp)")}</tr></thead><tbody>$methodBody</tbody></table>
          $positionSection
          <div class="endblock">
            <div class="signplace">Kebumen, ${htmlEscape(printedOn)}</div>
            <div class="signrow">
              <div><span>Dibuat oleh</span><i></i><strong>${htmlEscape(issuerName.ifBlank { "Nama / Jabatan" })}</strong></div>
              <div><span>Diperiksa oleh</span><i></i><strong>Nama / Jabatan</strong></div>
              <div><span>Disetujui oleh</span><i></i><strong>Nama / Jabatan</strong></div>
            </div>
            <div class="repfoot">Dokumen dihasilkan otomatis oleh sistem NEW RAJAWALI MOTOR. Nilai dalam Rupiah (IDR); angka dalam kurung bernilai negatif. Pengeluaran void tidak dihitung; pengeluaran belum dibayar disajikan terpisah sebagai utang dan baru masuk arus kas pada tanggal pelunasan.</div>
          </div>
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
                val adapter = view.createPrintDocumentAdapter("Laporan Keuangan $startDate sd $endDate")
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
