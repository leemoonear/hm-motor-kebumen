package com.rajawalimotor.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.rajawalimotor.app.designsystem.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val PUSH_PREFS_NAME = "push_registration"
private const val PENDING_TOKEN_KEY = "pending_token"
private const val PERMISSION_ASKED_KEY = "notification_permission_asked"

/**
 * Tab-level deep link for push notification taps.
 *
 * [MainActivity] forwards the `route` / `entity_id` extras (cold start and
 * `onNewIntent`) into this singleton StateFlow, which keeps the value until
 * a customer/admin root observes and consumes it — so a cold-start tap that
 * lands before composition is not lost. The customer root maps routes to
 * its tabs (chat -> Chat, booking/status -> Riwayat, payment -> Akun
 * pembayaran) and the admin root maps them to its pager tabs (chat ->
 * Chat, payment -> Keuangan, booking/status -> Booking). `entity_id` is
 * carried for future detail-level deep links; navigation is tab-level for
 * now.
 */
object PushNavigation {
    data class Destination(val route: String?, val entityId: String?)

    private val _destination = MutableStateFlow<Destination?>(null)
    val destination: StateFlow<Destination?> = _destination.asStateFlow()

    fun emit(route: String?, entityId: String?) {
        _destination.value = Destination(route, entityId)
    }

    fun clear() {
        _destination.value = null
    }
}

/** Normalizes a push `route` payload value to a small set of kinds. */
internal fun normalizedPushRoute(route: String?): String = when (route?.trim()?.lowercase()) {
    "chat", "support", "support_chat", "message", "messages" -> "chat"
    "payment", "invoice", "billing", "billing_proposal", "proposal" -> "payment"
    "status", "booking_status" -> "status"
    "booking" -> "booking"
    "info", "announcement" -> "info"
    else -> "info"
}

/**
 * FCM push support (best effort until the owner supplies per-flavor
 * `google-services.json` files; every Firebase call here is guarded so the
 * app runs normally without Firebase configuration).
 *
 * Tokens are registered to the Supabase `device_tokens` table through the
 * existing authenticated Supabase client (which attaches the signed-in
 * user's JWT). Registration is best-effort: failures keep the token as
 * "pending" in SharedPreferences and it is flushed again after login.
 */
object PushNotifications {
    const val EXTRA_ROUTE = "route"
    const val EXTRA_ENTITY_ID = "entity_id"

    private val channels = listOf(
        ChannelSpec("booking", "Booking", "Perubahan dan status booking", NotificationManager.IMPORTANCE_DEFAULT),
        ChannelSpec("payment", "Pembayaran", "Status pembayaran dan tagihan", NotificationManager.IMPORTANCE_DEFAULT),
        ChannelSpec("chat", "Chat", "Pesan chat dukungan", NotificationManager.IMPORTANCE_HIGH),
        ChannelSpec("status", "Status", "Status layanan dan booking", NotificationManager.IMPORTANCE_DEFAULT),
        ChannelSpec("info", "Info", "Informasi umum", NotificationManager.IMPORTANCE_DEFAULT)
    )

    private data class ChannelSpec(
        val id: String,
        val name: String,
        val description: String,
        val importance: Int
    )

