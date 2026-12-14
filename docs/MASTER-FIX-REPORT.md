# NEW RAJAWALI MOTOR — Master Fix Report (2026-12-15)

Branch: `rajawali-master-fix` (from `rajawali-final-upgrade`). No production
deploy, no live-payment activation, no domain/DNS change, and no live data
deletion was performed in this session. Status labels follow the master
prompt §19: **Implemented** (in code) / **Build verified** / **Manual** /
**External** (needs credentials/approval) / **Not verified**.

## Phase 1 — Full audit (evidence)

Repo: React/Vite web (`src/App.tsx`, `MobileApp.tsx`, `AdminApp.tsx`),
Kotlin/Jetpack Compose Android (single module, `customer`/`admin` flavors,
manual state navigation, no NavHost, no ViewModel), Supabase (29 migrations,
6 Edge Functions), Cloudflare Pages (manual `wrangler pages deploy`).

## Phase 2 — Root causes (verified in code)

| # | Problem | Root cause (evidence) |
|---|---------|----------------------|
| 1 | Inconsistent blue/green accents web | Three stacked token generations in `index.css`/`mobile-app.css` (legacy → "forest" green layer `--red:#C5E1AD`, `--ink:#061D18` → `--hm-*` override with `#3B9BFF`). 197 distinct hex literals; `#061D18`×39, pale-green `rgba(197,225,173,*)`×86. Later layers never cleaned earlier hardcoded rules. |
| 2 | Green car/service animations | Hero-car glow/shadow used pale green `rgba(197,225,173,…)`; service-card art used green-tinted surfaces; Android `CarHeroIllustration` used `#D7EBC4` glow/arc/shadow, chip `#061D18`, `TireDark #1F2C26`. |
| 3 | Logo shine wrong direction | Web keyframes literally `120% → -120%` with comment "right -> left" (`index.css:1561`, `mobile-app.css:1063`). Android: `bandX = (1f - sweep) * …`, unclipped oversized rotated rect over transparent pixels. |
| 4 | Admin/customer taglines missing | No `AUTOMOTIVE CARE` / `OPERASIONAL BENGKEL` anywhere in source. Android admin title sat *beside* the logo in the same Row. |
| 5 | File picker returns to home (Android) | No `android:configChanges` + no ViewModel; admin nested `financePager` was plain `rememberPagerState` (reset to page 0 = Ringkasan on recreation, losing Penawaran/Pembayaran/Pengeluaran forms); `AdminExpenseForm.attachmentUri` and CSV `pendingCsv` were plain `remember`; QRIS form state was `remember(settings)` (reset on any parent settings reload) — activity recreation/process death while the system picker is front destroys the result holder. Web admin scroll-spy also reacted to picker-return scroll bursts (guard flag existed but nothing consulted it). |
| 6 | Payment/invoice duplication | `PaymentSettingsView` rendered twice in customer web app (Home + Tagihan); invoice print summary listed overlapping "Pembayaran tercatat" + "Sudah dibayar"; finance print expense table had 9 headers vs 4 rendered cells and no logo at all. |
| 7 | Booking codes long/random | Client-generated `RJW-<year>-<16 hex>` used as PK (`src/lib/booking.ts`, Android `newBookingId()`); no DB sequence/code column. Invoice numbers were already correct (server sequence). |
| 8 | Storage/upload inconsistencies | `billing-attachments` left at 25 MiB/any-MIME (widened, never re-restricted); no UPDATE policies on 3 buckets (upsert would fail); QRIS upload failures orphaned the object; expense receipt used decimal `5_000_000`, raw filename extension, no contentType; `payment-qris` had no DELETE policy. |
| 9 | Midtrans notification replay | `payment-notification` updated status unconditionally — a late `pending`/`expire` after `settlement` could regress a paid row. Signature verification itself was correct (SHA-512, constant-time). |
| 10 | AI settings functions | `*_ai_agent_*` SECURITY DEFINERs relied solely on EXECUTE grants (service_role); no in-body authorization check. A publishable key was committed in an `ai-chat` curl comment. |
| 11 | Deployment fragility | No `_redirects`/wrangler config (clean URLs depend silently on Pages behavior); `deploy-supabase.sh` deployed only 2 of 6 functions; Android release has no signing config in repo; stale Capacitor web bundle with old HM branding sat in `android/.../assets/public` (untracked, excluded by `srcDirs=[]`). |

