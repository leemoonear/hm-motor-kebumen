package com.rajawalimotor.app

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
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
        setContent {
            Box(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
                if (BuildConfig.APP_KIND == "admin") {
                    RajawaliMotorAdminApp()
                } else {
                    RajawaliMotorNativeApp(this@MainActivity)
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
