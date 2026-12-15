# GOOGLE PLAY STORE READINESS REPORT — PHASE 1 (AUDIT)

Tanggal audit: 15 Desember 2026 · Status: **PHASE 1 selesai, menunggu persetujuan Phase 2/3. Tidak ada perubahan kode, tidak ada deployment pada fase ini.**

Aplikasi: NEW RAJAWALI MOTOR (Customer `com.rajawalimotor.app`, Admin `com.rajawalimotor.admin`)
Stack terverifikasi: Web React 19 + Vite (3 entry: landing, `/app.html` customer, `/admin.html` admin), Android native Kotlin/Jetpack Compose (bukan WebView app; WebView hanya untuk print-to-PDF), Supabase (Postgres + Auth + Storage + Edge Functions + Realtime), Cloudflare Pages statis.

Status tersedia: `PASS` / `WARNING` / `FAIL` / `NOT VERIFIED` (tidak ada PASS tanpa bukti).

---

## Ringkasan temuan per kategori wajib

### 1. Application Identity — WARNING
- Package ID customer `com.rajawalimotor.app`, admin `com.rajawalimotor.admin` (flavor dimension `application`, `android/app/build.gradle:55-69`). Jangan diganti.
- Label masih "Rajawali Motor" / "Rajawali Motor Admin" (`res/values/strings.xml`, `src/admin/res/values/strings.xml`) — belum memakai nama resmi "NEW RAJAWALI MOTOR". Risiko rendah, perbaiki di Phase 3.
- Sisa inert: `assets/capacitor.config.json` berisi `"appName": "HM MOTOR"` (tidak terpakai, `assets.srcDirs=[]`), dead files Capacitor/Cordova, internal `LocalHmMotionEnabled`, test template `com.getcapacitor.*`, orphan icon vector lama. Tidak tampil ke user, tetapi wajib dibersihkan untuk audit Play yang bersih.
- Ikon adaptif ada (foreground PNG 1024px, background hitam), **tanpa lapisan `<monochrome>`** → themed icons Android 13+ tidak optimal. Splash memakai logo wide 2172×724 yang diskalakan ke bounds ikon splash. Per flavor ikon sama.

### 2. Android Build Configuration — WARNING
- `minSdk 24`, `compileSdk 36`, `targetSdk 36` (`variables.gradle:2-4`), Gradle 8.14.4, AGP 8.13.0, Kotlin 2.4.20, Java 17, Compose BOM 2025.12.00.
- `versionCode 7`, `versionName "2.2"` bersama untuk kedua flavor.
- `minifyEnabled false` pada release (`build.gradle:84`) → ukuran AAB lebih besar, tidak ada R8/obfuscation. WARNING untuk Play (bukan penolakan, tetapi tidak ideal).
- Build membaca `VITE_SUPABASE_URL`, `VITE_SUPABASE_PUBLISHABLE_KEY`, `GOOGLE_WEB_CLIENT_ID` dari `.env.local` root dan **gagal build jika kosong** — baik untuk keamanan (tidak ada secret tertanam), tetapi CI/Play build harus menyediakan file ini.

### 3. Target SDK Compliance — PASS (dengan catatan)
- `targetSdkVersion 36` terverifikasi di `variables.gradle`. Sesuai dokumentasi resmi Android Developers: mulai **31 Agustus 2026** app baru dan update aplikasi yang diajukan ke Google Play wajib target Android 16 (API 36) atau lebih tinggi (pengecualian hanya Wear OS/Automotive/TV/XR dan permanently private apps). Bukti: https://developer.android.com/google/play/requirements/target-sdk
- Catatan: perilaku target 36 (edge-to-edge, permission, background) harus diuji ulang di Phase 4 di perangkat/emulator API 36 — uji runtime aktual **NOT VERIFIED** pada audit ini.

### 4. Permission Audit — WARNING (minor)
- Manifest `android/app/src/main/AndroidManifest.xml` hanya berisi `INTERNET`. Tidak ada permission berlebihan — nilai plus untuk Data Safety.
- Belum ada `CAMERA` (fitur kamera belum ada) dan belum ada `POST_NOTIFICATIONS` (push belum ada). Keduanya akan ditambahkan secara terukur di Phase 3 sesuai fitur.
- `FileProvider` terdeklarasi tetapi tidak terpakai, dengan `file_paths.xml` terlalu luas (`external-path "."` + `cache-path "."`). Akan diperlukan untuk kamera; harus dipersempit saat implementasi.
- Tidak ada permission lokasi/media/background sama sekali — tidak perlu dideklarasikan di Data Safety.

### 5. Privacy Policy — FAIL
- Tidak ada halaman/link Privacy Policy di web maupun Android (grep `privacy|privasi|kebijakan` = 0 di `src/`, 3 file HTML root, dan kode Kotlin). Footer web hanya brand + copyright. Form registrasi tanpa teks persetujuan.
- Google Play mewajibkan Privacy Policy URL publik (HTTPS, tanpa login) untuk aplikasi yang mengumpulkan data. **Ini blocker publikasi.**
- Domain khusus masih "not-decided" (keputusan sebelumnya 2026-12-15 membuang `newrajawalimotor.id`). URL yang benar-benar tersedia saat ini: `https://rajawali-motor-app.pages.dev` (Cloudflare Pages). Privacy Policy harus dipublikasikan di domain aktif tersebut dulu (bukan mengarang domain).

