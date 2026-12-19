package com.rajawalimotor.app

import android.content.Context
import android.net.Uri
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.statement.bodyAsText
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.security.SecureRandom
import java.time.format.DateTimeParseException
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

internal const val PAYMENT_PROOF_MAX_BYTES = 5 * 1024 * 1024

internal fun paymentProofContentType(contentType: String, fileName: String): String {
    val normalizedType = contentType.substringBefore(';').trim().lowercase()
    val extensionType = when (fileName.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "pdf" -> "application/pdf"
        else -> null
    }
    val resolvedType = when (normalizedType) {
        "image/jpeg", "image/png", "application/pdf" -> normalizedType
        "", "application/octet-stream" -> extensionType
        else -> null
    }
    require(resolvedType != null) {
        "File bukti harus berupa JPG, PNG, atau PDF."
    }
    return resolvedType
}

private fun paymentProofExtension(contentType: String): String = when (contentType) {
    "image/jpeg" -> "jpg"
    "image/png" -> "png"
    "application/pdf" -> "pdf"
    else -> throw IllegalArgumentException("Jenis file bukti tidak didukung.")
}

internal fun paymentProofObjectPath(customerId: String, proofId: String, contentType: String): String =
    "$customerId/$proofId.${paymentProofExtension(contentType)}"

internal fun paymentReceiptObjectPath(adminId: String, receiptId: String, contentType: String): String =
    "$adminId/$receiptId.${paymentProofExtension(contentType)}"

internal fun billingProposalProofObjectPath(
    customerId: String,
    proposalId: String,
    proofId: String,
    contentType: String
): String = "$customerId/$proposalId/$proofId.${paymentProofExtension(contentType)}"

@Serializable
data class BookingDraft(
    val name: String = "",
    val phone: String = "",
    @SerialName("vehicle_type") val vehicleType: String = "",
    val brand: String = "",
    val model: String = "",
    val plate: String = "",
    val year: String? = null,
    val service: String = "",
    val complaint: String = "",
    val date: String = "",
    val time: String = "",
    val status: String = "Menunggu konfirmasi",
    @SerialName("customer_id") val customerId: String? = null
)

@Serializable
data class BookingInsert(
    val id: String,
    val name: String,
    val phone: String,
    @SerialName("vehicle_type") val vehicleType: String,
    val brand: String,
    val model: String,
    val plate: String,
    val year: String? = null,
    val service: String,
    val complaint: String,
    val date: String,
    val time: String,
    val status: String,
    @SerialName("customer_id") val customerId: String? = null
)

@Serializable
data class BookingRecord(
    val id: String,
    val name: String,
    val phone: String,
    @SerialName("vehicle_type") val vehicleType: String,
    val brand: String,
    val model: String,
    val plate: String,
    val year: String? = null,
    val service: String,
    val complaint: String,
    val date: String,
    val time: String,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("customer_id") val customerId: String? = null,
    @SerialName("booking_code") val bookingCode: String? = null
)

// Customer-facing code RJW-001... (server booking_code_seq); historical
// bookings without the column fall back to the internal id.
internal fun BookingRecord.displayCode(): String = bookingCode?.takeIf { it.isNotBlank() } ?: id
internal fun BookingStatusResult.displayCode(): String = bookingCode?.takeIf { it.isNotBlank() } ?: id

@Serializable
data class BookingStatusResult(
    val id: String,
    val brand: String,
    val model: String,
    val status: String,
    @SerialName("booking_date") val bookingDate: String,
    @SerialName("booking_time") val bookingTime: String,
    @SerialName("booking_code") val bookingCode: String? = null
)

