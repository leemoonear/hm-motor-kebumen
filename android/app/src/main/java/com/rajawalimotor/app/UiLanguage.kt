package com.rajawalimotor.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

internal enum class AppLanguage(val code: String, val label: String) {
    INDONESIAN("id", "Bahasa Indonesia"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: INDONESIAN
    }
}

private val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.INDONESIAN }

internal object UiLanguageState {
    @Volatile
    var current: AppLanguage = AppLanguage.INDONESIAN
}

@Composable
internal fun currentAppLanguage(): AppLanguage = LocalAppLanguage.current

@Composable
internal fun ProvideAppLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppLanguage provides language, content = content)
}

@Composable
internal fun AppLanguagePicker(
    language: AppLanguage,
    onChange: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box(modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (language == AppLanguage.INDONESIAN) "Bahasa · Indonesia" else "Language · English")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AppLanguage.entries.forEach { option ->
                DropdownMenuItem(
                    text = { MaterialText(option.label) },
                    onClick = {
                        onChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

private val englishTranslations = mapOf(
    "Bahasa · Indonesia" to "Language · Indonesian",
    "Bahasa aplikasi" to "App language",
    "Bahasa Indonesia" to "Indonesian",
    "Bahasa Inggris" to "English",
    "Beranda" to "Home",
    "Riwayat" to "History",
    "Akun" to "Account",
    "Layanan" to "Services",
    "Chat langsung dengan admin" to "Chat with an administrator",
    "Akun saya" to "My account",
    "AKUN PELANGGAN" to "CUSTOMER ACCOUNT",
    "Tampilan aplikasi" to "App appearance",
    "Mode gelap" to "Dark mode",
    "Mode terang" to "Light mode",
    "Gunakan terang" to "Use light mode",
    "Gunakan gelap" to "Use dark mode",
    "Akun staf diperlukan" to "Staff account required",
    "Operasional bengkel" to "Workshop operations",
    "NEW RAJAWALI MOTOR · BENGKEL" to "NEW RAJAWALI MOTOR · WORKSHOP",
    "Selamat datang" to "Welcome",
    "Profil staf" to "Staff profile",
    "Nama tampilan" to "Display name",
    "Ganti avatar" to "Change avatar",
    "Simpan" to "Save",
    "Memproses..." to "Processing...",
    "ANTRIAN SERVIS" to "SERVICE QUEUE",
    "Booking pelanggan" to "Customer bookings",
    "Belum ada booking" to "No bookings yet",
    "Booking pelanggan baru akan muncul di sini." to "New customer bookings will appear here.",
    "Semua" to "All",
    "Aktif" to "Active",
    "Menunggu" to "Waiting",
    "Tidak ada booking di filter ini" to "No bookings match this filter",
    "Pilih filter lain untuk melihat booking." to "Choose another filter to see bookings.",
    "Pilih booking" to "Select a booking",
    "Pilih booking di daftar untuk melihat detail dan mengubah status." to "Select a booking from the list to view its details and update its status.",
    "DETAIL BOOKING" to "BOOKING DETAILS",
    "Tidak ada catatan keluhan." to "No complaint notes.",
    "Cari booking" to "Search bookings",
    "Cari pembayaran" to "Search payments",
    "Lunas" to "Paid",
    "Tidak ada pembayaran yang cocok." to "No matching payments.",
    "Tidak ada booking yang cocok" to "No matching bookings",
    "Ubah kata pencarian atau pilih filter lain." to "Change the search or choose another filter.",
    "Hapus pencarian" to "Clear search",
    "Cari barang" to "Search inventory",
    "Stok rendah" to "Low stock",
    "Tidak ada barang yang sesuai dengan pencarian/filter." to "No inventory items match this search/filter.",
    "AKTIF" to "ACTIVE",
    "MENUNGGU" to "WAITING",
    "SELESAI" to "COMPLETED",
    "Booking servis" to "Service booking",
    "Booking setelah login akan otomatis tersimpan di akun ini." to "Bookings made while signed in are automatically saved to this account.",
    "Booking tersimpan" to "Saved bookings",
    "Riwayat servis" to "Service history",
    "Riwayat pembayaran" to "Payment history",
    "Riwayat bukti pembayaran" to "Payment proof history",
    "Nama lengkap" to "Full name",
    "Nomor telepon" to "Phone number",
    "MASUK SEBAGAI" to "SIGNED IN AS",
    "Memeriksa akun..." to "Checking account...",
    "Pilih layanan" to "Choose a service",
    "Pilih satu atau beberapa layanan." to "Choose one or more services.",
    "Servis Mesin" to "Engine Service",
    "Diagnosa dan perbaikan mesin" to "Engine diagnosis and repair",
    "Ganti Oli" to "Oil Change",
    "Perawatan berkala" to "Routine maintenance",
    "Rem & Transmisi" to "Brakes & Transmission",
    "Pengereman dan perpindahan gigi" to "Braking and gear shifting",
    "Tune Up" to "Tune-up",
    "Penyetelan performa" to "Performance tuning",
    "Kelistrikan" to "Electrical",
    "Aki dan sistem listrik" to "Battery and electrical system",
    "Kaki-kaki" to "Suspension & Wheels",
    "Suspensi dan roda" to "Suspension and wheels",
    "Mobil" to "Car",
    "Mobil Niaga" to "Commercial vehicle",
    "Truk" to "Truck",
    "Bus" to "Bus",
    "Armada Perusahaan" to "Company fleet",
    "Menunggu konfirmasi" to "Awaiting confirmation",
    "Dikonfirmasi" to "Confirmed",
    "Dijadwalkan" to "Scheduled",
    "Kendaraan masuk" to "Vehicle checked in",
    "Sedang diperbaiki" to "Under repair",
    "Dikerjakan" to "In progress",
    "Menunggu sparepart" to "Waiting for parts",
    "Selesai" to "Completed",
    "Siap Diambil" to "Ready for pickup",
    "Dibatalkan" to "Cancelled",
    "Transparan dari awal." to "Transparent from the start.",
    "Setiap pengerjaan dikonfirmasi sebelum dimulai." to "Every job is confirmed before work begins.",
    "PEMBAYARAN" to "PAYMENTS",
    "Rekening & QRIS" to "Bank Transfer & QRIS",
    "Tanya admin" to "Ask an administrator",
    "UPDATE TERBARU" to "LATEST UPDATE",
    "Semua layanan" to "All services",
    "PILIH KEBUTUHAN" to "CHOOSE A SERVICE",
    "Belum ada jadwal servis" to "No service appointments yet",
    "Atur booking pertamamu sekarang" to "Schedule your first booking now",
    "Butuh bantuan? Chat NEW RAJAWALI MOTOR" to "Need help? Chat with NEW RAJAWALI MOTOR",
    "Atur kunjunganmu" to "Schedule your visit",
    "Berhasil dibuat!" to "Booking created!",
    "BOOKING TERCATAT" to "BOOKING CONFIRMED",
    "Siap, kami tunggu!" to "We look forward to seeing you!",
    "Gunakan kode ini untuk melihat status booking." to "Use this code to check your booking status.",
    "Konfirmasi via WhatsApp" to "Confirm via WhatsApp",
    "Lihat status booking" to "View booking status",
    "Pilih jam" to "Choose a time",
    "Jenis kendaraan" to "Vehicle type",
    "Pilih jenis kendaraan" to "Select vehicle type",
    "Merek" to "Make",
    "Model" to "Model",
    "Nomor polisi" to "License plate",
    "Tahun" to "Year",
    "opsional" to "optional",
    "Nomor WhatsApp" to "WhatsApp number",
    "Masukkan nomor WhatsApp yang valid (8-15 digit)." to "Enter a valid WhatsApp number (8-15 digits).",
    "Jam yang sudah lewat tidak dapat dipilih. Ketersediaan slot dikonfirmasi saat booking dikirim." to "Past time slots cannot be selected. Slot availability is confirmed when the booking is submitted.",
    "Waktu booking sudah lewat. Pilih tanggal atau jam yang akan datang." to "The booking time has passed. Choose a future date or time.",
    "Keluhan kendaraan" to "Vehicle issue",
    "Ceritakan keluhan yang dirasakan..." to "Describe the issue you are experiencing...",
    "Kembali" to "Back",
    "Lanjut" to "Continue",
    "Jadwal & kontak" to "Schedule & contact",
    "Periksa detail booking" to "Review booking details",
    "Pastikan informasi di bawah sudah benar sebelum dikirim." to "Check that the information below is correct before submitting.",
    "Kendaraan" to "Vehicle",
    "Tanggal" to "Date",
    "Jam" to "Time",
    "Nama" to "Name",
    "Keluhan" to "Issue",
    "Ubah layanan" to "Edit services",
    "Akun ini tidak memiliki akses ke dashboard admin." to "This account does not have access to the admin dashboard.",
    "Dashboard" to "Dashboard",
    "Booking bengkel" to "Workshop bookings",
    "Pengaturan AI agent" to "AI agent settings",
    "Pengeluaran" to "Expenses",
    "Ringkasan" to "Summary",
    "Invoice" to "Invoices",
    "Profil" to "Profile",
    "Pembayaran" to "Payments",
    "Pengaturan" to "Settings",
    "AKUN SAYA" to "MY ACCOUNT",
    "ASISTEN NEW RAJAWALI MOTOR" to "NEW RAJAWALI MOTOR ASSISTANT",
    "Ada yang bisa dibantu?" to "How can we help?",
    "Admin belum mempublikasikan metode pembayaran." to "The administrator has not published payment methods.",
    "Apa yang perlu diservis?" to "What needs servicing?",
    "Asisten sedang menyiapkan jawaban..." to "The assistant is preparing an answer...",
    "BENGKEL ANDALAN ANDA" to "YOUR TRUSTED WORKSHOP",
    "BOOKING SERVIS" to "SERVICE BOOKING",
    "Butuh bantuan? Kami siap membantu." to "Need help? We are here to help.",
    "Cari booking kamu" to "Find your booking",
    "Catatan pembayaran (opsional)" to "Payment note (optional)",
    "Catatan transaksi (opsional)" to "Transaction note (optional)",
    "Cek status" to "Check status",
    "Cetak / Simpan PDF" to "Print / Save PDF",
    "Data pelanggan terlindungi." to "Customer data is protected.",
    "Diagnosa yang tepat, servis lebih terarah." to "Accurate diagnosis for more focused service.",
    "FAQ siap menjawab tanpa login" to "FAQ is available without signing in",
    "Gunakan kode booking atau lengkapi nomor telepon dan plat kendaraan." to "Enter a booking code or provide the phone number and license plate.",
    "BENGKEL KEBUMEN" to "KEBUMEN WORKSHOP",
    "NEW RAJAWALI MOTOR · Kebumen" to "NEW RAJAWALI MOTOR · Kebumen",
    "Hubungi admin" to "Contact an administrator",
    "Informasi pembayaran belum tersedia. Silakan hubungi NEW RAJAWALI MOTOR." to "Payment information is unavailable. Please contact NEW RAJAWALI MOTOR.",
    "Informasi rekening belum dilengkapi admin." to "The administrator has not completed the bank account information.",
    "Invoice resmi yang diterbitkan admin akan muncul di sini untuk dibayar atau dicetak." to "Official invoices issued by the administrator will appear here for payment or printing.",
    "Kami akan menghubungi untuk konfirmasi." to "We will contact you to confirm.",
    "Keluar dari akun" to "Sign out",
    "Kirim" to "Send",
    "Kirim bukti ke admin" to "Send proof to administrator",
    "Kode booking (opsional)" to "Booking code (optional)",
    "Konfirmasi belum dibayar" to "Confirm as unpaid",
    "Lanjutkan dengan Google" to "Continue with Google",
    "Lihat riwayat booking" to "View booking history",
    "Lihat semua" to "See all",
    "Masuk / buat akun" to "Sign in / create account",
    "Masuk agar booking tersimpan di akunmu" to "Sign in to save your booking to your account",
    "Masuk untuk chat langsung dengan admin. WhatsApp juga tetap tersedia." to "Sign in to chat directly with an administrator. WhatsApp is also available.",
    "Metode pembayaran" to "Payment method",
    "Minimal 8 karakter" to "At least 8 characters",
    "Nama kamu" to "Your name",
    "Nomor telepon saat booking" to "Phone number used for booking",
    "PENAWARAN SERVIS" to "SERVICE PROPOSAL",
    "PERJALANAN SERVIS" to "SERVICE JOURNEY",
    "Password" to "Password",
    "Lupa password?" to "Forgot password?",
    "Kembali ke masuk" to "Back to sign in",
    "Kirim tautan pemulihan" to "Send recovery link",
    "Jika email terdaftar, tautan pemulihan akan dikirim." to "If the email is registered, a recovery link will be sent.",
    "Ubah password" to "Change password",
    "Gunakan setidaknya 8 karakter. Tautan pemulihan email juga akan membuka akun ini." to "Use at least 8 characters. The email recovery link will also open this account.",
    "Password baru" to "New password",
    "Konfirmasi password baru" to "Confirm new password",
    "Simpan password baru" to "Save new password",
    "Password minimal 8 karakter." to "Password must be at least 8 characters.",
    "Konfirmasi password tidak cocok." to "Password confirmation does not match.",
    "Password berhasil diperbarui." to "Password updated successfully.",
    "Pembayaran diverifikasi admin. Invoice resmi tersedia setelah tagihan lunas." to "Payment is verified by the administrator. The official invoice is available once the bill is paid.",
    "Pembayaran menunggu verifikasi admin. Tagihan belum lunas." to "Payment is awaiting administrator verification. The bill is not yet paid.",
    "Pembayaran online melalui Midtrans tersedia saat memilih metode pada tagihan." to "Online payment through Midtrans is available when you select a method on the bill.",
    "Pembayaran telah diverifikasi. Invoice resmi akan diterbitkan admin." to "Payment has been verified. The administrator will issue the official invoice.",
    "Penawaran servis yang dikirim admin akan muncul di sini untuk ditinjau sebelum invoice resmi dibuat." to "Service proposals from the administrator will appear here for review before an official invoice is created.",
    "Pengecekan mesin" to "Engine inspection",
    "Periksa rincian dan metode pembayaran sebelum menyetujui." to "Review the details and payment method before approving.",
    "Perlu bantuan? Hubungi NEW RAJAWALI MOTOR" to "Need help? Contact NEW RAJAWALI MOTOR",
    "Peta" to "Map",
    "Pilih Servis Mesin saat booking." to "Choose Engine Service when booking.",
    "Pilih layanan dan jadwal servis favoritmu." to "Choose your preferred service and appointment time.",
    "Pilih waktu yang nyaman." to "Choose a convenient time.",
    "Plat kendaraan" to "License plate",
    "QRIS belum diunggah admin." to "The administrator has not uploaded a QRIS image.",
    "Rincian invoice" to "Invoice details",
    "SIAP MELAYANI" to "READY TO SERVE",
    "LAYANAN POPULER" to "POPULAR SERVICES",
    "Lihat layanan ›" to "View service ›",
    "Setujui penawaran" to "Approve proposal",
    "Siap buat kendaraanmu kembali prima?" to "Ready to get your vehicle running like new?",
    "Status booking" to "Booking status",
    "Tanyakan servis, booking, atau cara menggunakan aplikasi." to "Ask about service, bookings, or how to use the app.",
    "Tolak" to "Reject",
    "Total penawaran" to "Proposal total",
    "Tulis pesan" to "Write a message",
    "Unggah bukti transfer agar admin dapat memverifikasi pembayaran." to "Upload transfer proof so the administrator can verify the payment.",
    "AKUN TERDAFTAR" to "REGISTERED ACCOUNTS",
    "AI OPERASIONAL" to "OPERATIONS AI",
    "Akses admin dibatasi" to "Admin access is restricted",
    "Aktifkan AI customer service dan perencana Telegram" to "Enable AI customer service and Telegram operations planning",
    "Aktifkan bot Telegram" to "Enable Telegram bot",
    "Atur metode pembayaran untuk customer:" to "Configure payment methods for customers:",
    "BUAT INVOICE SERVIS" to "CREATE SERVICE INVOICE",
    "Batas penawaran (YYYY-MM-DD, opsional)" to "Proposal deadline (YYYY-MM-DD, optional)",
    "Batas stok minimum" to "Minimum stock threshold",
    "Belum ada akun staf." to "No staff accounts yet.",
    "Belum dibayar" to "Unpaid",
    "CATAT MUTASI STOK" to "RECORD STOCK MOVEMENT",
    "CATAT PEMBAYARAN" to "RECORD PAYMENT",
    "CATAT PENGELUARAN" to "RECORD EXPENSE",
    "CUSTOMER SERVICE" to "CUSTOMER SERVICE",
    "Cantumkan nomor tagihan pada berita transfer." to "Include the invoice number in the transfer description.",
    "Catat stok" to "Record stock",
    "Catatan jika bukti ditolak" to "Note if proof is rejected",
    "Catatan penolakan (wajib jika ditolak)" to "Rejection note (required when rejecting)",
    "Cetak / Simpan laporan PDF" to "Print / Save PDF report",
    "Coba muat ulang konfigurasi" to "Try reloading the configuration",
    "Customer menyetujui dan mengirim bukti sebelum invoice resmi diterbitkan." to "The customer approves and submits proof before an official invoice is issued.",
    "Dana sudah diterima" to "Funds received",
    "Di kotak masuk chat, AI dapat menyusun draf berdasarkan percakapan pelanggan. Draf hanya mengisi kolom balasan dan tidak dikirim otomatis; admin tetap memeriksa dan menekan Kirim." to "In the chat inbox, AI can draft a reply based on the customer conversation. The draft only fills the reply field and is never sent automatically; an administrator must review and send it.",
    "Draf AI perlu ditinjau admin" to "AI drafts require administrator review",
    "Email staf" to "Staff email",
    "Endpoint OpenAI-compatible (HTTPS)" to "OpenAI-compatible endpoint (HTTPS)",
    "Hanya akun dengan role staf aktif yang dapat menggunakan bot." to "Only accounts with an active staff role can use the bot.",
    "Hapus lampiran" to "Remove attachment",
    "Hapus rincian" to "Remove detail",
    "Hapus transaksi dari riwayat?" to "Remove this transaction from the history?",
    "Harga jual (Rp)" to "Sale price (IDR)",
    "Harga pokok (Rp)" to "Cost price (IDR)",
    "Harga satuan (Rp)" to "Unit price (IDR)",
    "INVENTARIS" to "INVENTORY",
    "Instruksi customer service" to "Customer service instructions",
    "Jatuh tempo (YYYY-MM-DD, opsional)" to "Due date (YYYY-MM-DD, optional)",
    "Judul / keterangan penawaran" to "Proposal title / description",
    "KELOLA AKUN STAF" to "MANAGE STAFF ACCOUNTS",
    "KIRIM PENAWARAN TAGIHAN" to "SEND BILL PROPOSAL",
    "KONTAK CS & PEMBAYARAN CUSTOMER" to "CUSTOMER SUPPORT & PAYMENT SETTINGS",
    "Kirim penawaran ke customer" to "Send proposal to customer",
    "Konfigurasi AI agent" to "AI agent configuration",
    "Konfirmasi pembayaran manual?" to "Confirm manual payment?",
    "Konfirmasi status pembayaran" to "Confirm payment status",
    "Konfirmasi sudah dibayar" to "Confirm as paid",
    "LAPORAN PENDAPATAN HARIAN" to "DAILY REVENUE REPORT",
    "Lihat bukti pembayaran" to "View payment proof",
    "Lihat file bukti" to "View proof file",
    "Masuk dengan akun staf yang terdaftar." to "Sign in with a registered staff account.",
    "Masuk ke admin" to "Sign in to admin",
    "Memuat konfigurasi..." to "Loading configuration...",
    "Memuat laporan keuangan..." to "Loading financial report...",
    "Menunggu customer mengonfirmasi status pembayaran atau mengirim bukti." to "Waiting for the customer to confirm payment status or send proof.",
    "Midtrans memerlukan server key yang tersimpan di Supabase Edge Function Secrets." to "Midtrans requires a server key stored in Supabase Edge Function Secrets.",
    "Minta kirim ulang" to "Request resubmission",
    "Model AI" to "AI model",
    "Nama bank" to "Bank name",
    "Nama barang" to "Item name",
    "Nama pemasok" to "Supplier name",
    "Nama pemilik rekening" to "Account holder name",
    "Nominal (Rp)" to "Amount (IDR)",
    "Nominal awal dicatat sebagai pembayaran yang sudah diterima." to "The initial amount is recorded as a payment already received.",
    "Nominal diterima (Rp)" to "Amount received (IDR)",
    "Nomor WhatsApp CS" to "Customer service WhatsApp number",
    "Nomor ini dipakai tombol WhatsApp di aplikasi customer." to "This number is used by WhatsApp buttons in the customer app.",
    "Nomor rekening" to "Account number",
    "Objek JSON" to "JSON object",
    "Panel Operasional" to "Operations panel",
    "Pastikan dana untuk " to "Make sure the funds for ",
    "Pemasok: " to "Supplier: ",
    "Pemetaan Telegram ID ke UUID staf" to "Telegram ID to staff UUID mapping",
    "Petunjuk pembayaran" to "Payment instructions",
    "Rincian jasa / suku cadang" to "Labor / parts details",
    "Rincian tagihan diisi oleh admin." to "The administrator enters the bill details.",
    "Ringkasan keuangan" to "Financial summary",
    "Secret webhook Telegram" to "Telegram webhook secret",
    "Setujui" to "Approve",
    "Simpan & tampilkan ke customer" to "Save & show to customers",
    "Simpan barang" to "Save item",
    "Simpan pemasok" to "Save supplier",
    "Simpan pembayaran" to "Save payment",
    "Simpan pengeluaran" to "Save expense",
    "Status" to "Status",
    "Sudah dibayar" to "Paid",
    "Sudah diterima (Rp)" to "Amount received (IDR)",
    "Suhu jawaban customer (0–1)" to "Customer response temperature (0–1)",
    "TAMBAH BARANG" to "ADD ITEM",
    "TAMBAH PEMASOK" to "ADD SUPPLIER",
    "Tambahkan barang aktif sebelum mencatat mutasi." to "Add an active item before recording a stock movement.",
    "Telepon (opsional)" to "Phone (optional)",
    "Terbitkan invoice" to "Issue invoice",
    "Tidak ada invoice dengan sisa tagihan." to "No invoices have an outstanding balance.",
    "Tidak ada transaksi pada rentang tanggal ini." to "There are no transactions in this date range.",
    "Token bot Telegram" to "Telegram bot token",
    "Transaksi manual ini akan ditandai dibatalkan dan tidak lagi dihitung pada invoice. Jejaknya tetap disimpan untuk audit." to "This manual transaction will be marked as cancelled and excluded from the invoice. An audit trail will be retained.",
    "Uji AI" to "Test AI",
    "Undang staf" to "Invite staff",
    "Undang staf melalui Supabase Auth. Staf akan membuat password dari email undangan." to "Invite staff through Supabase Auth. Staff will create a password using the invitation email.",
    "Uraian" to "Description",
    "Uraian rincian" to "Line item description",
    "Uraian servis / invoice" to "Service / invoice description",
    "Webhook URL" to "Webhook URL",
    "Ya, hapus" to "Yes, remove",
    "+ Tambah rincian" to "+ Add detail",
    "API key provider" to "Provider API key",
    "Alasan" to "Reason",
    "Batal" to "Cancel",
    "Buka kotak masuk chat" to "Open chat inbox",
    "Ceritakan kendaraanmu." to "Tell us about your vehicle.",
    "Contoh: BCA" to "Example: BCA",
    "Hubungkan webhook Telegram" to "Connect Telegram webhook",
    "Invoice ID:" to "Invoice ID:",
    "Jumlah" to "Quantity",
    "Kategori" to "Category",
    "Keluar" to "Sign out",
    "Keluar dari panel admin" to "Sign out of admin panel",
    "Konfirmasi" to "Confirm",
    "LANGKAH" to "STEP",
    "Rawat kendaraan.\nJalan lebih tenang." to "Care for your vehicle.\nDrive with peace of mind.",
    "Referensi (opsional)" to "Reference (optional)",
    "SKU" to "SKU",
    "Satuan" to "Unit",
    "Secret disimpan di Supabase Vault dan tidak pernah ditampilkan kembali. Token bot yang pernah dibagikan harus dirotasi sebelum digunakan." to "Secrets are stored in Supabase Vault and are never displayed again. Any previously shared bot token must be rotated before use.",
    "Supaya kami bisa menyiapkan teknisi yang tepat." to "So we can prepare the right technician.",
    "Tahun (opsional)" to "Year (optional)",
    "0812 3456 7890 atau +62 812 3456 7890" to "0812 3456 7890 or +62 812 3456 7890",
    "Tutup" to "Close",
    "PILIH TANGGAL" to "CHOOSE DATE",
    "Pilih tanggal" to "Choose date",
    "Pilih booking" to "Select a booking",
    "Pilih metode pembayaran" to "Select a payment method",
    "Pilih metode pembayaran awal" to "Select an initial payment method",
    "Role staf" to "Staff role",
    "Gambar QRIS penawaran" to "Proposal QRIS image",
    "Pratinjau QRIS customer" to "Customer QRIS preview",
    "Avatar staf" to "Staff avatar",
    "Avatar profil" to "Profile avatar",
    "Gambar QRIS pembayaran" to "Payment QRIS image",
    "QRIS pembayaran NEW RAJAWALI MOTOR" to "NEW RAJAWALI MOTOR QRIS payment",
    "Pilih avatar" to "Choose avatar",
    "Ganti avatar" to "Change avatar",
    "Pratinjau foto baru" to "Preview new photo",
    "Simpan foto profil" to "Save profile photo",
    "Batalkan pilihan foto" to "Cancel photo selection",
    "Hapus foto profil" to "Remove profile photo",
    "Dipilih" to "Selected",
    "Profil & preferensi" to "Profile & preferences",
    "Simpan profil" to "Save profile",
    "Memuat booking dan data operasional..." to "Loading bookings and operations...",
    "Akses foto tidak dapat dipertahankan. Pilih file lain." to "Photo access could not be retained. Choose another file.",
    "Akses gambar tidak dapat dipertahankan. Pilih file lain." to "Image access could not be retained. Choose another file.",
    "Tidak ada booking" to "No bookings",
    "Belum ada barang inventaris." to "No inventory items yet.",
    "Belum ada pergerakan stok." to "No stock movements yet.",
    "Bukti menunggu verifikasi" to "Proof awaiting verification",
    "Profil staf berhasil disimpan." to "Staff profile saved.",
    "Profil staf gagal disimpan." to "Staff profile could not be saved.",
    "Foto profil berhasil diperbarui." to "Profile photo updated.",
    "Foto profil berhasil dihapus." to "Profile photo removed.",
    "Foto profil dihapus dari akun, tetapi file lama belum dapat dihapus." to "The profile photo was removed from the account, but the old file could not be deleted.",
    "CHAT ADMIN" to "ADMIN CHAT",
    "Bantuan langsung NEW RAJAWALI MOTOR" to "NEW RAJAWALI MOTOR live support",
    "Halo! Sampaikan pertanyaan Anda. Admin akan membalas di sini." to "Hello! Send us your question. An administrator will reply here.",
    "Masuk untuk chat langsung" to "Sign in to chat",
    "Percakapan langsung dengan admin tersedia setelah masuk agar riwayat pesan tersimpan aman." to "Direct chat with an administrator is available after signing in so your message history stays secure.",
    "Pesan dibalas admin melalui aplikasi ini. Tidak perlu pindah ke WhatsApp." to "Administrators reply in this app. No need to switch to WhatsApp.",
    "Membuka percakapan..." to "Opening conversation...",
    "Coba lagi" to "Try again",
    "Segarkan data" to "Refresh data",
    "Bulan sebelumnya" to "Previous month",
    "Bulan berikutnya" to "Next month",
    "Tulis pesan ke admin" to "Write a message to the administrator",
    "CHAT PELANGGAN" to "CUSTOMER CHAT",
    "Kotak masuk bantuan" to "Support inbox",
    "Belum ada pesan pelanggan." to "No customer messages yet.",
    "PERCAKAPAN" to "CONVERSATION",
    "Percakapan baru" to "New conversation",
    "Ketuk untuk melihat dan membalas" to "Tap to view and reply",
    "Balas pelanggan" to "Reply to customer",
    "Menyusun draf..." to "Preparing a draft...",
    "Buat draf balasan dengan AI" to "Draft a reply with AI",
    "Menyimpan profil..." to "Saving profile...",
    "Ada tetesan oli di area parkir" to "There are oil drips in the parking area",
    "Aki cepat habis atau lemah" to "The battery drains quickly or is weak",
    "Aki perlu jump start berulang" to "The battery needs repeated jump starts",
    "Aman di jalan" to "Safe on the road",
    "Asap knalpot berwarna tidak normal" to "The exhaust smoke is an unusual colour",
    "Ban depan terkikis di sisi tertentu" to "Front tyres wear on one side",
    "Bannya aus tidak merata" to "Tyres wear unevenly",
    "Berkendara lebih nyaman dan stabil" to "More comfortable and stable driving",
    "Berkendara nyaman" to "Comfortable driving",
    "Booking layanan ini" to "Book this service",
    "Bunyi dan getaran berkurang" to "Noise and vibration are reduced",
    "Bunyi dari area roda atau suspensi" to "Noises from the wheel or suspension area",
    "Bunyi saat melewati jalan bergelombang" to "Noise over uneven roads",
    "DETAIL LAYANAN" to "SERVICE DETAILS",
    "Diagnosa akurat" to "Accurate diagnosis",
    "Diagnosa sistem kelistrikan kendaraan, termasuk aki, pengisian, starter, dan komponen elektrik yang memengaruhi keandalan kendaraan." to "Diagnosis of the vehicle electrical system, including the battery, charging, starter, and electrical components that affect reliability.",
    "Diagnosa terarah sebelum penggantian part" to "Focused diagnosis before replacing parts",
    "Estimasi durasi dan biaya dikonfirmasi admin sebelum pengerjaan dimulai." to "Estimated duration and cost are confirmed by an administrator before work begins.",
    "Ganti Oli" to "Oil Change",
    "Gejala umum" to "Common symptoms",
    "Getaran di setir atau kabin" to "Vibration in the steering or cabin",
    "Getaran saat mengerem" to "Vibration while braking",
    "Getaran terasa di kabin saat idle" to "Vibration is felt in the cabin at idle",
    "Getaran terasa saat berakselerasi" to "Vibration is felt during acceleration",
    "Indikator kelistrikan menyala tidak wajar" to "Electrical indicators light up unexpectedly",
    "Ingin perawatan rutin sebelum perjalanan jauh" to "Routine maintenance before a long trip",
    "Jadwal ganti oli sudah terlewati" to "The oil change interval has been exceeded",
    "Jarak pengereman terasa memanjang" to "Braking distance feels longer",
    "Kaki-kaki" to "Suspension & Wheels",
    "Keausan ban lebih merata" to "Tyre wear becomes more even",
    "Keausan komponen terpantau" to "Component wear is monitored",
    "Kebocoran dapat ditemukan lebih awal" to "Leaks can be found earlier",
    "Kelistrikan" to "Electrical",
    "Kendaraan memantul berlebihan" to "The vehicle bounces excessively",
    "Kendaraan sulit atau tidak mau menyala" to "The vehicle is hard to start or will not start",
    "Kendaraan sulit masuk gigi tertentu" to "The vehicle is difficult to shift into certain gears",
    "Kendaraan terasa lambat merespons gas" to "The vehicle responds slowly to the accelerator",
    "Kendaraan terasa tidak stabil" to "The vehicle feels unstable",
    "Komponen bermasalah ditemukan lebih awal" to "Faulty components are found earlier",
    "Komponen paling bermasalah diprioritaskan" to "The most problematic components are prioritised",
    "Konsultasi keluhan dan riwayat perawatan" to "Discuss the complaint and maintenance history",
    "Konsumsi bahan bakar meningkat tanpa sebab jelas" to "Fuel consumption increases without a clear reason",
    "Konsumsi bahan bakar naik" to "Fuel consumption increases",
    "Lampu dan komponen listrik tidak berfungsi" to "Lights and electrical components do not work",
    "Lampu indikator mesin menyala" to "The engine warning light is on",
    "Lampu meredup saat mesin idle" to "Lights dim when the engine idles",
    "Lampu oli menyala saat idle" to "The oil light comes on at idle",
    "Lebih responsif" to "More responsive",
    "Manfaat" to "Benefits",
    "Masalah yang ditangani" to "Problems addressed",
    "Mesin bekerja lebih halus" to "The engine runs more smoothly",
    "Mesin bergetar atau berjalan tidak halus" to "The engine vibrates or runs roughly",
    "Mesin idle tidak stabil" to "The engine idles unevenly",
    "Mesin sering mati saat berhenti" to "The engine often stalls when stopping",
    "Mesin sulit menyala atau starter bekerja berat" to "The engine is hard to start or the starter struggles",
    "Mesin terasa lebih kasar saat bekerja" to "The engine feels rougher while running",
    "Mesin terlindungi dari keausan" to "The engine is protected from wear",
    "Oli mesin terlihat gelap atau berkurang" to "The engine oil looks dark or low",
    "Oli terasa encer atau berbau tidak normal" to "The oil feels thin or smells unusual",
    "Pedal rem terasa dalam atau kenyal" to "The brake pedal feels deep or spongy",
    "Pemakaian bahan bakar lebih terkendali" to "Fuel use becomes more controlled",
    "Pemeriksaan aki, pengisian, dan starter" to "Inspect the battery, charging, and starter",
    "Pemeriksaan kaki-kaki kendaraan untuk mengatasi bunyi, getaran, dan ketidakstabilan dengan tindakan yang sesuai kondisi komponen." to "Suspension and wheel inspection to resolve noises, vibration, and instability with actions suited to the component condition.",
    "Pemeriksaan kebocoran dan baut pembuangan" to "Check for leaks and the drain plug",
    "Pemeriksaan kondisi mesin dan komponen tune up" to "Inspect engine condition and tune-up components",
    "Pemeriksaan menyeluruh pada sistem mesin untuk menemukan sumber keluhan, lalu perbaikan disesuaikan dengan hasil diagnosa dan persetujuan Anda." to "A thorough inspection of the engine system to find the source of the complaint, followed by repairs based on the diagnosis and your approval.",
    "Pemeriksaan mesin dan sistem pendukung" to "Inspect the engine and supporting systems",
    "Pemeriksaan rem dan transmisi untuk memastikan kendaraan berhenti dengan aman dan perpindahan gigi bekerja halus." to "Brake and transmission inspection to ensure the vehicle stops safely and shifts smoothly.",
    "Pemeriksaan sistem rem dan kondisinya" to "Inspect the brake system and its condition",
    "Pemeriksaan suspensi, roda, dan lengan kaki-kaki" to "Inspect suspension, wheels, and suspension arms",
    "Pengecekan filter, busi, dan cairan" to "Check filters, spark plugs, and fluids",
    "Pengecekan fungsi kelistrikan akhir" to "Final electrical function check",
    "Pengecekan kemudi dan kestabilan kendaraan" to "Check steering and vehicle stability",
    "Pengecekan level cairan pendukung" to "Check supporting fluid levels",
    "Pengecekan level dan kondisi oli" to "Check oil level and condition",
    "Pengecekan transmisi dan perpindahan gigi" to "Check the transmission and gear changes",
    "Pengereman lebih aman dan konsisten" to "Safer and more consistent braking",
    "Penggantian oli dan filter oli" to "Replace oil and oil filter",
    "Penggantian oli dan filter oli sesuai kebutuhan kendaraan, dengan pengecekan kebocoran dan level cairan agar mesin terlindungi." to "Oil and oil filter replacement according to the vehicle needs, with leak and fluid-level checks to protect the engine.",
    "Pengukuran dan penelusuran rangkaian" to "Measure and trace the circuits",
    "Penjelasan temuan dan prioritas perbaikan" to "Explain findings and repair priorities",
    "Penjelasan temuan dan rekomendasi" to "Explain findings and recommendations",
    "Penjelasan temuan serta estimasi pekerjaan" to "Explain findings and estimate the work",
    "Penyetelan dasar sesuai kondisi kendaraan" to "Basic adjustment according to vehicle condition",
    "Perawatan berkala sudah waktunya dilakukan" to "Scheduled maintenance is due",
    "Perawatan berkala tercatat rapi" to "Scheduled maintenance is recorded properly",
    "Perawatan rutin" to "Routine maintenance",
    "Perbaikan atau penggantian sesuai persetujuan" to "Repair or replace as approved",
    "Perbaikan dan penyetelan sesuai persetujuan" to "Repair and adjust as approved",
    "Perbaikan tidak sekedar menebak" to "Repairs are not based on guesswork",
    "Performa dan respons mesin kembali normal" to "Engine performance and response return to normal",
    "Performa prima" to "Peak performance",
    "Perpindahan gigi lebih halus" to "Smoother gear changes",
    "Perpindahan gigi tidak halus" to "Gear changes are not smooth",
    "Prosedur pengerjaan" to "Service procedure",
    "Putaran mesin naik tanpa percepatan" to "Engine speed rises without acceleration",
    "Rem & Transmisi" to "Brakes & Transmission",
    "Rem berbunyi atau terasa bergetar" to "The brakes squeal or vibrate",
    "Respons gas lebih baik" to "Better accelerator response",
    "Ringkasan pekerjaan dan saran perawatan" to "Work summary and maintenance advice",
    "Risiko masalah lebih besar dicegah" to "The risk of bigger problems is reduced",
    "Risiko mogok berkurang" to "The risk of breakdown is reduced",
    "Riwayat perawatan rutin lebih tertata" to "Routine maintenance history is better organised",
    "Sekring sering putus" to "Fuses blow frequently",
    "Servis Mesin" to "Engine Service",
    "Setir bergetar atau berbelok tidak lurus" to "The steering vibrates or does not track straight",
    "Sirkulasi pelumasan tetap optimal" to "Lubrication circulation stays optimal",
    "Sistem pengisian diperiksa menyeluruh" to "The charging system is fully inspected",
    "Starter hanya berbunyi klik" to "The starter only clicks",
    "Suara mendesis atau berdecit" to "Hissing or squealing noises",
    "Suara mesin kasar, bergetar, atau tidak stabil" to "The engine sounds rough, vibrates, or runs unevenly",
    "Suara mesin lebih kasar dari biasanya" to "The engine is louder than usual",
    "Sulit menyalakan mesin saat dingin" to "The engine is hard to start when cold",
    "Sumber gangguan listrik ditemukan lebih tepat" to "Electrical faults are located more precisely",
    "Tarikan kendaraan terasa berat" to "The vehicle feels heavy to drive",
    "Temuan dan tindakan dijelaskan lebih dulu" to "Findings and work are explained in advance",
    "Tenaga mesin menurun dan akselerasi lemah" to "Engine power is reduced and acceleration feels weak",
    "Tune Up" to "Tune-up",
    "Tune up mengembalikan kenyamanan dan respons kendaraan melalui pemeriksaan komponen pembakaran, filter, cairan, dan penyetelan dasar." to "A tune-up restores comfort and response by checking combustion components, filters, fluids, and basic adjustments.",
    "Uji jalan dan pengecekan akhir" to "Road test and final check",
    "Uji jalan dan pengecekan keamanan" to "Road test and safety check",
    "Uji jalan singkat" to "Short road test",
    "Uji mesin dan pengecekan akhir" to "Engine test and final check",
    "Wawancara gejala dan riwayat kelistrikan" to "Discuss symptoms and electrical history",
    "Servis AC Mobil" to "Car AC Service",
    "Kabin kembali dingin" to "Cool cabin restored",
    "Inspeksi, pengisian freon, dan perbaikan AC mobil." to "Car AC inspection, refrigerant recharge, and repair.",
    "Pemeriksaan menyeluruh sistem AC mobil mulai dari kompresor, evaporator, dan condenser hingga filter kabin, disertai perbaikan bocor dan pengisian freon sesuai kondisi kendaraan." to "Full car AC inspection from compressor, evaporator, and condenser to cabin filter, including leak repair and refrigerant recharge as needed.",
    "AC tidak dingin atau hanya mengeluarkan angin" to "AC is not cold or only blows air",
    "Suhu kabin tidak turun meski AC dinyalakan lama" to "Cabin temperature stays warm even after running the AC for a long time",
    "Freon cepat habis karena kebocoran" to "Refrigerant runs out quickly because of a leak",
    "Kompresor berbunyi atau AC mati total" to "Noisy compressor or AC completely dead",
    "Udara dari ventilasi terasa hangat" to "Air from the vents feels warm",
    "Muncul bau apek dari AC" to "Musty smell from the AC",
    "Kompresor tidak berputar atau bersuara kasar" to "Compressor does not engage or sounds rough",
    "Kaca mobil cepat berembun dari dalam" to "Windows fog up quickly from inside",
    "Suhu kabin kembali dingin dan stabil" to "Cabin temperature is cold and stable again",
    "Sumber kebocoran freon ditemukan dan diperbaiki" to "The refrigerant leak source is found and repaired",
    "Performa kompresor diperiksa menyeluruh" to "Compressor performance is fully inspected",
    "Udara kabin lebih bersih dengan filter yang layak" to "Cleaner cabin air with a proper filter",
    "Inspeksi dan diagnosa sistem AC" to "Inspect and diagnose the AC system",
    "Pemeriksaan tekanan dan pengisian freon" to "Check pressure and recharge refrigerant",
    "Deteksi dan perbaikan kebocoran" to "Detect and repair leaks",
    "Pembersihan evaporator dan condenser" to "Clean the evaporator and condenser",
    "Pemeriksaan kompresor dan filter kabin" to "Inspect the compressor and cabin filter",
    "Uji suhu akhir di kabin" to "Final cabin temperature test",
    "Modifikasi Mobil" to "Car Modification",
    "Tampil beda, tetap aman" to "Stand out, safely",
    "Modifikasi eksterior, interior, dan pencahayaan." to "Exterior, interior, and lighting modifications.",
    "Modifikasi kendaraan untuk tampilan dan fungsi, mulai dari eksterior dan interior hingga upgrade pencahayaan serta pemasangan aksesori dengan memperhatikan keamanan instalasi." to "Vehicle modification for looks and function, from exterior and interior work to lighting upgrades and accessory installation with installation safety in mind.",
    "Tampilan kendaraan terasa standar dan membosankan" to "The vehicle looks plain and standard",
    "Pencahayaan malam hari kurang terang" to "Night-time lighting is not bright enough",
    "Aksesori yang diinginkan belum terpasang" to "Desired accessories are not installed yet",
    "Kenyamanan kabin ingin ditingkatkan" to "Cabin comfort needs improvement",
    "Lampu bawaan terasa kurang terang di malam hari" to "Stock lights feel dim at night",
    "Interior terasa polos dan kurang fungsional" to "The interior feels plain and less functional",
    "Pemasangan aksesori pernah gagal atau longgar" to "Accessory installation previously failed or came loose",
    "Tampilan mobil ingin dibedakan dari standar" to "You want the car to look different from stock",
    "Tampilan mobil lebih personal dan segar" to "The car looks more personal and fresh",
    "Pencahayaan dan visibilitas malam meningkat" to "Night lighting and visibility improve",
    "Aksesori terpasang rapi dan berfungsi baik" to "Accessories are installed neatly and work properly",
    "Bodi dan kelistrikan diperiksa sebelum pemasangan" to "Body and electrics are checked before installation",
    "Konsultasi konsep dan kebutuhan modifikasi" to "Consult on the modification concept and needs",
    "Pemeriksaan bodi dan kelistrikan kendaraan" to "Inspect the vehicle body and electrics",
    "Penjelasan opsi pemasangan dan estimasi" to "Explain installation options and the estimate",
    "Pemasangan sesuai persetujuan" to "Install as approved",
    "Uji fungsi dan pengecekan akhir" to "Function test and final check",
    "Body Repair & Cat" to "Body Repair & Paint",
    "Rapikan penampilan" to "Neaten the appearance",
    "Perbaikan bodi penyok dan pengecatan ulang." to "Dent body repair and repainting.",
    "Perbaikan kerusakan bodi seperti penyok dan panel yang tidak rata, dilanjutkan pengecatan ulang dan restorasi cat agar tampilan kendaraan kembali rapi dan warnanya segar." to "Repair body damage such as dents and uneven panels, followed by repainting and paint restoration so the vehicle looks neat again with fresh colour.",
    "Bodi penyok atau panel tidak rata" to "Dented body or uneven panels",
    "Cat baret, terkelupas, atau kusam" to "Scratched, peeling, or dull paint",
    "Warna cat tidak seragam antar panel" to "Paint colour mismatch between panels",
    "Tampilan kendaraan terlihat lelah dan tua" to "The vehicle looks tired and old",
    "Ada lekukan atau gelombang pada panel bodi" to "There are dents or waves on body panels",
    "Cat mengelupas sampai ke dasar" to "Paint is peeling down to the base",
    "Warna pudar karena usia dan cuaca" to "Colour faded by age and weather",
    "Panel bergeser atau celah tidak sejajar" to "Shifted panels or uneven gaps",
    "Permukaan bodi kembali rata dan rapi" to "Body surfaces are smooth and neat again",
    "Warna cat segar dan lebih seragam" to "Fresh, more uniform paint colour",
    "Perlindungan bodi dari korosi meningkat" to "Better body protection against corrosion",
    "Nilai tampilan kendaraan kembali naik" to "The vehicle appearance value goes back up",
    "Inspeksi kerusakan bodi dan cat" to "Inspect body and paint damage",
    "Perbaikan penyok dan panel sesuai kondisi" to "Repair dents and panels as needed",
    "Persiapan permukaan dan pendempulan" to "Surface preparation and filling",
    "Pengecatan dan penyelarasan warna" to "Painting and colour matching",
    "Poles akhir dan inspeksi hasil" to "Final polish and result inspection",
)

@Composable
internal fun localizedUiText(text: String): String =
    appText(text, LocalAppLanguage.current)

internal fun appText(text: String, language: AppLanguage): String {
    if (language != AppLanguage.ENGLISH) return text
    englishTranslations[text]?.let { return it }
    return when {
        text.startsWith("Halo, ") -> {
            val name = text.removePrefix("Halo, ")
            "Hello, ${if (name == "Pelanggan") "Customer" else name}"
        }
        text.startsWith("Atas nama ") -> "Account holder: ${text.removePrefix("Atas nama ")}"
        text.startsWith("Batas penawaran: ") -> "Proposal deadline: ${text.removePrefix("Batas penawaran: ")}"
        text.startsWith("Buka lampiran: ") -> "Open attachment: ${text.removePrefix("Buka lampiran: ")}"
        text.startsWith("Pilih ") -> "Select ${appText(text.removePrefix("Pilih "), language).replaceFirstChar(Char::lowercase)}"
        text.startsWith("Catatan admin: ") -> "Administrator note: ${text.removePrefix("Catatan admin: ")}"
        text.startsWith("Catatan pelanggan: ") -> "Customer note: ${text.removePrefix("Catatan pelanggan: ")}"
        text.startsWith("AKUN TERDAFTAR · ") -> "REGISTERED ACCOUNTS · ${text.removePrefix("AKUN TERDAFTAR · ")}"
        text.startsWith("LANGKAH ") && " DARI " in text -> text.replaceFirst("LANGKAH ", "STEP ").replace(" DARI ", " OF ")
        text.startsWith("Invoice resmi") -> text.replaceFirst("Invoice resmi", "Official invoice")
        text.startsWith("Invoice ID: ") -> text
        text.startsWith("Jatuh tempo ") -> "Due date ${text.removePrefix("Jatuh tempo ")}"
        text.startsWith("Metode: ") -> "Method: ${text.removePrefix("Metode: ")}"
        text.startsWith("Pastikan dana untuk ") ->
            text.replaceFirst("Pastikan dana untuk ", "Make sure the funds for ")
                .replace(" sudah benar-benar diterima sebelum menandai pembayaran ini lunas.", " have actually been received before marking this payment as paid.")
        text.startsWith("Pemasok: ") -> "Supplier: ${text.removePrefix("Pemasok: ")}"
        text.startsWith("Tanggal transaksi ") && " · Dikirim " in text ->
            text.replaceFirst("Tanggal transaksi ", "Transaction date ")
                .replace(" · Dikirim ", " · Sent ")
        text.startsWith("Sisa tagihan ") -> "Balance due ${text.removePrefix("Sisa tagihan ")}"
        text.startsWith("Status pembayaran sudah dikonfirmasi admin: ") ->
            "Payment status confirmed by the administrator: ${text.substringAfter(": ")}"
        text.startsWith("Total invoice ") -> text.replaceFirst("Total invoice", "Invoice total")
        text.startsWith("Total penawaran ") -> text.replaceFirst("Total penawaran", "Proposal total")
        text.startsWith("Total ") && text.count { it == '·' } == 0 -> text.replaceFirst("Total ", "Total ")
        text.startsWith("Total ") && " · Terbayar " in text ->
            text.replaceFirst("Total ", "Total ").replace(" · Terbayar ", " · Paid ")
        text.startsWith("Halo,") -> text.replaceFirst("Halo,", "Hello,")
        text.startsWith("Bukti menunggu verifikasi: ") ->
            text.replaceFirst("Bukti menunggu verifikasi:", "Proof awaiting verification:")
                .replace(". Nominal ini sudah dicadangkan dari sisa tagihan.", ". This amount has been reserved from the outstanding balance.")
        text.startsWith("Bukti sebesar ") ->
            text.replaceFirst("Bukti sebesar ", "Proof for ")
                .replace(" sudah dikirim. Admin akan memeriksa sebelum invoice diterbitkan.", " has been sent. The administrator will review it before issuing the invoice.")
        text.startsWith("Pembayaran telah diverifikasi. ") ->
            text.replaceFirst("Pembayaran telah diverifikasi.", "Payment has been verified.")
        text.startsWith("Tanggal transaksi: ") -> "Transaction date: ${text.removePrefix("Tanggal transaksi: ")}"
        text.startsWith("Total ") && " · Sisa " in text -> text.replace(" · Sisa ", " · Balance due ")
        text.startsWith("Bukti: ") -> text.replaceFirst("Bukti:", "Proof:")
        text.startsWith("Bukti ") && " sudah dikirim. Admin akan memeriksa" in text ->
            text.replaceFirst("Bukti ", "Proof ").replace(" sudah dikirim. Admin akan memeriksa", " has been sent. The administrator will review")
        text.startsWith("Terbayar ") && " · Sisa " in text -> text.replace("Terbayar ", "Paid ").replace(" · Sisa ", " · Balance due ")
        text.startsWith("Stok ") && " · Minimum " in text -> text.replaceFirst("Stok ", "Stock ").replace(" · Minimum ", " · Minimum ")
        text.startsWith("Biaya ") && " · Jual " in text -> text.replaceFirst("Biaya ", "Cost ").replace(" · Jual ", " · Sale ")
        text.startsWith("Bersih ") -> "Net ${text.removePrefix("Bersih ")}"
        Regex("""\d+ barang""").matches(text) -> text.replace(" barang", " items")
        Regex("""\d+ stok minimum / habis""").matches(text) -> text.replace(" stok minimum / habis", " low / out of stock")
        Regex("""\d+ pemasukan · \d+ pengeluaran""").matches(text) ->
            text.replace(" pemasukan", " income").replace(" pengeluaran", " expenses")
        text.startsWith("Pelanggan ") -> "Customer ${text.removePrefix("Pelanggan ")}"
        text.startsWith("Pesan baru · ") -> "New message · ${text.removePrefix("Pesan baru · ")}"
        text.startsWith("Perubahan ") -> text.replaceFirst("Perubahan ", "Change ")
        text.startsWith("Ref: ") -> text.replaceFirst("Ref: ", "Reference: ")
        text.startsWith("Hapus ") && text.endsWith(" tersimpan") ->
            "Remove ${text.removePrefix("Hapus ").removeSuffix(" tersimpan")} saved"
        text.startsWith("✓ Booking akan tersimpan di akun ") ->
            "✓ Your booking will be saved to the account ${text.removePrefix("✓ Booking akan tersimpan di akun ")}"
        text.startsWith("+ Tambah rincian") -> text.replaceFirst("+ Tambah rincian", "+ Add detail")
        else -> text
    }
}

@Composable
internal fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    val language = LocalAppLanguage.current
    MaterialText(
        text = appText(text, language),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style
    )
}
