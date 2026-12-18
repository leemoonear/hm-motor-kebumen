package com.rajawalimotor.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.jan.supabase.auth.handleDeeplinks
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        // Fresh launch (null state) right after a picker was open: some
        // phones remove the whole task meanwhile. Restore the UI state we
        // copied to disk so dialogs/forms come back. Consumed once.
        val restoredFromDisk = if (savedInstanceState == null) UiStateSnapshot.load(this) else null
        val stateRestored = savedInstanceState != null || restoredFromDisk != null
        super.onCreate(savedInstanceState ?: restoredFromDisk)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawableResource(R.color.window_background)
        Log.i(
            "RajawaliLifecycle",
            "MainActivity.onCreate recreated=${savedInstanceState != null} restoredFromDisk=${restoredFromDisk != null}"
        )
        PickerDiagnostics.describeInterruptedPick(this)?.let { message ->
            Log.w("RajawaliLifecycle", message)
            // Admin flavor never displays warnings (owner instruction).
            if (BuildConfig.APP_KIND != "admin") {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
        // Only on a real launch. After recreation (e.g. returning from the
        // system file picker) the original launch intent is still attached;
        // replaying it re-navigates to the home/first tab and re-runs the
        // OAuth deep link handler. The disk-restore path is also a resume,
        // not a launch, even though it arrives with a null bundle.
        if (savedInstanceState == null && restoredFromDisk == null) {
            handleAuthLink(intent)
            handlePushIntent(intent)
        }
        PushNotifications.ensureChannels(this)
        PushNotifications.initializeFirebaseIfConfigured(this)

        // Central upload picker: registered HERE, before setContent, in
        // every process. The ActivityResultRegistry entry therefore exists
        // at restore time even if the app process died while the SAF picker
        // was foreground and even if no requesting screen is composed yet.
        // The pending key + picked uri survive process death in
        // UploadSelections' SharedPreferences; the persistable permission
        // is taken centrally so the uri stays readable after restore.
        val uploadSelections = UploadSelections(applicationContext)
        // The pending key is deliberately NOT cleared on a fresh launch:
        // when the system recreates the activity to deliver a picker result,
        // the key is what attributes that result to its upload slot. A key
        // left by a killed process is detected as stale by the launcher
        // below (process token) and replaced on the next launch.
        val uploadLauncherHolder = UploadPickerLauncherHolder()
        val uploadLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            PickerDiagnostics.onPickerResult(applicationContext)
            // Result arrived normally: the disk copy is no longer needed.
            UiStateSnapshot.clear(applicationContext)
            val key = uploadSelections.pendingKey()
            try {
                if (result.resultCode == Activity.RESULT_OK && key != null) {
                    val uri = result.data?.data
                    if (uri != null) {
                        try {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (error: SecurityException) {
                            Log.w(
                                "UploadPicker",
                                "Persistable permission denied for $uri; upload will try to read it now.",
                                error
                            )
                        } catch (error: IllegalArgumentException) {
                            Log.w(
                                "UploadPicker",
                                "Document provider does not allow persistent access to $uri.",
                                error
                            )
                        }
                        uploadSelections.set(key, uri.toString())
                    }
                }
            } finally {
                uploadSelections.setPendingKey(null)
                uploadLauncherHolder.markLaunchFinished()
            }
        }
        uploadLauncherHolder.launchAction = launchAction@{ key, mimeTypes ->
            // In-flight guard for THIS process: never overwrite a pending key
            // while its result is still expected. A pending key written by an
            // earlier process lifetime cannot receive a result anymore (its
            // task was removed), so it is replaced instead of blocking every
            // future launch.
            if (uploadSelections.isPendingFromThisProcess()) {
                val pending = uploadSelections.pendingKey()
                Log.w(
                    "UploadPicker",
                    "Picker launch for key=$key ignored; key=$pending is still pending."
                )
                uploadLauncherHolder.markLaunchFinished()
                return@launchAction
            }
            uploadSelections.setPendingKey(key)
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = if (mimeTypes.size == 1) mimeTypes[0] else "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                )
            }
            try {
                PickerDiagnostics.onPickerLaunched(applicationContext)
                uploadLauncher.launch(intent)
            } catch (error: ActivityNotFoundException) {
                Log.e("UploadPicker", "No document picker activity available.", error)
                uploadSelections.setPendingKey(null)
                uploadLauncherHolder.markLaunchFinished()
            }
        }

        setContent {
            // Animated loading screen, only on a fresh launch (never replayed
            // after recreation, e.g. returning from the system file picker).
            // The app itself composes underneath immediately, so auth/session
            // work is not delayed; the overlay fades out after a short brand
            // moment. Its black background matches the system splash, which
            // hands over to it seamlessly.
            var showLoading by remember { mutableStateOf(!stateRestored) }
            // System-wide animator scale: 0 means animations are turned off.
            val systemMotionEnabled = remember {
                runCatching {
                    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
                }.getOrDefault(true)
            }
            LaunchedEffect(Unit) {
                if (showLoading) {
                    delay(if (systemMotionEnabled) 1600 else 500)
                    showLoading = false
                }
            }
            CompositionLocalProvider(
                LocalUploadSelections provides uploadSelections,
                LocalUploadLauncher provides uploadLauncherHolder
            ) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                        if (BuildConfig.APP_KIND == "admin") {
                            RajawaliMotorAdminApp()
                        } else {
                            RajawaliMotorNativeApp(this@MainActivity)
                        }
                    }
                    AnimatedVisibility(
                        visible = showLoading,
                        exit = fadeOut(tween(350))
                    ) {
                        RajawaliAnimatedLoadingScreen(
                            motionEnabled = systemMotionEnabled,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Only while a picker is open: keep a disk copy so the screen can be
        // restored if the system removes the whole task in the meantime.
        if (UploadSelections.hasPendingPicker(applicationContext)) {
            UiStateSnapshot.save(applicationContext, outState)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthLink(intent)
        handlePushIntent(intent)
    }

    /**
     * Push notification taps (cold start and onNewIntent while running)
     * carry only a generic route + entity id. Forward them into the
     * [PushNavigation] StateFlow; the customer/admin roots observe it and
     * switch to the matching tab (best effort, tab-level deep link).
     */
    private fun handlePushIntent(intent: Intent) {
        val route = intent.getStringExtra(PushNotifications.EXTRA_ROUTE)
        val entityId = intent.getStringExtra(PushNotifications.EXTRA_ENTITY_ID)
        if (!route.isNullOrBlank() || !entityId.isNullOrBlank()) {
            PushNavigation.emit(route, entityId)
        }
    }

    private fun handleAuthLink(intent: Intent) {
        val uri = intent.data ?: return
        if (uri.scheme != BuildConfig.OAUTH_SCHEME || uri.host != "auth") return

        val error = uri.getQueryParameter("error_description")
            ?: uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            if (BuildConfig.APP_KIND != "admin") {
                Toast.makeText(
                    this,
                    "Login Google tidak berhasil. Silakan coba lagi.",
                    Toast.LENGTH_LONG
                ).show()
            }
            return
        }
        try {
            SupabaseBackend.client.handleDeeplinks(intent)
        } catch (error: RuntimeException) {
            Log.e("RajawaliMotorAuth", "OAuth callback could not be processed.", error)
            if (BuildConfig.APP_KIND != "admin") Toast.makeText(this, "Login Google gagal diverifikasi. Silakan coba lagi.", Toast.LENGTH_LONG).show()
        }
    }
}
