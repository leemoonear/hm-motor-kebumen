package com.rajawalimotor.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.functions.functions
import io.ktor.http.ContentType
import kotlinx.coroutines.CancellationException
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

fun normalizeWhatsappNumber(value: String): String? {
    val digits = value.filter(Char::isDigit)
    val normalized = when {
        digits.startsWith("00") -> digits.drop(2)
        digits.startsWith("0") -> "62${digits.drop(1)}"
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
    return normalized.takeIf { Regex("^[1-9][0-9]{7,14}$").matches(it) }
}

internal fun retainDocumentPermission(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    } catch (error: SecurityException) {
        Log.w("RajawaliMotorFiles", "Selected document access is temporary; upload will try to read it now.", error)
    } catch (error: IllegalArgumentException) {
        Log.w("RajawaliMotorFiles", "Selected document provider does not allow persistent access; upload will try to read it now.", error)
    }
}

@Serializable
private data class StaffRoleRecord(val role: String)

@Serializable
data class InvoiceDraftItem(
    @SerialName("item_type")
    val itemType: String,
    val description: String,
    val quantity: Double,
    @SerialName("unit_price")
    val unitPrice: Double,
    val category: String? = null,
    val unit: String? = null
)

val EXPENSE_CATEGORIES = listOf(
    "Sparepart", "Perlengkapan Bengkel", "Peralatan", "Perawatan Peralatan",
    "Gaji Karyawan", "Insentif Staf", "Listrik", "Air", "Internet", "Sewa",
    "Transportasi", "Operasional Kendaraan", "Marketing", "Iklan",
    "Administrasi", "Pajak & Retribusi", "Pembayaran Supplier",
    "Perawatan Operasional", "Lainnya"
)

val INCOME_CATEGORIES = listOf(
    "Servis Umum", "Servis Mesin", "Servis AC", "Modifikasi", "Body & Cat",
    "Kelistrikan", "Sparepart", "Aksesori", "Jasa Tenaga Kerja", "Lainnya"
)

data class StaffMemberRecord(val userId: String, val email: String, val role: String)

data class AiAgentSettingsRecord(
    val enabled: Boolean,
    val model: String,
    val endpoint: String,
    val systemPrompt: String,
    val temperature: Double,
    val telegramEnabled: Boolean,
    val telegramAdminBindings: Map<String, String>,
    val providerApiKeyConfigured: Boolean,
    val telegramBotTokenConfigured: Boolean,
    val telegramWebhookSecretConfigured: Boolean
)

@Serializable
data class DailyFinancialSummaryRecord(
    @SerialName("report_date") val reportDate: String,
    @SerialName("income_total") val incomeTotal: Double,
    @SerialName("expense_total") val expenseTotal: Double,
    @SerialName("net_total") val netTotal: Double,
    @SerialName("income_count") val incomeCount: Long,
    @SerialName("expense_count") val expenseCount: Long
)

@Serializable
data class ExpenseRecord(
    val id: String,
    val category: String,
    val description: String,
    val amount: Double,
    @SerialName("payment_method") val paymentMethod: String,
    val reference: String? = null,
    @SerialName("incurred_at") val incurredAt: String,
    @SerialName("transaction_number") val transactionNumber: String? = null,
    @SerialName("supplier_id") val supplierId: String? = null,
    @SerialName("recipient_name") val recipientName: String? = null,
    @SerialName("attachment_path") val attachmentPath: String? = null,
    val status: String? = null,
    @SerialName("payment_status") val paymentStatus: String? = null,
    val notes: String? = null,
    @SerialName("void_reason") val voidReason: String? = null
)

@Serializable
data class FinancialDashboardRecord(
    @SerialName("income_cash") val incomeCash: Double,
    @SerialName("expense_total") val expenseTotal: Double,
    @SerialName("net_total") val netTotal: Double,
    @SerialName("receivable_total") val receivableTotal: Double,
    @SerialName("payable_total") val payableTotal: Double,
    @SerialName("cash_balance") val cashBalance: Double,
    @SerialName("bank_balance") val bankBalance: Double,
    @SerialName("qris_balance") val qrisBalance: Double,
    @SerialName("ewallet_balance") val ewalletBalance: Double,
    @SerialName("other_balance") val otherBalance: Double,
    @SerialName("income_by_method") val incomeByMethod: JsonObject,
    @SerialName("revenue_by_category") val revenueByCategory: JsonObject,
    @SerialName("expense_by_category") val expenseByCategory: JsonObject
)

@Serializable
data class SupplierRecord(
    val id: String,
    val name: String,
    val phone: String? = null
)

