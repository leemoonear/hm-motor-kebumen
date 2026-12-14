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
3. Aktifkan provider Google di Dashboard Supabase dan isi OAuth Web Client ID serta Client Secret dari Google Cloud. Buat juga OAuth client bertipe Android dengan package `com.hmmotor.app` dan SHA-1 sertifikat signing aplikasi. Tambahkan Android Client ID dan Web Client ID pada konfigurasi Google provider Supabase. Google Sign-In native memakai Android Credential Manager lalu mengirim ID token langsung ke Supabase; aplikasi tidak membuka browser untuk login.
4. Isi `GOOGLE_WEB_CLIENT_ID` pada `.env.local` dengan Web Client ID yang sama. Nilai ini adalah client ID publik, bukan secret. Untuk versi debug, ambil SHA-1 melalui `./gradlew :app:signingReport` dari folder `android/`. Saat rilis, daftarkan pula SHA-1 sertifikat release/Play App Signing yang sesuai.
5. Di Authentication → URL Configuration, tambahkan URL website (`https://<domain-cloudflare>/`, `https://<domain-cloudflare>/app.html`) dan callback Android `com.hmmotor.app://auth` ke daftar redirect URLs. URI harus sama persis dengan callback yang dipakai aplikasi; callback ini dipakai oleh alur OAuth berbasis browser/deep link, sedangkan Google sign-in native Compose mengirim ID token langsung ke Supabase.
6. Aktifkan verifikasi email dan atur template/SMTP pada Supabase Auth.
7. Buat akun awal `super_admin` melalui Supabase Auth, lalu beri role sekali melalui SQL Editor:

   ```sql
   insert into public.staff_roles (user_id, role)
   values ('<AUTH_USER_UUID>', 'super_admin');
   ```

   Setelah bootstrap, super admin dapat mengundang staf melalui dashboard admin web atau Android. Role yang dapat diberikan: `admin`, `manager`, `cashier`, dan `mechanic`; akun pelanggan tidak diberi baris di `staff_roles`.
8. Terapkan seluruh migrasi secara berurutan. Deploy Edge Functions `staff-management`, `ai-chat`, `ai-agent-config`, `payment-create`, `payment-notification`, dan `telegram-ops` sebelum mengaktifkan fitur terkait. `ai-agent-config` dan `telegram-ops` membutuhkan runtime Supabase secret key di sisi server.
9. Super admin mengatur model, endpoint, API key provider, prompt customer service, token bot, secret webhook, dan pemetaan staf dari tab **AI Agent** di dashboard web atau APK admin. Secret dienkripsi di Supabase Vault dan nilainya tidak pernah dikirim kembali ke klien. Simpan perubahan lalu uji provider dan hubungkan webhook dari panel tersebut.

### Agent operasional Telegram

Agent hanya merespons chat pribadi dan akun staf yang dipetakan secara eksplisit. Permintaan yang mengubah data selalu menampilkan pratinjau dan memerlukan tombol **Konfirmasi** atau **Batalkan**; RPC database memeriksa kembali role dan ketentuan bisnis saat dijalankan. Operasi yang tersedia mencakup ringkasan/daftar booking, ubah status, buat penawaran, terbitkan invoice, tinjau bukti pembayaran, konfirmasi pembayaran manual, serta undang staf (khusus `super_admin`). Approval kedaluwarsa setelah 10 menit.

1. Terapkan migrasi dan deploy function:

   ```bash
   supabase functions deploy ai-chat --use-api
   supabase functions deploy ai-agent-config --use-api
   supabase functions deploy telegram-ops --no-verify-jwt --use-api
   ```

   `telegram-ops` mematikan pemeriksaan JWT platform karena pemanggilnya Telegram; function memverifikasi header `X-Telegram-Bot-Api-Secret-Token` sebelum membaca payload.
