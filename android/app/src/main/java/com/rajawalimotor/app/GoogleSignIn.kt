package com.rajawalimotor.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import kotlinx.coroutines.CancellationException

/**
 * Google sign-in with two stages:
 * 1. Native Credential Manager ID-token flow (preferred; needs an Android
 *    OAuth client registered in Google Cloud for this package + signing
 *    SHA-1 — see docs/GOOGLE-SIGNIN-SETUP.md).
 * 2. Browser/PKCE OAuth fallback via [BuildConfig.OAUTH_SCHEME] deep link,
 *    used automatically when the native flow is unavailable (e.g. Android
 *    OAuth client not registered yet). The callback returns through
 *    [MainActivity.handleAuthLink] -> handleDeeplinks.
 */
object GoogleSignIn {
    suspend fun signIn(activity: Activity) {
        try {
            signInNative(activity)
        } catch (error: CancellationException) {
            throw error
        } catch (_: NoCredentialException) {
            // No usable account was offered natively; the browser flow
            // lets the user pick/sign in to a Google account there.
            signInBrowser(activity)
        } catch (_: Exception) {
            signInBrowser(activity)
        }
    }

    private suspend fun signInNative(activity: Activity) {
        val credentialManager = CredentialManager.create(activity)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val credential = try {
            credentialManager.getCredential(activity, request).credential
        } catch (error: GetCredentialCancellationException) {
            throw CancellationException("Google sign-in cancelled by user.")
        }

        if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
            SupabaseBackend.client.auth.signInWith(Google) {
                (this as IDToken.Config).idToken = googleCredential.idToken
            }
        } else {
            throw IllegalStateException("Kredensial Google tidak terduga. Silakan coba lagi.")
        }
    }

    private fun signInBrowser(activity: Activity) {
        val generated = SupabaseBackend.client.auth.getOAuthUrl(
            Google,
            "${BuildConfig.OAUTH_SCHEME}://auth/callback",
            ""
        ) {
            automaticallyOpenUrl = false
        }
        // supabase-kt 3.2.6 builds ".../auth/v1/?provider=..." (missing the
        // "/authorize" segment), which GoTrue rejects with 401. Restore it;
        // the PKCE verifier was already stored by the library, so only the
        // path needs fixing. No-op if the library ever returns a valid URL.
        val url = generated
            .replace("/auth/v1/?", "/auth/v1/authorize?")
            .replace("/auth/v1?", "/auth/v1/authorize?")
        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}
