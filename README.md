# NEW RAJAWALI MOTOR — Workshop Management

Website bengkel NEW RAJAWALI MOTOR Kebumen berbasis React, TypeScript, Vite, Supabase, Framer Motion, dan lucide-react.

## Jalankan lokal

```bash
npm install
cp .env.example .env.local
npm run dev
```

Isi `VITE_SUPABASE_URL` dan `VITE_SUPABASE_PUBLISHABLE_KEY` dengan URL project dan publishable key Supabase. Keduanya dipakai oleh browser; jangan pernah menaruh `service_role` key atau secret pembayaran pada variabel `VITE_*`.

## Supabase

1. Jalankan semua file SQL pada `supabase/migrations/` melalui Supabase SQL Editor sesuai urutan nama file.
2. Pada Authentication → URL Configuration, atur Site URL dan redirect URL sesuai domain lokal/produksi.
3. Aktifkan provider Google di Dashboard Supabase dan isi OAuth Web Client ID serta Client Secret dari Google Cloud. Buat juga OAuth client bertipe Android dengan package `com.rajawalimotor.app` dan SHA-1 sertifikat signing aplikasi. Tambahkan Android Client ID dan Web Client ID pada konfigurasi Google provider Supabase. Google Sign-In native memakai Android Credential Manager lalu mengirim ID token langsung ke Supabase; aplikasi tidak membuka browser untuk login.
4. Isi `GOOGLE_WEB_CLIENT_ID` pada `.env.local` dengan Web Client ID yang sama. Nilai ini adalah client ID publik, bukan secret. Untuk versi debug, ambil SHA-1 melalui `./gradlew :app:signingReport` dari folder `android/`. Saat rilis, daftarkan pula SHA-1 sertifikat release/Play App Signing yang sesuai.
5. Di Authentication → URL Configuration, tambahkan URL website (`https://<domain-cloudflare>/`, `https://<domain-cloudflare>/app.html`) dan callback Android `com.rajawalimotor.app://auth` ke daftar redirect URLs. URI harus sama persis dengan callback yang dipakai aplikasi; callback ini dipakai oleh alur OAuth berbasis browser/deep link, sedangkan Google sign-in native Compose mengirim ID token langsung ke Supabase.
6. Aktifkan verifikasi email dan atur template/SMTP pada Supabase Auth.
7. Buat akun awal `super_admin` melalui Supabase Auth, lalu beri role sekali melalui SQL Editor:

   ```sql
   insert into public.staff_roles (user_id, role)
   values ('<AUTH_USER_UUID>', 'super_admin');
   ```

   Setelah bootstrap, onboarding staf bersifat manual: pemilik membuat akun Auth staf, lalu memberi role sekali melalui SQL Editor seperti contoh di atas (`admin`, `manager`, `cashier`, `mechanic`; akun pelanggan tidak diberi baris di `staff_roles`). Halaman Staf di dashboard admin hanya menampilkan direktori staf (`staff-management` aksi `list`, khusus `super_admin`); tidak ada fitur undang staf.
8. Terapkan seluruh migrasi secara berurutan. Deploy Edge Functions `staff-management`, `data-management`, `account-deletion`, `push-send`, `payment-create`, dan `payment-notification` (lihat `scripts/deploy-supabase.sh`). Firebase sudah dikonfigurasi pemilik (project `feisty-current-515506-b9`, secret Supabase terpasang — terverifikasi probe `push-send` menjawab `401` untuk secret salah, bukan `503 push_not_configured`); tinggal uji pengiriman end-to-end di perangkat fisik — lihat `docs/FIREBASE-SETUP.md`.
9. Kebijakan Privasi tersedia di `privacy.html` (URL produksi `https://rajawali-motor-app.pages.dev/privacy`), termasuk jalur Penghapusan Akun. Penghapusan akun dilakukan dari halaman Akun pelanggan/web (“Hapus akun”, terkonfirmasi) yang memanggil Edge Function `account-deletion`; data transaksi yang wajib disimpan dipertahankan dalam bentuk teranonimkan.

### Push notification (terkonfigurasi — menunggu uji perangkat)

Firebase project `feisty-current-515506-b9` sudah aktif: `google-services.json` per flavor terpasang (`android/app/src/customer/` dan `src/admin/`, plugin google-services hanya aktif bila keduanya ada), integrasi Android di `PushNotifications.kt` (FCM service, channel, permission `POST_NOTIFICATIONS` dengan penjelasan, registrasi token ke `public.device_tokens` saat login/rotasi), tabel `device_tokens` (migrasi Phase 3) terpasang, Edge Function `push-send` (FCM HTTP v1, auth `x-internal-secret`) ter-deploy, dan secret Supabase (`FIREBASE_SERVICE_ACCOUNT_JSON`, `PUSH_INTERNAL_SECRET`) sudah terpasang — terverifikasi probe HTTP `401 Unauthorized` untuk secret salah. Yang belum: uji pengiriman end-to-end di perangkat fisik (install APK rilis, login, pastikan baris token muncul, kirim tes) dan pembaruan Play Data Safety — lihat `docs/FIREBASE-SETUP.md`.

