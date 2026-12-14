package com.rajawalimotor.app

internal fun validatePasswordReset(newPassword: String, confirmation: String): String? = when {
    newPassword.length < 8 -> "Password minimal 8 karakter."
    newPassword != confirmation -> "Konfirmasi password tidak cocok."
    else -> null
}
