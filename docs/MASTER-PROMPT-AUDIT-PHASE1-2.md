# NEW RAJAWALI MOTOR — Phase 1 Audit + Phase 2 Rencana

Tanggal: 2026-12-15 · Branch: `main` · Status: **AUDIT ONLY — belum ada perubahan kode/database/deployment**
Sumber prompt: MASTER PROMPT (header redesign, card refinement, homepage, chat, upload fix, admin data management)

Metode: inspeksi source code seluruh platform + query **read-only** ke Supabase production
(project `lwwpxfygdirvsehetjqk`) + list migrasi/fungsi/Cloudflare Pages. Tidak ada SQL destruktif,
tidak ada perubahan RLS/kredensial/deployment.

---

## 0. Peta arsitektur aktual (terverifikasi)

| Platform | Teknologi | Entry | Catatan penting |
|---|---|---|---|
| Web landing + portal customer | React/Vite | `index.html` → `src/App.tsx` | 3 HTML entries Vite (`vite.config.ts:21-25`) |
| Web customer mobile | React/Vite | `app.html` → `src/MobileApp.tsx` | Juga dipakai bila Capacitor shell dibangun (`src/main.tsx:7,23-25`) |
| Web admin | React/Vite | `admin.html` → `src/AdminApp.tsx` | Tanpa library router; navigasi hash + `history.state` |
| Android Customer **dan** Admin | Kotlin + Jetpack Compose native | `MainActivity.kt:27-35`, flavor `customer`/`admin` (`build.gradle:57-69`, versionCode 4 / 2.0) | **Bukan WebView/Capacitor.** Capacitor di `package.json` bersifat dormant/orphaned (tidak ada `BridgeActivity`, `assets.srcDirs=[]`) |
| Backend | Supabase (Postgres + Storage + Auth + Edge Functions) | 31 migrasi, 6 Edge Functions — semua **sudah terpasang & ACTIVE** di production (verifikasi live) | Satu-satunya penyimpanan data |
| Hosting web | Cloudflare **Pages** saja | Project `rajawali-motor-app.pages.dev`, deploy manual `wrangler pages deploy` | Tidak ditemukan R2/D1/KV/Worker di repo maupun daftar project. `wrangler r2 bucket list` gagal karena scope token — tetapi tidak ada konfigurasi/kode R2 sama sekali di repo |
| Bucket storage (5, live) | `payment-proofs`, `billing-attachments`, `expense-receipts` (private, 5 MB, jpeg/png/pdf); `profile-avatars` (private, 2 MB, jpeg/png/webp); `payment-qris` (**public**, 5 MB, png/jpeg/webp) | Objek live saat audit: hanya `profile-avatars` (4 objek) | Semua data operasional lain = 0 (lihat §11) |

Data production saat audit (read-only): bookings/invoices/payments/proofs/proposals/expenses/inventory = **0**;
support_conversations = 2, support_messages = 5; auth.users = 8; staff_roles = 1; customer_profiles = 4;
`payment_settings`: `enabled_methods=[]`, belum ada bank/QRIS terkonfigurasi.

---

## 1. Header — BELUM SESUAI (redesign total diperlukan, komponen sudah terpetakan)

Kondisi sekarang di 4 permukaan, semuanya **bukan** floating-rounded-orange:

- **Web landing** (`App.tsx:862-900`, `index.css:370` final): sticky full-width 76px, kotak (tidak rounded), background hitam `#141414` (`--rajawali-forest`, `index.css:1011`), campuran nav tengah + theme toggle + account-trigger + CTA + hamburger. Di ≤980px tombol akun disembunyikan (`index.css:569,631`).
- **Web MobileApp** (`MobileApp.tsx:1437-1474`, `mobile-app.css:56-62`): topbar 68px non-floating; urutan: logo → select bahasa → tema → refresh → bell. Akun hanya lewat avatar sapaan/tab.
- **Android Customer** (`RajawaliMotorNativeApp.kt:1464 AppHeader`): `Row` full-width `PanelSoft`, logo 148×50dp + tagline, tombol refresh, tombol "Akun" (avatar 32dp). Tidak floating, tidak orange, tidak rounded. Panel utama (`Box` di `MainActivity.kt:28`) tidak memakai `Scaffold` topBar.
- **Android Admin** (`RajawaliMotorAdminApp.kt:1386-1425`): blok header di dalam konten (logo 132×44dp + `OPERASIONAL BENGKEL`, nama+role, refresh, avatar profil) menyatu dengan chip tab di bawahnya. Terpisah dari implementasi customer.

Masalah alignment yang diminta (logo + info akun + foto profil sejajar) secara struktural sudah satu `Row`/`flex align-items:center` di Android & landing, tetapi belum ada satu komponen header reusable lintas platform.
Web admin (`AdminApp.tsx:2709-2773`) punya header sendiri (judul + role, refresh, arsip, profil avatar, bahasa, tema, keluar) — perlu diselaraskan tokennya, bukan disalin mentah.

**Risiko desain yang harus diputus sebelum implementasi:** logo resmi (hitam/merah di atas transparan) di atas background orange
berisiko kontrasnya turun. Opsi aman: logo tetap di atas "plate" putih/pale rounded di dalam header orange (rasio/bentuk logo tidak diubah),
atau memakai varian logo terang yang sudah ada (`rajawali-logo-dark.png` naming perlu diverifikasi visual). Perlu persetujuan pemilik untuk pilihan ini.

## 2. Card mobil — BELUM SESUAI

- Android: hero card **330dp** (`RajawaliMotorNativeApp.kt:1736` area `CarHeroIllustration` 200dp + teks) — ini yang terasa mendominasi.
- Web landing: tidak ada vehicle card; yang ada `vehicle-banner` daftar tipe kendaraan (`App.tsx:1001-1011`).
- Web MobileApp: `mobile-hero-card` (`mobile-app.css:99-109`) dengan SVG mobil.
- Ketiganya memakai gradient hitam; belum ada token card compact yang sama.

