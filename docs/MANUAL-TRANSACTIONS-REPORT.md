# Laporan Implementasi: Transaksi Manual, Instruksi Pembayaran, dan Konsolidasi Keuangan

Tanggal: 2026-12-19
Cakupan: aplikasi web customer (`/app`) dan admin (`/admin`) di repo `rajawali-motor`.

## 1. Daftar file yang diubah

| File | Perubahan |
| --- | --- |
| `supabase/migrations/20261219010000_manual_transactions_payment_instructions.sql` | **Baru.** Tabel transaksi manual, item, pembayaran, audit, instruksi pembayaran; RPC; RLS; integrasi view keuangan; dashboard v4. |
| `src/lib/manual-transactions.ts` | **Baru.** Tipe, kolom query, normalisasi kas manual, piutang/utang manual. |
| `src/ManualTransactionsAdmin.tsx` | **Baru.** Panel admin transaksi manual + editor instruksi pembayaran. |
| `src/MobileApp.tsx` | Tab akun (Profil/Pembayaran/Pengaturan) dengan swipe, kartu transaksi terpadu, instruksi pembayaran per transaksi, sembunyikan nama file, cetak invoice customer. |
| `src/AdminApp.tsx` | Muat transaksi manual & instruksi, filter sumber laporan, dataset ekspor tunggal, panel transaksi manual, editor instruksi invoice/penawaran. |
| `src/lib/financial-events.ts` | Sumber transaksi (`origin`), baris manual, kolom Sumber pada laporan, label sumber. |
| `src/lib/financial-events.test.mjs` | 4 test baru untuk aturan kas transaksi manual. |
| `src/lib/financial-xlsx.ts` | Lebar kolom untuk kolom Sumber. |
| `src/lib/financial-docx.ts` | Lebar kolom untuk kolom Sumber. |
| `src/lib/print-document.ts` | Dukungan dokumen `receipt`. |
| `shared/print/document.js` | KOP diperbesar (logo, judul, alamat, WhatsApp), bukti transaksi manual. |
| `shared/print/document.d.ts` | Tipe dokumen `receipt`. |
| `src/ui/Field.tsx` | Opsi `hideFileName` pada unggahan file. |
| `src/mobile-app.css` | Gaya segmented control, kartu transaksi, tema terang. |
| `src/admin.css` | Gaya filter sumber, editor instruksi, panel transaksi manual. |
| `src/index.css` | Aturan tampilan halaman admin baru. |
| `android/.../RajawaliMotorNativeApp.kt` | Segmented tab + swipe, kartu transaksi terpadu, sembunyikan nama file, instruksi pembayaran per transaksi. |
| `android/.../RajawaliMotorAdminApp.kt` | Halaman Manual pada pager keuangan, panel transaksi manual, editor instruksi pembayaran. |
| `android/.../CustomerData.kt` | `PaymentInstructionRecord`, loader instruksi, signed URL lampiran. |
| `android/.../AdminData.kt` | Model & RPC transaksi manual, instruksi pembayaran, lampiran bukti. |
| `android/app/build.gradle` | Versi APK 2.4.9 (versionCode 18). |
| `src/lib/app-release.ts` | Versi unduhan APK 2.4.9. |
| `docs/DEVELOP-DEPLOY.md` | **Baru.** Alur develop/deploy yang tersimpan di repo. |

## 2. Fitur yang diperbaiki

