package com.rajawalimotor.app

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

private fun dataUri(context: Context, resource: Int, mime: String): String {
    val bytes = context.resources.openRawResource(resource).use { it.readBytes() }
    return "data:$mime;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
}

private fun Context.findActivity(): android.app.Activity? {
    var current: Context = this
    while (current is android.content.ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return null
}

// Format dokumen ada di shared/print/document.js, sama persis dengan web.
private fun printSharedDocument(context: Context, kind: String, jobName: String, data: JSONObject) {
    val printManager = context.getSystemService(PrintManager::class.java)
    if (printManager == null) {
        Toast.makeText(context, "Layanan cetak tidak tersedia di perangkat ini.", Toast.LENGTH_LONG).show()
        return
    }
    val renderer = context.assets.open("print/document.js").bufferedReader().use { it.readText() }
        // document.js adalah ES module; di WebView dijalankan sebagai skrip biasa.
        .replaceFirst("export function renderDocument", "function renderDocument")
    data.put("logoUrl", dataUri(context, R.raw.rajawali_logo, "image/png"))
    data.put("fontUrl", dataUri(context, R.raw.manrope, "font/ttf"))
    // "<" di-escape supaya teks dari database tidak bisa menutup tag <script>.
    val json = data.toString().replace("<", "\\u003c")
    val html = "<!doctype html><html lang=\"id\"><head><meta charset=\"utf-8\"></head><body style=\"margin:0\">" +
        "<script>\n" + renderer + "\n" +
        "const doc = renderDocument('" + kind + "', " + json + ")\n" +
        "document.head.insertAdjacentHTML('beforeend', '<style>' + doc.pageCss + doc.css + '</style>')\n" +
        "document.body.innerHTML = doc.body\n" +
        // Cetak hanya setelah font & logo benar-benar siap; jembatan JS memanggil sisi Kotlin.
        "Promise.all([document.fonts ? document.fonts.ready : null, ...Array.from(document.images).map((img) => img.decode())])\n" +
        "  .catch(() => undefined)\n" +
        "  .then(() => { if (window.RajawaliPrintBridge) window.RajawaliPrintBridge.ready() })\n" +
        "</script></body></html>"
    val webView = WebView(context)
    // Hanya memuat HTML lokal buatan aplikasi; semua data sudah di-escape oleh renderer.
    webView.settings.javaScriptEnabled = true
    // WebView yang tidak terpasang ke jendela tidak dilukis oleh print adapter,
    // sehingga PDF keluar kosong. Tempelkan 1x1 transparan selama proses cetak.
    val activity = context.findActivity()
    val container = activity?.findViewById<android.view.ViewGroup>(android.R.id.content)
    if (container != null) {
        webView.layoutParams = android.view.ViewGroup.LayoutParams(1, 1)
        webView.alpha = 0f
        container.addView(webView)
        webView.onResume()
    }
    var printStarted = false
    fun startPrint(view: WebView) {
        if (printStarted) return
        printStarted = true
        try {
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("rajawali-motor", "NEW RAJAWALI MOTOR", 300, 300))
                // Margin 14 mm sudah ada di dalam dokumen.
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .build()
            printManager.print(jobName, view.createPrintDocumentAdapter(jobName), attributes)
            // Print adapter merender halaman setelah dialog ditutup; beri waktu lalu bersihkan.
            view.postDelayed({
                container?.removeView(view)
                view.destroy()
            }, 120_000)
        } catch (error: Exception) {
            Log.e("RajawaliMotor", "Could not start print job.", error)
            Toast.makeText(context, "Dokumen gagal dibuka untuk dicetak.", Toast.LENGTH_LONG).show()
            container?.removeView(view)
            view.destroy()
        }
    }
    webView.addJavascriptInterface(object {
        @android.webkit.JavascriptInterface
        fun ready() {
            // Dipanggil dari thread JS; kembali ke UI thread untuk membuka dialog cetak.
            webView.post { startPrint(webView) }
        }
    }, "RajawaliPrintBridge")
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            // Cadangan bila skrip gagal: cetak hanya jika konten benar-benar sudah ada.
            view.postDelayed({
                view.evaluateJavascript("document.body && document.body.childElementCount > 0") { result ->
                    if (result == "true") startPrint(view)
                }
            }, 2500)
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

private fun rows(list: List<JSONObject>): JSONArray = JSONArray().apply { list.forEach { put(it) } }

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
    val data = JSONObject()
        .put("number", invoice.invoiceNumber)
        .put("date", invoice.createdAt)
        .put("dueDate", invoice.dueAt ?: "")
        .put("bookingCode", booking?.displayCode() ?: invoice.bookingId ?: "")
        .put("customer", invoice.customerNameSnapshot ?: booking?.name ?: "")
        .put("phone", invoice.customerPhoneSnapshot ?: booking?.phone ?: "")
        .put("address", invoice.customerAddressSnapshot ?: "")
        .put("vehicle", listOfNotNull(
            invoice.vehicleBrandSnapshot ?: booking?.brand,
            invoice.vehicleModelSnapshot ?: booking?.model,
            invoice.vehiclePlateSnapshot ?: booking?.plate
        ).joinToString(" "))
        .put("description", invoice.description)
        .put("items", rows(items.map { item ->
            JSONObject()
                .put("description", item.description).put("type", item.itemType)
                .put("category", item.category ?: "").put("unit", item.unit ?: "")
                .put("qty", item.quantity).put("price", item.unitPrice).put("total", item.lineTotal)
        }))
        .put("amount", invoice.amount)
        .put("deposit", invoice.depositAmount)
        .put("paidAmount", paidAmount)
        .put("status", invoice.paymentStatus)
        .put("payments", rows(payments.filter { it.status == "paid" }.map { payment ->
            JSONObject()
                .put("date", payment.paidAt ?: payment.createdAt).put("number", payment.transactionNumber ?: "")
                .put("amount", payment.amount).put("method", payment.paymentMethod)
                .put("reference", payment.reference ?: "").put("notes", payment.notes ?: "")
        }))
        .put("bank", bankLabel)
        .put("instructions", instructions)
        .put("issuer", issuerName)
    printSharedDocument(context, "invoice", invoice.invoiceNumber, data)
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
    manualTransactions: List<ManualTransactionRecord> = emptyList(),
    manualTransactionPayments: List<ManualTransactionPaymentRecord> = emptyList(),
    dashboard: FinancialDashboardRecord?
) {
    val incomeEvents = normalizeIncomeEvents(payments, invoices) { invoice ->
        invoice?.customerNameSnapshot?.takeIf { it.isNotBlank() }
            ?: invoice?.bookingId?.let { id -> bookings.firstOrNull { it.id == id }?.name }
            ?: ""
    } + manualIncomeEvents(manualTransactions, manualTransactionPayments)
    // Sumber pengeluaran sama dengan dashboard: pengeluaran admin + kas manual
    // + utang manual yang belum dibayar (utang tidak mengurangi kas).
    val allExpenses = expenses +
        manualExpenseCash(manualTransactions, manualTransactionPayments) +
        manualUnpaidExpenses(manualTransactions)
    val data = JSONObject()
        .put("startDate", startDate)
        .put("endDate", endDate)
        .put("printedAt", Instant.now().toString())
        .put("payments", rows(incomeEvents.map { event ->
            JSONObject()
                .put("date", event.date)
                .put("amount", event.amount)
                .put("method", event.method)
                .put("invoice", event.invoiceNumber.ifEmpty { event.reference })
                .put("customer", event.customer)
        }))
        .put("expenses", rows(allExpenses.map { expense ->
            JSONObject()
                // Kas keluar dicatat pada tanggal bayar; utang memakai tanggal tagihan.
                .put("date", if (expense.paymentStatus == "unpaid") expense.incurredAt else expenseEventDate(expense))
                .put("amount", expense.amount)
                .put("method", expense.paymentMethod)
                .put("category", expense.category)
                .put("description", expense.description)
                .put("recipient", expense.recipientName ?: "")
                .put("voided", expense.status == "voided")
                .put("unpaid", expense.paymentStatus == "unpaid")
        }))
    dashboard?.let {
        data.put("balances", JSONObject()
            .put("cash", it.cashBalance).put("bank", it.bankBalance).put("qris", it.qrisBalance)
            .put("ewallet", it.ewalletBalance).put("other", it.otherBalance)
            .put("receivable", it.receivableTotal).put("payable", it.payableTotal))
    }
    printSharedDocument(context, "finance", "Laporan Keuangan $startDate sd $endDate", data)
}