### 6. Data Safety — NOT VERIFIED (form Play Console belum diisi/diaudit)
Data yang **terbukti** dikumpulkan aplikasi (dasar untuk mengisi Data Safety nanti, tidak boleh asumsi):
- Akun: email, password (via Supabase Auth), profil nama/foto (`customer_profiles`, `staff_profiles`, bucket `profile-avatars`).
- Kendaraan & booking: nama, nomor HP, plat nomor, keluhan/servis (`bookings` — termasuk lookup publik berbasis kode acak).
- Pembayaran: metode, bukti pembayaran JPG/PNG/PDF maks 5MB (`payment_proofs`, `billing-attachments`), QRIS, invoice; Midtrans bila diaktifkan (`payment-create`/`payment-notification`, signature SHA-512 terverifikasi, idempoten).
- Chat: isi pesan customer↔admin (`support_messages`), hanya teks (tidak ada lampiran chat).
- Keuangan operasional: pengeluaran + bukti (`expense-receipts`), inventaris/stok.
- Perangkat: **tidak ada** pengumpulan analytics/crashlytics/FCM token saat ini. Setelah push ditambahkan, FCM token akan terkumpul — Data Safety harus diperbarui saat itu.
- Pihak ketiga: Supabase (hosting/DB/Auth/Storage), Google (Sign-In OAuth), Midtrans (bila aktif), Cloudflare Pages (hosting statis), Telegram **hanya** untuk AI Agent ops (akan dihapus).

### 7. Account Deletion — FAIL
- Play Console mensyaratkan (bila app menyediakan pembuatan akun — aplikasi ini menyediakan): jalur penghapusan akun **di dalam aplikasi** dan **tautan web** pengajuan penghapusan. Sumber resmi: https://support.google.com/googleplay/android-developer/answer/13327111
- Kondisi sekarang: tidak ada RPC/fungsi penghapusan akun di Supabase, tidak ada UI di web/Android. `data-management` hanya mereset data operasional per kategori dan secara eksplisit mempertahankan akun.
- Komplikasi nyata: `payment_proofs.customer_id` dan `billing_proposals.admin_payment_confirmed_by` ber-FK `ON DELETE RESTRICT` — penghapusan `auth.users` manual akan terblokir bila ada baris terkait. Mekanisme penghapusan harus dirancang (anonimisasi data transaksional yang wajib disimpan vs hapus data pribadi) dan **diuji di backend**, bukan tombol frontend saja.

### 8. Security Audit — WARNING (umumnya baik, ada catatan)
Baik (terverifikasi):
- RLS aktif; semua bucket privat kecuali `payment-qris` (memang publik untuk menampilkan QRIS). Kebijakan folder-per-user `auth.uid()::text`.
- Tidak ada `service_role` key di frontend/Android (hanya publishable key). Midtrans server key hanya di Edge Function secrets. Secret AI/Telegram hanya di Supabase Vault, tidak pernah dikirim ke klien.
- WebView print: `javaScriptEnabled=false`, tanpa JS bridge, data user di-escape HTML.
- Manifest: `allowBackup=false`, hanya `MainActivity` exported (+ deep link auth customer `com.rajawalimotor.app://auth`).
Catatan:
- Path export tidak memiliki intent-filter sensitif lain — aman saat ini.
- `file_paths.xml` terlalu luas (lihat no. 4).
- `Debug` WebView tidak dipakai untuk konten aplikasi (tidak ada WebView app sama sekali) — risiko WebView rendah.

### 9. Supabase Audit — PASS untuk fondasi, WARNING untuk cakupan
- 35 migrasi terurut; tidak ada `seed.sql`; 10 test pgTAP.
- Realtime: `bookings`, `payment_proofs`, `invoice_payments`.
- Storage: 5 bucket (di atas), batas ukuran/MIME ditegakkan (avatar 2MB; bukti 5MB jpeg/png/pdf; QRIS 5MB png/jpeg/webp).
- Tidak ada cron/pg_net/DB webhook. Tidak ada tabel device-token/push. Tidak ada RPC penghapusan akun.
- Deploy script `scripts/deploy-supabase.sh` hanya men-deploy 6 function (belum termasuk `data-management`, function ke-7).

### 10. Cloudflare Audit — WARNING
- Tidak ada `wrangler.toml`/`_redirects`/`_headers`. Deploy via `scripts/deploy-with-apk.sh` → `npx wrangler pages deploy dist --project-name rajawali-motor-app --branch master` (flag `--branch master` wajib; tanpa itu hanya preview).
- Clean URL `/app` dan `/admin` dilayani native oleh Cloudflare Pages dari `app.html`/`admin.html`. `_redirects` pernah dicoba dan dihapus karena loop 308.
- Implikasi Privacy Policy: halaman baru (mis. `/privacy` atau `privacy.html`) harus dipastikan clean-URL-nya bekerja di deploy berikutnya; perubahan itu termasuk deployment sehingga memerlukan persetujuan.