@Serializable
data class InventoryItemRecord(
    val id: String,
    val sku: String,
    val name: String,
    val category: String,
    val unit: String,
    @SerialName("stock_on_hand") val stockOnHand: Double,
    @SerialName("reorder_point") val reorderPoint: Double,
    @SerialName("cost_price") val costPrice: Double,
    @SerialName("sale_price") val salePrice: Double,
    @SerialName("supplier_id") val supplierId: String? = null,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class InventoryMovementRecord(
    val id: String,
    @SerialName("inventory_item_id") val inventoryItemId: String,
    @SerialName("movement_type") val movementType: String,
    @SerialName("quantity_delta") val quantityDelta: Double,
    @SerialName("stock_before") val stockBefore: Double,
    @SerialName("stock_after") val stockAfter: Double,
    val reason: String,
    val reference: String? = null,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class PaymentMethodRecord(
    val id: String = "",
    val code: String = "",
    val label: String = "",
    val kind: String = "custom",
    val instructions: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("bank_name") val bankName: String? = null,
    @SerialName("account_number") val accountNumber: String? = null,
    @SerialName("account_name") val accountName: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("is_system") val isSystem: Boolean = false,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class OperationalCountRecord(
    val category: String,
    @SerialName("record_count") val recordCount: Int = 0
)

@Serializable
private data class ExpenseInsert(
    val category: String,
    val description: String,
    val amount: Long,
    @SerialName("payment_method") val paymentMethod: String,
    val reference: String? = null,
    @SerialName("incurred_at") val incurredAt: String,
    @SerialName("supplier_id") val supplierId: String? = null,
    @SerialName("recipient_name") val recipientName: String? = null,
    @SerialName("attachment_path") val attachmentPath: String? = null,
    @SerialName("payment_status") val paymentStatus: String = "paid",
    val notes: String? = null
)

@Serializable
private data class SupplierInsert(val name: String, val phone: String? = null)

@Serializable
private data class InventoryItemInsert(
    val sku: String,
    val name: String,
    val category: String,
    val unit: String,
    @SerialName("reorder_point") val reorderPoint: Double,
    @SerialName("cost_price") val costPrice: Long,
    @SerialName("sale_price") val salePrice: Long,
    @SerialName("supplier_id") val supplierId: String? = null
)

object AdminData {
    suspend fun archivedHistory(): List<ArchivedHistoryRecord> =
        SupabaseBackend.client.postgrest.rpc(
            function = "list_archived_history",
            parameters = buildJsonObject {}
        )
            .decodeList<ArchivedHistoryRecord>()

    suspend fun archiveCompletedHistory() {
        SupabaseBackend.client.postgrest.rpc(
            function = "archive_completed_history",
            parameters = buildJsonObject {}
        )
    }

    suspend fun restoreArchivedHistory() {
        SupabaseBackend.client.postgrest.rpc(
            function = "restore_archived_history",
            parameters = buildJsonObject {}
        )
    }

    suspend fun staffRole(userId: String): String? =
        SupabaseBackend.client.from("staff_roles").select {
            filter { eq("user_id", userId) }
        }.decodeList<StaffRoleRecord>().singleOrNull()?.role

    suspend fun bookings(): List<BookingRecord> =
        SupabaseBackend.client.from("bookings").select()
            .decodeList<BookingRecord>()
            .sortedByDescending(BookingRecord::createdAt)

    suspend fun invoices(): List<InvoiceRecord> =
        SupabaseBackend.client.from("invoices").select()
            .decodeList<InvoiceRecord>()
            .sortedByDescending(InvoiceRecord::createdAt)

    suspend fun invoiceItems(): List<InvoiceItemRecord> =
        SupabaseBackend.client.from("invoice_items").select()
            .decodeList<InvoiceItemRecord>()

    suspend fun invoicePayments(): List<InvoicePaymentRecord> =
        SupabaseBackend.client.from("invoice_payments").select()
            .decodeList<InvoicePaymentRecord>()
            .sortedWith(Comparator { left, right -> right.createdAt.compareTo(left.createdAt) })

    suspend fun dailyFinancialSummary(startDate: String, endDate: String): List<DailyFinancialSummaryRecord> =
        SupabaseBackend.client.postgrest.rpc(
            function = "get_daily_financial_summary",
            parameters = buildJsonObject {
                put("p_start_date", startDate)
                put("p_end_date", endDate)
            }
        ).decodeList<DailyFinancialSummaryRecord>()

    suspend fun paymentProofs(): List<PaymentProofRecord> =
        SupabaseBackend.client.from("payment_proofs").select()
            .decodeList<PaymentProofRecord>()
            .sortedByDescending(PaymentProofRecord::createdAt)

    suspend fun billingProposals(): List<BillingProposalRecord> =
        SupabaseBackend.client.from("billing_proposals").select()
            .decodeList<BillingProposalRecord>()
            .sortedByDescending(BillingProposalRecord::createdAt)

    suspend fun createBillingProposal(
        context: Context,
        adminUserId: String,
        booking: BookingRecord,
        description: String,
        items: List<InvoiceDraftItem>,
        dueAt: String?,
        paymentMethod: String,
        attachmentUri: Uri?
    ) {
        val uploadedPaths = mutableListOf<String>()
        val bucket = SupabaseBackend.client.storage.from("billing-attachments")
        try {
            val attachments = attachmentUri?.let { uri ->
                val fileName = safeDocumentFileName(documentDisplayName(context, uri))
                // Only jpeg/png/pdf are accepted (5 MB bucket limit); the
                // object path must be "<uid>/<uuid>.<ext>" to satisfy the
                // create_billing_proposal_with_attachments RPC contract.
                val contentType = paymentProofContentType(documentContentType(context, uri), fileName)
                val extension = when (contentType) {
                    "image/jpeg" -> "jpg"
                    "image/png" -> "png"
                    "application/pdf" -> "pdf"
                    else -> throw IllegalArgumentException("File lampiran harus berupa JPG, PNG, atau PDF.")
                }
                val bytes = readDocumentBytes(
                    context,
                    uri,
                    maxBytes = 5 * 1024 * 1024,
                    unavailableMessage = "File lampiran tidak dapat dibuka.",
                    emptyMessage = "File lampiran kosong.",
                    tooLargeMessage = "Ukuran file maksimal 5 MB."
                )

                val attachmentId = UUID.randomUUID().toString()
                val path = "$adminUserId/$attachmentId.$extension"
                bucket.upload(path, bytes) {
                    upsert = false
                    this.contentType = ContentType.parse(contentType)
                }
                uploadedPaths += path
                JsonArray(
                    listOf(
                        buildJsonObject {
                            put("path", path)
                            put("file_name", fileName)
                            put("content_type", contentType)
                        }
                    )
                )
            } ?: JsonArray(emptyList())

            SupabaseBackend.client.postgrest.rpc(
                function = "create_billing_proposal_with_attachments",
                parameters = buildJsonObject {
                    put("p_booking_id", booking.id)
                    put("p_description", description.trim())
                    put("p_items", JsonArray(items.map { item ->
                        buildJsonObject {
                            put("item_type", item.itemType)
                            put("description", item.description.trim())
                            put("quantity", item.quantity)
                            put("unit_price", item.unitPrice)
                        }
                    }))
                    put("p_due_at", dueAt?.takeIf(String::isNotBlank)?.let { JsonPrimitive("${it}T23:59:59Z") } ?: JsonNull)
                    put("p_payment_method", paymentMethod)
                    put("p_attachments", attachments)
                }
            )
        } catch (error: CancellationException) {
            uploadedPaths.forEach { path ->
                try {
                    bucket.delete(path)
                } catch (cleanupError: Exception) {
                    error.addSuppressed(cleanupError)
                }
            }
            throw error
        } catch (error: Exception) {
            uploadedPaths.forEach { path ->
                try {
                    bucket.delete(path)
                } catch (cleanupError: Exception) {
                    error.addSuppressed(cleanupError)
                }
            }
            throw error
        }
    }

    suspend fun setBillingProposalPaymentStatus(id: String, decision: String) {
        require(decision in setOf("paid", "unpaid")) { "Pilih status sudah dibayar atau belum dibayar." }
        SupabaseBackend.client.postgrest.rpc(
            function = "admin_set_billing_proposal_payment_status",
            parameters = buildJsonObject {
                put("p_proposal_id", id)
                put("p_decision", decision)
            }
        )
    }

    suspend fun reviewBillingProposalPayment(id: String, decision: String, note: String?) {
        SupabaseBackend.client.postgrest.rpc(
            function = "review_billing_proposal_payment",
            parameters = buildJsonObject {
                put("p_proposal_id", id)
                put("p_decision", decision)
                put("p_reviewer_note", note?.trim()?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
            }
        )
    }

    suspend fun issueInvoiceFromBillingProposal(id: String) {
        SupabaseBackend.client.postgrest.rpc(
            function = "issue_invoice_from_billing_proposal",
            parameters = buildJsonObject { put("p_proposal_id", id) }
        )
    }

    suspend fun signedBillingProposalProofUrl(objectPath: String): String =
        SupabaseBackend.client.storage.from("payment-proofs")
            .createSignedUrl(path = objectPath, expiresIn = 5.minutes)

    suspend fun signedBillingProposalAttachmentUrl(objectPath: String): String =
        SupabaseBackend.client.storage.from("billing-attachments")
            .createSignedUrl(path = objectPath, expiresIn = 5.minutes)

    suspend fun signedPaymentProofUrl(objectPath: String): String =
        SupabaseBackend.client.storage.from("payment-proofs")
            .createSignedUrl(path = objectPath, expiresIn = 5.minutes)

    suspend fun reviewPaymentProof(id: String, decision: String, note: String?) {
        require(decision in setOf("verified", "rejected")) { "Keputusan bukti pembayaran tidak valid." }
        SupabaseBackend.client.postgrest.rpc(
            function = "review_payment_proof",
            parameters = buildJsonObject {
                put("p_proof_id", id)
                put("p_decision", decision)
                put("p_reviewer_note", note?.trim()?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
            }
        )
    }

    suspend fun paymentSettings(): PaymentSettingsRecord =
        SupabaseBackend.client.from("payment_settings").select {
            filter { eq("id", true) }
        }.decodeList<PaymentSettingsRecord>().singleOrNull()
            ?: throw IllegalStateException("Payment settings row is missing.")

    suspend fun updatePaymentSettings(settings: PaymentSettingsRecord) {
        SupabaseBackend.client.from("payment_settings").update({
            set("bank_name", settings.bankName.trim())
            set("bank_account_number", settings.bankAccountNumber.trim())
            set("bank_account_name", settings.bankAccountName.trim())
            set("qris_image_url", settings.qrisImageUrl.trim())
            set("instructions", settings.instructions.trim())
            set("enabled_methods", settings.enabledMethods)
            set("customer_service_whatsapp", settings.customerServiceWhatsapp.filter(Char::isDigit))
            set("updated_at", java.time.Instant.now().toString())
        }) {
            filter { eq("id", true) }
        }

        val saved = paymentSettings()
        if (
            saved.bankName != settings.bankName.trim() ||
            saved.bankAccountNumber != settings.bankAccountNumber.trim() ||
            saved.bankAccountName != settings.bankAccountName.trim() ||
            saved.qrisImageUrl != settings.qrisImageUrl.trim() ||
            saved.instructions != settings.instructions.trim() ||
            saved.enabledMethods != settings.enabledMethods ||
            saved.customerServiceWhatsapp != settings.customerServiceWhatsapp.filter(Char::isDigit)
        ) {
            throw IllegalStateException("Payment settings were not updated. Verify admin access.")
        }
    }

    suspend fun updateCustomerServiceWhatsapp(number: String) {
        require(Regex("^[1-9][0-9]{7,14}$").matches(number)) {
            "Masukkan nomor CS yang benar, misalnya 0812 3456 7890 atau +62 812 3456 7890."
        }
        SupabaseBackend.client.from("payment_settings").update({
            set("customer_service_whatsapp", number)
            set("updated_at", java.time.Instant.now().toString())
        }) {
            filter { eq("id", true) }
        }
        if (paymentSettings().customerServiceWhatsapp != number) {
            throw IllegalStateException("Nomor CS gagal disimpan. Pastikan akun ini memiliki akses admin.")
        }
    }

    suspend fun uploadPaymentQris(context: Context, uri: Uri): String {
        val contentType = documentContentType(context, uri)
        require(contentType in setOf("image/png", "image/jpeg", "image/webp")) {
            "Pilih gambar QRIS berformat PNG, JPG, atau WebP."
        }

        val bytes = readDocumentBytes(
            context,
            uri,
            maxBytes = 5 * 1024 * 1024,
            unavailableMessage = "File QRIS tidak dapat dibuka.",
            emptyMessage = "File QRIS kosong.",
            tooLargeMessage = "Ukuran gambar QRIS maksimal 5 MB."
        )

        SupabaseBackend.client.storage.from("payment-qris").upload("qris/current", bytes) {
            upsert = true
            this.contentType = ContentType.parse(contentType)
        }
        return "${SupabaseBackend.client.storage.from("payment-qris").publicUrl("qris/current")}?v=${Instant.now().toEpochMilli()}"
    }

    suspend fun fetchPaymentMethods(activeOnly: Boolean = false): List<PaymentMethodRecord> {
        val methods = SupabaseBackend.client.from("payment_methods").select()
            .decodeList<PaymentMethodRecord>()
            .sortedBy(PaymentMethodRecord::sortOrder)
        return if (activeOnly) methods.filter(PaymentMethodRecord::isActive) else methods
    }

    suspend fun savePaymentMethod(method: PaymentMethodRecord) {
        require(method.label.isNotBlank()) { "Nama metode pembayaran wajib diisi." }
        require(method.kind in setOf("bank_transfer", "qris", "midtrans", "custom")) {
            "Jenis metode pembayaran tidak valid."
        }
        // instructions/image_url/bank_* are NOT NULL with '' defaults in the
        // payment_methods table, so blanks are sent as empty strings.
        fun String?.jsonText() = JsonPrimitive(this?.trim().orEmpty())
        if (method.id.isBlank()) {
            require(method.code.isNotBlank()) { "Kode metode pembayaran wajib diisi." }
            SupabaseBackend.client.from("payment_methods").insert(
                buildJsonObject {
                    put("code", method.code.trim())
                    put("label", method.label.trim())
                    put("kind", method.kind)
                    put("instructions", method.instructions.jsonText())
                    put("image_url", method.imageUrl.jsonText())
                    put("bank_name", method.bankName.jsonText())
                    put("account_number", method.accountNumber.jsonText())
                    put("account_name", method.accountName.jsonText())
                    put("is_active", method.isActive)
                    put("sort_order", method.sortOrder)
                }
            )
        } else {
            SupabaseBackend.client.from("payment_methods").update({
                set("label", method.label.trim())
                set("kind", method.kind)
                set("instructions", method.instructions.jsonText())
                set("image_url", method.imageUrl.jsonText())
                set("bank_name", method.bankName.jsonText())
                set("account_number", method.accountNumber.jsonText())
                set("account_name", method.accountName.jsonText())
                set("is_active", method.isActive)
                set("sort_order", method.sortOrder)
                set("updated_at", Instant.now().toString())
            }) {
                filter { eq("id", method.id) }
            }
        }
    }

    suspend fun deletePaymentMethod(id: String) {
        SupabaseBackend.client.from("payment_methods").delete {
            filter { eq("id", id) }
        }
    }

    suspend fun deletePaymentQrisImage(imageUrl: String) {
        val marker = "/payment-qris/"
        val markerIndex = imageUrl.indexOf(marker)
        if (markerIndex < 0) return
        val path = Uri.decode(
            imageUrl.substring(markerIndex + marker.length)
                .substringBefore("?")
                .substringBefore("#")
        )
        if (path.isBlank()) return
        SupabaseBackend.client.storage.from("payment-qris").delete(path)
    }

    suspend fun uploadPaymentMethodImage(context: Context, uri: Uri): String {
        val contentType = documentContentType(context, uri)
        require(contentType in setOf("image/png", "image/jpeg", "image/webp")) {
            "Pilih gambar berformat PNG, JPG, atau WebP."
        }
        val extension = when (contentType) {
            "image/png" -> "png"
            "image/jpeg" -> "jpg"
            else -> "webp"
        }
        val bytes = readDocumentBytes(
            context,
            uri,
            maxBytes = 5 * 1024 * 1024,
            unavailableMessage = "File gambar tidak dapat dibuka.",
            emptyMessage = "File gambar kosong.",
            tooLargeMessage = "Ukuran gambar maksimal 5 MB."
        )
        val path = "qris/${UUID.randomUUID()}.$extension"
        SupabaseBackend.client.storage.from("payment-qris").upload(path, bytes) {
            upsert = false
            this.contentType = ContentType.parse(contentType)
        }
        return SupabaseBackend.client.storage.from("payment-qris").publicUrl(path)
    }

    suspend fun previewOperationalCounts(
        dateFrom: String?,
        dateTo: String?,
        status: String?
    ): List<OperationalCountRecord> =
        SupabaseBackend.client.postgrest.rpc(
            function = "preview_operational_counts",
            parameters = buildJsonObject {
                put("p_date_from", dateFrom?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                put("p_date_to", dateTo?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                put("p_status", status?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
            }
        ).decodeList<OperationalCountRecord>()

    suspend fun runDataManagement(
        categories: List<String>,
        dateFrom: String?,
        dateTo: String?,
        status: String?,
        restartSequences: Boolean
    ): String {
        val response = SupabaseBackend.client.functions.invoke(
            "data-management",
            buildJsonObject {
                put("categories", JsonArray(categories.map(::JsonPrimitive)))
                put("date_from", dateFrom?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                put("date_to", dateTo?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                put("status", status?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                put("restart_sequences", restartSequences)
            }
        )
        val result = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        val deleted = result["deleted"]?.jsonObject
            ?.entries?.joinToString(", ") { (category, count) ->
                "$category: ${count.jsonPrimitive.contentOrNull ?: count.toString()}"
            }.orEmpty()
        val storageDeleted = result["storage_deleted"]?.jsonPrimitive?.contentOrNull
            ?: result["storage_deleted"]?.toString().orEmpty()
        val auditId = result["audit_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
        return buildList {
            if (deleted.isNotEmpty()) add("Terhapus — $deleted")
            if (storageDeleted.isNotEmpty()) add("Objek storage terhapus: $storageDeleted")
            if (auditId.isNotEmpty()) add("Audit ID: $auditId")
        }.joinToString("\n").ifBlank { "Reset selesai." }
    }

    suspend fun expenses(): List<ExpenseRecord> =
        SupabaseBackend.client.from("expenses").select()
            .decodeList<ExpenseRecord>()
            .sortedByDescending(ExpenseRecord::incurredAt)

    suspend fun suppliers(): List<SupplierRecord> =
        SupabaseBackend.client.from("suppliers").select()
            .decodeList<SupplierRecord>()
            .sortedBy(SupplierRecord::name)

    suspend fun inventoryItems(): List<InventoryItemRecord> =
        SupabaseBackend.client.from("inventory_items").select()
            .decodeList<InventoryItemRecord>()
            .sortedBy(InventoryItemRecord::name)

    suspend fun inventoryMovements(): List<InventoryMovementRecord> =
        SupabaseBackend.client.from("inventory_movements").select()
            .decodeList<InventoryMovementRecord>()
            .sortedByDescending(InventoryMovementRecord::createdAt)
            .take(50)

    suspend fun createInvoice(
        booking: BookingRecord,
        description: String,
        items: List<InvoiceDraftItem>,
        initialPayment: Double,
        dueAt: String?,
        paymentMethod: String
    ) {
        requireNotNull(booking.customerId) { "Booking ini belum terhubung ke akun pelanggan." }
        SupabaseBackend.client.postgrest.rpc(
            function = "create_invoice",
            parameters = buildJsonObject {
                put("p_booking_id", booking.id)
                put("p_description", description.trim())
                put("p_items", JsonArray(items.map { item ->
                    buildJsonObject {
                        put("item_type", item.itemType)
                        put("description", item.description.trim())
                        put("quantity", item.quantity)
                        put("unit_price", item.unitPrice)
                        if (item.category != null) put("category", item.category) else put("category", JsonNull)
                        if (item.unit != null) put("unit", item.unit) else put("unit", JsonNull)
                    }
                }))
                put("p_due_at", dueAt?.takeIf(String::isNotBlank)?.let { JsonPrimitive("${it}T23:59:59Z") } ?: JsonNull)
                put("p_initial_payment", initialPayment)
                put("p_payment_method", if (initialPayment > 0) JsonPrimitive(paymentMethod) else JsonNull)
                put("p_payment_reference", JsonNull)
            }
        )
    }

    suspend fun recordPayment(
        context: Context,
        adminUserId: String,
        invoiceId: String,
        amount: Long,
        method: String,
        reference: String?,
        receiptUri: Uri?,
        notes: String? = null
    ) {
        val receiptPath = receiptUri?.let { uri ->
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
            val path = paymentReceiptObjectPath(adminUserId, UUID.randomUUID().toString(), contentType)
            SupabaseBackend.client.storage.from("payment-proofs").upload(path, bytes) {
                upsert = false
                this.contentType = ContentType.parse(contentType)
            }
            path
        }
        try {
            SupabaseBackend.client.from("invoice_payments").insert(
                buildJsonObject {
                    put("invoice_id", invoiceId)
                    put("amount", amount)
                    put("payment_method", method)
                    put("status", "paid")
                    put("reference", reference?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                    put("receipt_object_path", receiptPath?.let(::JsonPrimitive) ?: JsonNull)
                    put("notes", notes?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
                }
            )
        } catch (error: CancellationException) {
            receiptPath?.let { path ->
                try {
                    SupabaseBackend.client.storage.from("payment-proofs").delete(path)
                } catch (cleanupError: Exception) {
                    error.addSuppressed(cleanupError)
                }
            }
            throw error
        } catch (error: Exception) {
            receiptPath?.let { path ->
                try {
                    SupabaseBackend.client.storage.from("payment-proofs").delete(path)
                } catch (cleanupError: Exception) {
                    error.addSuppressed(cleanupError)
                }
            }
            throw error
        }
    }

    suspend fun createExpense(
        category: String,
        description: String,
        amount: Long,
        method: String,
        reference: String?,
        incurredAt: String,
        supplierId: String? = null,
        recipientName: String? = null,
        notes: String? = null,
        paymentStatus: String = "paid",
        attachmentPath: String? = null
    ) {
        SupabaseBackend.client.from("expenses").insert(
            ExpenseInsert(
                category.trim(), description.trim(), amount, method, reference, incurredAt,
                supplierId, recipientName?.takeIf(String::isNotBlank), attachmentPath,
                paymentStatus, notes?.takeIf(String::isNotBlank)
            )
        )
    }

    suspend fun uploadExpenseReceipt(context: Context, userId: String, uri: Uri): String {
        val fileName = safeDocumentFileName(documentDisplayName(context, uri))
        val contentType = paymentProofContentType(documentContentType(context, uri), fileName)
        val bytes = readDocumentBytes(
            context, uri,
            maxBytes = PAYMENT_PROOF_MAX_BYTES,
            unavailableMessage = "File bukti pengeluaran tidak dapat dibuka.",
            emptyMessage = "File bukti kosong.",
            tooLargeMessage = "Ukuran file maksimal 5 MB."
        )
        val path = paymentReceiptObjectPath(userId, UUID.randomUUID().toString(), contentType)
        SupabaseBackend.client.storage.from("expense-receipts").upload(path, bytes) {
            upsert = false
            this.contentType = ContentType.parse(contentType)
        }
        return path
    }

    suspend fun getFinancialDashboard(startDate: String, endDate: String): FinancialDashboardRecord =
        SupabaseBackend.client.postgrest.rpc(
            function = "get_financial_dashboard",
            parameters = buildJsonObject {
                put("p_start_date", startDate)
                put("p_end_date", endDate)
            }
        )
            .decodeList<FinancialDashboardRecord>()
            .firstOrNull()
            ?: error("Dashboard keuangan v2 belum tersedia sampai migration keuangan diterapkan.")

    suspend fun voidExpense(expenseId: String, reason: String) {
        SupabaseBackend.client.postgrest.rpc(
            function = "void_expense",
            parameters = buildJsonObject {
                put("p_expense_id", expenseId)
                put("p_reason", reason.trim())
            }
        )
    }

    suspend fun cancelInvoice(invoiceId: String, reason: String) {
        SupabaseBackend.client.postgrest.rpc(
            function = "cancel_invoice",
            parameters = buildJsonObject {
                put("p_invoice_id", invoiceId)
                put("p_reason", reason.trim())
            }
        )
    }

    suspend fun updateInvoiceDraft(
        invoiceId: String,
        description: String,
        items: List<InvoiceDraftItem>,
        dueAt: String?,
        paymentMethod: String?
    ) {
        SupabaseBackend.client.postgrest.rpc(
            function = "update_invoice_draft",
            parameters = buildJsonObject {
                put("p_invoice_id", invoiceId)
                put("p_description", description.trim())
                put("p_items", JsonArray(items.map { item ->
                    buildJsonObject {
                        put("item_type", item.itemType)
                        put("description", item.description.trim())
                        put("quantity", item.quantity)
                        put("unit_price", item.unitPrice)
                        if (item.category != null) put("category", item.category) else put("category", JsonNull)
                        if (item.unit != null) put("unit", item.unit) else put("unit", JsonNull)
                    }
                }))
                put("p_due_at", dueAt?.takeIf(String::isNotBlank)?.let { JsonPrimitive("${it}T23:59:59Z") } ?: JsonNull)
                put("p_payment_method", paymentMethod?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
            }
        )
    }

    suspend fun createSupplier(name: String, phone: String?) {
        SupabaseBackend.client.from("suppliers").insert(
            SupplierInsert(name.trim(), phone?.takeIf(String::isNotBlank))
        )
    }

    suspend fun createInventoryItem(
        sku: String,
        name: String,
        category: String,
        unit: String,
        reorderPoint: Double,
        costPrice: Long,
        salePrice: Long,
        supplierId: String?
    ) {
        SupabaseBackend.client.from("inventory_items").insert(
            InventoryItemInsert(
                sku.trim(),
                name.trim(),
                category.trim(),
                unit.trim(),
                reorderPoint,
                costPrice,
                salePrice,
                supplierId
            )
        )
    }

    suspend fun recordInventoryMovement(
        itemId: String,
        movementType: String,
        quantityDelta: Double,
        reason: String,
        reference: String?
    ) {
        SupabaseBackend.client.postgrest.rpc(
            function = "record_inventory_movement",
            parameters = buildJsonObject {
                put("p_inventory_item_id", itemId)
                put("p_movement_type", movementType)
                put("p_quantity_delta", quantityDelta)
                put("p_reason", reason.trim())
                put("p_reference", reference?.takeIf(String::isNotBlank)?.let(::JsonPrimitive) ?: JsonNull)
            }
        )
    }

    suspend fun updateBookingStatus(id: String, status: String) {
        SupabaseBackend.client.from("bookings").update(
            { set("status", status) }
        ) {
            filter { eq("id", id) }
        }
    }

    suspend fun voidInvoicePayment(id: String) {
        SupabaseBackend.client.postgrest.rpc(
            function = "void_invoice_payment",
            parameters = buildJsonObject { put("p_payment_id", id) }
        )
    }

    suspend fun confirmManualPayment(id: String) {
        SupabaseBackend.client.postgrest.rpc(
            function = "confirm_manual_payment",
            parameters = buildJsonObject { put("p_payment_id", id) }
        )
    }

    suspend fun staffDirectory(): List<StaffMemberRecord> {
        val response = SupabaseBackend.client.functions.invoke(
            "staff-management",
            buildJsonObject { put("action", "list") }
        )
        val staff = Json.parseToJsonElement(response.bodyAsText()).jsonObject["staff"]?.jsonArray
            ?: throw IllegalStateException("Direktori staf tidak tersedia.")
        return staff.map { value ->
            val member = value.jsonObject
            StaffMemberRecord(
                userId = member["user_id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                email = member["email"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                role = member["role"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        }
    }

    suspend fun inviteStaff(email: String, role: String) {
        SupabaseBackend.client.functions.invoke(
            "staff-management",
            buildJsonObject {
                put("action", "invite")
                put("email", email.trim())
                put("role", role)
            }
        )
    }

    suspend fun aiAgentSettings(): AiAgentSettingsRecord {
        val response = SupabaseBackend.client.functions.invoke(
            "ai-agent-config",
            buildJsonObject { put("action", "get") }
        )
        return parseAiAgentSettings(response.bodyAsText())
    }

    suspend fun saveAiAgentSettings(
        settings: AiAgentSettingsRecord,
        secrets: Map<String, String>,
        clearSecrets: Set<String>
    ): AiAgentSettingsRecord {
        val response = SupabaseBackend.client.functions.invoke(
            "ai-agent-config",
            buildJsonObject {
                put("action", "save")
                put("settings", buildJsonObject {
                    put("enabled", settings.enabled)
                    put("model", settings.model)
                    put("endpoint", settings.endpoint)
                    put("systemPrompt", settings.systemPrompt)
                    put("temperature", settings.temperature)
                    put("telegramEnabled", settings.telegramEnabled)
                    put("telegramAdminBindings", buildJsonObject {
                        settings.telegramAdminBindings.forEach { (telegramId, userId) ->
                            put(telegramId, userId)
                        }
                    })
                })
                put("secrets", buildJsonObject {
                    secrets.forEach { (name, value) ->
                        if (value.isNotBlank()) put(name, value)
                    }
                })
                put("clearSecrets", JsonArray(
                    clearSecrets
                        .filter { secrets[it].isNullOrBlank() }
                        .map(::JsonPrimitive)
                ))
            }
        )
        return parseAiAgentSettings(response.bodyAsText())
    }

    suspend fun testAiProvider() {
        SupabaseBackend.client.functions.invoke(
            "ai-agent-config",
            buildJsonObject { put("action", "test-provider") }
        )
    }

    suspend fun configureTelegramWebhook(): String {
        val response = SupabaseBackend.client.functions.invoke(
            "ai-agent-config",
            buildJsonObject { put("action", "set-webhook") }
        )
        val result = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        return result["webhookUrl"]?.jsonPrimitive?.contentOrNull
            ?: throw IllegalStateException("URL webhook Telegram tidak tersedia.")
    }

    private fun parseAiAgentSettings(responseBody: String): AiAgentSettingsRecord {
        val root = Json.parseToJsonElement(responseBody).jsonObject
        val settings = root["settings"]?.jsonObject
            ?: throw IllegalStateException("Pengaturan AI agent tidak tersedia.")
        val configured = root["secretsConfigured"]?.jsonObject
            ?: throw IllegalStateException("Status secret AI agent tidak tersedia.")
        val bindings = settings["telegramAdminBindings"]?.jsonObject
            ?: throw IllegalStateException("Pemetaan Telegram admin tidak valid.")

        return AiAgentSettingsRecord(
            enabled = settings["enabled"]?.jsonPrimitive?.booleanOrNull
                ?: throw IllegalStateException("Status AI agent tidak valid."),
            model = settings["model"]?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("Model AI tidak tersedia."),
            endpoint = settings["endpoint"]?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("Endpoint AI tidak tersedia."),
            systemPrompt = settings["systemPrompt"]?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("Instruksi AI tidak tersedia."),
            temperature = settings["temperature"]?.jsonPrimitive?.doubleOrNull
                ?: throw IllegalStateException("Suhu AI tidak valid."),
            telegramEnabled = settings["telegramEnabled"]?.jsonPrimitive?.booleanOrNull
                ?: throw IllegalStateException("Status Telegram tidak valid."),
            telegramAdminBindings = bindings.mapValues { (_, userId) ->
                userId.jsonPrimitive.contentOrNull
                    ?: throw IllegalStateException("Pemetaan Telegram admin tidak valid.")
            },
            providerApiKeyConfigured = configured["providerApiKey"]?.jsonPrimitive?.booleanOrNull
                ?: throw IllegalStateException("Status API key tidak tersedia."),
            telegramBotTokenConfigured = configured["telegramBotToken"]?.jsonPrimitive?.booleanOrNull
                ?: throw IllegalStateException("Status token Telegram tidak tersedia."),
            telegramWebhookSecretConfigured = configured["telegramWebhookSecret"]?.jsonPrimitive?.booleanOrNull
                ?: throw IllegalStateException("Status secret webhook tidak tersedia.")
        )
    }
}
