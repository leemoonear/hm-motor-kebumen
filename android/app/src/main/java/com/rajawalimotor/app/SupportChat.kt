package com.rajawalimotor.app

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import com.rajawalimotor.app.designsystem.RajawaliTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.BorderStroke
import com.rajawalimotor.app.designsystem.BlueAccent
import com.rajawalimotor.app.designsystem.BrandRed
import com.rajawalimotor.app.designsystem.DeepRed
import com.rajawalimotor.app.designsystem.RajawaliErrorState
import com.rajawalimotor.app.designsystem.Ink
import com.rajawalimotor.app.designsystem.Muted
import com.rajawalimotor.app.designsystem.PaleRed
import com.rajawalimotor.app.designsystem.Panel
import com.rajawalimotor.app.designsystem.PanelSoft

@Serializable
data class SupportConversationRecord(
    val id: String,
    @SerialName("customer_id") val customerId: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("last_message_id") val lastMessageId: Long? = null,
    @SerialName("last_message_sender_id") val lastMessageSenderId: String? = null,
    @SerialName("last_message_at") val lastMessageAt: String
)

@Serializable
data class SupportMessageRecord(
    val id: Long,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    val body: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("deleted_at") val deletedAt: String? = null
)

@Serializable
private data class SupportConversationInsert(
    @SerialName("customer_id") val customerId: String
)

@Serializable
private data class SupportMessageInsert(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    val body: String
)

object SupportChatData {
    suspend fun openOrGetConversation(customerId: String): SupportConversationRecord {
        findConversation(customerId)?.let { return it }
        try {
            SupabaseBackend.client.from("support_conversations")
                .insert(SupportConversationInsert(customerId))
        } catch (error: PostgrestRestException) {
            if (error.code != "23505") throw error
        }
        return findConversation(customerId)
            ?: throw IllegalStateException("Percakapan belum berhasil dibuat. Coba lagi.")
    }

    suspend fun conversations(): List<SupportConversationRecord> =
        SupabaseBackend.client.from("support_conversations").select()
            .decodeList<SupportConversationRecord>()
            .sortedByDescending(SupportConversationRecord::lastMessageAt)

    suspend fun messages(conversationId: String): List<SupportMessageRecord> =
        SupabaseBackend.client.from("support_messages").select {
            filter { eq("conversation_id", conversationId) }
        }.decodeList<SupportMessageRecord>()
            // Soft-deleted rows stay in the table; hide them client-side.
            .filter { it.deletedAt == null }
            .sortedWith(compareBy(SupportMessageRecord::createdAt, SupportMessageRecord::id))

    suspend fun deleteMessage(messageId: Long) {
        SupabaseBackend.client.postgrest.rpc(
            function = "delete_support_message",
            parameters = buildJsonObject { put("p_message_id", messageId) }
        )
    }

    suspend fun restoreMessage(messageId: Long) {
        SupabaseBackend.client.postgrest.rpc(
            function = "restore_support_message",
            parameters = buildJsonObject { put("p_message_id", messageId) }
        )
    }

    suspend fun sendMessage(conversationId: String, senderId: String, body: String) {
        val cleanBody = body.trim()
        require(cleanBody.length in 1..2000) { "Pesan harus berisi 1 sampai 2.000 karakter." }
        SupabaseBackend.client.from("support_messages")
            .insert(SupportMessageInsert(conversationId, senderId, cleanBody))
    }

    private suspend fun findConversation(customerId: String): SupportConversationRecord? =
        SupabaseBackend.client.from("support_conversations").select {
            filter { eq("customer_id", customerId) }
        }.decodeList<SupportConversationRecord>().singleOrNull()
}

