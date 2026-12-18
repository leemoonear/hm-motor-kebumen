package com.rajawalimotor.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.rajawalimotor.app.designsystem.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

/**
 * "Ambil Foto" button: in-app camera capture as an alternative to the
 * file/gallery picker.
 *
 * The `CAMERA` permission is requested ONLY when the user taps this button
 * (never at startup). If permission is denied (or no camera app is
 * available), a dialog explains the situation and offers the existing
 * gallery/file picker as fallback via [onDenied]. A successful capture is
 * stored into the same [UploadSelections] slot the picker uses (same key),
 * so all existing preview, validation, and upload paths work unchanged —
 * including the already-composed `PickedFilePreview`/avatar preview, which
 * also serves as the retake path (tap "Ambil Foto" again to replace).
 *
 * Captures land in `cacheDir/camera/` and are shared through the app's
 * FileProvider (authority `${applicationId}.fileprovider`, paths limited
 * to `camera/` in `res/xml/file_paths.xml`).
 */
@Composable
internal fun CameraCaptureButton(
    selectionKey: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    label: String = "Ambil Foto",
    onBeforeCapture: () -> Unit = {},
    onDenied: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val selections = LocalUploadSelections.current
    val scope = rememberCoroutineScope()

    // Saveable so a process death while the camera app is foreground still
    // delivers the result to the right slot after recreation.
    var pendingCaptureUri by rememberSaveable(selectionKey) { mutableStateOf<String?>(null) }
    var unavailableMessage by rememberSaveable(selectionKey) { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCaptureUri
        pendingCaptureUri = null
        // The capture is over: release the pending marker that makes
        // MainActivity keep a disk snapshot of the UI state.
        selections.setPendingKey(null)
        if (success && captured != null) {
            val capturedUri = Uri.parse(captured)
            scope.launch {
                // Downscale oversized captures (max dimension 2048) before
                // they enter the normal upload/read path; failures keep
                // the as-captured file.
                val finalUri = downscaleCapturedImage(context, capturedUri)
                selections.set(selectionKey, finalUri.toString())
                if (finalUri != capturedUri) {
                    try {
                        context.contentResolver.delete(capturedUri, null, null)
                    } catch (_: Exception) {
                        // Best-effort cache cleanup only.
                    }
                }
            }
        } else if (captured != null) {
            try {
                context.contentResolver.delete(Uri.parse(captured), null, null)
            } catch (_: Exception) {
                // Best-effort cache cleanup only.
            }
        }
    }

    fun launchCapture() {
        val uri = try {
            createCameraCaptureUri(context)
        } catch (error: Exception) {
            Log.w("CameraCapture", "Could not create camera output file.", error)
            unavailableMessage =
                "Kamera tidak tersedia di perangkat ini. Silakan pilih foto dari galeri/file."
            return
        }
        pendingCaptureUri = uri.toString()
        // Same pending marker as the SAF picker: while the camera is
        // foreground MainActivity's onSaveInstanceState keeps a disk copy
        // of the UI state, so a system kill does not lose the screen.
        selections.setPendingKey(selectionKey)
        try {
            takePictureLauncher.launch(uri)
        } catch (error: Exception) {
            Log.w("CameraCapture", "Could not launch camera app.", error)
            pendingCaptureUri = null
            selections.setPendingKey(null)
            unavailableMessage =
                "Kamera tidak tersedia di perangkat ini. Silakan pilih foto dari galeri/file."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCapture()
        } else {
            unavailableMessage =
                "Izin kamera ditolak. Anda tetap dapat memilih foto dari galeri/file."
        }
    }

    OutlinedButton(
        onClick = {
            // Lets callers record their target slot before capture (used by
            // the per-method QRIS picker, whose upload effect is keyed by a
            // remembered target row).
            onBeforeCapture()
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                launchCapture()
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        enabled = enabled,
        modifier = modifier
    ) {
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    unavailableMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { unavailableMessage = null },
            title = { TransparentDialogWindow(); Text("Kamera tidak dapat digunakan") },
            text = { Text(message) },
            confirmButton = {
                if (onDenied != null) {
                    TextButton(
                        onClick = {
                            unavailableMessage = null
                            onDenied()
                        }
                    ) { Text("Pilih dari berkas/galeri") }
                }
            },
            dismissButton = {
                TextButton(onClick = { unavailableMessage = null }) { Text("Tutup") }
            }
        )
    }
}

internal fun createCameraCaptureUri(context: Context): Uri {
    val directory = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File(directory, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}

/**
 * Downscales an oversized camera JPEG so its largest dimension is at most
 * [maxDimension] (default 2048), applying EXIF rotation, and returns a new
 * cache file URI. Images already within bounds are returned unchanged, as
 * is the original URI on any failure (store-as-captured fallback).
 */
internal suspend fun downscaleCapturedImage(
    context: Context,
    uri: Uri,
    maxDimension: Int = 2048
): Uri = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return@withContext uri
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0 || max(width, height) <= maxDimension) {
            return@withContext uri
        }

        var sampleSize = 1
        while (max(width, height) / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return@withContext uri

        // Apply EXIF rotation so re-encoding does not rotate the photo.
        val rotationDegrees = try {
            resolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }

        var bitmap = decoded
        if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            val rotated = Bitmap.createBitmap(
                decoded, 0, 0, decoded.width, decoded.height, matrix, true
            )
            if (rotated !== decoded) {
                bitmap = rotated
            }
        }
        val largest = max(bitmap.width, bitmap.height)
        if (largest > maxDimension) {
            val scale = maxDimension.toFloat() / largest.toFloat()
            val scaledWidth = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val scaledHeight = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true)
            if (scaled !== bitmap) {
                bitmap = scaled
            }
        }

        val directory = File(context.cacheDir, "camera").apply { mkdirs() }
        val outputFile = File(directory, "capture_${System.currentTimeMillis()}.jpg")
        val outputUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )
        val written = resolver.openOutputStream(outputUri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        } ?: false
        if (bitmap !== decoded) bitmap.recycle()
        decoded.recycle()
        if (written) outputUri else uri
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.w("CameraCapture", "Could not downscale captured image; storing as captured.", error)
        uri
    }
}