## 3. Card layanan 3×3 — PARSIAL

- Katalog memang tepat **9 layanan** (`src/lib/services.ts:22-321`), klik membuka **detail** (bukan booking) di web
  (`App.tsx:976-981`, `MobileApp.tsx:993-1003`) dan Android (`onOpenService` → `ServiceDetailScreen`). ✔ perilaku klik sudah benar.
- Grid: web landing 3 kolom desktop → 2 kolom ≤980px → 1 kolom ≤640px (`index.css:114,292,337`), min-height 260px (besar);
  MobileApp 2 kolom, 3 kolom hanya pada breakpoint lebar (`mobile-app.css:155,1018`); **Android `chunked(2)` = 2 kolom × 5 baris** (`RajawaliMotorNativeApp.kt:1800-an`).
- Belum ada varian compact 3×3 yang konsisten; di Android teks judul `maxLines=1` ellipsis — 3 kolom di layar sempit berisiko keterbacaan, perlu breakpoint + ukuran font adaptif.

## 4. Detail layanan — PARSIAL (konten lengkap, ukuran belum compact)

Informasi wajib **sudah lengkap**: nama, deskripsi panjang, masalah, gejala, manfaat, prosedur (`services.ts:3-14`;
Android `ServiceDetailScreen` dengan 4 section; web modal `App.tsx:1177-1200`). Harga/durasi memang **sengaja tidak ada**
(komentar eksplisit `services.ts:16-21`) — sesuai ketentuan prompt ("hanya jika sudah dikonfigurasi") dan tidak boleh dikarang.
Tombol booking + WhatsApp ada di semua platform. Yang belum: pengecilan visual (Android illustration 112dp, banyak card bertumpuk; web modal 980px).

## 5. Animasi aksen biru + animasi ganti oli — BELUM SESUAI

- Web: tidak ada animasi ganti oli; ikon Lucide `Droplet` hanya bobbing (`App.tsx:49-68`). Animasi web = framer-motion (hero, stagger, transisi layar) dengan aksen merah `#E00027` dan override biru parsial pada token generasi terakhir (`index.css:1574-1589`). CSS masih menyimpan **tiga generasi token bertumpuk** (token awal, lapisan "forest", override `MASTER FIX`) — sumber utama inkonsistensi.
- Android: 9 animasi Canvas di `ServiceCardAnimations.kt`. Palet animasi: `main = BrandRed` (`:86-95`) — **merah, bukan biru**.
  Biru (`palette.blue`) hanya dipakai sebagian (aliran AC, glow busi). Animasi lain masih dominan merah.
- **Ganti oli** (`OilPourAnimation`, `:349-430`): botol digambar dari primitif (round-rect badan + trapezoid bahu + leher),
  diputar 115°, label band merah, tetesan ellipse dengan squish + ripple, wadah = path dangkal `quadraticTo`.
  Terbukti masalahnya struktural: botol tidak proporsional (leher pendek, bahu menyempit tiba-tiba), pan terlalu dangkal/tebal stroke,
  sudut tuang statis. Perlu redraw, bukan sekadar ganti warna. Token hijau dekoratif sudah hampir hilang (hijau kini hanya status sukses/WhatsApp) — bagian ini sudah sesuai semangat prompt.

## 6. Beranda — PARSIAL (banyak sudah ada, urutan & kelengkapan belum seragam)

- **Web landing** sudah punya: hero → tentang (`#tentang`) → layanan → pembayaran → proses → galeri → FAQ → kontak berisi alamat+iframe Maps (koordinat benar, `src/lib/contact.ts:3`) → floating WhatsApp dengan pesan awal (`App.tsx:1149`). Catatan: footer mencetak baris alamat/WA **dua kali** (`App.tsx:1144-1145`) — bug kecil terkonfirmasi.
- **Android HomeScreen** (`RajawaliMotorNativeApp.kt:1657-1959`): sapaan (avatar+nama) → hero car 330dp → layanan 2 kolom → 2 kartu info → kartu metode pembayaran → booking terakhir → tombol chat. **Belum ada**: section Profil Perusahaan/Tentang, alamat + tombol Maps (helper `openMaps` ada di `:4046` tetapi hanya dipakai dari layar kontak/akun `:2906`), tombol WhatsApp langsung (helper `openWhatsApp :4029` hanya dari konteks pembayaran/FAQ).
- **Web MobileApp**: hero card + grid layanan + kartu booking terakhir; belum ada profil perusahaan/lokasi/WA yang setara landing.
- Konstanta sudah benar dan terpusat di web (`contact.ts:1-5`: alamat Jl. Kusuma No.79, Maps `-7.665361,109.661494`, WA `6281213429736`); Android memakai literal yang sama di beberapa tempat (`CustomerData.kt:278`, `FaqBot.kt:27`) — perlu disatukan agar tidak drift.
- Teks profil perusahaan yang ada sekarang hanya klaim generik ("BENGKEL KEBUMEN", "Siap melayani") — aman, tidak ada klaim sertifikasi/pengalaman palsu. Konten tentang **tidak boleh ditambah** melebihi fakta terverifikasi tanpa persetujuan pemilik.

## 7. Bottom navigation — BELUM SESUAI

- Android Customer: Material `NavigationBar` `containerColor = Panel` (gelap/netral), bukan orange, tidak floating-rounded (`:851-877`). Juga disembunyikan saat keyboard (ime) — perilaku baik, pertahankan.
- Android Admin: **tidak punya bottom bar** — navigasi tab horizontal (chip) + `HorizontalPager` (`:1430+`, `dashboardPager`).
- Web MobileApp: tabbar fixed bawah (`mobile-app.css:204-217`) full-width, background gelap blur, min-height 72px — bukan floating rounded.
- Web landing/admin: tidak ada bottom bar (admin = sidebar kiri). Prompt meminta konsistensi "samakan dengan header" — untuk landing/admin web perlu keputusan: tambahkan bottom bar mobile saja (landing) atau samakan token sidebar (admin). Dicatat sebagai keputusan di §Phase 2.