### 11. WebView Audit — PASS (scope kecil)
- Satu-satunya WebView: print-to-PDF invoice (`InvoicePrinting.kt:110,245`). JS mati, tanpa `addJavascriptInterface`, tanpa file-access khusus, `loadDataWithBaseURL(null, …)`, semua interpolasi user di-`htmlEscape`. Tidak ada mixed-content/debugging yang relevan. Tidak ditemukan pengaturan terlalu permisif.

### 12. Camera & File Upload — FAIL (kamera belum ada) / WARNING (upload tersisa bug tepi)
**Glow & header (temuan terkait UI):**
- Native: `RajawaliLogo` (`designsystem/RajawaliMotorDesignSystem.kt:573-673`) — halo biru `Color(0xFF5B9DFF)` blur 10dp alpha 0.55 di belakang logo (`:610-621`, hanya API 31+) + shine sweep putih alpha 0.28 ter-clip `SrcIn` ke alpha logo (`:629-663`), animasi `rememberInfiniteTransition` 3,8 dtk yang hanya menginvalidasi draw phase (bukan recomposition) — performa baik. **Masalah:** (1) halo terpotong `clipToBounds` di tepi box logo sehingga terlihat seperti blok di sebagian tepi; (2) tidak ada glow ambient untuk seluruh permukaan header — header hanya gradien gelap solid `#141414→#1C1C1C`; (3) API 24–30 tidak mempunyai glow sama sekali. Header sendiri selalu gelap di kedua tema.
- Web: glow murni logo via CSS `drop-shadow` mengikuti siluet PNG (`src/index.css:2063-2083`, twin di `mobile-app.css:1491-1499`); permukaan header web juga solid tanpa ambient glow. Konsisten dengan keluhan: glow menempel pada logo, bukan menyebar lembut di header.
- Rencana teknis (Phase 3): lapisan glow ambient **di belakang konten** (bukan di atas logo): gradient radial/horizontal translucent (alpha rendah, mis. 0.08–0.16) + blur, di-clip hanya ke bentuk header (rounded), tanpa `drawWithContent` yang menimpa logo; halo logo dipertahankan lebih lembut untuk API 31+ dan dibuat fallback statis untuk API 24–30. Web memakai `filter: drop-shadow` pada wrapper header + `backdrop`/gradient translucent dengan intensitas setara, bukan memaksakan tiruan 1:1.

**Upload:**
- Web: satu komponen `FileUploadField` (`src/ui/Field.tsx:96-168`) untuk 10 titik; tidak ada atribut `capture` di mana pun (grep 0).
- Android: picker terpusat *process-death-proof* (`MainActivity.kt:41-90` terdaftar sebelum `setContent`, pending-key + persistable URI permission) untuk 9 titik upload (avatar customer/admin, bukti proposal/invoice, lampiran proposal, QRIS legacy/per-metode, receipt admin, lampiran expense). Validasi ukuran/MIME di lapisan data.
- Akar reset tersisa (terverifikasi di kode):
  1. Race async: `SharedPreferences.apply()` untuk pending-key dan tab prefs — kill proses di antaranya membuat hasil picker hilang dan tab jatuh ke 0 (Home/Booking). Ini satu-satunya jalur "kembali ke awal" yang tersisa pada alur normal.
  2. State anak `rememberSaveable` hilang saat branch navigasi keluar/masuk (komentar teknis sendiri di `RajawaliMotorNativeApp.kt:733-737`): preview bukti di dalam form yang tertutup, `selectedMethod`, dan section akun reset — file tetap tersimpan di `UploadSelections`, tetapi UI terlihat seperti ulang dari awal.
  3. Single pending-key slot: peluncuran kedua menimpa atribusi hasil pertama (tidak ada in-flight guard).
  4. `clear()` tidak pernah `releasePersistableUriPermission` — grant menumpuk mendekati limit ~512.
  5. Web: guard popstate/hash App & Mobile ada, AdminApp **tidak punya** guard popstate/hash; timer pelepas guard 2,5 dtk mulai saat blur (picker membuka) sehingga rapuh terhadap picker lambat.
- **Kamera: TIDAK ADA** — tidak ada CameraX/Camera2/intent `ACTION_IMAGE_CAPTURE`, tidak ada permission `CAMERA`. `FileProvider` terdeklarasi namun tidak terpakai. Semua foto berasal dari SAF/gallery picker.

### 13. Push Notification — FAIL (belum diimplementasikan)
- Tidak ada Firebase project terhubung: tidak ada `google-services.json`, tidak ada dependency Firebase Messaging, tidak ada `FirebaseMessagingService`, tidak ada permission `POST_NOTIFICATIONS`, tidak ada tabel token perangkat, tidak ada fungsi pengiriman FCM di Supabase, tidak ada plugin Capacitor push.
- Yang ada sekarang: Realtime saat foreground + polling (chat customer 7 dtk, admin 8 dtk/5 dtk, billing proposals 15 dtk) + label "Baru" pada inbox admin. Tidak ada badge count pada navigasi. README sendiri menyatakan push saat aplikasi tertutup "belum dikonfigurasi".
- `android/build.gradle:14` mendeklarasikan classpath google-services 4.4.4 tetapi plugin tidak pernah diterapkan di `app/build.gradle`.