2. Dari tab **AI Agent** sebagai super admin, simpan API key provider dan konfigurasi model. Buat bot melalui [@BotFather](https://t.me/BotFather), masukkan token bot dan secret webhook acak (huruf, angka, `_` atau `-`), lalu aktifkan Telegram.
3. Kirim `/start` ke bot. Masukkan Telegram ID yang ditampilkan dan UUID akun staf aktif ke pemetaan JSON pada panel; simpan. Tekan **Hubungkan webhook Telegram** untuk mengatur endpoint secara otomatis. Jangan masukkan token ke Git, URL, atau pesan chat.
4. Uji koneksi provider dan kirim `/summary` atau `/bookings` terlebih dahulu. Uji mutasi memakai data non-produksi dan pastikan rincian tombol approval benar. Jangan gunakan approval Telegram sebagai pengganti pemeriksaan fisik bukti pembayaran.

## Yang tersedia

- Landing page responsif tema gelap/terang, galeri, testimoni, proses servis, FAQ, peta, dan WhatsApp.
- Portal customer dan dashboard admin web serta APK native menyediakan pilihan mode gelap/terang dan bahasa Indonesia/Inggris yang disimpan terpisah pada perangkat.
- Tombol layanan mengisi pilihan multi-layanan dan query `?layanan=<slug>`; tautan langsung membuka form dengan layanan terpilih.
- Booking tamu tetap tersedia. Akun pelanggan mendukung email/password, Google OAuth, reset password, profil, kendaraan, booking dan invoice yang terlihat menurut kebijakan RLS. Pembaruan status booking memakai Supabase Realtime.
- Aplikasi pelanggan tersedia di `/` dan dashboard staf web di `/admin.html`; keduanya memakai project Supabase dan domain/server yang sama. Invoice web dibuat dari rincian jasa, tenaga kerja, suku cadang, biaya, pajak, dan diskon; total dihitung dan dinomori oleh database. Pembayaran awal, pembayaran sebagian/lunas, pengeluaran, piutang, arus kas bulanan, riwayat pembayaran, pratinjau cetak, dan simpan sebagai PDF tersedia di dashboard web. Dashboard juga menyediakan katalog barang, pemasok, batas stok minimum, pencatatan stok masuk/pemakaian/retur/penyesuaian, dan riwayat mutasi.
- Portal pelanggan menampilkan tagihan dengan metode yang dipublikasikan admin. Untuk transfer/QRIS, customer mengunggah bukti JPG/PNG/PDF (maksimal 5 MB); bukti berstatus menunggu sampai staf keuangan meninjau dan menyetujuinya. Hanya bukti yang disetujui atau pembayaran Midtrans tervalidasi yang dicatat lunas. Nomor dan rincian invoice resmi ditampilkan setelah lunas.
- APK admin dapat menyertakan satu gambar atau PDF (maksimal 5 MB) pada penawaran tagihan. Customer dapat menyetujui/menolak, mengonfirmasi belum membayar, atau mengirim bukti transfer; admin memilih status sudah/belum dibayar sebelum menerbitkan invoice. Lampiran disimpan pada bucket privat dan hanya dapat dibuka oleh staf serta customer pemilik penawaran.
- APK Android memakai Kotlin dan Jetpack Compose, bukan WebView atau Capacitor. Kalender booking dan tanggal transaksi menggunakan kalender Compose native. APK pelanggan mencakup booking tamu/akun, pencarian status, riwayat akun, login email dan Google native, persetujuan penawaran tagihan, unggah bukti transfer/QRIS beserta status review, checkout Midtrans bila diaktifkan, serta rincian invoice setelah diterbitkan. APK admin dapat membuka bukti dan lampiran privat melalui signed URL, meninjau bukti, memilih status pembayaran penawaran sebelum menerbitkan invoice, void transaksi manual dengan jejak audit, mengatur metode pembayaran dan nomor CS, serta mengundang staf khusus super admin.
- Chatbot customer memakai Edge Function `ai-chat`; super admin mengelola provider, model, suhu, prompt, dan konfigurasi Telegram dari aplikasi admin. Agent operasional memakai model itu untuk menyusun rencana terbatas; ia tidak boleh menjalankan operasi di luar daftar, dan semua mutasi menunggu persetujuan admin di Telegram.
- Dari layar FAQ, pelanggan yang masuk dapat memilih **Chat langsung dengan admin**. Pesan tersimpan di Supabase dan admin dapat membalas melalui inbox aplikasi; badge dan notifikasi dalam aplikasi diperbarui dengan polling saat aplikasi admin berjalan. Push notification saat aplikasi tertutup belum dikonfigurasi.
- Website publik dan admin tetap berbasis web; portal pelanggan web tersedia di `/app.html` dan `/app`.
- Copy testimoni saat ini hanya contoh tampilan; ganti dengan ulasan pelanggan yang telah disetujui sebelum website dipublikasikan.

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

Situs produksi: https://hm-motor-kebumen-app-3hh.pages.dev

Customer: https://hm-motor-kebumen-app-3hh.pages.dev/app

Admin: https://hm-motor-kebumen-app-3hh.pages.dev/admin

Web dibangun sebagai situs statis ke folder `dist`. Untuk rilis berikutnya:

```bash
npx wrangler pages deploy dist --project-name hm-motor-kebumen-app --branch master
```

Catatan: project Cloudflare memakai branch produksi `master`; tanpa `--branch master` deployment masuk sebagai preview dan alias produksi tidak berubah.

Bangun aplikasi dengan `VITE_SUPABASE_URL` serta `VITE_SUPABASE_PUBLISHABLE_KEY` tersedia di environment build. Cloudflare Pages menyajikan `/app` dan `/admin` sebagai clean URLs untuk file HTML terkait. Domain produksi sudah ditambahkan sebagai Site URL dan allowed redirect URL di Supabase Authentication → URL Configuration. Google OAuth tetap menggunakan callback Supabase.

### Build APK Android native

Jalankan dari folder `android/` setelah menyiapkan Java 17, Android SDK, dan `GOOGLE_WEB_CLIENT_ID` di `.env.local`:

```bash
./gradlew :app:assembleCustomerDebug :app:assembleAdminDebug
```

Build Android membaca URL Supabase, publishable key, dan Web Client ID dari `.env.local` di root proyek. Hanya publishable key dan ID OAuth publik yang dimasukkan ke aplikasi; jangan gunakan `service_role` key, Google Client Secret, atau kredensial Midtrans pada klien. APK debug pelanggan dan admin dihasilkan di `android/app/build/outputs/apk/customer/debug/` dan `android/app/build/outputs/apk/admin/debug/`.

Deploy seluruh isi `dist` pada satu domain agar halaman `/`, `/admin.html`, dan `/app.html` sama-sama tersedia. Terapkan migrasi di Supabase sebelum deploy aplikasi. Akun pelanggan dibuat dari tombol **Masuk**; setelah bootstrap super admin, undangan staf dikelola dari dashboard admin.