## 8. Chat — POSISI/SEJARAH SUDAH BENAR, WARNA ROLE & HAPUS/UNDO BELUM ADA

- Identitas pengirim berbasis `sender_id` vs user terautentikasi sudah benar di semua platform
  (web customer `CustomerSupportChat.tsx:131`, web admin `AdminSupportChat.tsx:186-187`,
  Android `SupportChat.kt:249,411` membandingkan dengan customerId/adminId) — bukan sekadar perangkat. ✔
- Posisi: pesan sendiri kanan, lawan kiri, berlawanan ✔.
- **Warna belum sesuai spec (biru=Admin, merah=Customer berdasar ROLE):**
  implementasi sekarang berdasar **"milik saya"**: Android `SupportMessageBubble` `mine=BlueAccent, lain=PanelSoft` (`SupportChat.kt:459-492`);
  web MobileApp `user` = accent (biru pasca-override), `assistant` = panel;
  web admin `staff`=biru (`index.css:1604`), `customer`=gelap `#1C1C1C`/`#EAF2FF` (`:1602,1605`) — bukan merah.
  Akibatnya customer melihat pesannya sendiri biru, bukan merah.
- **Hapus pesan / hapus percakapan / Undo: tidak ada sama sekali** di UI maupun skema.
  Tabel `support_messages` tidak punya `deleted_at` dan RLS hanya memberi `select, insert` (`20261203045844_...sql:26-28`) — tidak ada policy delete/update.
  Ini berarti fitur hapus butuh migrasi (soft-delete) + policy + perubahan UI, bukan sekadar tombol frontend.
- Akses WhatsApp langsung dari chat: **sudah ada** di web customer (kartu bantuan WA, `CustomerSupportChat.tsx:169+`) dan Android via FAQ/kontak — perlu dipastikan terlihat dari halaman chat Android customer (saat ini jalur kontak/chat internal).
- Polling (bukan realtime) 5–8 detik di web; Android polling via `SupportChat.kt`. Tidak ada status terkirim/gagal selain pesan error generik.

## 9. Input — BELUM ADA design system reusable

- Web: **97 `<input>` + 26 `<select>` + 8 `<textarea>`** ad-hoc per form (AdminApp 60 input/13 form, App 19, MobileApp 18), tanpa komponen `Input` reusable. Gaya tersebar per konteks: tinggi 38–48px, radius 4–11px, di CSS yang ditimpa beberapa generasi (`index.css:173-176,249-252,445-446,645,703` dst, `mobile-app.css:271-275`).
- Android: **81 `OutlinedTextField`** tersebar (Admin 57, Customer 21, SupportChat 3) + `NativeDropdown` reusable untuk select (`RajawaliMotorAdminApp.kt:4405`). Design system (`RajawaliMotorDesignSystem.kt`) sudah punya theme, status badge, empty/error/loading state, primary/secondary button, logo — tetapi **tidak ada komponen text field**. Ini celah paling jelas untuk dibuat satu komponen `RajawaliTextField` (rounded, compact, error/disabled/focus state) lalu migrasi bertahap.
- File input web juga tidak konsisten (native `input[type=file]` mentah, font 10px di beberapa tempat).

## 10. Upload — INVESTIGASI PENYEBAB (prioritas 1)

### 10A. Android native (Compose) — akar masalah & sisa risiko

Kode saat ini **sudah** memakai pola yang benar di permukaan: `OpenDocument` + `takePersistableUriPermission`
(`AdminData.kt:45-47 retainDocumentPermission`) di ke-8 titik picker (avatar customer `NativeApp:2982`,
bukti penawaran `:3448`, bukti invoice `:3671`; admin avatar `:1146`, lampiran penawaran `:2024`, QRIS `:2565`,
bukti pembayaran record `:3801`, lampiran pengeluaran `:4015`), URI disimpan di `rememberSaveable`,
manifest `MainActivity` sudah punya `android:configChanges` (orientation/screenSize/uiMode/fontScale) dan `launchMode=singleTask`.
Riwayat git menunjukkan penyebab lama sudah pernah diperbaiki sebagian (`6105199`, `docs/MASTER-FIX-REPORT.md` §5:
tidak ada configChanges, pager `remember`, state QRIS `remember(settings)`).

Sisa risiko terkonfirmasi di kode sekarang:

1. `dashboardPager` admin masih `rememberPagerState` polos (`RajawaliMotorAdminApp.kt:1240`) — terpapar mitigasi SharedPreferences
   tab + `LaunchedEffect scrollToPage`, tetapi ini tambalan; recreation saat picker aktif tetap bergantung pada efektivitas mitigasi tersebut.
   Pager keuangan sudah lebih baik (`financePage` saveable + sync effect `:1568-1570`).
2. Belum ada ViewModel di seluruh app Android (state di composable). Process death total (OS membunuh app saat picker —
   file picker sistem adalah activity terpisah di foreground) tetap bisa menghilangkan state form yang **belum** saveable
   di dalam item LazyColumn/pager yang belum ter-compose saat recreation.
3. Semua picker memakai `OpenDocument()` (tanpa `PickVisualMedia`) — bukan penyebab bug, tetapi konsisten di semua titik.
4. Progress upload: hanya busy boolean + teks notice; tidak ada progress per file. Preview: avatar & QRIS ada; bukti pembayaran belum preview gambar sebelum submit di beberapa titik.
5. `LaunchedEffect(profile?.avatarPath) { pendingAvatarUri = null }` (`NativeApp:2985-2987`) — pola rawan menghapus pilihan avatar jika profile termuat ulang tepat setelah picker kembali; perlu diverifikasi diuji.
6. Bucket/policy Supabase untuk jalur upload sudah benar dari sisi skema (5 MB, MIME whitelist, path `{userId}/...`, policy update/delete per bucket terpasang di migrasi master-fix) — **temuan mengarah bukan ke Supabase** untuk gejala "kembali ke halaman awal".

