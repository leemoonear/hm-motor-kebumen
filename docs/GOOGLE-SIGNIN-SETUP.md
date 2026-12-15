# Google Sign-In Android — Registrasi OAuth Client (Wajib Sekali oleh Pemilik)

Login Google aplikasi Android kini memakai **Credential Manager + ID token** (`GoogleSignIn.kt`):
aplikasi meminta ID token dengan audience = Web Client ID (`GOOGLE_WEB_CLIENT_ID` di `.env.local`,
sama dengan yang dipakai Supabase), lalu menukarnya ke Supabase. Google hanya menerbitkan token
bila ada **Android OAuth client** yang cocok dengan *package name* + *SHA-1 signing certificate*.

Tanpa registrasi ini, tombol "Lanjutkan dengan Google" gagal (developer error). Server Supabase
sudah benar (provider Google aktif, client ID cocok, allowlist berisi kedua scheme) — yang kurang
hanyalah registrasi sisi Google Cloud di bawah.

## Langkah (Google Cloud Console, project 704007583425)

1. Buka https://console.cloud.google.com/apis/credentials — pilih project yang sama dengan
   Web Client ID (`704007583425-...`).
2. **+ Create Credentials → OAuth client ID → Application type: Android.**
3. Isi **Package name** dan **SHA-1 certificate fingerprint** sesuai tabel (satu client per baris):
4. Ulangi hingga 4 client terdaftar (2 package × 2 sertifikat), lalu setelah Play App Signing
   aktif, tambahkan 2 client lagi dengan SHA-1 Play.

| Package | Jenis sertifikat | SHA-1 |
|---|---|---|
| `com.rajawalimotor.app` | Debug | `6C:6C:CA:4F:5D:EA:CC:79:8A:4F:2A:3F:22:05:D8:AE:FF:16:13:D6` |
| `com.rajawalimotor.app` | Upload/release (`rajawali-release.jks`, alias `rajawali`) | `AC:CB:38:D2:CA:97:3B:AC:3E:48:6C:08:0E:A7:9F:E1:FC:E8:F8:E1` |
| `com.rajawalimotor.admin` | Debug | `6C:6C:CA:4F:5D:EA:CC:79:8A:4F:2A:3F:22:05:D8:AE:FF:16:13:D6` |
| `com.rajawalimotor.admin` | Upload/release | `AC:CB:38:D2:CA:97:3B:AC:3E:48:6C:08:0E:A7:9F:E1:FC:E8:F8:E1` |
| kedua package | Play App Signing (setelah enroll di Play Console → App integrity) | ambil dari Play Console, buat client per package |

5. Tidak ada perubahan di Supabase yang diperlukan untuk alur ID token (audience = Web Client ID
   yang sudah terkonfigurasi). Jangan mengganti Web Client ID di `.env.local` dengan Android Client ID.

Verifikasi fingerprint kapan pun:
`keytool -list -v -keystore ~/.android/debug.keystore -storepass android -alias androiddebugkey`
dan untuk release gunakan `rajawali-release.jks` + password pada `android/keystore.properties`
(fingerprint SHA-1 bersifat publik, bukan secret).

Catatan: SHA-1 Play App Signing akan **berbeda** dari upload key setelah aplikasi di-enroll ke
Play App Signing. APK/AAB yang diunduh dari website (ditandatangani upload key) memakai baris
release; build dari Play memakai baris Play App Signing. Keduanya harus terdaftar.
