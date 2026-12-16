package com.rajawalimotor.app

import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.URL

internal suspend fun documentContentType(
    context: Context,
    uri: Uri
): String = withContext(Dispatchers.IO) {
    val extension = documentDisplayName(context, uri)
        ?.substringAfterLast('.', "")
        ?.lowercase()
    context.contentResolver.getType(uri)
        ?: extension?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
        ?: "application/octet-stream"
}

internal suspend fun readDocumentBytes(
    context: Context,
    uri: Uri,
    maxBytes: Int,
    unavailableMessage: String,
    emptyMessage: String,
    tooLargeMessage: String
): ByteArray = withContext(Dispatchers.IO) {
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException(unavailableMessage)
    val bytes = input.use { stream ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var totalBytes = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            totalBytes += count
            require(totalBytes <= maxBytes) { tooLargeMessage }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    }
    require(bytes.isNotEmpty()) { emptyMessage }
    bytes
}

internal suspend fun documentDisplayName(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

internal fun safeDocumentFileName(name: String?): String {
    val cleaned = name.orEmpty()
        .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
        .trim()
        .trim('.')
        .take(180)
    return cleaned.ifBlank { "document" }
}

/**
 * Local preview for a freshly picked upload file: images render at 120dp,
 * other files (e.g. PDFs) show their name. Both offer "Hapus pilihan" so
 * the user can clear the selection before submitting.
 */
@Composable
internal fun PickedFilePreview(
    uri: Uri,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mimeType = remember(uri) { context.contentResolver.getType(uri) }
    var fileName by remember(uri) { mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(uri) {
        fileName = documentDisplayName(context, uri)
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (mimeType?.startsWith("image/") == true) {
            AsyncImage(
                model = uri,
                contentDescription = fileName ?: "Pratinjau file terpilih",
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        }
        Text(
            fileName ?: uri.lastPathSegment?.substringAfterLast('/') ?: "File terpilih",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        TextButton(onClick = onClear) { Text("Hapus pilihan") }
    }
}

internal fun documentMimeType(fileName: String): String {
    val extension = fileName.substringAfterLast('.', "").lowercase()
    return extension.takeIf(String::isNotBlank)
        ?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
        ?: "application/octet-stream"
}

internal fun openStorageFileUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (error: ActivityNotFoundException) {
        throw IllegalStateException("Tidak ada aplikasi yang dapat membuka file ini.", error)
    }
}

internal suspend fun writeStorageDocument(
    context: Context,
    bucketId: String,
    objectPath: String,
    destination: Uri
) = withContext(Dispatchers.IO) {
    val bytes = SupabaseBackend.client.storage.from(bucketId).downloadAuthenticated(objectPath)
    val output = context.contentResolver.openOutputStream(destination)
        ?: throw IllegalArgumentException("Tidak dapat menyimpan file ke lokasi yang dipilih.")
    output.use { it.write(bytes) }
}

internal suspend fun writePublicDocument(
    context: Context,
    url: String,
    destination: Uri
) = withContext(Dispatchers.IO) {
    require(Uri.parse(url).scheme.equals("https", ignoreCase = true)) {
        "Tautan file tidak aman."
    }
    val connection = URL(url).openConnection().apply {
        connectTimeout = 15_000
        readTimeout = 30_000
    }
    val output = context.contentResolver.openOutputStream(destination)
        ?: throw IllegalArgumentException("Tidak dapat menyimpan file ke lokasi yang dipilih.")
    output.use { destinationStream ->
        connection.getInputStream().use { sourceStream ->
            sourceStream.copyTo(destinationStream)
        }
    }
}

@Composable
internal fun StoredFileActions(
    fileName: String,
    contentType: String,
    onOpen: suspend () -> String,
    onDownload: suspend (Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by rememberSaveable(fileName) { mutableStateOf(false) }
    var opening by rememberSaveable(fileName) { mutableStateOf(false) }
    var error by rememberSaveable(fileName) { mutableStateOf("") }
    var previewUrl by rememberSaveable(fileName) { mutableStateOf<String?>(null) }
    fun launchOpen() {
        scope.launch {
            opening = true
            error = ""
            try {
                val url = onOpen()
                if (contentType.startsWith("image/")) {
                    previewUrl = url
                } else {
                    openStorageFileUrl(context, url)
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.e("RajawaliMotorFiles", "Could not open stored document.", failure)
                error = failure.toCustomerError()
            } finally {
                opening = false
            }
        }
    }
    val saveFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(contentType)
    ) { destination ->
        if (destination != null) {
            scope.launch {
                downloading = true
                error = ""
                try {
                    onDownload(destination)
                } catch (failure: CancellationException) {
                    throw failure
                } catch (failure: Exception) {
                    Log.e("RajawaliMotorFiles", "Could not download stored document.", failure)
                    error = failure.toCustomerError()
                } finally {
                    downloading = false
                }
            }
        }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = ::launchOpen,
            enabled = !downloading && !opening,
            modifier = Modifier.weight(1f)
        ) {
            Text(if (opening) "Membuka..." else "Buka / lihat", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = { saveFile.launch(safeDocumentFileName(fileName)) },
            enabled = !downloading && !opening,
            modifier = Modifier.weight(1f)
        ) {
            Text(if (downloading) "Menyimpan..." else "Simpan", maxLines = 1)
        }
    }
    if (error.isNotBlank() && BuildConfig.APP_KIND != "admin") {
        Text(error, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error)
    }
    previewUrl?.let { url ->
        StoredImagePreview(
            fileName = fileName,
            url = url,
            onDismiss = { previewUrl = null }
        )
    }
}

@Composable
private fun StoredImagePreview(
    fileName: String,
    url: String,
    onDismiss: () -> Unit
) {
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale <= 1f) Offset.Zero else offset + panChange
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TransparentDialogWindow()
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f).padding(12.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF000000)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        fileName,
                        modifier = Modifier.weight(1f),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = { scale = (scale - 0.25f).coerceAtLeast(1f); if (scale <= 1f) offset = Offset.Zero }) {
                        Text("−", color = Color.White)
                    }
                    Text("${(scale * 100).toInt()}%", color = Color.White, maxLines = 1)
                    TextButton(onClick = { scale = (scale + 0.25f).coerceAtMost(4f) }) {
                        Text("+", color = Color.White)
                    }
                    TextButton(onClick = { scale = 1f; offset = Offset.Zero }) {
                        Text("Reset", color = Color.White)
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Tutup", color = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color.Black)
                        .clipToBounds()
                        .transformable(transformState),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = url,
                        contentDescription = fileName,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }
            }
        }
    }
}