- **Akun customer** dirapikan menjadi tiga tab dengan segmented control biru beranimasi, dapat diklik dan digeser (swipe horizontal, scroll vertikal tetap aman).
- **Penawaran dan invoice** untuk transaksi yang sama tidak lagi tampil sebagai dua kartu: penawaran yang sudah menjadi invoice digabung ke satu kartu terpadu.
- **Kartu transaksi** memuat nomor, layanan, status, kendaraan, total/terbayar/sisa, jatuh tempo, dan tombol Detail / Bayar sekarang / Cetak-PDF dengan hierarki visual ringkas.
- **Nama file mentah** (nama file, ekstensi, UUID/path storage) tidak lagi ditampilkan pada UI customer; lampiran tetap dapat dibuka/diunduh lewat tombol.
- **KOP PDF invoice/bukti** diperbesar proporsional tanpa memindahkan elemen dan tanpa halaman tambahan.
- **Metode pembayaran umum** di beranda tidak lagi otomatis muncul di kartu transaksi; kartu hanya menampilkan instruksi khusus transaksi tersebut atau pesan “Menunggu instruksi pembayaran dari admin.”
- **Laporan keuangan** memakai satu dataset yang sama untuk layar, PDF, Excel, dan Word; rekonsiliasi saldo tetap: saldo akhir = saldo awal + pemasukan aktual − pengeluaran aktual.
- **Excel multi-sheet**: lembar utama + Pemasukan, Pengeluaran, Transaksi Manual, Transaksi Aplikasi, Rekap Harian, dan Rekap Kategori, semuanya diturunkan dari baris yang sama.
- **Aplikasi Android native** (customer & admin) ikut diperbarui: tab akun beranimasi + swipe, kartu transaksi terpadu, nama file disembunyikan, instruksi pembayaran per transaksi, serta panel transaksi manual di admin.
- **Rekap harian** dan dashboard tetap memakai view database yang sama sehingga transaksi manual ikut tanpa perhitungan ganda.

## 3. Fitur baru

- Tab customer: **Profil**, **Pembayaran**, **Pengaturan** (bahasa, tema, privasi, keluar, hapus akun).
- **Instruksi pembayaran per transaksi** (invoice, penawaran, atau transaksi manual): metode, bank/penyedia, nomor rekening/tujuan, atas nama, nominal, catatan, lampiran.
- **Tambah Transaksi Manual** (walk-in): pemasukan/pengeluaran/penyesuaian, data pelanggan & kendaraan opsional, banyak item (kategori, jumlah, harga, diskon, pajak, subtotal), pembayaran awal/sebagian, lampiran.
- **Riwayat transaksi manual** dengan pencarian nomor/nama/plat, filter jenis, status, kategori, tanggal; detail, edit keterangan beraudit, pembayaran lanjutan/pelunasan, pembatalan dengan alasan wajib, cetak bukti.
- **Penomoran unik** `RJW-MAN-IN-YYYYMM-00001` / `RJW-MAN-OUT-YYYYMM-00001` dari sequence database (aman untuk input bersamaan).
- **Bukti transaksi manual profesional** dengan identitas Rajawali Motor, rincian, riwayat bayar, dan tanda tangan.
- **Filter sumber transaksi** pada halaman keuangan: Semua / Aplikasi / Manual / Penyesuaian.

## 4. Perubahan database dan migration

Migration baru: `supabase/migrations/20261219010000_manual_transactions_payment_instructions.sql`.

Tabel baru:
- `manual_transactions` (nomor unik, jenis, sumber, status, pelanggan, kendaraan, total, dibayar, status bayar, void/audit).
- `manual_transaction_items` (kategori, uraian, qty, harga, diskon, pajak, subtotal).
- `manual_transaction_payments` (nominal diterima, metode, tanggal bayar, status, void).
- `manual_transaction_audit` (aksi, aktor, alasan, detail sebelum/sesudah).
- `payment_instructions` (satu target: invoice / penawaran / transaksi manual; unique aktif per target).

RPC aman (`security definer`, cek role staf, `search_path = ''`):
- `record_manual_transaction(...)`
- `add_manual_transaction_payment(...)`
- `update_manual_transaction(...)` (keterangan; alasan wajib)
- `void_manual_transaction(...)` (alasan wajib)

View sumber kas diperluas tanpa mengubah kontrak kolom:
- `finance_income_events` = pembayaran invoice paid + invoice lama + pembayaran manual pemasukan.
- `finance_expense_events` = pengeluaran terbayar + pembayaran manual pengeluaran.

`get_financial_dashboard` v4 = aturan v3 + piutang/utang transaksi manual + analisis kategori pemasukan manual. `get_daily_financial_summary` otomatis ikut karena memakai view yang sama.

RLS: staf keuangan dapat membaca transaksi manual; customer tertaut dapat membaca transaksi/instruksinya; penulisan hanya lewat RPC atau kebijakan staf untuk `payment_instructions`. Grants sequence untuk service role tetap mengikuti migration sebelumnya.

## 5. Alur transaksi manual

