# NEW RAJAWALI MOTOR — Laporan Akhir Master Prompt (Phase 4–6)

Tanggal: 2026-12-15 · Audit: `docs/MASTER-PROMPT-AUDIT-PHASE1-2.md` · Keputusan pemilik: logo tetap, background header orange, "AUTOMOTIVE CARE" satu lockup dengan logo (diterapkan di semua platform).

## 1. File yang diubah
- **Web:** `src/App.tsx`, `src/MobileApp.tsx`, `src/AdminApp.tsx`, `src/CustomerSupportChat.tsx`, `src/AdminSupportChat.tsx`, `src/index.css`, `src/mobile-app.css`, `src/lib/support-chat.ts`, `src/lib/payment-settings.ts`; baru: `src/ui/Field.tsx`, `src/lib/upload.ts`.
- **Android:** `designsystem/RajawaliMotorDesignSystem.kt` (token orange + `RajawaliTextField` + `RajawaliFloatingHeader` + `forceLightVariant` logo), `RajawaliMotorNativeApp.kt`, `RajawaliMotorAdminApp.kt`, `SupportChat.kt`, `AdminData.kt`, `DocumentData.kt`, `ServiceCardAnimations.kt`, `android/app/build.gradle` (versionCode 5 / 2.1).
- **Backend:** `supabase/config.toml` + 4 migrasi baru + Edge Function `data-management` (deno.json, index.ts).
- **Docs:** audit + laporan ini.

## 2. Fitur diperbaiki
Header floating rounded orange + bottom nav orange seragam (logo+tagline satu lockup, akun+avatar sebaris); card mobil diperkecil (hero Android 330→205dp); layanan grid 3 kolom compact (web ≥480px, Android `chunked(3)`); detail layanan lebih ringkas; animasi aksen biru + **redraw animasi ganti oli** (Android Canvas & web SVG baru); beranda: urutan landing dirapikan, footer ganda diperbaiki, section Tentang/Lokasi/WA ditambah di MobileApp & Android; input rounded compact via komponen reusable (`Field.tsx`/`RajawaliTextField`, 76 field Android termigrasi); **upload**: guard `hashchange` web, restore overlay dari sessionStorage, guard admin delayed, reset nilai file input, progress XHR (QRIS + bukti MobileApp), preview file terpilih Android, **perbaikan bug path lampiran penawaran Android** (`<uuid>.ext`, 5 MB, mime divalidasi), pager sudah saveable secara bawaan library (diverifikasi bytecode); arsip web kini benar-benar memfilter daftar (`list_archived_history`).

## 3. Fitur ditambahkan
Chat: bubble berdasar role (Admin/staff biru, Customer merah) di 4 permukaan, hapus pesan soft-delete + **Undo 30 detik yang berfungsi** (RPC restore), tombol WA tetap ada. Metode pembayaran: CRUD lengkap tabel `payment_methods` (tambah metode custom, edit label/instruksi/bank, ganti+hapus gambar QRIS, aktif/nonaktif, urutkan ↑↓, hapus aman: sistem→nonaktifkan, custom→hapus baris) di Admin Web **dan** Android; Android kini bisa hapus QRIS; display customer data-driven dengan fallback singleton lama. Halaman **DATA MANAGEMENT / RESET DATA** di Admin Web & Android (super_admin/owner): kategori per-kategori dengan count live, filter tanggal/status, pratinjau dampak, konfirmasi ketik RESET, eksekusi via Edge Function, audit log DB.

## 4. Perubahan database & migration (sudah diterapkan ke production)
`20261215140000` drop tabel drift `public.profiles` (RLS nonaktif, tidak dipakai aplikasi — data 1 baris dibackup ke `/home/tiny/backups/rajawali-phase4-20261215/`); `20261215141000` soft-delete chat (`deleted_at/deleted_by`, policy update pemilik/finance, trigger recompute last-message, RPC delete/restore); `20261215142000` tabel `payment_methods` + RLS + seed 3 sistem (nonaktif, perilaku lama utuh); `20261215143000` `data_reset_audit_logs` + `preview_operational_counts` + `reset_operational_data` (id-array FK-safe, storage paths terkumpul sebelum delete, restart sequence opsional). Backup pra-migrasi: 21 tabel JSON + indeks storage di folder yang sama (dump SQL penuh tidak bisa dibuat — host tanpa Docker).

## 5. Perubahan Supabase
4 migrasi di-push ke project production `lwwpxfygdirvsehetjqk` (terverifikasi live: `profiles` hilang, tabel baru ada, seed benar). Edge Function baru **`data-management` ter-deploy ACTIVE** (verifikasi JWT → cek role super_admin/owner → RPC dengan JWT user → hapus objek storage via service role). RLS tidak dilonggarkan di mana pun; tidak ada service-role key di klien.