## Phase 3 — Data & configuration safety plan

- **Demo reset**: script prepared at `supabase/scripts/reset_demo_data.sql`
  (single transaction, pre-flight counts, FK-ordered deletes, sequence
  restarts, preserved tables listed in its header). **Not executed**: live
  counts could not be read in this environment (`supabase db query --remote`
  → `401 Invalid access token`; `SUPABASE_ACCESS_TOKEN`/`SUPABASE_DB_PASSWORD`
  unset). Execution still requires: verified backup → counts review →
  explicit approval → run → verify dashboard zeros + auth still works.
- **Domain**: superseded — after first choosing `newrajawalimotor.id`, the
  user decided the same day to stay on `*.pages.dev` (free, already live);
  the `.id` preparation was reverted (see completion note below).
  Existing `hm-motor-kebumen-app-3hh.pages.dev` stays operational until
  DNS + the Pages custom domain are verified. Prepared: redirect URLs for
  the new domain (incl. clean `/app`/`/admin`) added to
  `supabase/config.toml` alongside the old ones, local
  `VITE_PUBLIC_SITE_URL` pointed at the new domain for future builds.
  Remaining: register/point the domain, add it as Pages custom domain,
  switch `site_url`, set production build env, remove the vite fallback.
- **Payments**: no credentials invented. Sandbox/production stays controlled
  by Supabase secrets `MIDTRANS_SERVER_KEY` + `MIDTRANS_IS_PRODUCTION`;
  BCA/VA are enabled only as Midtrans `enabled_payments` channels
  (`bca_va`, `bni_va`, `bri_va`, `other_va`) — activation is on the Midtrans
  merchant account (see Remaining).

## Phase 4 — Implementation (per master-prompt section)

1–2. **Colors / green animations** — Centralized tokens added: web
`--hm-blue #1677FF`, `--hm-blue-secondary #258BFF`, `--hm-blue-deep #0B3D91`,
`--hm-border #292929`, `--hm-success #22C55E` (functional only); Android
`BlueSecondary`/`BlueDeep` added to `HmMotorPalette`, dark blue `#3B9BFF` →
`#1677FF`, light blue → `#0B3D91`. All decorative forest greens replaced
(hex + `rgba(197,225,173,…)` → blue) across web CSS, car SVG hubs/shadow,
Android car illustration (glow/arc/shadow → `#258BFF` alphas), `TireDark`,
status chip. Primary buttons/focus/mobile accent now blue; red (`#E00027`)
kept as secondary brand/selected accent. **Kept green on purpose**:
WhatsApp brand (`#25D366`), paid/success indicators.
3. **Customer logo + AUTOMOTIVE CARE** — tagline under the complete logo in
   web customer header and Android `AppHeader`.
4. **Admin header** — `OPERASIONAL BENGKEL` small, directly below logo
   (web sidebar + login cards; Android dashboard header Column); name/role
   no longer beside the logo.
5. **Demo reset** — script only, see Phase 3. **External.**
6. **File upload root cause** — Android: `configChanges` on `MainActivity`;
   finance pager saveable (`financePage` + `initialPage` + sync effect);
   `pendingCsv`, expense `attachmentUri`, QRIS form fields/keyed by
   `settings.updatedAt`, `StoredFileActions` states, `showingSupportChat`
   all `rememberSaveable`. Web admin: scroll-spy ignores scroll while a
   picker is active + delayed guard release (mirrors customer apps).
   QRIS orphan objects are now discarded on publish failure; expense
   receipts use the shared 5 MiB validator + inferred extension +
   explicit `contentType`. **Build verified; live upload E2E = Manual.**