**Kesimpulan Android:** gejala "kembali ke awal" yang tersisa paling konsisten dengan (1)+(2): recreation/process-death saat
picker sistem di depan, diperberat state pager/form yang belum sepenuhnya saveable-terpulihkan. Perbaikan permanen = pindahkan
state navigasi+form picker ke ViewModel/`rememberSaveable`-penuh (atau `SavedStateHandle`), bukan menambah guard.

### 10B. WebApp (MobileApp/App/Admin) — akar masalah terkonfirmasi berbeda

`MobileApp.tsx` adalah permukaan yang paling rentan dan **bukan karena Supabase/Cloudflare**:

1. **Handler `hashchange` TIDAK terlindungi guard picker** (`MobileApp.tsx:1083-1094`), padahal `popstate` terlindungi (`:1024-1031`).
   Navigasi layar memakai pushState hash `#home` dst; kembalinya fokus WebView/browser dari chooser dapat memicu traversal/hashchange
   ke entri sebelumnya → `setScreen('home')`. Guard 2,5 detik (`:356-362`) juga mudah kedaluwarsa selama picker terbuka lama (kamera = menit).
2. Tidak ada listener Capacitor `backButton` (hanya `appUrlOpen` OAuth `:536`) — back OS bocor ke WebView history.
3. `App.tsx` (landing): overlay hanya dipulihkan dari `history.state` (`:161-185`); reload penuh setelah picker (WebView process death)
   = overlay tertutup, terasa "kembali ke halaman awal", File avatar hilang (state in-memory `:198`).
   MobileApp lebih tahan (restore dari hash + session/localStorage `:202-219`, draft bukti di IndexedDB `:2424-2434`), tetapi avatar pending tetap in-memory.
4. Admin web: guard dilepas **seketika** di onChange (`AdminApp.tsx:589-591`), tanpa handler popstate; yang dijaga hanya scroll-spy — sehingga setelah picker, section aktif bisa melompat ke atas.
5. Bukan penyebab (sudah terverifikasi sehat): semua `onSubmit` memanggil `preventDefault()`, tombol bantu bertipe `button`,
   tidak ada plugin camera/filesystem (picker murni `<input type=file>`). Pemilihan file yang sama dua kali juga gagal karena
   `value` input tidak pernah di-reset di handler mana pun (grep kosong) — bug UX tambahan yang harus diperbaiki di komponen upload bersama.
6. Upload web tidak punya progress, dan validasi `lib/payment-files.ts`: `image/webp` lolos di helper nama file tetapi **ditolak** `paymentUploadContentType` (`:15-27`) — inkonsistensi kecil yang harus disatukan di komponen baru.

Backend upload (bucket, MIME, ukuran, signed URL, cleanup kompensasi saat RPC gagal) sudah rapi dan **bukan tersangka utama**;
jangan mengendurkan auth/RLS sebagai "perbaikan".

### 10C. Cloudflare untuk upload: tidak terlibat
File diunggah browser/APK langsung ke Supabase Storage; Cloudflare Pages hanya menyajikan HTML statis. Tidak ada Worker/R2/proxy upload. **Tidak perlu perubahan Cloudflare.**

## 11. Metode pembayaran & QRIS — PARSIAL, model data adalah kunci masalahnya

Model saat ini **bukan tabel metode**, melainkan **satu baris singleton** `payment_settings` (`id=true`):
`bank_name/account_number/account_name`, satu `qris_image_url`, `instructions`, `enabled_methods text[]`, `customer_service_whatsapp`
(`src/lib/payment-settings.ts:1-11`, migrasi `20261202142837`).
Metode yang dikenal hanya **3 nilai hardcoded**: `bank_transfer`, `qris`, `midtrans`
(web `AdminApp.tsx:3244-3266`; Android `RajawaliMotorAdminApp.kt:2624`).

Yang **sudah berfungsi**:
- Web admin: aktif/nonaktif (checkbox → `enabled_methods`), edit bank + instruksi, ganti QRIS (upload versioned `qris/{uuid}`, langsung publish, `AdminApp.tsx:2160-2251`),
  dan **hapus gambar QRIS** (`deletePaymentQris :2128-2158` — hapus objek storage + kosongkan URL + nonaktifkan qris). Nomor WA CS terpisah dan bisa diubah.
- Android admin: aktif/nonaktif + edit bank/instruksi + ganti QRIS (`:2556-2730`).

Yang **belum ada / tidak bisa dilakukan dalam model singleton**:
- Tambah metode baru bebas (mis. e-wallet lain) dengan nama/instruksi sendiri — tidak mungkin tanpa migrasi ke tabel `payment_methods`.
- Ubah **nama** metode yang tampil ke customer (label hardcoded bank/QRIS/Midtrans di semua UI), atur **urutan** tampil (customer selalu urutan hardcoded).
- **Android admin tidak bisa menghapus QRIS** (tidak ada fungsi delete di `AdminData.kt`/`RajawaliMotorAdminApp.kt` — asimetri terkonfirmasi dengan web).
- Ganti QRIS di kedua platform **tidak menghapus objek lama** → objek yatim menumpuk di bucket public (web hanya menghapus saat gagal publish).
- Riwayat transaksi tidak mereferensikan "metode" sebagai FK — invoice/payment menyimpan string metode (`bank_transfer/qris/...` dan varian manual `cash/e_wallet/...` di form catat pembayaran), jadi penghapusan metode tidak akan merusak histori bila dilakukan sebagai penonaktifan + (untuk QRIS) pengosongan gambar. Bukti pembayaran tersimpan sebagai path file, independen dari pengaturan metode.

