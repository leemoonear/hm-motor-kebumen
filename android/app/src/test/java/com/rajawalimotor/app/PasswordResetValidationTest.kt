package com.rajawalimotor.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasswordResetValidationTest {
    @Test
    fun requiresMinimumLength() {
        assertEquals(
            "Password minimal 8 karakter.",
            validatePasswordReset("short7", "short7")
        )
    }

    @Test
    fun requiresMatchingConfirmation() {
        assertEquals(
            "Konfirmasi password tidak cocok.",
            validatePasswordReset("long-enough", "different")
        )
    }

    @Test
    fun acceptsMatchingPasswordOfMinimumLength() {
        assertNull(validatePasswordReset("12345678", "12345678"))
    }
}
