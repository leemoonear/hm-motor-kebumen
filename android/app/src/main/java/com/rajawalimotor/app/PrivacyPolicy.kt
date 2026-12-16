package com.rajawalimotor.app

// Content generated from the canonical public policy at privacy.html
// (https://rajawali-motor-app.pages.dev/privacy). Keep both in sync:
// when the policy changes, regenerate this file from privacy.html.

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class PrivacySection(val title: String, val items: List<String>)

/** Terminal-style typeface for the whole policy screen. */
private val TerminalFont = FontFamily.Monospace

val PrivacyPolicySections: List<PrivacySection> = listOf(
    PrivacySection("1. Pengantar", listOf(
        "NEW RAJAWALI MOTOR adalah bengkel di Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia. Kebijakan ini menjelaskan data pribadi apa yang kami kumpulkan melalui situs web dan aplikasi kami, untuk apa data itu digunakan, bagaimana data itu disimpan dan dilindungi, dengan siapa data itu dibagikan, berapa lama data disimpan, serta cara Anda menghapus akun dan data Anda. Kebijakan ini disusun dengan memperhatikan ketentuan perlindungan data pribadi yang berlaku di Indonesia, termasuk Undang-Undang Pelindungan Data Pribadi.",
    )),
    PrivacySection("2. Ruang lingkup layanan", listOf(
        "Kebijakan ini berlaku untuk situs rajawali-motor-app.pages.dev , portal pelanggan web, aplikasi pelanggan Android ( NEW RAJAWALI MOTOR ), dan aplikasi staf Android (Admin). Seluruh layanan tersebut memakai basis data, autentikasi, dan penyimpanan yang sama.",
    )),
    PrivacySection("3. Data akun", listOf(
        "Saat Anda mendaftar, kami mengumpulkan alamat email dan kata sandi Anda. Kata sandi tidak disimpan dalam bentuk teks biasa; autentikasi dikelola oleh penyedia layanan kami, Supabase Auth. Jika Anda masuk dengan Google, kami menerima alamat email dan nama dasar dari akun Google Anda melalui proses OAuth Google.",
    )),
    PrivacySection("4. Data profil", listOf(
        "Profil pelanggan dapat berisi nama lengkap, nomor telepon/WhatsApp, dan foto profil (avatar) . Profil staf berisi nama, peran staf (misalnya admin, manajer, kasir, mekanik), dan foto profil staf. Anda dapat mengubah data profil ini kapan saja dari halaman akun.",
    )),
    PrivacySection("5. Data kendaraan", listOf(
        "Untuk pelanggan yang menyimpan kendaraan, kami menyimpan nomor polisi, jenis kendaraan, merek, model, dan tahun kendaraan . Data ini dipakai untuk mengaitkan riwayat servis dengan kendaraan yang benar.",
    )),
    PrivacySection("6. Data booking", listOf(
        "Booking servis — termasuk booking tamu tanpa akun — dapat berisi nama, nomor WhatsApp, nomor polisi, jenis/merek/model kendaraan, layanan yang dipilih, keluhan kendaraan, tanggal dan jam servis, serta status booking. Pelacakan status dengan kode booking memakai kode acak yang tidak menampilkan data akun Anda kepada publik.",
    )),
    PrivacySection("7. Pembayaran dan invoice", listOf(
        "Kami menyimpan metode pembayaran yang Anda pilih, nominal pembayaran, status pembayaran, nomor dan rincian invoice, serta riwayat pembayaran yang tercatat di sistem. Kami tidak menyimpan nomor kartu pembayaran Anda. Jika pembayaran online diaktifkan, pembayaran diproses oleh penyedia pembayaran (lihat bagian 16).",
    )),
    PrivacySection("8. Bukti pembayaran dan lampiran", listOf(
        "Untuk pembayaran transfer/QRIS, Anda dapat mengunggah bukti pembayaran berupa JPG, PNG, atau PDF (maksimal 5 MB). Lampiran penawaran tagihan dan bukti pembayaran disimpan dalam penyimpanan privat dan hanya dapat diakses oleh Anda serta staf yang berwenang. Bukti yang diunggah pelanggan hanya dianggap lunas setelah diverifikasi staf atau terverifikasi oleh penyedia pembayaran.",
    )),
    PrivacySection("9. Foto dan kamera", listOf(
        "Foto profil dan bukti pembayaran berasal dari berkas yang Anda pilih. Jika fitur kamera diaktifkan pada pembaruan mendatang, kamera hanya akan dibuka ketika Anda secara aktif memilih opsi mengambil foto; aplikasi tidak mengambil foto secara diam-diam dan tidak mengumpulkan foto di latar belakang. Foto yang Anda ambil hanya dikirim ke layanan kami untuk tujuan yang Anda pilih (misalnya avatar atau bukti pembayaran) dan disimpan dalam penyimpanan privat.",
    )),
    PrivacySection("10. Chat pelanggan", listOf(
        "Isi pesan chat antara pelanggan dan admin disimpan di basis data kami agar percakapan dapat dilanjutkan dan dibalas. Fitur chat saat ini hanya teks; tidak ada lampiran berkas pada chat. Jawaban FAQ otomatis di aplikasi bersifat lokal dan tidak mengirim isi pertanyaan Anda ke layanan AI pihak ketiga.",
    )),
    PrivacySection("11. Data perangkat dan notifikasi", listOf(
        "Saat kebijakan ini berlaku, aplikasi menyediakan pembaruan dalam aplikasi secara langsung (realtime saat aplikasi terbuka). Jika fitur notifikasi push diaktifkan , aplikasi akan mengumpulkan token perangkat (device token) beserta platform dan jenis aplikasi (pelanggan/admin), yang disimpan di basis data kami semata-mata untuk mengirim notifikasi tentang booking, pembayaran, dan chat Anda. Token dihapus/di nonaktifkan ketika perangkat keluar dari akun atau token dinyatakan tidak berlaku. Saat ini aplikasi tidak memasang SDK analitik, pelacakan iklan, atau pengiklan pihak ketiga, dan tidak mengumpulkan advertising ID.",
    )),
    PrivacySection("12. Tujuan pemrosesan", listOf(
        "Kami memproses data Anda untuk: membuat dan mengamankan akun; menampilkan profil, kendaraan, riwayat booking, tagihan, dan invoice Anda; menerima dan memverifikasi pembayaran; mengirim pesan chat dan bantuan pelanggan; mencegah penyalahgunaan dan overpay/pembayaran ganda; serta memenuhi kewajiban pembukuan dan hukum yang berlaku.",
    )),
    PrivacySection("13. Dasar pemrosesan", listOf(
        "Pemrosesan dilakukan berdasarkan pelaksanaan layanan yang Anda minta (pembuatan akun, booking, pembayaran), persetujuan Anda atas Kebijakan Privasi ini saat menggunakan layanan, kepentingan sah operasional bengkel (keamanan dan pencegahan kecurangan), serta kewajiban hukum (pencatatan transaksi).",
    )),
    PrivacySection("14. Penyimpanan dan lokasi layanan", listOf(
        "Data akun, booking, pembayaran, chat, dan berkas disimpan pada infrastruktur Supabase (basis data, autentikasi, dan penyimpanan berkas). Situs web statis disajikan melalui Cloudflare Pages . Dengan menggunakan layanan ini, Anda memahami bahwa data dapat diproses pada server penyedia tersebut.",
    )),
    PrivacySection("15. Keamanan data", listOf(
        "Kami melindungi data dengan: koneksi HTTPS; Row Level Security pada basis data sehingga setiap pengguna hanya dapat mengakses data miliknya (kecuali staf berwenang untuk keperluan operasional); bucket penyimpanan privat yang hanya dapat diakses pemilik data dan staf berwenang melalui URL bertanda waktu (signed URL); pembatasan ukuran dan tipe berkas; serta kunci layanan (service key) dan secret pembayaran yang hanya tersimpan di server, tidak pernah di aplikasi atau situs web.",
    )),
    PrivacySection("16. Pihak ketiga", listOf(
        "- Supabase — hosting basis data, autentikasi, dan penyimpanan berkas.",
        "- Google — masuk dengan Google (OAuth) bila Anda memilihnya; peta lokasi Google dapat dimuat bila Anda membuka halaman lokasi.",
        "- Midtrans — hanya jika pembayaran online diaktifkan oleh admin; pemrosesan kartu dilakukan oleh Midtrans sesuai kebijakan privasinya. Kami tidak menerima nomor kartu Anda.",
        "- Cloudflare — penyajian situs web statis.",
        "- Firebase / Firebase Cloud Messaging — hanya jika fitur notifikasi push diaktifkan (lihat bagian 11).",
        "- WhatsApp — bila Anda menekan tombol WhatsApp, aplikasi WhatsApp akan dibuka; percakapan di WhatsApp diproses sesuai kebijakan WhatsApp/Meta.",
        "Kami tidak menggunakan Telegram atau agen AI pihak ketiga untuk memproses data pribadi Anda dalam layanan ini.",
    )),
    PrivacySection("17. Pembagian data", listOf(
        "Kami tidak menjual data pribadi Anda. Data hanya dibagikan kepada penyedia pada bagian 16 sejauh diperlukan untuk menjalankan layanan, atau diwajibkan oleh hukum. Staf bengkel yang berwenang dapat mengakses data operasional (booking, bukti pembayaran, chat) untuk menjalankan tugasnya.",
    )),
    PrivacySection("18. Retensi data", listOf(
        "Data akun dan profil disimpan selama akun Anda aktif. Riwayat booking, invoice, pembayaran, dan bukti pembayaran disimpan sebagai catatan transaksi bengkel untuk keperluan pembukuan, audit, dan kewajiban hukum, termasuk setelah akun dihapus dalam bentuk yang dianonimkan (lihat bagian 19). Berkas foto profil yang diganti/dihapus dari profil dapat dihapus dari penyimpanan sesuai proses pengelolaan berkas kami.",
    )),
    PrivacySection("19. Penghapusan akun", listOf(
        "Di dalam aplikasi/situs (jalur utama):",
        "- Masuk ke akun Anda, buka halaman Akun , lalu pilih Hapus akun dan konfirmasikan. Tindakan ini bersifat permanen dan tidak dapat dibatalkan.",
        "- Apabila tidak ada baris transaksi yang menghalangi penghapusan, profil, kendaraan tersimpan, token perangkat, dan foto profil Anda dihapus, lalu akun autentikasi Anda dihapus.",
        "- Apabila terdapat baris transaksi yang wajib disimpan (misalnya invoice, bukti pembayaran, atau penawaran tagihan yang terhubung ke akun Anda), profil Anda dianonimkan menjadi “Pengguna Terhapus” (nama diganti, nomor telepon dan foto profil dikosongkan/dihapus), sedangkan baris transaksi disimpan tanpa tautan akun aktif untuk keperluan pembukuan dan audit. Anda akan dikeluarkan dari akun.",
        "Melalui WhatsApp CS (jalur alternatif): hubungi WhatsApp CS kami di 0812-1342-9736 dan sampaikan permintaan penghapusan akun. Kami akan memverifikasi identitas Anda melalui akun yang terdaftar sebelum memproses permintaan.",
        "Permintaan yang terverifikasi akan kami selesaikan paling lambat 30 hari setelah verifikasi identitas. Riwayat booking, invoice, dan pembayaran yang disimpan secara dianonimkan tidak dapat dikaitkan kembali ke akun yang telah dihapus. Menghapus aplikasi dari perangkat saja tidak menghapus akun atau data Anda.",
        "Lihat juga halaman ini: rajawali-motor-app.pages.dev/privacy .",
    )),
    PrivacySection("20. Hak Anda", listOf(
        "Sesuai ketentuan yang berlaku, Anda berhak meminta akses dan salinan data pribadi Anda, memperbaiki data yang tidak akurat, meminta penghapusan akun/data (dengan pengecualian retensi pada bagian 18–19), serta menarik persetujuan untuk pemrosesan berbasis persetujuan. Untuk menggunakan hak-hak ini, hubungi kami melalui kontak pada bagian 23. Kami akan memverifikasi identitas pemohon sebelum memproses permintaan.",
    )),
    PrivacySection("21. Anak-anak", listOf(
        "Layanan ini ditujukan untuk pelanggan bengkel umum dan tidak ditujukan khusus untuk anak. Anak yang menggunakan layanan harus berada di bawah pengawasan orang tua atau wali.",
    )),
    PrivacySection("22. Perubahan kebijakan", listOf(
        "Kami dapat memperbarui Kebijakan Privasi ini dari waktu ke waktu. Versi terbaru akan selalu tersedia di halaman ini dengan tanggal berlaku yang baru. Perubahan material akan diberitahukan melalui halaman ini sebelum berlaku.",
    )),
    PrivacySection("23. Kontak", listOf(
        "Untuk pertanyaan privasi atau permintaan terkait data Anda, hubungi kami melalui:",
        "- WhatsApp CS: 0812-1342-9736",
        "- Alamat bengkel: Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia",
        "- Situs: rajawali-motor-app.pages.dev",
    )),
    PrivacySection("24. Tanggal berlaku", listOf(
        "Kebijakan Privasi ini berlaku efektif 15 Desember 2026 .",
    )),
    PrivacySection("25. Persetujuan", listOf(
        "Dengan membuat akun atau menggunakan layanan NEW RAJAWALI MOTOR, Anda menyatakan telah membaca dan menyetujui Kebijakan Privasi ini. Jika Anda tidak menyetujui kebijakan ini, mohon tidak menggunakan layanan yang memerlukan akun.",
        "NEW RAJAWALI MOTOR · Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, Indonesia · WhatsApp CS 0812-1342-9736",
        "Kembali ke situs NEW RAJAWALI MOTOR",
    )),
)


@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    // System/gesture back must close this screen, not exit the app: this
    // screen is an overlay in a single-activity app, so without a handler
    // the back press finishes MainActivity.
    BackHandler { onBack() }
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                "Privacy Policy - NEW RAJAWALI MOTOR",
                fontFamily = TerminalFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)
        ) {
            PrivacyPolicySections.forEach { section ->
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp)) {
                    Text(
                        section.title,
                        fontFamily = TerminalFont,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    section.items.forEach { item ->
                        Text(
                            item,
                            fontFamily = TerminalFont,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