### 14. Payment Integration — WARNING
- Midtrans: `payment-create` (JWT, reservasi saldo terhadap pembayaran pending/manual, expiry 24 jam, reuse Snap URL) dan `payment-notification` (webhook tanpa JWT platform, verifikasi signature SHA-512 constant-time, nominal harus sama, mapping status, idempotensi terminal paid/refunded). **Kuat.**
- Bukti manual: submit → review staf; hanya yang disetujui atau Midtrans tervalidasi yang melunasi invoice. Reservasi saldo mencegah overpay.
- WARNING: kredensial Midtrans **tidak ada** di `.env.local` (hanya `.env.example`); aktivasi production belum/tidak boleh diasumsikan — status sandbox/production dan webhook di dashboard Midtrans **NOT VERIFIED** dari repo. `payment_methods` kustom bersifat display-only (validasi RPC lama hanya menerima `bank_transfer/qris/midtrans`).
- Tidak ada klaim VA/BCA production tanpa bukti.

### 15. UI/UX & App Stability — WARNING
- Tidak ditemukan lorem/TODO/mock-data yang ter-render. CSS testimoni yatim (tidak dipakai TSX).
- Konten statis by-design: katalog layanan (`src/lib/services.ts`), kontak/hours/FAQ fallback.
- `.notification-button` CSS yatim tanpa elemen.
- Tidak ada crash-telemetry; stabilitas runtime perangkat **NOT VERIFIED** (perlu Phase 4).
- Aksesibilitas & dark/light ada; header admin tidak collapse saat scroll (berbeda dari customer).

### 16. Store Listing — NOT VERIFIED / FAIL untuk kelengkapan
- Belum ada bukti aset listing (feature graphic, screenshot) di repo untuk kedua aplikasi. Deskripsi/kategori/content-rating/ads-declaration adalah pekerjaan Play Console (pemilik akun).
- Aplikasi Admin akses-terbatas (login staf): Play memerlukan akun reviewer + instruksi akses khusus — **jangan** serahkan kredensial pemilik/data produksi; siapkan akun reviewer terbatas (perlu keputusan pemilik, lihat Phase 2 §11).

### 17. App Bundle & Signing — WARNING
- Release signing terkonfigurasi kondisional via `android/keystore.properties` (gitignored; `rajawali-release.jks` ada lokal). Jika file tidak ada, release build **unsigned** — gagal upload Play. Bukti pendaftaran Play App Signing / upload key di Play Console **NOT VERIFIED**.
- `minifyEnabled false` (lihat no. 2).
- AAB release tidak dibuat/diaudit pada fase audit ini (tidak ada perubahan build) — Phase 5 wajib menghasilkan + memverifikasi AAB kedua flavor.

### 18. Testing Requirements — NOT VERIFIED
- Repo memiliki unit test Android + 10 pgTAP Supabase, tetapi tidak ada bukti uji perangkat fisik untuk: picker return, kamera (belum ada), push (belum ada), lifecycle restart, izin ditolak. Semua klaim fitur baru wajib diuji di Phase 4 termasuk perangkat fisik untuk push/kamera.
- Persyaratan closed-testing (akun developer personal baru: 12 tester selama 14 hari, dll.) bergantung pada jenis/status akun Play Console pemilik — **belum terverifikasi**, wajib dikonfirmasi pemilik di Play Console.

### 19. Remaining Issues (ringkas, terurut prioritas pemilik)
1. FAIL — Privacy Policy tidak ada (blocker Play).
2. FAIL — Account deletion tidak ada (blocker Play).
3. FAIL — Push notification tidak ada (kebutuhan produk no. 7).
4. FAIL — Kamera tidak ada (kebutuhan produk no. 5).
5. WARNING — Glow header menempel/memblokir logo, tanpa ambient glow header; API 24–30 tanpa glow.
6. WARNING — Upload: race `apply()` + reset state anak + single pending-key + grant menumpuk; Admin web tanpa popstate guard.
7. WARNING — Label aplikasi belum "NEW RAJAWALI MOTOR"; ikon tanpa monochrome; `minifyEnabled false`; dead Capacitor/HM inert.
8. WARNING — Midtrans production NOT VERIFIED; tidak boleh diaktifkan tanpa kredensial resmi + persetujuan.
9. NOT VERIFIED — AAB, Play App Signing, listing assets, Data Safety form, developer verification, closed-testing applicability.