7. **Payment-method display management** — Admin can now delete the uploaded
   QRIS image (confirm dialog; clears `qris_image_url` and removes only
   `qris` from `enabled_methods`; bank/Midtrans untouched; storage object
   removal best-effort). Replace already existed (versioned upload).
   Customer duplicate payment card in Tagihan removed (Home display kept);
   deleted QRIS no longer renders. **Implemented; Manual verify pending.**
8. **Chat bubbles** — Web + Android: own messages blue (`#1677FF`, white
   text), counterpart dark surface (`#1C1C1C`) with `#292929` border,
   asymmetric 16px corners, sender label only on group change (web),
   Android support bubbles now render timestamps from `created_at`
   (AI/FAQ `ChatTurn` has no timestamp field — unchanged there).
9. **HM references** — visible placeholder `admin@hmmotor.com` removed;
   orphan green `public/favicon.svg`, unused `icons.svg`, dead
   `src/App.css` + `src/assets/*` deleted; stale Android web bundle
   removed locally. **Intentionally unchanged**: `com.hmmotor.app`
   package/deep-link, `hm-motor-kebumen` package name, `--hm-*` tokens,
   `hm_*` storage keys, vault secret names (internal contracts).
10. **Domain** — see Phase 3. A `_redirects` rewrite was tried and removed:
    it looped `308 /app -> /app` on Cloudflare Pages staging, while Pages
    clean URLs already serve `/app` and `/admin` natively (verified on
    staging: all routes HTTP 200 with correct titles).
11–12. **Invoice & financial PDFs** — `@page A4`; invoice logo already 54px
   (web + Android `InvoicePrinting`, unchanged size, correct aspect);
   booking shown as customer-facing code; overlapping ledger summary line
   removed. Finance print: logo brand row added, expense table
   header/body aligned (date, code, category, description, recipient,
   method, status, amount), summary extended with receivables/payables
   (same `get_financial_dashboard` RPC v2 numbers as the dashboard) and
   transaction count. Numbers come from existing dashboard logic only.
13. **Payment UI dedupe** — duplicate customer payment card and invoice
   summary line removed (above); flows otherwise preserved.
14. **Booking codes RJW-001…** — migration adds `booking_code` +
   `booking_code_seq` (atomic server default, backfill in `created_at`
   order, unique index), rewrites `search_booking` to accept both new
   `RJW-NNN` and historical `RJW-<year>-<hex16>` and return `booking_code`.
   Web/Android clients display `booking_code` (fallback internal id),
   resolve it after insert via `search_booking`, use it in WhatsApp
   confirmations. **Implemented; migration apply = External (staging first).**
15. **Payments** — notification idempotency guard added (paid never
   regresses except refund; refunded terminal; stale pending after
   failure ignored; still returns 200). Bank transfer remains the
   configurable `payment_settings` singleton (bank name/account/holder,
   instructions, enabled methods); VA only via Midtrans channels.
   Server key stays server-side only. **Implemented; sandbox E2E = External.**
16. **Supabase repair migration** `20261215120000_master_fix_…`:
    booking-code sequence/column, `search_booking` rewrite,
    `billing-attachments` re-restricted (5 MiB jpeg/png/pdf), UPDATE
    policies for `payment-proofs`/`billing-attachments`/`expense-receipts`,
    staff DELETE policy for `payment-qris`, auth guards inside the three
    AI-agent SECURITY DEFINERs (service_role JWT or super_admin; bodies
    otherwise byte-identical), system-prompt rebrand re-asserted.
    RLS remains enabled everywhere; nothing was disabled.
    **Implemented as migration file; apply + live verification = External.**
17. **Deployment** — `deploy-supabase.sh` now deploys all 6 functions.
    Web **staging deployed and verified**: branch deployment `staging` at
    https://staging.hm-motor-kebumen-app-3hh.pages.dev (`/`, `/app`,
    `/admin` all HTTP 200). Booking-code selects fall back gracefully
    before the migration is applied, so deploy order is safe. Production
    (`master`) was NOT touched. Android release signing remains external
    (add `signingConfigs` + keystore outside git when available); debug
    APKs of both flavors were built and copied to
    `Documents/MY/NEW-RAJAWALI-MOTOR-{CUSTOMER,ADMIN}-debug.apk`.