**Rekomendasi Phase 2:** tetap pertahankan singleton untuk 3 metode tetap (risiko migrasi rendah) **atau** migrasi ke tabel `payment_methods`
(sort_order, is_active, image_path, instructions) bila pemilik memang butuh metode bebas. Ini keputusan pemilik — lihat daftar keputusan di bawah.
Tanpa migrasi tabel, "tambah metode" hanya bisa berarti memilih dari katalog tetap.

## 12. Data management & reset — MESIN SUDAH ADA, PRODUK/UI BELUM

Yang sudah ada (terverifikasi di migrasi + live):

- **Arsip soft (bisa dipulihkan)**: RPC `archive_completed_history()` / `restore_archived_history()` / `list_archived_history()`
  (`20261205222325`), hanya `super_admin`, memeriksa role di dalam fungsi (server-side ✔), mencatat siapa/kapan.
  Cakupannya: booking Selesai/Dibatalkan, invoice_payment paid/failed/refunded, payment_proof verified/rejected,
  billing_proposal declined/cancelled, **semua** expenses, **semua** inventory_movements. Tombolnya ada di header admin web
  (`AdminApp.tsx:2720-2741`) dan Android admin. Ini **menyembunyikan** dari dashboard/laporan via daftar arsip — data tidak terhapus.
- **Script reset hard manual**: `supabase/scripts/reset_demo_data.sql` — satu transaksi, urutan hapus sadar-FK
  (telegram → proposals → proofs → payments → items → invoices → bookings → expenses → movements → chat → arsip),
  restart sequence (invoice/payment/expense/booking_code), verifikasi hitungan, **tetapi**: hanya dijalankan manual via SQL Editor
  oleh postgres, objek storage **tidak dihapus** (yatim ditinggalkan, dibersihkan manual), dan ia menghapus **seluruh** kategori operasional sekaligus
  (tidak per-kategori/tanggal/status), tanpa backup otomatis dan tanpa audit log. Script ini terbukti pernah dijalankan di production
  (data operasional live = 0, commit `8bfec42`).
- Relasi yang menjadi penghalang hapus (FK `RESTRICT`): `invoice_items/invoice_payments/payment_proofs/payment_transactions → invoices`,
  `billing_proposals → bookings`, `inventory_movements → inventory_items`. Urutan di script reset sudah benar dan wajib dipakai ulang oleh fitur UI mana pun.
- Data sistem yang dilindungi script & wajib tetap dilindungi fitur baru: `auth.users`, `staff_roles/profiles`, `customer_profiles`,
  `vehicles`, `suppliers`, `inventory_items` (katalog+stok), `payment_settings`, `private.ai_agent_settings`, semua skema/policy/sequence.

Yang **belum ada** vs permintaan §12 prompt: halaman DATA MANAGEMENT, pilihan per-kategori, filter tanggal/status, pratinjau jumlah terdampak per kategori,
backup sebelum reset, konfirmasi berlapis, penghapusan objek storage terkait, audit log reset, dashboard terverifikasi pasca-reset dari DB (bukan angka frontend),
dan jalur eksekusi dari aplikasi. **Tidak ada tombol berbahaya yang bisa disalahgunakan saat ini** — justru fitur ini harus dibangun baru dengan pengaman server-side.

Catatan Cloudflare (§12F prompt): tidak ada data operasional di Cloudflare (hanya Pages statis). Fitur reset **tidak** perlu menyentuh Cloudflare sama sekali.

## 13. Keamanan & konfigurasi (temuan pendukung)

- Tidak ditemukan service-role key di kode klien/`VITE_*` (hanya publishable key). RPC sensitif memeriksa role di dalam fungsi (arsip, AI settings pasca master-fix, chat trigger).
- `.env.example` hanya berisi nama variabel publik + kunci server untuk Edge Functions. Aman.
- `scripts/deploy-supabase.sh` hanya men-deploy subset fungsi — daftar deploy manual di README lebih lengkap; selaraskan saat Phase 4.
- Dokumen lama (`docs/AUDIT.md`, `MASTER-FIX-REPORT.md`, logo HM) sebagian kedaluwarsa (masih menyebut `com.hmmotor`) — jangan dijadikan acuan tanpa verifikasi ulang seperti audit ini.

---

# PHASE 2 — RENCANA PERBAIKAN (menunggu persetujuan)

Prinsip: satu design system token bersama (web CSS variables + `RajawaliMotorDesignSystem.kt`), komponen reusable per platform,
perbaikan akar masalah upload, fitur admin dibangun server-side-first. Urutan implementasi mengikuti prioritas prompt.

## A. Keputusan yang perlu Anda putuskan sebelum Phase 4

1. **Logo di header orange — ✅ DIPUTUSKAN PEMILIK (2026-12-15)**: logo resmi **tetap sama persis** (bentuk, rasio, komposisi tidak diubah); yang berubah hanya **background header menjadi orange**. Teks **"AUTOMOTIVE CARE"** harus menjadi **satu kesatuan lockup dengan logo** (satu blok logo+tagline yang rapat dan sejajar, bukan elemen terpisah yang melayang). Varian logo terang yang sudah ada dipakai di atas orange agar tetap terbaca; ini bukan perubahan artwork logo, hanya pemilihan varian file yang sudah tersedia.
2. **Metode pembayaran**: (a) pertahankan 3 metode tetap (bank/QRIS/Midtrans) + lengkapi CRUD-nya di Android & web — lebih cepat & aman; (b) migrasi ke tabel `payment_methods` bebas (tambah metode/nama/urutan bebas) — lebih besar, migrasi + ubah semua permukaan pembacaan. Rekomendasi: (a) dulu, (b) hanya bila memang akan menambah metode di luar ketiganya.
3. **Bottom bar web**: landing web desktop tidak punya bottom bar sekarang. Usulan: bottom bar hanya mobile (landing + MobileApp), admin web cukup token sidebar disamakan; Android Admin tetap tab atas/pager tetapi diberi aksen orange yang sama. Setuju?
4. **Chat hapus**: soft-delete (`deleted_at`) + Undo 30 detik berbasis pemulihan baris yang sama (bukan hard delete), khusus pemilik pesan; admin/staff sesuai role; percakapan utuh tidak ikut terhapus. Periode undo & siapa boleh hard-delete permanen (tidak disarankan ada) perlu dikunci.
5. **Reset data**: hanya `super_admin` (server-side), wajib pratinjau jumlah + checklist + ketik konfirmasi, backup = ekspor hitungan + daftar path storage (dan anjuran `supabase db dump` sebelum reset besar), audit log tersimpan di DB. Setuju batas ini?
6. **Layanan 3 kolom di ponsel sempit**: setuju bila judul terpotong ellipsis 2 baris & ikon kecil, atau pertahankan 2 kolom di <360dp? Usulan: 3 kolom ≥340dp, 2 kolom di bawahnya demi keterbacaan.