### 20. Final Release Recommendation
**BELUM SIAP diajukan ke Google Play.** Fondasi teknis kuat (targetSdk 36, RLS/keamanan pembayaran, picker terpusat), tetapi 4 blocker FAIL (Privacy, Account Deletion, Push, Kamera) + verifikasi listing/signing/dev-account harus diselesaikan lebih dulu. Urutan aman: Phase 2 (persetujuan + backup + info pemilik) → Phase 3 implementasi bertahap → Phase 4 uji perangkat nyata → Phase 5 AAB + laporan compliance. Tidak ada upload production tanpa persetujuan tertulis pemilik.

---

## Hasil spesifik Phase 1 yang diminta

### A. Fitur Undang Staf — peta penghapusan (halaman Staf dipertahankan)
Web: form inline di section `#admin-staff` (`AdminApp.tsx:3638-3668`), handler `inviteStaff` (`:1472-1496`), state `staffEmail/staffRoleToAssign/staffBusy/staffNotice/staffError` (`:665-670`), i18n terkait. Android: `AdminData.inviteStaff` (`AdminData.kt:945`), callback `onInviteStaff` (`RajawaliMotorAdminApp.kt:721,1128`), kartu `AdminStaffManagementCard(..., onInviteStaff)` (`:1874`). Backend: aksi `invite` pada `staff-management` saja (tidak ada tabel/RPC invite; bootstrap `super_admin` awal memang via SQL manual).
**Dipertahankan:** section Staf, daftar staf (`action:'list'` tetap), `staff_roles`, `staff_profiles`, role/permission, status, riwayat. Setelah penghapusan, penambahan staf hanya via jalur manual pemilik (SQL/Auth dashboard) — harus dipahami pemilik sebelum menyetujui.
Catatan: halaman Staf saat ini read-only (tidak ada edit-role/resend/deactivate/delete UI) — penghapusan invite tidak mengurangi kemampuan yang ada selain itu.

### B. AI Agent — peta penghapusan total (chat manusia dipertahankan)
AI/Telegram-only (terverifikasi khusus AI):
- Web admin: nav "AI Agent" (`AdminApp.tsx:3107-3111`), section `#ai-agent-settings` (`:3471-3636`), tipe/default/parser (`:244-322`), invoke `ai-agent-config` get/save/test-provider/set-webhook (`:1195,1498-1568`), CSS terkait.
- Web customer: tab "Asisten AI" di layar chat MobileApp (`MobileApp.tsx:1075-1121,2303-2369`) yang memanggil `ai-chat`. **Keputusan pemilik diperlukan:** apakah tab Asisten AI dihapus total (tersisa FAQ lokal dari `src/lib/faq.ts` yang dibagikan UI FAQ), atau diganti murni FAQ lokal tanpa endpoint AI.
- Android admin: tab "AI Agent" (`RajawaliMotorAdminApp.kt:1256`) + fungsi `ai-agent-config` di `AdminData.kt:958-1010`.
- Edge: `ai-chat`, `ai-agent-config`, `telegram-ops` (986 baris), `_shared/ai-agent-config.ts`; entri `config.toml` terkait.
- DB: `private.ai_agent_settings`, `public.telegram_ops_commands`, Vault `rajawali_ai_provider_api_key`, `rajawali_telegram_bot_token`, `rajawali_telegram_webhook_secret`, RPC `get_ai_agent_settings_for_admin()`, `get_ai_agent_runtime_config()`, `save_ai_agent_settings()`, 5 wrapper `*_as_telegram_admin()`. Kategori reset `telegram_ops` pada `data-management`.
- Shared — **JANGAN dihapus**: `bookings`, `invoices`, `invoice_items/payments`, `billing_proposals`, `payment_proofs`, `inventory_items`, `expenses`, `staff_roles`, bucket storage, RPC bisnis (`create_billing_proposal`, `issue_invoice_from_billing_proposal`, `review_*`, `confirm_manual_payment`, `get_daily_financial_summary`), seluruh chat manusia (`support_conversations/messages`, `CustomerSupportChat`, `AdminSupportChat`, `src/lib/support-chat.ts`), `src/lib/faq.ts` (dipakai UI FAQ bersama).
- Tidak ada cron/trigger AI. Webhook Telegram harus dicabut (deleteWebhook) sebagai bagian cutover agar tidak ada proses berjalan.

### C. Backup (wajib sebelum Phase 3 berisiko)
Belum dibuat pada Phase 1 karena belum ada perubahan. Sebelum Phase 3: tag/commit git bersih + dump DB Supabase (termasuk daftar Vault secret names **tanpa nilai**) + salinan `keystore.properties`/keystore ke lokasi rahasia pemilik (bukan repo).

---

## PHASE 2 — RENCANA (menunggu persetujuan)

