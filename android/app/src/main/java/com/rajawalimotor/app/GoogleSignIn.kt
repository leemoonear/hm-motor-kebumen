package com.rajawalimotor.app

import android.app.Activity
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
 * Native Google sign-in via Android Credential Manager.
 *
 * The Google ID token is requested with the **Web** OAuth client ID
 * ([BuildConfig.GOOGLE_WEB_CLIENT_ID]) as the audience and exchanged with
 * Supabase directly. This replaces the previous browser/PKCE/deep-link
 * flow, whose return path (browser -> Supabase -> custom-scheme redirect
 * -> app) was fragile and left users stuck outside the app after consent.
 *
 * Prerequisite (Google Cloud Console owners): an Android OAuth client for
 * each package (`com.rajawalimotor.app`, `com.rajawalimotor.admin`) with
 * the SHA-1 of every signing certificate used (debug, upload/release,
 * Play App Signing). Without it Credential Manager fails with a developer
 * error; the failure is surfaced to the user instead of hanging.
 */
object GoogleSignIn {
    suspend fun signIn(activity: Activity) {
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
            // User dismissed the account chooser: treat as coroutine
            // cancellation so callers stay silent instead of showing errors.
            throw CancellationException("Google sign-in cancelled by user.")
        } catch (error: NoCredentialException) {
            throw IllegalStateException(
                "Belum ada akun Google yang dipilih di perangkat ini. Tambahkan akun Google atau masuk dengan email."
            )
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
}