## B. Design system (fondasi, dikerjakan pertama)

- **Token warna semantik** (web `index.css`/`mobile-app.css` + Android palette), satu tabel arti untuk menghindari pemakaian liar:
  - Orange brand = khusus header + bottom navigation (+ plate logo) — nilai final dipilih bersama (mis. `#F97316`-kelas orange dengan teks putih kontras tinggi).
  - Biru = aksen animasi & interaktif primer (tombol primer, fokus, bubble Admin).
  - Merah = bubble Customer + elemen logo/brand sekunder.
  - Hijau = hanya status sukses fungsional & tombol WhatsApp brand.
- Hapus tumpukan override CSS generasi lama secara bertahap per komponen (bukan rewrite total): rapikan ke satu lapisan token, pertahankan nama variabel `rajawali-*` yang sudah hidup agar tidak mematahkan halaman yang belum disentuh.
- Type scale + spacing + radius tokens: input radius 12–14px tinggi 44–48dp, card radius 16–20dp dengan permukaan solid kontras, header/bottom-nav radius 20–24px floating.

## C. Perubahan per area (file target)

1. **Header + BottomNav** — Web: `App.tsx` header, `index.css` (`.header` → floating rounded orange, tinggi compact ~56–64px, safe-area), `MobileApp.tsx` topbar + tabbar (`mobile-app.css`), `AdminApp.tsx` header token. Android: komponen `AppHeader` baru reusable dipakai Customer **dan** Admin (gantikan dua implementasi terpisah), `NavigationBar` customer → floating rounded orange di dalam `Scaffold`; admin diberi aksen yang sama pada bar tab. Jaga: tidak menutupi konten (padding konten = tinggi header + margin), tidak mengubah logo.
2. **Homepage & cards** — Android `HomeScreen`: hero car 330dp → compact (~180–210dp), layanan `chunked(2)` → grid 3 kolom adaptif, tambah section Tentang Perusahaan (teks faktual yang sudah ada), Lokasi (alamat + tombol Maps membuka `openMaps` yang sudah ada), WhatsApp CS (helper `openWhatsApp` yang sudah ada). Web landing: pertahankan struktur yang sudah kaya, perbaiki footer ganda, sesuaikan urutan menjadi hero → sambutan → kendaraan → layanan 3×3 compact → tentang → lokasi → WA. MobileApp web: tambah section tentang/lokasi/WA yang hilang.
3. **Service detail** — perkecil illustration & padding, satu permukaan ringkas per section; konten/pricing-note/CTA tidak dikurangi.
4. **Animasi** — Android `ServiceCardAnimations.kt`: palet animasi `main` → biru sebagai aksen utama (merah hanya aksen kecil brand), **redraw `OilPourAnimation`** (botol proporsional: badan, bahu halus, leher, tutup, label, genggaman; pan penampung berbentuk masuk akal; aliran kontinu natural dengan transisi tetes yang halus, bukan sekadar partikel lepas). Web: tambahkan animasi ganti-oli ringan yang setara (SVG/CSS) agar web↔Android konsisten, aksen biru; hormati `prefers-reduced-motion`/`RajawaliMotionEnabled`.
5. **Input system** — Web: komponen `Field`/`TextInput`/`Select`/`Textarea` + `FileUploadField` bersama (dipakai semua form termasuk file), style token tunggal (rounded, compact tapi tetap ≥44px sentuh, focus ring biru, error & disabled jelas, reset `value` file setelah pilih). Android: `RajawaliTextField` + `RajawaliDropdown` di design system, migrasi form bertahap (booking, login, profil, pembayaran, invoice, pembukuan, inventaris, supplier, pengeluaran, pemasukan, chat, pengaturan).
6. **Upload fix (prioritas 1)** —
   - Android: pindahkan state navigasi & form terkait picker ke ViewModel + `SavedStateHandle` (atau pastikan 100% `rememberSaveable` termasuk pager utama via `rememberPagerState` yang tersimpan), rapikan pola `LaunchedEffect(profile)` avatar, tambahkan progress + preview untuk bukti. Uji skenario process-death ("Don't keep activities" / bunuh proses saat picker terbuka) sebagai kriteria lulus.
   - Web: lindungi `hashchange` dengan guard yang sama seperti `popstate` (atau lebih baik: jangan jadikan hash sebagai satu-satunya sumber kebenaran layar — persist layar+overlay ke sessionStorage seperti MobileApp, terapkan ke App.tsx), samakan guard admin (delayed release), tambahkan `backButton`/intercept seperlunya untuk shell Capacitor, reset nilai file input, progress upload (XHR/onUploadProgress via fetch bertahap atau minimal status bertahap + preview + retry), pertahankan draft bukti IndexedDB. Uji di browser desktop & mobile + WebView.
   - Tidak ada perubahan bucket/policy yang melonggarkan keamanan; verifikasi jalur untuk: foto profil, bukti bayar, QRIS, lampiran penawaran, lampiran pengeluaran, (lampiran chat tidak ada saat ini — di luar cakupan kecuali ditambah).