    @Serializable
    private data class DeviceTokenRecord(
        @SerialName("user_id") val userId: String,
        val token: String,
        // No default values: supabase-kt's Json omits defaults, and
        // app_kind has no DB default (NOT NULL) so an omitted field made
        // every registration fail with 400.
        val platform: String,
        @SerialName("app_kind") val appKind: String
    )

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            channels.forEach { spec ->
                val channel = NotificationChannel(spec.id, spec.name, spec.importance).apply {
                    description = spec.description
                }
                manager.createNotificationChannel(channel)
            }
        } catch (error: Exception) {
            Log.w("PushNotifications", "Could not create notification channels.", error)
        }
    }

    fun channelIdForRoute(route: String?): String = when (normalizedPushRoute(route)) {
        "chat" -> "chat"
        "payment" -> "payment"
        "booking" -> "booking"
        "status" -> "status"
        else -> "info"
    }

    /**
     * Initializes Firebase only when the google-services plugin generated
     * configuration resources (i.e. a flavor `google-services.json` was
     * supplied at build time). Without them push stays inert and nothing
     * here throws.
     */
    fun initializeFirebaseIfConfigured(context: Context) {
        try {
            if (FirebaseApp.getApps(context).isNotEmpty()) return
            val appIdResource = context.resources.getIdentifier(
                "google_app_id",
                "string",
                context.packageName
            )
            if (appIdResource == 0) return
            FirebaseApp.initializeApp(context.applicationContext)
        } catch (error: Exception) {
            Log.w("PushNotifications", "Firebase initialization skipped.", error)
        }
    }

    fun storePendingToken(context: Context, token: String) {
        try {
            context.getSharedPreferences(PUSH_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(PENDING_TOKEN_KEY, token)
                .commit()
        } catch (error: Exception) {
            Log.w("PushNotifications", "Could not store pending push token.", error)
        }
    }

    private fun pendingToken(context: Context): String? =
        context.getSharedPreferences(PUSH_PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PENDING_TOKEN_KEY, null)
            ?.takeIf { it.isNotBlank() }

    private fun clearPendingToken(context: Context) {
        context.getSharedPreferences(PUSH_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(PENDING_TOKEN_KEY)
            .commit()
    }

    /** Registers [token] for the signed-in user, if any. Returns success. */
    suspend fun registerToken(context: Context, token: String): Boolean {
        return try {
            val session = (SupabaseBackend.client.auth.sessionStatus.value as? SessionStatus.Authenticated)?.session
            val userId = session?.user?.id
                ?.takeIf { it.isNotBlank() }
                ?: return false
            SupabaseBackend.client.from("device_tokens").upsert(
                DeviceTokenRecord(
                    userId = userId,
                    token = token,
                    platform = "android",
                    appKind = BuildConfig.APP_KIND
                )
            ) {
                // The token, not the generated id, identifies the row: a
                // re-login must update the existing registration instead of
                // violating the unique constraint.
                onConflict = "token"
            }
            clearPendingToken(context)
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // Table may not exist yet or schema may differ; keep the token
            // pending and retry on the next login instead of crashing.
            Log.w("PushNotifications", "Device token registration failed; will retry after login.", error)
            false
        }
    }

    /** Flushes a token stored by `onNewToken` while no session existed. */
    suspend fun flushPendingToken(context: Context): Boolean {
        val token = pendingToken(context) ?: return false
        return registerToken(context.applicationContext, token)
    }

    /**
     * Fetches the current FCM token (after flushing any pending token left
     * by the messaging service) and registers it for the signed-in user.
     * Entirely best-effort: without Firebase configuration this no-ops.
     */
    suspend fun registerCurrentToken(context: Context) {
        try {
            flushPendingToken(context)
            val token = withContext(Dispatchers.IO) {
                Tasks.await(FirebaseMessaging.getInstance().token)
            }
            if (token.isNullOrBlank()) return
            storePendingToken(context, token)
            registerToken(context.applicationContext, token)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("PushNotifications", "FCM token unavailable (Firebase may not be configured yet).", error)
        }
    }

    /**
     * Builds and posts a notification from generic push data only
     * (`title`, `body`, `route`, `entity_id`). Payloads must never carry
     * sensitive details (amounts, tokens, personal data); the tap opens
     * [MainActivity] with route/entity extras for tab-level navigation.
     */
    fun showNotification(
        context: Context,
        title: String,
        body: String,
        route: String?,
        entityId: String?
    ) {
        try {
            ensureChannels(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_ROUTE, route)
                putExtra(EXTRA_ENTITY_ID, entityId)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                "${route.orEmpty()}:${entityId.orEmpty()}".hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(context, channelIdForRoute(route))
            } else {
                Notification.Builder(context)
            }
            val notification = builder
                .setSmallIcon(context.applicationInfo.icon)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            manager.notify("${route.orEmpty()}:${entityId.orEmpty()}:$title:$body".hashCode(), notification)
        } catch (error: Exception) {
            Log.w("PushNotifications", "Could not post push notification.", error)
        }
    }
}

/**
 * Messaging service entry point. Declared in the manifest with the
 * `com.google.firebase.MESSAGING_EVENT` intent-filter. Compiles and is
 * harmless without `google-services.json`; Firebase simply never delivers
 * messages until the owner configures a project.
 */
class RajawaliFirebaseMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        // Persist first (survives process death), then register now if a
        // session already exists; otherwise it flushes after next login.
        PushNotifications.storePendingToken(this, token)
        serviceScope.launch {
            PushNotifications.flushPendingToken(applicationContext)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: message.notification?.title
            ?: "NEW RAJAWALI MOTOR"
        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: message.notification?.body
            ?: "Anda memiliki pemberitahuan baru."
        PushNotifications.showNotification(
            context = this,
            title = title,
            body = body,
            route = data["route"],
            entityId = data["entity_id"]
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

/**
 * After login only: registers the device token and, on Android 13+, shows a
 * one-time rationale dialog before requesting `POST_NOTIFICATIONS`
 * (SharedPreferences flag, so it is asked exactly once). If permission is
 * denied (including permanently, "don't ask again"), the app simply
 * continues without push — no repeated prompts.
 */
@Composable
internal fun PushPermissionAndRegistrationEffect(signedIn: Boolean) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(PUSH_PREFS_NAME, Context.MODE_PRIVATE)
    }
    var showRationale by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Granted or denied: registration already ran; never prompt again.
    }

    LaunchedEffect(signedIn) {
        if (!signedIn) return@LaunchedEffect
        PushNotifications.ensureChannels(context)
        PushNotifications.registerCurrentToken(context)
    }

    LaunchedEffect(signedIn) {
        if (!signedIn) return@LaunchedEffect
        // Admin flavor: never show permission/warning prompts.
        if (BuildConfig.APP_KIND == "admin") return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            val alreadyAsked = prefs.getBoolean(PERMISSION_ASKED_KEY, false)
            if (!granted && !alreadyAsked) {
                showRationale = true
            }
        }
    }

    if (showRationale) {
        fun dismissRationale() {
            // Mark asked on ANY outcome so the rationale appears only once.
            prefs.edit().putBoolean(PERMISSION_ASKED_KEY, true).commit()
            showRationale = false
        }
        AlertDialog(
            onDismissRequest = { dismissRationale() },
            title = { TransparentDialogWindow(); Text("Aktifkan notifikasi") },
            text = {
                Text(
                    "Izinkan notifikasi agar Anda mendapat kabar booking, " +
                        "pembayaran, dan chat tanpa membuka aplikasi. " +
                        "Anda tetap dapat memakai aplikasi tanpa izin ini."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        dismissRationale()
                        if (Build.VERSION.SDK_INT >= 33) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                ) { Text("Aktifkan notifikasi") }
            },
            dismissButton = {
                TextButton(onClick = { dismissRationale() }) { Text("Nanti") }
            }
        )
    }
}