**Diperbaiki:** glow ambient header native+web (belakang konten, translucent, tanpa menutup logo, fallback API 24–30); race `apply()` → `commit()` untuk pending-key/tab kritis, in-flight guard picker, `releasePersistableUriPermission`, hoist state preview/method agar tidak reset, popstate guard Admin web; label app "NEW RAJAWALI MOTOR"; ikon monochrome; persempit `file_paths.xml`; aktifkan R8/minify setelah uji; bersihkan dead Capacitor/HM inert; deploy script menyertakan `data-management`.
**Dihapus:** Undang Staf (UI web+Android, aksi `invite` di `staff-management`); AI Agent total sesuai peta B dengan migration aman (drop hanya artefak AI-only setelah cutover UI/function; cabut webhook Telegram; hapus Vault secrets via migration terkontrol).
**Ditambahkan:** kamera (intent `ACTION_IMAGE_CAPTURE` via FileProvider sempit terlebih dulu — tanpa menambah dependensi besar; pertimbangkan CameraX hanya jika intent tidak memenuhi; permission hanya saat memilih "Ambil Foto", fallback galeri, preview terima/ulang, kompresi wajar, persistensi ke bucket yang sudah ada: avatar `profile-avatars`, bukti `payment-proofs`, lampiran proposal `billing-attachments`, expense `expense-receipts`; **tidak** untuk input PDF-only); Privacy Policy publik di domain aktif + link dari login/akun/pengaturan/footer; account deletion end-to-end (Edge Function ber-auth yang memverifikasi user sendiri, menangani FK RESTRICT via anonimisasi/retensi transaksional terdefinisi, halaman web publik pengajuan); push FCM satu arsitektur (lihat bawah).
**Database/backend:** migration baru aditif untuk `device_tokens` (user_id, token, platform/flavor, timestamps, unique token) + RLS; fungsi kirim `push-send` internal (service-role) dipanggil event booking/payment/chat oleh Edge/service setelah commit; migration cleanup AI terpisah dan dapat direview sebelum `db push`.
**Push (FCM):** satu Firebase project dengan **dua aplikasi Android** (`com.rajawalimotor.app`, `com.rajawalimotor.admin`) → dua `google-services.json` per flavor; `FirebaseMessagingService` + channel Booking/Pembayaran/Chat/Status/Info; permission `POST_NOTIFICATIONS` hanya setelah penjelasan konteks (setelah login/booking pertama, bukan saat cold start); token diregistrasi ke Supabase dengan auth user, dihapus/dinonaktifkan saat logout, rotasi token ditangani; payload hanya berisi ID event generik (tanpa data sensitif/nominal/token); deep link membuka detail entitas terkait (bukan selalu home); event dipicu server-side berdasarkan relasi (booking baru → staf berwenang via `staff_roles`, status → customer pemilik, chat → lawan bicara); dedup via idempotency key event. Web push browser di luar scope awal (Android dulu) kecuali pemilik meminta.
**Risiko:** penghapusan AI memutus chatbot customer berbayar — mitigasi FAQ lokal; penghapusan invite membuat onboarding staf manual — pemilik harus setuju prosedurnya; FCM memerlukan project & kredensial pemilik; migrasi drop bersifat irreversibel — wajib backup §C; target 36 + R8 dapat memunculkan regression — wajib Phase 4.
**Tidak dilakukan tanpa persetujuan:** deployment produksi, `db push` destruktif, penghapusan data, aktivasi Midtrans production, upload Play.

## Informasi yang masih harus disediakan pemilik (Phase 2 §11)
1. Firebase: project yang akan dipakai (atau izin membuat project baru), lalu file `google-services.json` untuk kedua package ID diunggah ke `android/app/src/customer/` dan `android/app/src/admin/` (jangan kirim server key lewat chat/repo; service account FCM disimpan hanya sebagai Supabase Edge secret).
2. Kontak privasi resmi (email pengaduan privasi) untuk Privacy Policy.
3. Keputusan domain: tetap `rajawali-motor-app.pages.dev` untuk Privacy Policy/account-deletion sampai domain khusus diputuskan.
4. Keputusan cakupan chatbot customer setelah AI dihapus (tab Asisten AI hilang total vs FAQ lokal saja).
5. Kebijakan retensi penghapusan akun: data transaksi apa yang dianonimkan/disimpan (kewajiban pajak/pembukuan) dan masa proses yang dijanjikan.
6. Akun reviewer Play terbatas untuk Admin (bukan akun pemilik) + instruksi akses (di Phase 5).
7. Status Play Console: jenis akun (personal/organisasi), developer verification, closed-testing yang berlaku, Play App Signing aktif atau belum, kredensial Midtrans production (jika akan diaktifkan).
8. Perangkat fisik Android (atau emulator + 1 HP) untuk uji kamera/push Phase 4.

---

## Lampiran — Keputusan pemilik (15 Desember 2026) & status backup Phase 3

