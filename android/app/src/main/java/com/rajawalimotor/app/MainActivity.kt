package com.rajawalimotor.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.jan.supabase.auth.handleDeeplinks

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawableResource(R.color.window_background)
        handleAuthLink(intent)

        // Central upload picker: registered HERE, before setContent, in
        // every process. The ActivityResultRegistry entry therefore exists
        // at restore time even if the app process died while the SAF picker
        // was foreground and even if no requesting screen is composed yet.
        // The pending key + picked uri survive process death in
        // UploadSelections' SharedPreferences; the persistable permission
        // is taken centrally so the uri stays readable after restore.
        val uploadSelections = UploadSelections(applicationContext)
        val uploadLauncherHolder = UploadPickerLauncherHolder()
        val uploadLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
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
            }
        }
        uploadLauncherHolder.launchAction = { key, mimeTypes ->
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
                uploadLauncher.launch(intent)
            } catch (error: ActivityNotFoundException) {
                Log.e("UploadPicker", "No document picker activity available.", error)
                uploadSelections.setPendingKey(null)
            }
        }

        setContent {
            CompositionLocalProvider(
                LocalUploadSelections provides uploadSelections,
                LocalUploadLauncher provides uploadLauncherHolder
            ) {
                Box(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                    if (BuildConfig.APP_KIND == "admin") {
                        RajawaliMotorAdminApp()
                    } else {
                        RajawaliMotorNativeApp(this@MainActivity)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthLink(intent)
    }

    private fun handleAuthLink(intent: Intent) {
        val uri = intent.data ?: return
        if (BuildConfig.APP_KIND != "customer" ||
            uri.scheme != BuildConfig.OAUTH_SCHEME ||
            uri.host != "auth"
        ) return

        val error = uri.getQueryParameter("error_description")
            ?: uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Login Google tidak berhasil. Silakan coba lagi.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        try {
            SupabaseBackend.client.handleDeeplinks(intent)
        } catch (error: RuntimeException) {
            Log.e("RajawaliMotorAuth", "OAuth callback could not be processed.", error)
            Toast.makeText(this, "Login Google gagal diverifikasi. Silakan coba lagi.", Toast.LENGTH_LONG).show()
        }
    }
}