## Yang tersedia

- Landing page responsif tema gelap/terang, galeri, proses servis, FAQ, peta, dan WhatsApp.
- Portal customer dan dashboard admin web serta APK native menyediakan pilihan mode gelap/terang dan bahasa Indonesia/Inggris yang disimpan terpisah pada perangkat.
- Tombol layanan mengisi pilihan multi-layanan dan query `?layanan=<slug>`; tautan langsung membuka form dengan layanan terpilih.
- Booking tamu tetap tersedia. Akun pelanggan mendukung email/password, Google OAuth, reset password, profil, kendaraan, booking dan invoice yang terlihat menurut kebijakan RLS. Pembaruan status booking memakai Supabase Realtime.
- Aplikasi pelanggan tersedia di `/` dan dashboard staf web di `/admin.html`; keduanya memakai project Supabase dan domain/server yang sama. Invoice web dibuat dari rincian jasa, tenaga kerja, suku cadang, biaya, pajak, dan diskon; total dihitung dan dinomori oleh database. Pembayaran awal, pembayaran sebagian/lunas, pengeluaran, piutang, arus kas bulanan, riwayat pembayaran, pratinjau cetak, dan simpan sebagai PDF tersedia di dashboard web. Dashboard juga menyediakan katalog barang, pemasok, batas stok minimum, pencatatan stok masuk/pemakaian/retur/penyesuaian, dan riwayat mutasi.
- Portal pelanggan menampilkan tagihan dengan metode yang dipublikasikan admin. Untuk transfer/QRIS, customer mengunggah bukti JPG/PNG/PDF (maksimal 5 MB); bukti berstatus menunggu sampai staf keuangan meninjau dan menyetujuinya. Hanya bukti yang disetujui atau pembayaran Midtrans tervalidasi yang dicatat lunas. Nomor dan rincian invoice resmi ditampilkan setelah lunas.
- APK admin dapat menyertakan satu gambar atau PDF (maksimal 5 MB) pada penawaran tagihan. Customer dapat menyetujui/menolak, mengonfirmasi belum membayar, atau mengirim bukti transfer; admin memilih status sudah/belum dibayar sebelum menerbitkan invoice. Lampiran disimpan pada bucket privat dan hanya dapat dibuka oleh staf serta customer pemilik penawaran.
- APK Android memakai Kotlin dan Jetpack Compose, bukan WebView atau Capacitor. Kalender booking dan tanggal transaksi menggunakan kalender Compose native. APK pelanggan mencakup booking tamu/akun, pencarian status, riwayat akun, login email dan Google native, persetujuan penawaran tagihan, unggah bukti transfer/QRIS beserta status review, checkout Midtrans bila diaktifkan, serta rincian invoice setelah diterbitkan. APK admin dapat membuka bukti dan lampiran privat melalui signed URL, meninjau bukti, memilih status pembayaran penawaran sebelum menerbitkan invoice, void transaksi manual dengan jejak audit, mengatur metode pembayaran dan nomor CS, serta melihat direktori staf khusus super admin (onboarding staf manual melalui Supabase Auth/SQL).
- Asisten chat pelanggan bersifat lokal (FAQ di `src/lib/faq.ts`, tanpa layanan AI eksternal) dan tersedia tanpa login. Pelanggan yang masuk juga dapat memilih **Chat langsung dengan admin**; pesan tersimpan di Supabase dan admin dapat membalas melalui inbox aplikasi.
- Push notification: Firebase/FCM sudah dikonfigurasi end-to-end di kode dan backend (lihat bagian Push notification di atas) — tersisa uji pengiriman di perangkat fisik. Unggahan foto saat ini berasal dari pemilih berkas/galeri; kamera dalam aplikasi belum tersedia.
- Kebijakan Privasi: <https://rajawali-motor-app.pages.dev/privacy> (berkas `privacy.html`). Penghapusan akun tersedia dari halaman Akun (“Hapus akun”) dan dijelaskan pada bagian Penghapusan Akun di halaman tersebut.
- Website publik dan admin tetap berbasis web; portal pelanggan web tersedia di `/app.html` dan `/app`.

## Pembayaran customer