@Serializable
data class InvoiceRecord(
    val id: String,
    @SerialName("invoice_number") val invoiceNumber: String,
    val description: String = "",
    val amount: Double,
    @SerialName("deposit_amount") val depositAmount: Double,
    @SerialName("booking_id") val bookingId: String? = null,
    @SerialName("payment_status") val paymentStatus: String,
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("snap_redirect_url") val snapRedirectUrl: String? = null,
    @SerialName("payment_method") val paymentMethod: String = "all",
    @SerialName("created_at") val createdAt: String,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("customer_name_snapshot") val customerNameSnapshot: String? = null,
    @SerialName("customer_phone_snapshot") val customerPhoneSnapshot: String? = null,
    @SerialName("customer_address_snapshot") val customerAddressSnapshot: String? = null,
    @SerialName("vehicle_brand_snapshot") val vehicleBrandSnapshot: String? = null,
    @SerialName("vehicle_model_snapshot") val vehicleModelSnapshot: String? = null,
    @SerialName("vehicle_plate_snapshot") val vehiclePlateSnapshot: String? = null,
    @SerialName("cancelled_at") val cancelledAt: String? = null,
    @SerialName("cancellation_reason") val cancellationReason: String? = null
)

@Serializable
data class InvoiceItemRecord(
    val id: String,
    @SerialName("invoice_id") val invoiceId: String,
    @SerialName("item_type") val itemType: String,
    val description: String,
    val quantity: Double,
    @SerialName("unit_price") val unitPrice: Double,
    @SerialName("line_total") val lineTotal: Double,
    val category: String? = null,
    val unit: String? = null
)

@Serializable
data class InvoicePaymentRecord(
    val id: String,
    @SerialName("invoice_id") val invoiceId: String,
    val amount: Double,
    @SerialName("payment_method") val paymentMethod: String,
    val status: String,
    val reference: String? = null,
    val provider: String? = null,
    @SerialName("receipt_object_path") val receiptObjectPath: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("transaction_number") val transactionNumber: String? = null,
    @SerialName("paid_at") val paidAt: String? = null,
    val notes: String? = null
)

@Serializable
data class PaymentProofRecord(
    val id: String,
    @SerialName("invoice_id") val invoiceId: String,
    @SerialName("customer_id") val customerId: String,
    @SerialName("object_path") val objectPath: String,
    val amount: Double,
    @SerialName("payment_method") val paymentMethod: String,
    @SerialName("transaction_at") val transactionAt: String,
    val status: String,
    @SerialName("customer_note") val customerNote: String? = null,
    @SerialName("reviewer_note") val reviewerNote: String? = null,
    @SerialName("created_at") val createdAt: String
)

// Instruksi pembayaran KHUSUS satu transaksi (invoice/penawaran/manual).
// Metode pembayaran umum di beranda tidak dipakai sebagai pengganti.
@Serializable
data class PaymentInstructionRecord(
    val id: String,
    @SerialName("invoice_id") val invoiceId: String? = null,
    @SerialName("proposal_id") val proposalId: String? = null,
    @SerialName("manual_transaction_id") val manualTransactionId: String? = null,
    val method: String,
    @SerialName("provider_name") val providerName: String? = null,
    @SerialName("account_number") val accountNumber: String? = null,
    @SerialName("account_name") val accountName: String? = null,
    val amount: Double? = null,
    val notes: String? = null,
    @SerialName("attachment_path") val attachmentPath: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("updated_at") val updatedAt: String = ""
) {
    val methodLabel: String
        get() = when (method) {
            "bank_transfer" -> "Transfer bank"
            "qris" -> "QRIS"
            "e_wallet" -> "E-wallet"
            "cash" -> "Tunai"
            "midtrans" -> "Pembayaran online"
            else -> providerName ?: method
        }
}

@Serializable
data class ArchivedHistoryRecord(
    @SerialName("record_type") val recordType: String,
    @SerialName("record_id") val recordId: String
) {
    val key: String get() = "$recordType:$recordId"
}

internal fun isPaymentProofLinkedToLedger(
    proof: PaymentProofRecord,
    payments: List<InvoicePaymentRecord>
): Boolean = payments.any {
    it.invoiceId == proof.invoiceId && it.reference == "payment-proof:${proof.id}"
}

@Serializable
data class BillingProposalAttachment(
    val path: String,
    @SerialName("file_name") val fileName: String,
    @SerialName("content_type") val contentType: String
)

