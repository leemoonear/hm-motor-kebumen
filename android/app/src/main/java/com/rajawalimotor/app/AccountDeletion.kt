package com.rajawalimotor.app

import com.rajawalimotor.app.designsystem.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import io.github.jan.supabase.functions.functions
import kotlinx.serialization.json.buildJsonObject

/**
 * Account deletion via the `account-deletion` Supabase Edge Function.
 *
 * The function is invoked with the signed-in user's JWT (the Supabase
 * client attaches it automatically) and must verify the caller and delete
 * or anonymize that user's own data server-side. Callers must sign out
 * after a successful call. If the function is unavailable, callers show
 * [accountDeletionErrorMessage] with a WhatsApp CS fallback, so the user
 * is never stranded by a missing backend.
 */
object AccountDeletion {
    suspend fun deleteCurrentAccount() {
        SupabaseBackend.client.functions.invoke(
            "account-deletion",
            buildJsonObject { }
        )
    }
}

internal fun accountDeletionErrorMessage(error: Throwable, whatsappNumber: String?): String {
    val number = whatsappNumber?.filter(Char::isDigit)
    val contact = if (!number.isNullOrBlank()) {
        "Hubungi WhatsApp CS di $number untuk bantuan penghapusan akun."
    } else {
        "Hubungi WhatsApp CS untuk bantuan penghapusan akun."
    }
    return "Penghapusan akun belum dapat diproses. ${error.toCustomerError()} $contact"
}

@Composable
internal fun AccountDeletionConfirmDialog(
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { TransparentDialogWindow(); Text("Hapus akun?") },
        text = {
            Text(
                "Akun Anda akan dihapus dan Anda akan keluar dari aplikasi. " +
                    "Data profil dan data pribadi terkait akun akan dihapus atau " +
                    "dianonimkan. Data transaksi yang wajib disimpan karena " +
                    "kewajiban hukum atau pembukuan (misalnya riwayat booking " +
                    "dan pembayaran) dapat disimpan dalam bentuk teranonimkan. " +
                    "Tindakan ini permanen dan tidak dapat dibatalkan."
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !busy
            ) {
                Text(
                    if (busy) "Memproses..." else "Hapus akun",
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Batal") }
        }
    )
}