7. **Chat** — Migrasi baru: `support_messages.deleted_at timestamptz`, `edited_at` opsional; policy update terbatas (pengirim = pemilik pesan; staff finance/admin sesuai role untuk moderasi), RPC/trigger menjaga `last_message_*`. UI: warna berbasis **role pengirim** (staff=biru, customer=merah) di 4 permukaan (Android `SupportMessageBubble` terima `isStaff`; web class `staff/customer` bukan `mine/assistance` semata); menu hapus per pesan → soft-delete + Snackbar/Toast Undo 30s yang benar-benar memulihkan baris yang sama; hapus percakapan = soft-hide per pengguna bila diperlukan (perlu keputusan A4) — minimal hapus pesan berfungsi penuh; tombol WA langsung selalu terlihat di halaman chat; status gagal kirim + coba lagi.
8. **Metode pembayaran** — Sesuai keputusan A2: (a) singleton: tambah `deletePaymentQris` setara di Android (`AdminData` + UI), hapus objek QRIS lama saat diganti (kedua platform), validasi konsisten, pratinjau + status; penonaktifan = jalur aman untuk metode yang masih dirujuk string-nya di transaksi. (b) tabel baru: migrasi `payment_methods` + backfill dari singleton + RLS finance-only + ubah semua pembaca. Keduanya: pisahkan pengaturan metode dari data transaksi (sudah terpisah), pastikan tidak menghapus bukti/histori.
9. **Data Management / Reset** — Migrasi baru berisi: tabel `data_reset_audit_logs` (siapa, kategori, filter, jumlah, hasil, waktu), fungsi server-side khusus `super_admin`:
   `preview_operational_counts(category, date_from, date_to, status)` (hitung dulu, tampilkan relasi terdampak),
   `reset_operational_data(...)` menjalankan urutan hapus yang sama seperti `reset_demo_data.sql` per kategori (FK aman, dalam satu transaksi, tanpa `TRUNCATE CASCADE` membabi buta), restart sequence **hanya** untuk reset penuh yang disetujui. Objek storage dihapus lewat Edge Function khusus (JWT super_admin diverifikasi server, service-role hanya di server) setelah baris terhapus, atau SQL `storage.objects` bila policy mengizinkan — tidak pernah dari frontend dengan service key. UI halaman DATA MANAGEMENT di Admin Web + Android (daftar kategori dengan jumlah live, filter, ringkasan dampak, konfirmasi dua langkah + ketik nama kategori, hasil per kategori, verifikasi ulang hitungan). Dashboard wajib membaca DB (sudah begitu) + invalidasi cache/query setelah reset. Arsip soft yang ada tetap dipertahankan sebagai opsi non-destruktif.
10. **Cloudflare** — tidak ada perubahan. Deploy tetap `wrangler pages deploy dist --branch master` setelah verifikasi.

## D. Migrasi & risiko database

- Migrasi baru yang direncanakan: (i) chat soft-delete + policy + trigger last_message; (ii) audit log + fungsi preview/reset (super_admin in-function, `security definer` dengan `search_path=''`, revoke dari anon/public — pola sama seperti RPC arsip yang sudah aman); (iii) hanya bila (b) dipilih: tabel `payment_methods`.
- Setiap migrasi: terapkan ke staging/branch Supabase dulu, uji dengan data uji, baru production. Backup `pg_dump` sebelum migrasi destruktif apa pun.

## E. Rencana pengujian (Phase 5 nanti)

Per permukaan (Android Customer, Android Admin, Web Customer `/app`, Web Landing `/`) dan per role (customer, mechanic, cashier, admin/manager, super_admin):
header/bottom-nav visual & safe-area; grid 3×3 di 320dp/360dp/768dp/desktop; detail layanan; animasi termasuk ganti oli (redraw dinilai visual); semua form input; **upload** (pilih dari galeri/kamera/dokumen, file sama dipilih ulang, proses dibunuh saat picker, file >5MB & MIME salah ditolak dengan pesan jelas, preview, progress, file bisa dibuka kembali sesuai hak akses); chat (warna role, hapus+undo, hapus pesan orang lain ditolak server); QRIS/method CRUD + penonaktifan saat dirujuk transaksi; reset per kategori pada data uji terpisah lalu verifikasi dashboard = 0 dari DB; build Android (`assembleCustomerDebug/AdminDebug` + release signing) & web (`npm run lint && npm run build`); tidak ada secret di bundle.

## F. Yang TIDAK akan dilakukan tanpa persetujuan terpisah

Penghapusan data produksi apa pun, perubahan RLS/policy di production, rotasi kredensial, deployment production, perubahan domain DNS/Cloudflare, penghapusan objek storage.

---

## Addendum — audit Android mendalam (verifikasi tambahan, file:line)

Temuan yang menguatkan/mempertajam §10A:

- **Tidak ada jalur kode langsung "callback picker → navigasi pulang".** Ke-8 callback `OpenDocument` hanya menyimpan Uri/mengunggah; tidak ada yang menulis `tab`/pager. Gejala bersifat tidak langsung (recreation), mendukung hipotesis §10A (1)+(2) dan diperkuat H1–H3 di bawah.
- **H1 (admin, nested pager)**: picker QRIS/penawaran/receipt/expense berada di dalam `HorizontalPager` bersarang (luar `AdminApp:1458`, keuangan `:1590`);
  `rememberSaveable` di dalam halaman pager yang belum ter-compose saat recreation tidak terdaftar. Diskriminator teruji di kode: picker avatar admin (A1, `AdminApp:1146`) di-hoist di `AdminDashboard` (di luar pager) sehingga diprediksi lebih tahan daripada QRIS/receipt/expense.