@Serializable
data class BillingProposalRecord(
    val id: String,
    @SerialName("booking_id") val bookingId: String,
    @SerialName("customer_id") val customerId: String,
    val description: String,
    val items: List<InvoiceDraftItem>,
    val amount: Double,
    @SerialName("due_at") val dueAt: String? = null,
    @SerialName("payment_method") val paymentMethod: String,
    @SerialName("payment_instructions") val paymentInstructions: String = "",
    @SerialName("qris_image_url") val qrisImageUrl: String = "",
    val status: String,
    @SerialName("customer_payment_status") val customerPaymentStatus: String,
    @SerialName("payment_status") val paymentStatus: String,
    @SerialName("payment_amount") val paymentAmount: Double = 0.0,
    @SerialName("proof_object_path") val proofObjectPath: String? = null,
    val attachments: List<BillingProposalAttachment> = emptyList(),
    @SerialName("admin_payment_status") val adminPaymentStatus: String = "unconfirmed",
    @SerialName("transaction_at") val transactionAt: String? = null,
    @SerialName("customer_note") val customerNote: String? = null,
    @SerialName("reviewer_note") val reviewerNote: String? = null,
    @SerialName("invoice_id") val invoiceId: String? = null,
    @SerialName("created_at") val createdAt: String
)

data class ChatTurn(val role: String, val content: String, val source: String? = null)


@Serializable
data class PaymentSettingsRecord(
    val id: Boolean = true,
    @SerialName("bank_name") val bankName: String = "",
    @SerialName("bank_account_number") val bankAccountNumber: String = "",
    @SerialName("bank_account_name") val bankAccountName: String = "",
    @SerialName("qris_image_url") val qrisImageUrl: String = "",
    val instructions: String = "",
    @SerialName("enabled_methods") val enabledMethods: List<String> = emptyList(),
    @SerialName("customer_service_whatsapp") val customerServiceWhatsapp: String = "6281213429736",
    @SerialName("updated_at") val updatedAt: String = ""
)

enum class InvoicePaymentMethod(val id: String, val label: String) {
    ALL("all", "Semua metode pembayaran"),
    BANK_TRANSFER("bank_transfer", "Transfer bank / Virtual Account"),
    QRIS("qris", "QRIS"),
    E_WALLET("e_wallet", "E-wallet"),
    CREDIT_CARD("credit_card", "Kartu kredit")
}

object CustomerData {
    private val random = SecureRandom()

    suspend fun archivedHistory(): List<ArchivedHistoryRecord> =
        SupabaseBackend.client.postgrest.rpc(
            function = "list_archived_history",
            parameters = buildJsonObject {}
        )
            .decodeList<ArchivedHistoryRecord>()

    // Internal bookings.id PK only; the customer-facing RJW-001 code is
    // generated server-side (booking_code_seq) — see fetchBookingCode.
    fun newBookingId(): String {
        val suffix = ByteArray(8).also { random.nextBytes(it) }
            .joinToString("") { "%02X".format(it) }
        val year = Calendar.getInstance().get(Calendar.YEAR)
        return "RJW-$year-$suffix"
    }

    suspend fun createBooking(id: String, booking: BookingDraft) {
        SupabaseBackend.client.from("bookings").insert(
            BookingInsert(
                id = id,
                name = booking.name.trim(),
                phone = booking.phone.trim(),
                vehicleType = booking.vehicleType,
                brand = booking.brand.trim(),
                model = booking.model.trim(),
                plate = booking.plate.trim().uppercase(),
                year = booking.year?.takeIf(String::isNotBlank),
                service = booking.service,
                complaint = booking.complaint.trim(),
                date = booking.date,
                time = "${booking.time}:00",
                status = booking.status,
                customerId = booking.customerId
            )
        )
    }

