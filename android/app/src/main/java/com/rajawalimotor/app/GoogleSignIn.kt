package com.rajawalimotor.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google

object GoogleSignIn {
    /**
     * Browser OAuth flow (Supabase-hosted Google consent via the project's
     * Web client). This deliberately avoids the Credential Manager native
     * ID-token flow, which would require a separately registered Android
     * OAuth client bound to this package name + signing SHA-1 in Google
     * Cloud Console. The callback
     * `com.rajawalimotor.app://auth/callback` is already registered in
     * Supabase Auth redirect URLs and handled by
     * [MainActivity.handleAuthLink] via `handleDeeplinks`.
     */
    suspend fun signIn(activity: Activity) {
        val url = SupabaseBackend.client.auth.getOAuthUrl(
            Google,
            "com.rajawalimotor.app://auth/callback",
            ""
        ) {
            automaticallyOpenUrl = false
        }
        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
