# Firebase Push Setup — NEW RAJAWALI MOTOR

**Status: BELUM DIKONFIGURASI / BELUM TERVERIFIKASI.** Belum ada Firebase
project. Backend sudah disiapkan (tabel `public.device_tokens` + Edge
Function `push-send`) agar tinggal dihubungkan setelah pemilik membuat
project Firebase. Jangan menyatakan push berfungsi sebelum langkah di
bawah selesai **dan** diuji di perangkat fisik (Phase 4).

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

## Langkah pemilik — buat Firebase project (sekali)

1. Membuat/masuk project Firebase khusus NEW RAJAWALI MOTOR.
2. **Tambahkan aplikasi Android customer** dengan package
   `com.rajawalimotor.app`, lalu **download `google-services.json`** dan
   simpan ke:
   `android/app/src/customer/google-services.json`
3. **Tambahkan aplikasi Android admin** dengan package
   `com.rajawalimotor.admin`, lalu download `google-services.json`-nya ke:
   `android/app/src/admin/google-services.json`
   (setiap flavor memakai file-nya sendiri; jangan tertukar.)
4. Integrasi SDK Android (<code>FirebaseMessagingService</code>,
   channel Booking/Pembayaran/Chat/Status/Info, permission
   `POST_NOTIFICATIONS` setelah penjelasan konteks, registrasi token ke
   tabel `device_tokens` saat login/rotasi, penghapusan token saat logout)
   adalah pekerjaan Android Phase 3/4 terpisah — **belum ada di kode saat
   ini**. File `google-services.json` saja tidak membuat push bekerja.
5. **Buat service account key**:
   Firebase Console → Project settings → Service accounts →
   Generate new private key. Simpan file JSON-nya **di luar repo**;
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
sengaja tidak mengisi secret ini.

## Deploy & uji

```bash
supabase db push   # membuat device_tokens (setelah review migrasi Phase 3)
supabase functions deploy push-send --no-verify-jwt
```

Uji tanpa perangkat (target harus sudah ada barisnya di `device_tokens`
dari aplikasi Android yang sudah terintegrasi — saat ini belum ada):

```bash
curl -i -X POST "https://lwwpxfygdirvsehetjqk.supabase.co/functions/v1/push-send" \
  -H "x-internal-secret: $PUSH_INTERNAL_SECRET" \
  -H "Content-Type: application/json" \
  -d '{"user_ids":["<AUTH_USER_UUID>"],"app_kind":"customer","title":"Tes","body":"Push test","route":"/app"}'
```

Harapan: sebelum Firebase dikonfigurasi → `503 push_not_configured`.
Setelah konfigurasi + token Android terdaftar → `{sent,failed,pruned,total}`
dan notifikasi muncul di perangkat. **Status saat dokumen ini ditulis:
langkah 1–5 belum dilakukan; push belum berfungsi.**

## Keamanan

- Payload push hanya boleh berisi judul/body generik, `route`, dan
  `entity_id` — tanpa nominal, data transaksi sensitif, atau token.
- Rotasi `PUSH_INTERNAL_SECRET` dan service-account key berkala; cabut key
  lama di Firebase Console bila pernah terbagi.
- Data Safety Play Console harus diperbarui **saat** token perangkat mulai
  dikumpulkan (lihat Privacy Policy bagian 11).