Admin mengatur metode yang tampil ke customer (transfer bank, QRIS, dan/atau Midtrans), nomor CS, serta informasi rekening/QRIS dari dashboard. Gambar QRIS dapat diunggah sebagai PNG/JPG/WebP hingga 5 MB ke bucket Supabase yang hanya dapat ditulis staf berwenang. Untuk transfer/QRIS, customer mengirim bukti JPG/PNG/PDF hingga 5 MB ke bucket privat; tabel dan Storage dibatasi dengan RLS. Admin memeriksa penerimaan dana, lalu menyetujui atau menolak bukti dengan catatan. Bukti berstatus `pending` tidak dianggap lunas dan reservasi saldo invoice mencegah pencatatan pembayaran melebihi tagihan. Hanya bukti yang disetujui atau callback Midtrans tervalidasi yang menandai pembayaran lunas. Pembatalan pembayaran manual menghilangkannya dari riwayat aktif, tetapi mempertahankan jejak audit. Jangan mengaktifkan Midtrans di pengaturan publik sebelum `MIDTRANS_SERVER_KEY`, mode sandbox/production, URL webhook, dan deployment kedua Edge Function pembayaran sudah benar.

Fase berikutnya masih diperlukan untuk work order/penugasan mekanik, CRM/retensi, notifikasi otomatis, RBAC per-tindakan yang dapat dikelola dari UI, serta audit trail umum. Belum ada sinkronisasi langsung ke akuntansi eksternal, email otomatis, atau WhatsApp Business API. Proyek yang ada menggunakan Vite, bukan Next.js App Router; redesain ini mempertahankan runtime yang sudah dipakai agar booking dan dashboard tidak perlu direplatform secara berisiko.

## Build dan deploy

```bash
npm run lint
npm run build
npm run preview
```

### Cloudflare Pages

Situs produksi: https://rajawali-motor-app.pages.dev

Customer: https://rajawali-motor-app.pages.dev/app

Admin: https://rajawali-motor-app.pages.dev/admin

Privacy Policy: https://rajawali-motor-app.pages.dev/privacy (`privacy.html`; clean URL `/privacy` bergantung pada perilaku extensionless Cloudflare Pages, `/privacy.html` juga bekerja)

Web dibangun sebagai situs statis ke folder `dist`. Untuk rilis berikutnya:

```bash
npx wrangler pages deploy dist --project-name rajawali-motor-app --branch master
```

Catatan: project Cloudflare memakai branch produksi `master`; tanpa `--branch master` deployment masuk sebagai preview dan alias produksi tidak berubah.

### Download APK Android di website

Website & webapp menyimpan/**menyajikan** file APK Android rilis terbaru untuk diunduh customer:

- Customer landing (`/`) & webapp (`/app`): tombol **Unduh Aplikasi Android** → `https://rajawali-motor-app.pages.dev/download/NEW-RAJAWALI-MOTOR-CUSTOMER-release.apk`
- Web admin (login staf): tautan **Unduh Aplikasi Admin (Android)** → `https://rajawali-motor-app.pages.dev/download/NEW-RAJAWALI-MOTOR-ADMIN-release.apk`

Versi & URL terpusat di `src/lib/app-release.ts`. **Cara developer memperbarui APK yang diunduh customer:** (1) bump `versionCode`/`versionName` di `android/app/build.gradle`, (2) sesuaikan konstanta di `src/lib/app-release.ts`, (3) build `./gradlew :app:assembleCustomerRelease :app:assembleAdminRelease`, (4) jalankan `scripts/deploy-with-apk.sh` (menyalin kedua APK signed ke `dist/download/` lalu deploy ke Cloudflare Pages produksi). Customer memasang file baru di atas versi lama (sertifikat penandatangan sama `CN=NEW RAJAWALI MOTOR`, data aplikasi tetap); belum ada pemeriksa-update otomatis di dalam aplikasi.

Bangun aplikasi dengan `VITE_SUPABASE_URL` serta `VITE_SUPABASE_PUBLISHABLE_KEY` tersedia di environment build. Cloudflare Pages menyajikan `/app` dan `/admin` sebagai clean URLs untuk file HTML terkait. Domain produksi sudah ditambahkan sebagai Site URL dan allowed redirect URL di Supabase Authentication → URL Configuration. Google OAuth tetap menggunakan callback Supabase.

### Build APK Android native

Jalankan dari folder `android/` setelah menyiapkan Java 17, Android SDK, dan `GOOGLE_WEB_CLIENT_ID` di `.env.local`:

```bash
./gradlew :app:assembleCustomerDebug :app:assembleAdminDebug
```

Build Android membaca URL Supabase, publishable key, dan Web Client ID dari `.env.local` di root proyek. Hanya publishable key dan ID OAuth publik yang dimasukkan ke aplikasi; jangan gunakan `service_role` key, Google Client Secret, atau kredensial Midtrans pada klien. APK debug pelanggan dan admin dihasilkan di `android/app/build/outputs/apk/customer/debug/` dan `android/app/build/outputs/apk/admin/debug/`.

Deploy seluruh isi `dist` pada satu domain agar halaman `/`, `/admin.html`, dan `/app.html` sama-sama tersedia. Terapkan migrasi di Supabase sebelum deploy aplikasi. Akun pelanggan dibuat dari tombol **Masuk**; setelah bootstrap super admin, penambahan staf dilakukan manual oleh pemilik melalui Supabase Auth/SQL (halaman Staf hanya direktori).