## 6. Perubahan Cloudflare
Deploy Pages production: `wrangler pages deploy dist --project-name rajawali-motor-app --branch master` — berhasil; `/`, `/app`, `/admin` terverifikasi HTTP 200. Tidak ada perubahan konfigurasi/DNS/R2/Worker (memang tidak ada yang dipakai).

## 7. Hasil pengujian Android
`assembleCustomerDebug` + `assembleAdminDebug` ✅, unit test kedua flavor ✅, `assembleCustomerRelease` + `assembleAdminRelease` ✅ (BUILD SUCCESSFUL). APK release ter-signing sertifikat `CN=NEW RAJAWALI MOTOR` (apksigner terverifikasi), versionCode 5 / 2.1, disalin ke `~/Documents/MY/NEW-RAJAWALI-MOTOR-{CUSTOMER,ADMIN}-release.apk`.

## 8. Hasil pengujian WebApp
`npm run build` ✅ (tsc+vite), `npm run lint` ✅ tanpa error (4 warning gaya existing). Ketiga entry production terverifikasi 200.

## 9a. Verifikasi runtime tambahan (2026-12-15, pasca-deploy)
- `preview_operational_counts` dijalankan dengan simulasi JWT super_admin (transaksi `ROLLBACK`): mengembalikan hitungan benar untuk 14 tabel dan menolak pemanggil tak berizin.
- `reset_operational_data(['telegram_ops'])` dijalankan penuh di dalam transaksi rollback: hasil `{deleted:{telegram_ops_commands:0}, storage_paths:{...[]}, audit_id}` benar; terverifikasi tidak ada audit log tertinggal (rollback bersih).
- RPC `delete_support_message` + `restore_support_message` dijalankan sebagai finance staff dalam transaksi rollback: soft-delete dan restore keduanya sukses tanpa error.
- Edge Function `data-management` tanpa auth: **401 `{"error":"Unauthorized"}`** sesuai rancangan.
- PostgREST anon ke `payment_methods`: **200 `[]`** (seed nonaktif, RLS benar).
- Tidak tersedia browser headless/emulator/device di host ini, sehingga QA visual & upload process-death tetap perlu perangkat fisik (lihat §9).

## 9. Masalah yang masih tersisa (perlu QA manual pemilik)
- Verifikasi visual di perangkat: keterbacaan logo di atas orange, grid 3 kolom di layar <360dp, animasi ganti oli baru.
- Uji upload process-death di perangkat fisik (bunuh proses saat picker terbuka) — perbaikan Android berbasis saveable/bawaan pager, web berbasis guard+restore; belum teruji device-level (host ini tidak punya emulator/browser/device).
- Aplikasi tidak punya emulator/device test otomatis; RPC preview/reset/chat sudah teruji end-to-end di production dalam transaksi rollback (§9a), tetapi **eksekusi reset nyata pertama tetap harus pada data uji/staging**, bukan production berisi data asli.
- Metode custom tampil di display customer tetapi belum bisa dipilih di alur invoice/proof lama yang hanya menerima `bank_transfer/qris/midtrans` (validasi RPC existing) — perlu perluasan RPC bila ingin dipakai penuh.
- `payment_methods` ter-seed nonaktif: admin perlu mengaktifkan/mengatur metode dari panel baru; selama kosong, customer memakai pengaturan singleton lama seperti sebelumnya.
- Pesan chat terhapus-lembut masih terbaca via API bila klien tidak memfilter — semua klien resmi sudah memfilter; policy SELECT tidak diubah agar Undo tetap bekerja.

## 10. Instruksi deployment (sudah dilaksanakan)
Migrasi: `supabase db push --remote --yes` · Fungsi: `supabase functions deploy data-management --yes` · Web: build lalu `wrangler pages deploy dist --project-name rajawali-motor-app --branch master` · Android: `./gradlew :app:assembleCustomerRelease :app:assembleAdminRelease` dari `android/` (keystore di `android/keystore.properties`, gitignored).

## 11. Risiko / tindakan manual berikutnya
1. Backup restore-ready (pg_dump) belum bisa dibuat di host tanpa Docker — pasang Docker/Podman atau jadwalkan di mesin lain sebelum reset production pertama.
2. Uji QA visual & upload di perangkat fisik; isi metode pembayaran aktif dari panel admin baru.
3. Pertimbangkan staging Supabase terpisah untuk uji reset sebelum production.
