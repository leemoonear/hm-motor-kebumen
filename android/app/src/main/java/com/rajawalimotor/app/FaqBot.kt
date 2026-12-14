package com.rajawalimotor.app

import java.text.Normalizer
import java.util.Locale

object FaqBot {
    fun reply(message: String): String {
        val text = Normalizer.normalize(message, Normalizer.Form.NFKD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .trim()

        return when {
            Regex("^(halo|hai|hi|hello|pagi|siang|sore|malam)[!. ]*$").containsMatchIn(text) ->
                "Halo! Saya asisten NEW RAJAWALI MOTOR. Saya bisa membantu informasi booking, servis, pembayaran, lokasi, dan jam operasional. Ada yang ingin ditanyakan?"
            Regex("\\b(kendaraan apa saja|kendaraan yang bisa|jenis kendaraan|mobil apa saja|melayani kendaraan)\\b").containsMatchIn(text) ->
                "Kami melayani mobil pribadi, mobil niaga, truk ringan maupun berat, bus, dan kendaraan armada perusahaan."
            Regex("\\b(servis apa saja|layanan apa saja|jenis servis|layanan tersedia)\\b").containsMatchIn(text) ->
                "Layanan NEW RAJAWALI MOTOR meliputi servis mesin, ganti oli, rem dan transmisi, tune up, kelistrikan, serta kaki-kaki."
            Regex("\\b(perlu booking|harus booking|wajib booking|sebelum datang|booking dulu)\\b").containsMatchIn(text) ->
                "Booking membantu kami menyiapkan slot dan mekanik. Anda tetap bisa menghubungi kami untuk menanyakan ketersediaan hari ini."
            Regex("\\b(sebelum servis|persiapan servis|disiapkan sebelum|perlu disiapkan)\\b").containsMatchIn(text) ->
                "Siapkan data kendaraan, nomor WhatsApp aktif, dan ceritakan keluhannya saat booking. Teknisi akan mengonfirmasi pemeriksaan dan estimasi sebelum pengerjaan."
            Regex("\\b(jam|buka|operasional|tutup)\\b").containsMatchIn(text) ->
                "NEW RAJAWALI MOTOR buka Senin–Sabtu, pukul 08.00–17.00 WIB. Pada hari Minggu bengkel tutup."
            Regex("\\b(alamat|lokasi|maps|google maps|dimana|rute|arah)\\b").containsMatchIn(text) ->
                "Lokasi NEW RAJAWALI MOTOR: Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia. Buka peta: https://www.google.com/maps/search/?api=1&query=-7.665361,109.661494"
            Regex("\\b(harga|biaya|tarif|ongkos|estimasi harga|harganya)\\b").containsMatchIn(text) ->
                "Harga bergantung pada jenis servis dan kondisi kendaraan. Saya tidak ingin menebak harga; silakan lihat layanan di aplikasi atau hubungi admin NEW RAJAWALI MOTOR untuk estimasi."
            Regex("\\b(bayar|pembayaran|qris|transfer|invoice|tagihan|lunas|rekening|midtrans|metode pembayaran)\\b").containsMatchIn(text) ->
                "Buka tagihan di aplikasi untuk melihat metode pembayaran yang tersedia. Pembayaran transfer/QRIS menunggu verifikasi admin; status baru menjadi lunas setelah pembayaran dikonfirmasi."
            Regex("\\b(status|progress|progres|selesai)\\b").containsMatchIn(text) ->
                "Untuk melihat status servis, masuk ke akun pelanggan lalu buka riwayat booking. Saya tidak dapat melihat status kendaraan atau transaksi secara langsung. Jika perlu bantuan, pilih Chat langsung dengan admin di aplikasi."
            Regex("\\b(booking|reservasi|pesan|jadwal|servis|service|bengkel)\\b").containsMatchIn(text) ->
                "Untuk booking, pilih layanan dan jadwal di aplikasi, lalu isi data kendaraan serta nomor WhatsApp. Booking tersimpan di riwayat akun setelah Anda masuk."
            Regex("\\b(admin|cs|wa|whatsapp|hubungi|kontak|petugas|manusia)\\b").containsMatchIn(text) ->
                "Untuk bantuan langsung tanpa pindah aplikasi, pilih Chat langsung dengan admin. Tim NEW RAJAWALI MOTOR dapat membantu pertanyaan khusus tentang kendaraan dan transaksi."
            else ->
                "Saya bisa membantu pertanyaan umum tentang jenis kendaraan, booking, pembayaran, lokasi, dan jam operasional NEW RAJAWALI MOTOR. Untuk pertanyaan khusus, pilih Chat langsung dengan admin."
        }
    }
}