    suspend fun fetchBookingCode(id: String): String? = try {
        SupabaseBackend.client.postgrest.rpc(
            function = "search_booking",
            parameters = buildJsonObject { put("p_query", id) }
        ).decodeList<BookingStatusResult>().firstOrNull()?.bookingCode
    } catch (_: Exception) {
        null
    }

    suspend fun bookingsFor(customerId: String): List<BookingRecord> =
        SupabaseBackend.client.from("bookings").select {
            filter { eq("customer_id", customerId) }
        }.decodeList<BookingRecord>().sortedByDescending(BookingRecord::createdAt)

    suspend fun invoicesFor(customerId: String): List<InvoiceRecord> =
        SupabaseBackend.client.from("invoices").select {
            filter { eq("customer_id", customerId) }
        }.decodeList<InvoiceRecord>().sortedByDescending(InvoiceRecord::createdAt)

    suspend fun billingProposalsFor(customerId: String): List<BillingProposalRecord> =
        SupabaseBackend.client.from("billing_proposals").select {
            filter { eq("customer_id", customerId) }
        }.decodeList<BillingProposalRecord>().sortedByDescending(BillingProposalRecord::createdAt)

    suspend fun respondToBillingProposal(proposalId: String, decision: String) {
        require(decision in setOf("accepted", "declined")) { "Pilihan konfirmasi tidak valid." }
        SupabaseBackend.client.postgrest.rpc(
            function = "respond_to_billing_proposal",
            parameters = buildJsonObject {
                put("p_proposal_id", proposalId)
                put("p_decision", decision)
            }
        )
    }

    suspend fun confirmBillingProposalUnpaid(proposalId: String) {
        SupabaseBackend.client.postgrest.rpc(
            function = "confirm_billing_proposal_unpaid",
            parameters = buildJsonObject { put("p_proposal_id", proposalId) }
        )
    }

    suspend fun signedBillingProposalAttachmentUrl(objectPath: String): String =
        SupabaseBackend.client.storage.from("billing-attachments")
            .createSignedUrl(path = objectPath, expiresIn = 5.minutes)

    suspend fun signedInvoicePaymentReceiptUrl(objectPath: String): String =
        SupabaseBackend.client.storage.from("payment-proofs")
            .createSignedUrl(path = objectPath, expiresIn = 5.minutes)

    suspend fun signedPaymentProofUrl(objectPath: String): String =
        SupabaseBackend.client.storage.from("payment-proofs")
            .createSignedUrl(path = objectPath, expiresIn = 5.minutes)

    suspend fun invoiceItems(): List<InvoiceItemRecord> =
        SupabaseBackend.client.from("invoice_items").select()
            .decodeList<InvoiceItemRecord>()

    suspend fun invoicePayments(): List<InvoicePaymentRecord> =
        SupabaseBackend.client.from("invoice_payments").select()
            .decodeList<InvoicePaymentRecord>()
            .sortedByDescending(InvoicePaymentRecord::createdAt)

    suspend fun paymentProofs(): List<PaymentProofRecord> =
        SupabaseBackend.client.from("payment_proofs").select()
            .decodeList<PaymentProofRecord>()
            .sortedByDescending(PaymentProofRecord::createdAt)

    suspend fun paymentInstructions(): List<PaymentInstructionRecord> =
        SupabaseBackend.client.from("payment_instructions").select {
            filter { eq("is_active", true) }
        }.decodeList<PaymentInstructionRecord>()

    suspend fun signedPaymentInstructionAttachmentUrl(objectPath: String): String =
        SupabaseBackend.client.storage.from("payment-instruction-attachments")
            .createSignedUrl(path = objectPath, expiresIn = 5.minutes)

