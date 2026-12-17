# Rajawali Motor — iOS (SwiftUI)

Native iOS counterparts of the Android apps, sharing the same Supabase
backend. Two targets from one XcodeGen spec (`project.yml`):

| Target | Bundle ID | Mirrors |
| --- | --- | --- |
| `RajawaliMotorCustomer` | `com.rajawalimotor.app` | Android `customer` flavor |
| `RajawaliMotorAdmin` | `com.rajawalimotor.admin` | Android `admin` flavor |

The Android app is untouched by this work.

## Status — read this first

- **This code has never been compiled.** It was authored on a Linux
  machine (iOS builds require macOS + Xcode). The first build on a Mac
  or a macOS CI runner WILL surface compile errors; budget a fix-up
  pass. Treat the first green build as the real starting line.
- **No Mac required to compile-check:** `.github/workflows/build-ios.yml`
  (manual dispatch) builds both targets unsigned on a `macos-15`
  runner. Note: GitHub Actions currently cannot run at all while the
  account billing lock is in place — clear that first, then dispatch.
- **Distribution needs an Apple Developer Program membership**
  (~US$99/year) for signing, TestFlight, and App Store. The free
  Personal Team can install on your own devices for 7 days at a time.
- No code in this folder touches production data until it is built,
  signed, and installed — the live Android/web apps are unaffected.

## Build walkthrough (Mac)

1. Install dependencies: Xcode (App Store) and XcodeGen
   (`brew install xcodegen`).
2. Generate the project (the `.xcodeproj` is generated, gitignored):

   ```bash
   cd ios && xcodegen generate && open RajawaliMotor.xcodeproj
   ```

   Swift packages (supabase-swift, GoogleSignIn-iOS) resolve from the
   URLs in `project.yml` on first open.
3. Fill `Shared/Models.swift` → `AppConfig` with the same public values
   as the web/Android builds (from the project `.env.local`):
   `VITE_SUPABASE_URL`, `VITE_SUPABASE_PUBLISHABLE_KEY`,
   `GOOGLE_WEB_CLIENT_ID`. The publishable key and web client ID are
   public identifiers (the Android app ships them in BuildConfig);
   never put the `service_role` key or any client secret here.
4. Pick scheme `RajawaliMotorCustomer` (or `...Admin`), select a
   simulator, Run. For a physical device, set your Team under Signing
   & Capabilities for the target.
5. Google Sign-In (native, ID-token → Supabase, same model as Android):
   - `GIDSignIn` is configured at runtime from `AppConfig.googleWebClientID`.
   - Still TODO before Google works on a device: create an **iOS OAuth
     client** in Google Cloud (bundle IDs above), add
     `GoogleService-Info.plist` to both targets, and add the
     reversed-client-ID URL scheme to each target's Info.plist
     (XcodeGen: `CFBundleURLTypes` in `project.yml`).
   - In Supabase Auth, the Google provider must accept the iOS client
     (web + Android clients are already registered).
6. Push notifications are NOT wired yet (Phase 2): iOS needs an APNs
   key/cert in Firebase (`device_tokens` rows already exist from
   Android), the Push capability/entitlement, and registration code
   mirroring `PushNotifications.kt`.

## What is implemented (Phase 1)

Shared: design system (Android dark palette), models, SupabaseService
(auth email/password + Google ID token, bookings CRUD subset,
`search_booking` RPC), SessionStore.

Customer:
- Beranda (hero, quick actions, service preview)
- Layanan (9-service catalog, search, detail)
- Booking (guest or signed-in; multi-service, vehicle, date, slot;
  server booking code shown on success; slot-conflict handling is
  server-side via the `unique(date, time)` constraint)
- Riwayat (signed-in list via `customer_id`; guest lookup via RPC)
- Akun (email/password sign-in & sign-up, Google, sign-out)

Admin:
- Staff sign-in gate (email/password + Google) and section menu.
  Operational screens are stubs by design (see roadmap).

## Roadmap to Android parity

Phase 2 — Customer completion:
- [ ] Invoice list/detail + payment status (model already in `Models.swift`)
- [ ] Billing proposals: approve/reject, upload payment proof
      (PhotosUI/camera → `payment-proofs` bucket; Info.plist usage
      strings are already declared)
- [ ] Midtrans checkout (ASWebAuthenticationSession to Snap URL)
- [ ] Support chat (FAQ bot local + direct chat via `support_*` tables)
- [ ] Profile/vehicles editing, avatar upload, password reset
- [ ] Account deletion via the `account-deletion` Edge Function
- [ ] Push notifications (APNs ↔ `device_tokens`, `push-send`)
- [ ] Realtime booking-status updates; dark/light + ID/EN language
      settings persisted per device (match Android behavior)

Phase 3 — Admin completion:
- [ ] Bookings board + search + status updates
- [ ] Proposals/invoices issue flow incl. attachments and manual
      payment status, void with audit trail
- [ ] Payment-proof review (open via signed URLs)
- [ ] Catalog, suppliers, stock movements, financial dashboard
- [ ] Support chat inbox; payment methods & CS-number settings
- [ ] Staff directory (super_admin only)

Phase 4 — Release:
- [ ] Signing (Developer ID / App Store), TestFlight for both apps
- [ ] App icons/splash from `public/logo` + Android launcher assets
- [ ] Privacy nutrition labels (Data Safety equivalent), review notes

## Notes / known risks

- `supabase-swift` and `GoogleSignIn-iOS` APIs were used from memory
  of the 2.x / 7.x surfaces; the first Mac build is the verification
  step. Expect small fixes (auth listener signatures, sign-in
  credential initializer, Google SDK completion API).
- Booking insert sends a client-generated UUID as `id` and resolves
  the human `booking_code` via `search_booking`, exactly like web.
- RLS is the security boundary (unchanged): anon insert for bookings,
  owner-scoped reads, staff-only writes, private storage buckets.
