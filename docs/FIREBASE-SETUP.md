# Firebase Push Setup — NEW RAJAWALI MOTOR

**Status: TERKONFIGURASI, BELUM TERVERIFIKASI DI PERANGKAT.** Firebase
project `feisty-current-515506-b9` sudah aktif (diperbarui 2026-12-16):
aplikasi customer + admin terdaftar, `google-services.json` per flavor
terpasang dan plugin diterapkan, integrasi Android selesai di
`PushNotifications.kt`, tabel `public.device_tokens` terpasang, Edge
Function `push-send` ter-deploy, dan secret Supabase terpasang
(terverifikasi probe: secret salah menjawab `401 Unauthorized`, bukan
`503 push_not_configured`). Yang tersisa hanya uji pengiriman
end-to-end di perangkat fisik (Phase 4) dan pembaruan Play Data Safety.

## Yang sudah disiapkan (kode)

- Migrasi `20261215150000_phase3_ai_cleanup_push_accountdeletion.sql`:
  `public.device_tokens` (`user_id`, `token` unik, `platform`, `app_kind`
  `customer`/`admin`, timestamps), RLS pemilik sendiri.
- Edge Function `push-send` (`verify_jwt = false` di `supabase/config.toml`
  karena autentikasinya memakai header rahasia internal, bukan JWT):
  - Header wajib: `x-internal-secret: <PUSH_INTERNAL_SECRET>`.
  - Body: `{ "user_ids"?: string[], "app_kind"?: "customer"|"admin", "title": string, "body": string, "route"?: string, "entity_id"?: string }`.
    Wajib di-scope dengan `user_ids` dan/atau `app_kind` (broadcast tanpa
    scope ditolak).
  - Mengirim via FCM HTTP v1 memakai service account dari env
    `FIREBASE_SERVICE_ACCOUNT_JSON` (OAuth RS256 via WebCrypto).
  - Token yang dibalas FCM dengan `UNREGISTERED` dihapus dari
    `device_tokens`.
  - Jika env belum diatur: `503 { "error": "push_not_configured" }`
    (gagal tertutup, tidak crash).

## Langkah pemilik — buat Firebase project (sekali) — SELESAI

1. ✅ Membuat/masuk project Firebase khusus NEW RAJAWALI MOTOR
   (`feisty-current-515506-b9`).
2. ✅ **Aplikasi Android customer** dengan package
   `com.rajawalimotor.app` terdaftar; `google-services.json` tersimpan di
   `android/app/src/customer/google-services.json`.
3. ✅ **Aplikasi Android admin** dengan package
   `com.rajawalimotor.admin` terdaftar; `google-services.json` tersimpan di
   `android/app/src/admin/google-services.json`.
4. ✅ Integrasi SDK Android **sudah ada di kode** (`PushNotifications.kt`):
   `RajawaliFirebaseMessagingService`, channel Booking/Pembayaran/Chat/
   Status/Info, permission `POST_NOTIFICATIONS` setelah dialog penjelasan,
   registrasi token ke `public.device_tokens` saat login dan rotasi token,
   penghapusan token saat logout (`PushPermissionAndRegistrationEffect`
   di kedua aplikasi). Plugin `com.google.gms.google-services` hanya
   diterapkan bila kedua file flavor ada; tanpa keduanya project tetap
   ter-compile tanpa Firebase.
5. ✅ **Service account key** dibuat dan nilainya sudah terpasang sebagai
   secret Supabase (lihat bawah). File JSON-nya tetap **di luar repo**;
   jangan pernah meng-commit-nya, mengirimkannya lewat chat, atau
   menaruhnya di `VITE_*`/aplikasi.

## Mengatur secret Supabase (perintah pemilik, bukan bagian repo)

Jalankan dari terminal pemilik (nilai tidak boleh masuk Git):

```bash
# PUSH_INTERNAL_SECRET: string acak panjang (mis. 48+ karakter), simpan
# juga di password manager pemilik — dipakai pemanggil internal push-send.
supabase secrets set \
  FIREBASE_SERVICE_ACCOUNT_JSON="$(cat /path/di/luar/repo/service-account.json)" \
  PUSH_INTERNAL_SECRET="<acak-panjang>"
```

Catatan: `FIREBASE_SERVICE_ACCOUNT_JSON` adalah **isi lengkap** file JSON
service account sebagai satu nilai env. `scripts/deploy-supabase.sh`
sengaja tidak mengisi secret ini. (Sudah terpasang oleh pemilik —
perintah di atas dipertahankan untuk rotasi.)

## Deploy & uji

Sudah dilakukan: `supabase db push` (tabel `device_tokens` terverifikasi
ada — probe REST sebagai anon menjawab `permission denied`, bukan
"table not found") dan `supabase functions deploy push-send --no-verify-jwt`
(fungsi terverifikasi live; secret salah menjawab `401`, nilai secret
benar tidak pernah diuji dari luar pemilik).

Uji end-to-end (tersisa): install APK rilis 2.4.2 di perangkat fisik,
login, izinkan notifikasi, pastikan baris token muncul di
`public.device_tokens`, lalu kirim tes dari terminal pemilik:

```bash
curl -i -X POST "https://lwwpxfygdirvsehetjqk.supabase.co/functions/v1/push-send" \
  -H "x-internal-secret: $PUSH_INTERNAL_SECRET" \
  -H "Content-Type: application/json" \
  -d '{"user_ids":["<AUTH_USER_UUID>"],"app_kind":"customer","title":"Tes","body":"Push test","route":"/app"}'
```

Harapan: secret salah → `401 Unauthorized` (terverifikasi). Dengan secret
benar + token Android terdaftar → `{sent,failed,pruned,total}` dan
notifikasi muncul di perangkat. **Status saat dokumen ini ditulis:
konfigurasi selesai; pengiriman end-to-end belum terverifikasi karena
belum ada perangkat uji yang login.**

## Keamanan

- Payload push hanya boleh berisi judul/body generik, `route`, dan
  `entity_id` — tanpa nominal, data transaksi sensitif, atau token.
- Rotasi `PUSH_INTERNAL_SECRET` dan service-account key berkala; cabut key
  lama di Firebase Console bila pernah terbagi.
- Data Safety Play Console harus diperbarui **saat** token perangkat mulai
  dikumpulkan (lihat Privacy Policy bagian 11).