- **H2 (customer)**: `AccountScreen` `LazyColumn` tanpa `LazyListState` tersimpan (`NativeApp:2991`), picker bukti ada di dalam item lazy (`:3448,:3671`) — setelah recreation daftar mulai dari atas dan form bukti tampak tertutup/kosong. Diskriminator: avatar customer (C1) di-hoist di body `AccountScreen`, diprediksi lebih tahan.
- **H3**: saat recreation, gate sesi (`customerId` null sementara, daftar dibersihkan `NativeApp:687-699`; admin gate loading/login `AdminApp:328-375`) menampilkan layar awal sampai sesi+data selesai dimuat — memperparah persepsi "kembali ke awal".
- Validasi file Android terjadi **hanya saat submit**, bukan saat pilih (bytes dibaca penuh ke memori — risiko OOM untuk lampiran penawaran yang dinyatakan ≤25 MB di `AdminData.kt:296`, padahal bucket `billing-attachments` live dibatasi 5 MB → mismatch yang harus diselaraskan di komponen upload baru). Preview file terpilih hanya ada untuk avatar customer; bukti/receipt hanya teks tombol berubah.
- **QRIS Android vs Web tidak konsisten**: Android mengunggah ke path tetap `payment-qris/qris/current` dengan `upsert=true` + cache-buster `?v=epoch` (`AdminData.kt:461-481`), web ke `qris/{uuid}` berversi (meninggalkan objek lama yatim). Perlu satu strategi versioning di Phase 4.
- UI arsip Android ada di tab Staf (`AdminHistoryArchiveCard`, `AdminApp:2457-2545`, hanya super_admin) — konsisten dengan web; tidak ada fitur reset di Android.
- Chat Android tidak punya Snackbar host sama sekali — Undo (Phase 4) memerlukan penambahan itu.
- Konfirmasi tambahan: design system Android memang tidak punya komponen text-field/header/nav/card (bentuk `RajawaliShapes` ada, tetapi tidak ada satu pun call-site text field yang memakainya) — §9 terkonfirmasi penuh.

## Addendum 2 — audit backend mendalam (terverifikasi live, read-only)

- 🔴 **DRIFT TABLE `public.profiles` — prioritas keamanan tertinggi dari seluruh audit.** Tabel ini ada di database production tetapi **tidak ada di migrasi mana pun** (hanya `customer_profiles` & `staff_profiles` yang bermigrasi). Terverifikasi langsung: **RLS disabled**, **nol policy**, 1 baris (`role=admin`), terhubung FK ke `auth.users`. ACL live memberi privilege luas (termasuk DELETE) kepada `anon`/`authenticated` menurut audit ACL — artinya PostgREST berpotensi mengizinkan anon membaca/menulis tabel ini. **Tidak ada perbaikan yang dilakukan dalam audit ini** (Phase 1 only). Rekomendasi Phase 4 (butuh persetujuan): migrasi remediasi — drop tabel yatim ini bila memang tidak dipakai aplikasi (grep kode: aplikasi memakai `staff_roles`/`customer_profiles`/`staff_profiles`, bukan `profiles`), atau aktifkan RLS + policy minimal sebagai langkah sementara. Perlu diputus sebelum pekerjaan data lain.
- **Koreksi atas §12**: arsip soft saat ini **hanya efektif di Android**. Web admin memanggil RPC arsip/restore tetapi tidak pernah memanggil `list_archived_history()`, sehingga di web pengarsipan tampak tidak mengubah apa pun; dan RPC laporan keuangan (`get_financial_dashboard`) menjumlahkan tanpa mempedulikan status arsip — arsip tidak menolkan total pemasukan/pengeluaran. Fitur Data Management baru tidak boleh mewarisi celah ini.
- **Bug upload Android spesifik terkonfirmasi dari sisi kontrak**: `AdminData.kt:303` membangun path lampiran penawaran `<uid>/<uuid>-<namaFile>` dan mengizinkan 25 MB, sedangkan RPC `create_billing_proposal_with_attachments` mensyaratkan `<uid>/<uuid36>.<jpg|jpeg|png|pdf>` dan bucket live membatasi 5 MB. Lampiran penawaran dari Android Admin diprediksi **selalu gagal** saat submit (bukan sekadar kembali ke awal). Ini harus menjadi uji pertama Phase 4 jalur upload.
- **Divergensi QRIS terkonfirmasi**: Android `qris/current` upsert (efektif setelah Simpan), web `qris/{uuid}` langsung publish + objek lama yatim. Belum ada SELECT policy untuk objek versioned (GET publik tetap bekerja; listing oleh staff berpotensi kosong).
- **Script reset memiliki celah yang harus diperbaiki bila dijadikan dasar fitur UI**: `inventory_movements` dihapus tanpa menghitung ulang `inventory_items.stock_on_hand`; sequence `support_messages_id_seq` tidak di-restart; tidak ada flag demo (reset = hapus semua baris operasional); akun/profile/kendaraan demo tetap bertahan; objek storage yatim tidak dibersihkan.
- **Kondisi backup saat ini tidak memadai untuk reset**: `/home/tiny/backups/rajawali-pre-masterfix-full-20261215.sql` berukuran **0 byte**; backup data yang ada hanya ekspor JSON per-tabel (bukan dump yang siap-restore), karena `supabase db dump` tidak bisa dipakai di host ini (tidak ada Docker). Sebelum fitur reset apa pun dijalankan di production, mekanisme backup yang benar-benar bisa direstore wajib dibuktikan dulu.
- Tidak ditemukan service-role key di klien/bundle; seluruh penggunaan kunci server hanya di Edge Functions. ✅

**Status: berhenti di sini sesuai Phase 3.** Implementasi (Phase 4) hanya dimulai setelah keputusan A1–A6 dan persetujuan eksplisit atas laporan ini. Keputusan A1 sudah dicatat di atas; A2–A6 masih menunggu pemilik.
