package com.rajawalimotor.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        // Normalize first: decode (HEIC included on modern Android),
        // downscale to max 1024px and re-encode JPEG. Phone photos are
        // routinely >2 MB and were previously rejected outright.
        val compressed = compressAvatarToJpeg(context, uri)
        val bytes: ByteArray
        val contentType: String
        val extension: String
        if (compressed != null) {
            bytes = compressed
            contentType = "image/jpeg"
            extension = "jpg"
        } else {
            contentType = documentContentType(context, uri)
            extension = when (contentType) {
                "image/jpeg" -> "jpg"
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> throw IllegalArgumentException("Gunakan foto JPG, PNG, WebP, atau HEIC.")
            }
            bytes = readDocumentBytes(
                context,
                uri,
                maxBytes = 2 * 1024 * 1024,
                unavailableMessage = "Foto tidak dapat dibuka.",
                emptyMessage = "Foto kosong.",
                tooLargeMessage = "Ukuran avatar maksimal 2 MB."
            )
        }
        val path = "$userId/${UUID.randomUUID()}.$extension"
        SupabaseBackend.client.storage.from("profile-avatars").upload(path, bytes) {
            upsert = false
            this.contentType = ContentType.parse(contentType)
        }
        return path
    }

    private suspend fun compressAvatarToJpeg(context: Context, uri: Uri): ByteArray? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                var sample = 1
                while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                var decoded: Bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, opts)
                } ?: return@withContext null
                val rotation = try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                } catch (_: Exception) {
                    0f
                }
                if (rotation != 0f) {
                    val matrix = Matrix().apply { postRotate(rotation) }
                    val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                    if (rotated !== decoded) {
                        decoded.recycle()
                        decoded = rotated
                    }
                }
                val maxDim = 1024
                val longest = maxOf(decoded.width, decoded.height)
                val scaled = if (longest > maxDim) {
                    val scale = maxDim.toFloat() / longest.toFloat()
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    decoded
                }
                try {
                    ByteArrayOutputStream().use { out ->
                        if (!scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)) return@withContext null
                        out.toByteArray().takeIf { it.isNotEmpty() }
                    }
                } finally {
                    if (scaled !== decoded) scaled.recycle()
                    decoded.recycle()
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun signedAvatarUrl(path: String): String =
        SupabaseBackend.client.storage.from("profile-avatars")
            .createSignedUrl(path = path, expiresIn = 1.hours)

    suspend fun deleteAvatar(path: String) {
        SupabaseBackend.client.storage.from("profile-avatars").delete(path)
    }
}
