# Google Sign-In Android — Registrasi OAuth Client (Wajib Sekali oleh Pemilik)

STATUS (15 Des 2026, update): Firebase sudah aktif di GCP project lama
`feisty-current-515506-b9` (nomor 704007583425, project yang sama dengan Web Client ID),
kedua aplikasi Android sudah terdaftar di Firebase project tersebut, dan
`google-services.json` sudah dipasang di `android/app/src/customer/` dan `src/admin/`.

Login Google aplikasi Android memakai **Credential Manager + ID token** (`GoogleSignIn.kt`)
dengan **fallback browser OAuth otomatis**: bila jalur native belum bisa (Android OAuth client
belum terdaftar), aplikasi otomatis memakai alur browser yang sudah terverifikasi berfungsi
di sisi Supabase. Jadi login Google **sudah bisa dipakai sekarang**; registrasi di bawah hanya
mengaktifkan jalur native di dalam aplikasi (tanpa membuka browser).

Google hanya menerbitkan ID token native bila ada **Android OAuth client** yang cocok dengan
*package name* + *SHA-1 signing certificate* di project yang sama dengan Web Client ID.
Android OAuth client tidak dapat dibuat lewat public REST API — cara resminya lewat
Firebase Console (menambahkan fingerprint akan membuatkannya otomatis), langkahnya di bawah.

UPDATE (18 Des 2026): Fingerprint SHA-1 & SHA-256 (debug + release) untuk
kedua aplikasi sudah didaftarkan ke Firebase via Management API
(`firebase apps:android:sha:create`) — terverifikasi lewat
`apps:android:sha:list`. Android OAuth client diterbitkan Google otomatis
dari fingerprint tersebut; propagasinya asinkron (beberapa menit s.d. jam)
sehingga `google-services.json` segar mungkin belum langsung memuat client
tipe-1. Langkah manual di bawah hanya masih diperlukan untuk SHA-1
Play App Signing setelah enroll ke Play Console.

## Langkah (Firebase Console — menambahkan fingerprint membuat OAuth client otomatis)

1. Buka https://console.firebase.google.com/project/feisty-current-515506-b9/settings/general
2. Di **Your apps**, buka **NEW RAJAWALI MOTOR** (`com.rajawalimotor.app`) → **Add fingerprint**.
3. Tempel SHA-1 debug dari tabel, simpan. Ulangi untuk SHA-1 release pada aplikasi yang sama.
4. Ulangi untuk **NEW RAJAWALI MOTOR Admin** (`com.rajawalimotor.admin`) — debug + release.
5. Setelah Play App Signing aktif, tambahkan juga SHA-1 Play (Play Console → App integrity)
   untuk kedua aplikasi dengan cara yang sama.

Alternatif setara: Google Cloud Console project `feisty-current-515506-b9` →
APIs & Services → Credentials → **+ Create Credentials → OAuth client ID → Android**,
isi Package name + SHA-1 sesuai tabel (satu client per baris).

| Package | Jenis sertifikat | SHA-1 |
|---|---|---|
| `com.rajawalimotor.app` | Debug | `6C:6C:CA:4F:5D:EA:CC:79:8A:4F:2A:3F:22:05:D8:AE:FF:16:13:D6` |
| `com.rajawalimotor.app` | Upload/release (`rajawali-release.jks`, alias `rajawali`) | `AC:CB:38:D2:CA:97:3B:AC:3E:48:6C:08:0E:A7:9F:E1:FC:E8:F8:E1` |
| `com.rajawalimotor.admin` | Debug | `6C:6C:CA:4F:5D:EA:CC:79:8A:4F:2A:3F:22:05:D8:AE:FF:16:13:D6` |
| `com.rajawalimotor.admin` | Upload/release | `AC:CB:38:D2:CA:97:3B:AC:3E:48:6C:08:0E:A7:9F:E1:FC:E8:F8:E1` |
| kedua package | Play App Signing (setelah enroll di Play Console → App integrity) | ambil dari Play Console, buat client per package |

Tidak ada perubahan di Supabase yang diperlukan untuk alur ID token (audience = Web Client ID
yang sudah terkonfigurasi). Jangan mengganti Web Client ID di `.env.local` dengan Android Client ID.

Verifikasi fingerprint kapan pun:
`keytool -list -v -keystore ~/.android/debug.keystore -storepass android -alias androiddebugkey`
dan untuk release gunakan `rajawali-release.jks` + password pada `android/keystore.properties`
(fingerprint SHA-1 bersifat publik, bukan secret).

Catatan: SHA-1 Play App Signing akan **berbeda** dari upload key setelah aplikasi di-enroll ke
Play App Signing. APK/AAB yang diunduh dari website (ditandatangani upload key) memakai baris
release; build dari Play memakai baris Play App Signing. Keduanya harus terdaftar.