18. **Parity** — palette, taglines, logo animation, chat colors,
    booking-code display, and upload hardening applied to both Android
    flavors and both web apps.

Logo animation (all surfaces): shine now travels **left → right**
(web keyframes `-120% → 120%`; Android `bandX = sweep * …`), clipped to
the logo box (`overflow:hidden` + artwork mask on web, `clipToBounds()`
on Android), softer alpha. Original artwork untouched.

## Phase 5 — Verification evidence

- Web production build: **pass** (`npm run build` — tsc + vite, 2026-12-15;
  `dist/_redirects` emitted).
- Web lint: **no errors** (3 pre-existing `set-state-in-effect` warnings in
  chat components).
- Android: **BUILD SUCCESSFUL** — `:app:assembleCustomerDebug` +
  `:app:assembleAdminDebug` (offline, JDK 17, 8m33s).
- Staging (Cloudflare Pages preview branch): deployed and curl-verified
  200 on `/`, `/app`, `/admin` (correct page titles). Production untouched.
- Grep sweeps: `#1677FF` tokens present web+Android; decorative greens
  removed (remaining greens are WhatsApp/success semantics); shine
  keyframes left→right in both CSS files; `AUTOMOTIVE CARE` ×2,
  `OPERASIONAL BENGKEL` ×4; visible HM text in web source reduced to the
  internal OAuth scheme only.
- **Not verified live** (no credentials in this environment): Supabase
  migration apply, RLS/grant state, storage upload/download round-trips,
  Midtrans sandbox payment + webhook, dashboard-after-reset figures,
  staging/production URLs. Compilation is not being claimed as proof of
  any of those.

## Remaining external requirements (in order)

1. `SUPABASE_ACCESS_TOKEN` (+ DB password): apply migration to **staging**,
   run `supabase db advisors`, verify grants/policies/realtime, test
   customer + admin flows and every upload entry point.
2. Backup → review live counts → approve → run reset script → verify
   dashboard truly Rp0 with admin/service catalog intact.
3. Midtrans dashboard: server key (sandbox first), `MIDTRANS_IS_PRODUCTION`,
   webhook URL `…/functions/v1/payment-notification`, VA/BCA activation;
   enable `midtrans` in `payment_settings` only for the tested environment.
4. Choose final domain; then set `VITE_PUBLIC_SITE_URL`, Cloudflare custom
   domain, Supabase redirect URLs (incl. clean `/app`/`/admin`).
5. Android release keystore + `signingConfigs`; then production deploy of
   web (Cloudflare `master` branch) and signed APK/AAB.


## Deployment completion — executed 2026-12-15 (approved by user)

- Login: full-access CLI token obtained via browser approval flow on this
  machine (`supabase login`, verification-code flow); earlier scoped
  tokens pasted in chat lacked database permissions and were replaced.
- Live counts before reset: bookings 14, invoices 7, invoice payments 8,
  payment proofs 1, billing proposals 7, expenses 2, support messages 77;
  preserved: staff_roles 1, auth users 8, payment_settings 1.
- Backup: JSON exports of all public tables + auth/storage indexes in
  `~/backups/rajawali-pre-masterfix-data-20261215/` (outside git).
  `supabase db dump` was not usable (Docker unavailable on this host);
  schema is version-controlled in migrations.
- Migrations pushed to production project `lwwpxfygdirvsehetjqk`:
  `20261214094429` (rebrand), `20261214134346` (finance upgrade — required
  one data normalization first: expenses category `gaji karyawan` →
  `Gaji Karyawan` to satisfy the new check constraint during backfill),
  `20261215120000` (master fix). Verified: `booking_code` backfilled
  `RJW-001…`, `billing-attachments` = 5 MiB jpeg/png/pdf.