1. Admin membuka **Transaksi Manual** → **Tambah Transaksi Manual**.
2. Isi jenis/sumber, tanggal-jam, keterangan, pelanggan & kendaraan (opsional).
3. Tambah item; subtotal dan total dihitung otomatis.
4. Isi pembayaran yang benar-benar diterima (0 = belum bayar, sebagian, atau lunas) dan metode.
5. Simpan → RPC membuat nomor unik, menyimpan item, mencatat pembayaran, menghitung status, dan menulis audit log.
6. Pembayaran berikutnya ditambahkan dari detail transaksi; pembatalan membutuhkan alasan dan tetap menyimpan riwayat.
7. Bukti transaksi dapat dicetak/disimpan PDF.

## 6. Integrasi transaksi aplikasi dan manual

- Kedua sumber masuk ke view kas yang sama; dashboard, ringkasan harian, rekap periode, saldo akun, piutang, dan utang dihitung dari sumber tersebut.
- Invoice aplikasi: pemasukan = pembayaran terverifikasi, sisa = piutang.
- Transaksi manual: pemasukan = pembayaran manual yang diterima, sisa = piutang; pengeluaran = hanya yang sudah dibayar, sisa = utang.
- Ekspor PDF/Excel/Word memakai `financialDataset()` yang sama di `AdminApp.tsx`; filter sumber diterapkan sebelum baris dibentuk sehingga angka layar dan ekspor identik untuk filter yang sama.
- Penanda sumber: Aplikasi / Manual-Walk-in / Penyesuaian; transaksi lama tidak diubah.

## 7. Hasil build, lint, dan test

Dijalankan di lingkungan ini:

```
npm test  → 23 tests, 23 pass, 0 fail
npm run lint → 0 error, 7 warning (aturan React/control-regex)
npm run build → sukses (tsc -b + vite build)
./gradlew :app:compileCustomerDebugKotlin → BUILD SUCCESSFUL
./gradlew :app:compileAdminDebugKotlin → BUILD SUCCESSFUL
./gradlew :app:testCustomerDebugUnitTest :app:testAdminDebugUnitTest → BUILD SUCCESSFUL
./gradlew :app:assembleCustomerRelease :app:assembleAdminRelease → BUILD SUCCESSFUL (APK 2.4.9)
```

Warning lint bukan kegagalan; tidak ada error TypeScript maupun Kotlin.

## 8. Screenshot sebelum dan sesudah

Tidak tersedia di lingkungan ini (tidak ada sesi browser/device otomatis maupun akun uji). Yang sudah diverifikasi otomatis: type-check web, kompilasi kedua app Android, unit test web & Android, build produksi web, build APK release, dan render dokumen PDF.

## 9. Masalah yang belum terselesaikan

- **Uji UI pada perangkat Android/desktop tidak dijalankan**; verifikasi Android berhenti pada kompilasi, unit test, dan build APK.
- **Midtrans untuk transaksi manual** belum dihubungkan; pembayaran manual memakai pencatatan pembayaran admin.
- **Bukti pembayaran customer** dari aplikasi hanya mendukung metode `bank_transfer` dan `qris` (batasan RPC lama). Instruksi metode lain menampilkan panduan menghubungi admin.
- Perubahan belum di-commit/di-push ke GitHub (deploy dilakukan dari working tree).

## 10. Instruksi deployment

Sudah dijalankan pada sesi ini:

1. Migration `20261219010000_manual_transactions_payment_instructions.sql` diterapkan ke project Supabase produksi `lwwpxfygdirvsehetjqk` via `supabase db push --remote`.
2. Web dibangun dan dideploy ke Cloudflare Pages branch `master`: <https://rajawali-motor-app.pages.dev>.
3. APK 2.4.9 (customer & admin) dibangun, ditempel ke `dist/download/`, dan ikut dideploy:
   - <https://rajawali-motor-app.pages.dev/download/NEW-RAJAWALI-MOTOR-CUSTOMER-release.apk>
   - <https://rajawali-motor-app.pages.dev/download/NEW-RAJAWALI-MOTOR-ADMIN-release.apk>

Untuk rilis berikutnya, alur lengkap ada di `docs/DEVELOP-DEPLOY.md`.