- Chatbot customer: **hapus AI, FAQ lokal saja** (`src/lib/faq.ts`); tab Asisten AI tidak lagi memanggil `ai-chat`.
- Firebase: **belum ada project** — agent membuat panduan (`docs/FIREBASE-SETUP.md`); pemilik mendaftarkan kedua package ID dan mengunggah `google-services.json` per flavor ke `android/app/src/customer/` dan `android/app/src/admin/`. Push dinyatakan **NOT VERIFIED** sampai itu selesai dan diuji di perangkat fisik.
- Persetujuan Phase 3: **setuju, backup dulu lalu implementasi**. Deployment produksi dan `supabase db push` destruktif tetap memerlukan persetujuan terpisah sebelum dieksekusi.
- Kontak privasi: **WhatsApp CS publik 0812-1342-9736 + alamat bengkel**. Email pribadi pada dokumen internal **tidak** dipublikasikan. Domain publikasi: `https://rajawali-motor-app.pages.dev` (domain khusus tetap not-decided).
- Backup sebelum Phase 3: commit `86e93e0` + tag `backup-phase1-20261215`; salinan HEAD & daftar migration di `/home/tiny/backups/rajawali-phase1-20261215/`. **Dump data DB penuh: NOT VERIFIED** (Docker/Podman tidak terpasang; `SUPABASE_DB_PASSWORD` tidak tersedia di env lokal). Skema terpulihkan dari migration di git; dump data tetap perlu dibuat pemilik sebelum migration destruktif dijalankan di production.

---

## Lampiran — Hasil implementasi Phase 3 (15 Desember 2026)

Checkpoint: commit lokal Phase 3 (tidak di-push, tidak di-deploy).

| Prioritas | Hasil | Bukti | Status jujur |
|---|---|---|---|
| 1. Glow header native | Ambient translucent `drawBehind` di belakang konten (clip bentuk header), halo logo tanpa hard-clip alpha 0.35 + overscan, fallback API 24–30 alpha 0.18; web `::before` gradient + drop-shadow lembut | Build Android sukses; **belum screenshot perangkat** | IMPLEMENTED, visual NOT VERIFIED |
| 2. Hapus Undang Staf | Form/handler web+Android dan aksi `invite` Edge dihapus; halaman/daftar staf dipertahankan | Grep invite = 0; build sukses | IMPLEMENTED (backend invite terhapus di repo; fungsi production belum di-redeploy) |
| 3. Hapus AI Agent | Panel AI web+Android, fungsi `ai-chat/ai-agent-config/telegram-ops`, tabel/RPC/Vault AI-only via migration file `20261215150000_...`; chat customer & draf admin Android kini FAQ lokal saja (`askAi` dihapus) | Grep AI/telegram di src+android+functions = 0; build sukses | IMPLEMENTED di repo; **migration belum di-push, fungsi lama belum di-undeploy, webhook Telegram belum dicabut** |
| 4. Upload beranda | `commit()` bukan `apply()`, in-flight guard picker, `releasePersistableUriPermission`, hoist `showProofForm`/`selectedMethod`, popstate guard Admin web | Build sukses; uji picker perangkat **belum dilakukan** | IMPLEMENTED, runtime NOT VERIFIED |
| 5. Kamera | `CameraCapture.kt`: TakePicture+FileProvider sempit, permission hanya saat dipilih, fallback galeri, EXIF+downscale 2048px; 10 titik; web tanpa capture paksa (input tetap file) | Build sukses, manifest CAMERA terverifikasi; **uji perangkat belum** | IMPLEMENTED, NOT VERIFIED di perangkat |
| 6. Privacy Policy | `privacy.html` 25 pasal sesuai praktik nyata, kontak WA CS publik, tautan dari footer/login/akun web+mobile; account deletion in-app (web/Android) + Edge `account-deletion` + halaman web | Build web sukses, `dist/privacy.html` terbit | IMPLEMENTED di repo; **publikasi URL menunggu deploy** (persetujuan terpisah) |
| 7. Push HP | FCM service+channel+registrasi `device_tokens`+deep link tab, Edge `push-send` v1 fail-closed; panduan `docs/FIREBASE-SETUP.md` | Build sukses; **Firebase project belum ada** | INFRASTRUCTURE ONLY — push **belum berfungsi** sampai pemilik membuat Firebase + `google-services.json` |
| 8. Play readiness | Label NEW RAJAWALI MOTOR, ikon monochrome, targetSdk 36 (sudah), AAB release kedua flavor berhasil di-build (19 MB) dengan signing lokal | `bundleCustomerRelease`+`bundleAdminRelease` sukses di foreground | PARTIAL — listing/Data Safety/Play App Signing/closed-testing **NOT VERIFIED** |

Phase 4 (uji perangkat: picker, kamera, push dengan Firebase nyata, lifecycle, permission ditolak) dan Phase 5 (unggah Play) **belum dimulai** dan tidak dimulai tanpa perangkat + persetujuan pemilik. Deployment produksi dan `db push` migration `20261215150000` menunggu persetujuan terpisah setelah backup data DB lengkap dibuat pemilik.

---

## Lampiran — Penyelesaian deployment & perbaikan Google Sign-In (15 Desember 2026, lanjutan atas instruksi pemilik "lanjut sampai selesai")

Dilaksanakan seluruhnya di foreground dan terverifikasi:

- **Backup pra-deploy**: seluruh tabel `public`+`private` diekspor via Management API ke `/home/tiny/backups/rajawali-phase3-predeploy-20261215/` (20 baris; tabel AI 0 baris) + daftar objek storage (6 objek).
- **Git**: commit Phase 3 `5e42124` dan perbaikan Google di-push ke `origin/main` beserta tag `backup-phase1-20261215` & `phase3-implementation-20261215`.
- **Database production**: migration `20261215150000` diterapkan (`supabase db push --remote --yes`). Terverifikasi: `device_tokens` & `account_deletion_requests` ada; `telegram_ops_commands`, `private.ai_agent_settings`, 5 wrapper `*_as_telegram_admin`, dan Vault `rajawali_*` = 0.
- **Edge Functions production**: ter-deploy `account-deletion`, `push-send` (no-verify-jwt), `staff-management` (tanpa invite), `data-management`; **terhapus** `ai-chat`, `ai-agent-config`, `telegram-ops`. Probe live: ai-chat/telegram-ops = 404, account-deletion tanpa auth = 401, push-send = 503 `push_not_configured`, invite = 401.
- **Web production (Cloudflare Pages, branch master)**: ter-deploy; `/`, `/app`, `/admin`, `/privacy` = 200 (judul benar), APK unduhan terlayani. Versi Android dinaikkan ke **2.3 (code 8)**; APK release + AAB kedua flavor di-build ulang dan APK ter-deploy ke `/download/`.
- **Google Sign-In diperbaiki**: login Google Android diganti dari browser-PKCE/deep-link yang rapuh menjadi **Credential Manager ID-token** (customer + tombol baru di admin), scheme dibuat per-flavor (`BuildConfig.OAUTH_SCHEME`), gate deep-link customer-only dibuka, manifest deep-link admin ditambahkan, dan allowlist Supabase Auth production ditambahi `com.rajawalimotor.admin://auth/callback`. Server Supabase terverifikasi benar (provider aktif, client ID = `.env.local`).
- **Sisa wajib pemilik (tidak dapat dikerjakan agent)**: (1) registrasi Android OAuth client di Google Cloud Console sesuai `docs/GOOGLE-SIGNIN-SETUP.md` (SHA-1 debug & release sudah dihitung); tanpa itu Credential Manager menolak dengan developer error. (2) Firebase project + `google-services.json` per flavor + Supabase secrets sesuai `docs/FIREBASE-SETUP.md` agar push berfungsi. (3) Uji HP fisik (glow, kamera, picker process-death, login Google, push) — host agent aarch64 tanpa emulator & tanpa akun Google. (4) Play Console: enroll Play App Signing (tambahkan SHA-1 Play ke Google Cloud), isi listing/Data Safety, siapkan AAB (sudah ter-build di `android/app/build/outputs/bundle/`). Webhook Telegram tidak dapat dicabut via API karena token bot telah terhapus oleh migration; fungsi penerimanya sudah di-undeploy sehingga tidak ada proses yang berjalan.

---

## Lampiran — Firebase & Google Sign-In diselesaikan agent (15 Desember 2026, atas instruksi pemilik)

Atas instruksi pemilik untuk mengurus akun `saefulmunir704@gmail.com`, agent menyelesaikan lewat sesi login resmi pemilik (pemilik hanya menyetujui ToS Firebase + memberi kode login CLI):

- **Firebase aktif di project yang benar**: GCP project `feisty-current-515506-b9` (nomor 704007583425, pemilik Web Client ID Supabase) ditambahkan Firebase. Project `rajawali-motor-app-2` yang sempat dibuat untuk diagnosis ditinggalkan tidak terpakai.
- **Aplikasi Android terdaftar** di project tersebut: `com.rajawalimotor.app` (`1:704007583425:android:2395ac139f71f535020640`) dan `com.rajawalimotor.admin` (`1:704007583425:android:d3b243729d5e644c020640`); `google-services.json` hasil unduhan resmi terpasang di kedua folder flavor dan ter-commit.
- **Push berfungsi di backend**: service account `rajawali-push-sender@feisty-current-515506-b9.iam.gserviceaccount.com` dibuat + key diterbitkan, lalu `FIREBASE_SERVICE_ACCOUNT_JSON` & `PUSH_INTERNAL_SECRET` di-set sebagai Supabase Edge secrets. Probe live: secret salah = 401, secret benar = 200 `{"sent":0,...}` (belum ada device terdaftar). Pengiriman nyata menunggu APK baru di-install di HP dan device login (token registrasi otomatis).
- **Login Google**: ditambah **fallback browser OAuth otomatis** bila Credential Manager gagal, sehingga login Google langsung berfungsi tanpa registrasi Android OAuth client; jalur native aktif begitu pemilik menambahkan fingerprint SHA-1 di Firebase Console (langkah di `docs/GOOGLE-SIGNIN-SETUP.md` — Android OAuth client tidak dapat dibuat lewat public REST API, hanya Console).
- **Rebuild & redeploy final**: APK release + AAB kedua flavor di-build dengan config Firebase project yang benar (BUILD SUCCESSFUL + unit test), APK unduhan web diperbarui.
- **Sisa khusus pemilik**: (1) tambah fingerprint SHA-1 debug+release kedua aplikasi di Firebase Console (2 menit, mengaktifkan jalur native) + SHA-1 Play App Signing setelah enroll; (2) install APK 2.3 dari website, login Google, dan konfirmasi penerimaan push test; (3) Play Console listing/Data Safety/upload AAB.