    suspend fun submitPaymentProof(
        context: Context,
        customerId: String,
        invoiceId: String,
        amount: Double,
        method: String,
        uri: Uri,
        transactionDate: String,
        customerNote: String
    ) {
        require(amount > 0 && amount == amount.toLong().toDouble()) { "Nominal pembayaran tidak valid." }
        require(method in setOf("bank_transfer", "qris")) { "Pilih metode transfer bank atau QRIS." }
        val date = try {
            LocalDate.parse(transactionDate)
        } catch (_: DateTimeParseException) {
            throw IllegalArgumentException("Tanggal transaksi tidak valid. Pilih tanggal transaksi.")
        }
        require(!date.isAfter(LocalDate.now(ZoneId.systemDefault()))) { "Tanggal transaksi tidak boleh di masa depan." }

        val fileName = safeDocumentFileName(documentDisplayName(context, uri))
        val contentType = paymentProofContentType(documentContentType(context, uri), fileName)
        val bytes = readDocumentBytes(
            context,
            uri,
            maxBytes = PAYMENT_PROOF_MAX_BYTES,
            unavailableMessage = "File bukti tidak dapat dibuka.",
            emptyMessage = "File bukti kosong.",
            tooLargeMessage = "Ukuran file maksimal 5 MB."
        )

        val proofId = UUID.randomUUID().toString()
        val objectPath = paymentProofObjectPath(customerId, proofId, contentType)
        val transactionAt = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toString()
        val bucket = SupabaseBackend.client.storage.from("payment-proofs")
        bucket.upload(objectPath, bytes) {
            upsert = false
            this.contentType = ContentType.parse(contentType)
        }
        try {
            SupabaseBackend.client.postgrest.rpc(
                function = "submit_payment_proof",
                parameters = buildJsonObject {
                    put("p_proof_id", proofId)
                    put("p_invoice_id", invoiceId)
                    put("p_object_path", objectPath)
                    put("p_amount", amount.toLong())
                    put("p_payment_method", method)
                    put("p_transaction_at", transactionAt)
                    put("p_customer_note", customerNote.trim().takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                }
            )
        } catch (error: CancellationException) {
            try {
                bucket.delete(objectPath)
            } catch (cleanupError: Exception) {
                error.addSuppressed(cleanupError)
            }
            throw error
        } catch (error: Exception) {
            try {
                bucket.delete(objectPath)
            } catch (cleanupError: Exception) {
                error.addSuppressed(cleanupError)
            }
            throw error
        }
    }

    suspend fun submitBillingProposalProof(
        context: Context,
        customerId: String,
        proposalId: String,
        amount: Double,
        uri: Uri,
        transactionDate: String,
        customerNote: String
    ) {
        require(amount > 0 && amount == amount.toLong().toDouble()) { "Nominal pembayaran tidak valid." }
        val date = try {
            LocalDate.parse(transactionDate)
        } catch (_: DateTimeParseException) {
            throw IllegalArgumentException("Tanggal transaksi tidak valid. Pilih tanggal transaksi.")
        }
        require(!date.isAfter(LocalDate.now(ZoneId.systemDefault()))) { "Tanggal transaksi tidak boleh di masa depan." }

        val fileName = safeDocumentFileName(documentDisplayName(context, uri))
        val contentType = paymentProofContentType(documentContentType(context, uri), fileName)
        val bytes = readDocumentBytes(
            context,
            uri,
            maxBytes = PAYMENT_PROOF_MAX_BYTES,
            unavailableMessage = "File bukti tidak dapat dibuka.",
            emptyMessage = "File bukti kosong.",
            tooLargeMessage = "Ukuran file maksimal 5 MB."
        )

        val proofFileId = UUID.randomUUID().toString()
        val objectPath = billingProposalProofObjectPath(customerId, proposalId, proofFileId, contentType)
        val bucket = SupabaseBackend.client.storage.from("payment-proofs")
        bucket.upload(objectPath, bytes) {
            upsert = false
            this.contentType = ContentType.parse(contentType)
        }
        try {
            SupabaseBackend.client.postgrest.rpc(
                function = "submit_billing_proposal_proof",
                parameters = buildJsonObject {
                    put("p_proposal_id", proposalId)
                    put("p_object_path", objectPath)
                    put("p_amount", amount.toLong())
                    put("p_transaction_at", date.atStartOfDay(ZoneId.systemDefault()).toInstant().toString())
                    put("p_customer_note", customerNote.trim().takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                }
            )
        } catch (error: CancellationException) {
            try {
                bucket.delete(objectPath)
            } catch (cleanupError: Exception) {
                error.addSuppressed(cleanupError)
            }
            throw error
        } catch (error: Exception) {
            try {
                bucket.delete(objectPath)
            } catch (cleanupError: Exception) {
                error.addSuppressed(cleanupError)
            }
            throw error
        }
    }

    suspend fun paymentSettings(): PaymentSettingsRecord? =
        SupabaseBackend.client.from("payment_settings").select {
            filter { eq("id", true) }
        }.decodeList<PaymentSettingsRecord>().singleOrNull()

    suspend fun findBooking(code: String): BookingStatusResult? =
        SupabaseBackend.client.postgrest.rpc(
            function = "search_booking",
            parameters = buildJsonObject { put("p_query", code.trim().uppercase()) }
        ).decodeList<BookingStatusResult>().firstOrNull()

    suspend fun findBookingByContact(phone: String, plate: String): BookingStatusResult? =
        SupabaseBackend.client.postgrest.rpc(
            function = "search_booking_by_contact",
            parameters = buildJsonObject {
                put("p_phone", phone.trim())
                put("p_plate", plate.trim().uppercase())
            }
        ).decodeList<BookingStatusResult>().firstOrNull()

    suspend fun createPaymentCheckout(invoiceId: String): String {
        val response = SupabaseBackend.client.functions.invoke(
            "payment-create",
            buildJsonObject {
                put("invoice_id", invoiceId)
                put("payment_method", "all")
            }
        )
        val payload = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        return payload["redirect_url"]?.jsonPrimitive?.content?.takeIf(String::isNotBlank)
            ?: throw IllegalStateException("Tautan pembayaran online tidak tersedia.")
    }

    suspend fun submitManualPayment(invoiceId: String, amount: Double, method: String) {
        require(amount > 0 && amount == amount.toLong().toDouble()) { "Nominal pembayaran tidak valid." }
        SupabaseBackend.client.postgrest.rpc(
            function = "submit_manual_payment",
            parameters = buildJsonObject {
                put("p_invoice_id", invoiceId)
                put("p_amount", amount.toLong())
                put("p_payment_method", method)
            }
        )
    }

}

fun Throwable.toCustomerError(): String = when (this) {
    is PostgrestRestException -> if (code == "23505") {
        "Slot ini baru saja terisi. Pilih tanggal atau jam yang lain."
    } else {
        sanitizeUserError(message) ?: "Data belum bisa dimuat. Periksa koneksi lalu coba lagi."
    }
    is RestException -> when {
        description?.contains("Requested function was not found", ignoreCase = true) == true ->
            "Fitur ini belum tersedia di server. Perbarui aplikasi atau hubungi admin."
        else -> sanitizeUserError(description) ?: "Terjadi kendala saat memproses permintaan. Coba lagi."
    }
    is HttpRequestException, is HttpRequestTimeoutException ->
        "Koneksi ke layanan gagal. Periksa jaringan lalu coba lagi."
    is SerializationException -> "Data dari layanan tidak dapat dibaca. Coba lagi nanti."
    is IllegalArgumentException -> sanitizeUserError(message) ?: "Data yang dimasukkan tidak valid."
    is CancellationException -> throw this
    else -> sanitizeUserError(message) ?: "Terjadi kesalahan. Coba lagi nanti."
}

private fun sanitizeUserError(value: String?): String? {
    val clean = value?.trim()?.take(180)?.trim()
    if (clean.isNullOrBlank()) return null
    val withoutUrls = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
        .replace(clean, "[tautan]")
        .trim()
    if (withoutUrls.contains("[tautan]")) {
        return "Permintaan tidak dapat diproses. Periksa koneksi atau login ulang."
    }
    return withoutUrls
        .replace(Regex("""(?i)(invalid|expired|unauthorized|forbidden|jwt|token)"""), "tidak valid")
        .take(180)
}
