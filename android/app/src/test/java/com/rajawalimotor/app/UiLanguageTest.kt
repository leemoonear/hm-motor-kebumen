package com.rajawalimotor.app

import org.junit.Assert.assertEquals
import org.junit.Test

class UiLanguageTest {
    @Test
    fun defaultsUnknownLanguageCodeToIndonesian() {
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
    }

    @Test
    fun translatesBookingReviewStep() {
        assertEquals("Review booking details", appText("Periksa detail booking", AppLanguage.ENGLISH))
        assertEquals("Schedule & contact", appText("Jadwal & kontak", AppLanguage.ENGLISH))
        assertEquals("STEP 4 OF 4", appText("LANGKAH 4 DARI 4", AppLanguage.ENGLISH))
        assertEquals("Edit services", appText("Ubah layanan", AppLanguage.ENGLISH))
        assertEquals(
            "Enter a valid WhatsApp number (8-15 digits).",
            appText("Masukkan nomor WhatsApp yang valid (8-15 digit).", AppLanguage.ENGLISH)
        )
        assertEquals(
            "Past time slots cannot be selected. Slot availability is confirmed when the booking is submitted.",
            appText(
                "Jam yang sudah lewat tidak dapat dipilih. Ketersediaan slot dikonfirmasi saat booking dikirim.",
                AppLanguage.ENGLISH
            )
        )
    }

    @Test
    fun translatesBookingQueueFilters() {
        assertEquals("All", appText("Semua", AppLanguage.ENGLISH))
        assertEquals("Active", appText("Aktif", AppLanguage.ENGLISH))
        assertEquals("Waiting", appText("Menunggu", AppLanguage.ENGLISH))
        assertEquals("Search bookings", appText("Cari booking", AppLanguage.ENGLISH))
        assertEquals("Search inventory", appText("Cari barang", AppLanguage.ENGLISH))
        assertEquals("Low stock", appText("Stok rendah", AppLanguage.ENGLISH))
        assertEquals(
            "No bookings match this filter",
            appText("Tidak ada booking di filter ini", AppLanguage.ENGLISH)
        )
    }

    @Test
    fun translatesCustomerAccountSections() {
        assertEquals("Profile", appText("Profil", AppLanguage.ENGLISH))
        assertEquals("Payments", appText("Pembayaran", AppLanguage.ENGLISH))
        assertEquals("Settings", appText("Pengaturan", AppLanguage.ENGLISH))
        assertEquals("Forgot password?", appText("Lupa password?", AppLanguage.ENGLISH))
        assertEquals(
            "If the email is registered, a recovery link will be sent.",
            appText("Jika email terdaftar, tautan pemulihan akan dikirim.", AppLanguage.ENGLISH)
        )
    }

    @Test
    fun translatesSupportAndCalendarActionsToEnglish() {
        assertEquals("ADMIN CHAT", appText("CHAT ADMIN", AppLanguage.ENGLISH))
        assertEquals("Try again", appText("Coba lagi", AppLanguage.ENGLISH))
        assertEquals("Previous month", appText("Bulan sebelumnya", AppLanguage.ENGLISH))
        assertEquals("New message · 12345678", appText("Pesan baru · 12345678", AppLanguage.ENGLISH))
        assertEquals("Tap to view and reply", appText("Ketuk untuk melihat dan membalas", AppLanguage.ENGLISH))
        assertEquals("Preparing a draft...", appText("Menyusun draf...", AppLanguage.ENGLISH))
        assertEquals("Close", appText("Tutup", AppLanguage.ENGLISH))
        assertEquals(
            "0812 3456 7890 or +62 812 3456 7890",
            appText("0812 3456 7890 atau +62 812 3456 7890", AppLanguage.ENGLISH)
        )
    }
}