- Demo reset executed (`supabase/scripts/reset_demo_data.sql`): all
  operational/financial tables verified 0 rows; staff_roles, auth users,
  payment_settings untouched. Orphaned `payment-proofs` storage objects
  (4 files) deleted via Storage API; `payment-qris` (active config image)
  and `profile-avatars` retained.
- Edge Functions deployed: payment-create, payment-notification (with
  idempotency guard), ai-chat, ai-agent-config, staff-management,
  telegram-ops (`--no-verify-jwt`).
- Auth config pushed: `additional_redirect_urls` now includes clean
  `/app`/`/admin` and `newrajawalimotor.id` URLs for both `.id` domain and
  the current pages.dev host (site_url unchanged until DNS is live).
- Web production deployed to Cloudflare Pages `master` (canonical kept on
  pages.dev until the new domain resolves) and verified HTTP 200 on `/`,
  `/app`, `/admin` at https://rajawali-motor-app.pages.dev.
  Staging preview: https://staging.hm-motor-kebumen-app-3hh.pages.dev.
- Domain `newrajawalimotor.id`: not yet registered (no Cloudflare zone,
  DNS empty, no Pages custom domains). Remaining manual step: register the
  domain, then add the Pages custom domain + CNAME and switch
  `site_url`/`VITE_PUBLIC_SITE_URL`.
- Still external: Midtrans merchant activation + server key secrets
  (sandbox first), Android release signing keystore.

- Update after completion: user chose to stay on `*.pages.dev` permanently
  for now (no domain purchase). The `newrajawalimotor.id` redirect entries
  were removed from `supabase/config.toml` and the Auth config re-pushed;
  local `VITE_PUBLIC_SITE_URL` restored to the pages.dev URL. Production
  canonical/OG already pointed at pages.dev, so no redeploy was needed.

- Rename completion (user request "rajawalimotor semua, yang lama hapus"):
  Android package `com.hmmotor.*` → `com.rajawalimotor.*` (namespace,
  applicationIds, OAuth scheme, Kotlin package/directory, class/file names
  `Hm*` → `Rajawali*`, SharedPrefs key); web storage/history keys and CSS
  tokens `--hm-*` → `--rajawali-*`/`rajawalimotor-*`; Capacitor appId;
  `package.json` name → `rajawali-motor`. Verified: web build, Android
  assemble (both flavors) + unit tests pass. Migration
  `20261215130000_rajawali_identifier_rename.sql` applied (vault secrets
  renamed `hm_*` → `rajawali_*`, AI functions recreated; JSON contracts
  unchanged). New Cloudflare Pages project `rajawali-motor-app` is now
  production at https://rajawali-motor-app.pages.dev (all routes 200,
  canonical switched, Auth `site_url`/redirects re-pushed); the old
  `hm-motor-kebumen-app` project was deleted. Old HM-named APK/ZIP files
  in repo root, Documents and Documents/MY deleted; fresh debug APKs
  copied as `NEW-RAJAWALI-MOTOR-{CUSTOMER,ADMIN}-debug.apk`.
  Google sign-in was switched from Credential Manager (which would need a
  registered Android OAuth client for the new package + SHA-1) to the
  Supabase browser OAuth flow (`getOAuthUrl` + deep-link callback already
  registered in Auth config), so no Google Cloud Console client is needed;
  both APK flavors rebuild successfully with it. Historical migration files
  and git history retain the old identifiers by design.

- Final release step: a dedicated release keystore was generated locally
  (`android/app/rajawali-release.jks`, gitignored; password stored only in
  `~/backups/rajawali-keystore-password.txt`). `build.gradle` now signs
  release builds when `android/keystore.properties` (also gitignored)
  exists. Signed `assemble*Release` APKs and `bundle*Release` AABs for both
  flavors build successfully and pass `apksigner verify` (same signer);
  copies are in `Documents/MY/NEW-RAJAWALI-MOTOR-{CUSTOMER,ADMIN}-release.{apk,aab}`.
  The feature branch was merged to `main` and tagged `v1.0.0`.
