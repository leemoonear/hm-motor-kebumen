package com.rajawalimotor.app

import android.content.Context
import android.net.Uri
import java.util.UUID
import kotlin.time.Duration.Companion.hours
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.storage.upload
import io.ktor.http.ContentType

@Serializable
data class ProfileRecord(
    @SerialName("user_id") val userId: String,
    @SerialName("full_name") val fullName: String,
    val phone: String? = null,
    @SerialName("avatar_path") val avatarPath: String? = null
)

@Serializable
private data class CustomerProfileUpsert(
    @SerialName("user_id") val userId: String,
    @SerialName("full_name") val fullName: String,
    val phone: String?,
    @SerialName("avatar_path") val avatarPath: String?
)

@Serializable
private data class StaffProfileUpsert(
    @SerialName("user_id") val userId: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_path") val avatarPath: String?
)

object ProfileData {
    suspend fun customer(userId: String): ProfileRecord? =
        SupabaseBackend.client.from("customer_profiles").select {
            filter { eq("user_id", userId) }
        }.decodeList<ProfileRecord>().firstOrNull()

    suspend fun staff(userId: String): ProfileRecord? =
        SupabaseBackend.client.from("staff_profiles").select {
            filter { eq("user_id", userId) }
        }.decodeList<ProfileRecord>().firstOrNull()

    suspend fun saveCustomer(profile: ProfileRecord) {
        SupabaseBackend.client.from("customer_profiles").upsert(
            CustomerProfileUpsert(profile.userId, profile.fullName, profile.phone, profile.avatarPath)
        )
    }

    suspend fun saveStaff(profile: ProfileRecord) {
        SupabaseBackend.client.from("staff_profiles").upsert(
            StaffProfileUpsert(profile.userId, profile.fullName, profile.avatarPath)
        )
    }

    suspend fun uploadAvatar(context: Context, userId: String, uri: Uri): String {
        val contentType = documentContentType(context, uri)
        val extension = when (contentType) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> throw IllegalArgumentException("Gunakan foto JPG, PNG, atau WebP.")
        }
        val bytes = readDocumentBytes(
            context,
            uri,
            maxBytes = 2 * 1024 * 1024,
            unavailableMessage = "Foto tidak dapat dibuka.",
            emptyMessage = "Foto kosong.",
            tooLargeMessage = "Ukuran avatar maksimal 2 MB."
        )
        val path = "$userId/${UUID.randomUUID()}.$extension"
        SupabaseBackend.client.storage.from("profile-avatars").upload(path, bytes) {
            upsert = false
            this.contentType = ContentType.parse(contentType)
        }
        return path
    }

    suspend fun signedAvatarUrl(path: String): String =
        SupabaseBackend.client.storage.from("profile-avatars")
            .createSignedUrl(path = path, expiresIn = 1.hours)

    suspend fun deleteAvatar(path: String) {
        SupabaseBackend.client.storage.from("profile-avatars").delete(path)
    }
}
