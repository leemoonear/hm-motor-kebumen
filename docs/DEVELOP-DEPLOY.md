# Alur Develop & Deploy Rajawali Motor

Catatan ini disimpan di repo agar alur yang sudah terbukti dapat dipakai lagi pada sesi berikutnya.

## Prasyarat

- Node.js + `npm install` di root proyek.
- Supabase CLI sudah login dan project ter-link: `supabase projects list` (ref produksi `lwwpxfygdirvsehetjqk`).
- Wrangler sudah login: `npx wrangler whoami`.
- `.env.local` berisi `VITE_SUPABASE_URL`, `VITE_SUPABASE_PUBLISHABLE_KEY`, dan `GOOGLE_WEB_CLIENT_ID` (jangan pakai service_role di variabel `VITE_*`).

## Develop

```bash
npm install
npm run dev        # server lokal Vite
```

Pemeriksaan sebelum deploy:

```bash
npm test           # unit test aturan keuangan/ekspor
npm run lint       # oxlint
npm run build      # tsc -b && vite build -> dist/
```

## Database (Supabase)

```bash
supabase migration list --linked            # cek migration lokal vs remote
supabase db push --dry-run --remote         # lihat yang akan diterapkan
supabase db push --remote                  # terapkan (di sesi agent tambahkan --yes setelah dikonfirmasi user)
```

Migration baru ditambahkan sebagai file baru di `supabase/migrations/` dengan nama berurutan tanggal. Jangan mengubah migration yang sudah diterapkan.

Edge Functions (bila berubah):

```bash
bash scripts/deploy-supabase.sh
```

## Deploy web (Cloudflare Pages)

Produksi: <https://rajawali-motor-app.pages.dev> · branch produksi `master`.

```bash
npm run build
npx wrangler pages deploy dist --project-name rajawali-motor-app --branch master
```

Tanpa `--branch master`, deployment masuk sebagai preview dan alias produksi tidak berubah.

## Deploy APK Android

Lihat README bagian “Build APK Android native” dan `scripts/deploy-with-apk.sh`. APK diunduh customer dari `dist/download/` setelah web dideploy.

## Urutan aman

1. Migration database (aditif) → 2. build & test web → 3. deploy web → 4. build/deploy APK bila ada perubahan native → 5. uji alur customer/admin di produksi.