@Composable
internal fun CustomerSupportChat(
    customerId: String?,
    onBack: () -> Unit,
    onAccount: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var conversation by remember(customerId) { mutableStateOf<SupportConversationRecord?>(null) }
    var messages by remember(customerId) { mutableStateOf<List<SupportMessageRecord>>(emptyList()) }
    var messageText by rememberSaveable(customerId) { mutableStateOf("") }
    var loading by remember(customerId) { mutableStateOf(customerId != null) }
    var sending by remember { mutableStateOf(false) }
    var error by remember(customerId) { mutableStateOf("") }
    var pendingDelete by remember(customerId) { mutableStateOf<SupportMessageRecord?>(null) }
    var undoMessageId by remember(customerId) { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(undoMessageId) {
        if (undoMessageId != null) {
            delay(30_000)
            undoMessageId = null
        }
    }

    LaunchedEffect(customerId) {
        if (customerId == null) return@LaunchedEffect
        loading = true
        error = ""
        try {
            conversation = SupportChatData.openOrGetConversation(customerId)
            messages = SupportChatData.messages(requireNotNull(conversation).id)
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            Log.e("RajawaliMotorSupportChat", "Could not load customer support conversation.", failure)
            error = failure.toCustomerError()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(conversation?.id) {
        val conversationId = conversation?.id ?: return@LaunchedEffect
        while (true) {
            try {
                messages = SupportChatData.messages(conversationId)
                error = ""
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("RajawaliMotorSupportChat", "Background refresh of customer support messages failed.", failure)
            }
            delay(15_000)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }

    Column(
        Modifier.fillMaxSize().imePadding().padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Kembali") }
            Column {
                Text("CHAT ADMIN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("Bantuan langsung NEW RAJAWALI MOTOR", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (customerId == null) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Masuk untuk chat langsung", fontWeight = FontWeight.Bold)
                    Text("Percakapan langsung dengan admin tersedia setelah masuk agar riwayat pesan tersimpan aman.", color = Muted, fontSize = 13.sp)
                    Button(onClick = onAccount, modifier = Modifier.fillMaxWidth()) {
                        Text("Masuk / buat akun")
                    }
                }
            }
        } else {
            Text("Pesan dibalas admin melalui aplikasi ini. Tidak perlu pindah ke WhatsApp.", color = Muted, fontSize = 12.sp)
            if (loading && messages.isEmpty()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text("Membuka percakapan...", color = Muted, fontSize = 12.sp)
                }
            } else if (conversation == null && error.isNotBlank()) {
                RajawaliErrorState(
                    message = error,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            SupportMessageBubble(
                                text = "Halo! Sampaikan pertanyaan Anda. Admin akan membalas di sini.",
                                mine = false,
                                isStaff = true
                            )
                        }
                    }
                    items(messages, key = SupportMessageRecord::id) { message ->
                        val mine = message.senderId == customerId
                        SupportMessageBubble(
                            message.body,
                            mine = mine,
                            timestamp = formatChatTime(message.createdAt),
                            isStaff = !mine,
                            onLongClick = if (mine) ({ pendingDelete = message }) else null
                        )
                    }
                }
            }
            if (error.isNotBlank() && conversation != null) {
                RajawaliErrorState(
                    message = error,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            undoMessageId?.let { deletedId ->
                ChatUndoBanner(
                    onUndo = {
                        undoMessageId = null
                        val conversationId = conversation?.id
                        scope.launch {
                            try {
                                SupportChatData.restoreMessage(deletedId)
                                if (conversationId != null) {
                                    messages = SupportChatData.messages(conversationId)
                                }
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorSupportChat", "Could not restore deleted message.", failure)
                                error = failure.toCustomerError()
                            }
                        }
                    },
                    onDismiss = { undoMessageId = null }
                )
            }
            pendingDelete?.let { message ->
                ChatDeleteConfirmDialog(
                    onConfirm = {
                        pendingDelete = null
                        messages = messages.filterNot { it.id == message.id }
                        undoMessageId = message.id
                        scope.launch {
                            try {
                                SupportChatData.deleteMessage(message.id)
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorSupportChat", "Could not delete message.", failure)
                                error = failure.toCustomerError()
                                undoMessageId = null
                                val conversationId = conversation?.id
                                if (conversationId != null) {
                                    runCatching { messages = SupportChatData.messages(conversationId) }
                                }
                            }
                        }
                    },
                    onDismiss = { pendingDelete = null }
                )
            }
            if (conversation != null) Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RajawaliTextField(
                    value = messageText,
                    onValueChange = { messageText = it.take(2000) },
                    modifier = Modifier.weight(1f),
                    label = { Text("Tulis pesan ke admin") },
                    maxLines = 3,
                    enabled = !loading && !sending,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                Button(
                    onClick = {
                        val activeConversation = conversation ?: return@Button
                        val body = messageText.trim()
                        if (body.isEmpty() || sending) return@Button
                        sending = true
                        scope.launch {
                            try {
                                SupportChatData.sendMessage(activeConversation.id, customerId, body)
                                messageText = ""
                                messages = SupportChatData.messages(activeConversation.id)
                                error = ""
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorSupportChat", "Could not send customer support message.", failure)
                                error = failure.toCustomerError()
                            } finally {
                                sending = false
                            }
                        }
                    },
                    enabled = conversation != null && !loading && !sending && messageText.isNotBlank(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 15.dp)
                ) {
                    if (sending) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    else Text("Kirim")
                }
            }
        }
    }
}

@Composable
internal fun AdminSupportInbox(
    adminId: String,
    conversations: List<SupportConversationRecord>,
    selectedConversationId: String?,
    messages: List<SupportMessageRecord>,
    messageText: String,
    loading: Boolean,
    sending: Boolean,
    error: String,
    aiBusy: Boolean,
    aiNotice: String,
    onSelectConversation: (String?) -> Unit,
    onMessageTextChange: (String) -> Unit,
    onGenerateDraft: () -> Unit,
    onSendMessage: () -> Unit,
    onMessagesChanged: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<SupportMessageRecord?>(null) }
    var undoMessageId by remember { mutableStateOf<Long?>(null) }
    var optimisticallyDeleted by remember { mutableStateOf<Set<Long>>(emptySet()) }

    LaunchedEffect(undoMessageId) {
        if (undoMessageId != null) {
            delay(30_000)
            undoMessageId = null
        }
    }

    Column(modifier.fillMaxSize().imePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (selectedConversationId == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("CHAT PELANGGAN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Kotak masuk bantuan", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (error.isNotBlank()) Text(error, color = DeepRed, fontSize = 12.sp)
            if (loading && conversations.isEmpty()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (conversations.isEmpty()) {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Text("Belum ada pesan pelanggan.", modifier = Modifier.padding(18.dp), color = Muted)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(conversations, key = SupportConversationRecord::id) { conversation ->
                        val needsReply = conversation.lastMessageSenderId == conversation.customerId
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onSelectConversation(conversation.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = if (needsReply) PaleRed else Panel)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    if (needsReply) "Pesan baru · ${conversation.customerId.take(8)}"
                                    else "Pelanggan · ${conversation.customerId.take(8)}",
                                    color = if (needsReply) DeepRed else Ink,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (conversation.lastMessageId == null) "Percakapan baru"
                                    else "Ketuk untuk melihat dan membalas",
                                    color = Muted,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onSelectConversation(null) }) { Text("Kembali") }
                Column {
                    Text("PERCAKAPAN", color = BrandRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Pelanggan ${conversations.firstOrNull { it.id == selectedConversationId }?.customerId?.take(8).orEmpty()}",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            if (loading && messages.isEmpty()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val visibleMessages = messages.filterNot { it.id in optimisticallyDeleted }
                val listState = rememberLazyListState()
                LaunchedEffect(visibleMessages.size) {
                    if (visibleMessages.isNotEmpty()) listState.scrollToItem(visibleMessages.lastIndex)
                }
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleMessages, key = SupportMessageRecord::id) { message ->
                        SupportMessageBubble(
                            message.body,
                            mine = message.senderId == adminId,
                            timestamp = formatChatTime(message.createdAt),
                            isStaff = message.senderId == adminId,
                            onLongClick = { pendingDelete = message }
                        )
                    }
                }
            }
            undoMessageId?.let { deletedId ->
                ChatUndoBanner(
                    onUndo = {
                        undoMessageId = null
                        optimisticallyDeleted = optimisticallyDeleted - deletedId
                        scope.launch {
                            try {
                                SupportChatData.restoreMessage(deletedId)
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorSupportChat", "Could not restore deleted message.", failure)
                            }
                            onMessagesChanged()
                        }
                    },
                    onDismiss = { undoMessageId = null }
                )
            }
            pendingDelete?.let { message ->
                ChatDeleteConfirmDialog(
                    onConfirm = {
                        pendingDelete = null
                        optimisticallyDeleted = optimisticallyDeleted + message.id
                        undoMessageId = message.id
                        scope.launch {
                            try {
                                SupportChatData.deleteMessage(message.id)
                            } catch (failure: CancellationException) {
                                throw failure
                            } catch (failure: Exception) {
                                Log.e("RajawaliMotorSupportChat", "Could not delete message.", failure)
                                optimisticallyDeleted = optimisticallyDeleted - message.id
                                undoMessageId = null
                            }
                            onMessagesChanged()
                        }
                    },
                    onDismiss = { pendingDelete = null }
                )
            }
            if (error.isNotBlank()) Text(error, color = DeepRed, fontSize = 12.sp)
            if (aiNotice.isNotBlank()) Text(aiNotice, color = Muted, fontSize = 11.sp)
            OutlinedButton(
                onClick = onGenerateDraft,
                enabled = !aiBusy && !sending && messages.lastOrNull()?.senderId ==
                    conversations.firstOrNull { it.id == selectedConversationId }?.customerId,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (aiBusy) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (aiBusy) "Menyusun draf..." else "Buat draf balasan dengan AI")
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RajawaliTextField(
                    value = messageText,
                    onValueChange = onMessageTextChange,
                    modifier = Modifier.weight(1f).heightIn(max = 112.dp),
                    label = { Text("Balas pelanggan") },
                    maxLines = 2,
                    enabled = !sending,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                Button(onClick = onSendMessage, enabled = !sending && messageText.isNotBlank()) {
                    if (sending) CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    else Text("Kirim")
                }
            }
        }
    }
}

private fun formatChatTime(iso: String): String = try {
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("Asia/Jakarta")).format(Instant.parse(iso))
} catch (_: Exception) {
    iso.take(16)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SupportMessageBubble(
    text: String,
    mine: Boolean,
    timestamp: String? = null,
    isStaff: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    // Colour follows the sender's role: staff (admin) blue, customer red.
    // Position still follows mine (own messages on the right).
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = onLongClick
                        )
                    } else {
                        Modifier
                    }
                ),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (mine) 16.dp else 4.dp,
                bottomEnd = if (mine) 4.dp else 16.dp
            ),
            color = if (isStaff) BlueAccent else BrandRed
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 14.sp
                )
                if (timestamp != null) {
                    Text(
                        text = timestamp,
                        modifier = Modifier.align(Alignment.End),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatDeleteConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hapus pesan ini?") },
        text = { Text("Pesan akan dihapus dari percakapan. Anda dapat membatalkannya segera setelah penghapusan.") },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Hapus") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        containerColor = Panel
    )
}

@Composable
private fun ChatUndoBanner(
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = PanelSoft
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Pesan dihapus", modifier = Modifier.weight(1f), fontSize = 13.sp)
            TextButton(onClick = onUndo) { Text("Urungkan") }
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    }
}
