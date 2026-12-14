# HM MOTOR UI/UX Changelog

## Native Android implementation

### Shared foundation
- Added shared light/dark HM MOTOR semantic palette and Compose theme.
- Added shared status, empty, error, loading, skeleton, primary/secondary button, and money text components.
- Preserved customer and admin application IDs, Supabase contracts, and customer auth deep links.
- Added English/Indonesian app-language wrapper coverage for shared screens and dynamic UI labels.

### Lifecycle and forms
- Preserved customer booking, lookup, profile, and major form drafts across configuration changes.
- Preserved admin invoice, payment, expense, inventory, report, profile, chat, and rejection drafts.
- Prevented profile/avatar actions until the profile owner is ready.
- Disabled Android backup for native session hardening.

### Customer and admin layout
- Added keyboard-aware login containers and wide-layout constraints.
- Corrected the admin pager to fill the remaining dashboard height.
- Kept admin tab/navigation content inside horizontal and vertical scroll-safe containers.
- Added retry behavior to customer chat and admin data loading.
- Expanded customer booking to four steps: service, vehicle, schedule/contact, and a final review before submission.
- Added a review card for selected services, vehicle, date/time, contact, complaint, and signed-in account.
- Split the signed-in customer account into Profile, Payments, and Settings sections to avoid presenting account, billing, and preferences as one long mixed destination.
- Added booking contact validation for common 8-15 digit local/international phone formats before the customer advances to the review step.
- Disabled booking times already passed in the Asia/Jakarta timezone and revalidates the selected slot before continuing; the server remains the source of truth for concurrent availability.
- Split the signed-in customer account into Profile, Payments, and Settings sections to avoid presenting account, billing, and preferences as one long mixed destination.
- Added English translations for the booking review step and regression tests.
- Preserved customer/admin login email and customer sign-in mode across recreation while keeping passwords transient.
- Fixed the admin dashboard container nesting so the pager is measured in the dashboard column and consumes the remaining height rather than sizing beyond it.
- Switched customer navigation to a labeled navigation rail at window widths of 600 dp and above.
- Added admin booking queue filters for all, active, awaiting-confirmation, completed, and cancelled bookings.
- Added admin booking search by customer, phone, vehicle, service, and status; the waiting filter includes all statuses beginning with "Menunggu".
- Adapted admin booking cards to a compact stacked layout on phones and a two-column layout on wider windows.
- Added searchable admin inventory with a low-stock filter.
- Added admin payment-history search by invoice, reference, payment method, status, amount, and date, plus pending/paid filters.
- Added customer booking-history search across booking code, customer/contact, vehicle, service, status, and date, plus status filters for active, completed, and cancelled bookings.
- Added customer email password recovery and a validated new-password form after authentication deep-link handling.
- Added an admin booking list-detail layout for wide windows, preserving the compact actionable booking cards on phones.
- Disabled decorative infinite hero/status animations, entry transitions, and press/selection scaling when Android's animator duration scale is zero; essential color/progress state updates become immediate.
- Added full localized date and selected-state semantics to calendar day controls for screen readers.
- Removed duplicate HM MOTOR branding from the customer home hero and used distinct launcher labels for the customer and admin apps.
- Hid fixed navigation/header controls while the keyboard is open to preserve form space, limited customer data loading to session changes, and made transient background chat-refresh failures non-intrusive.
- Made document-provider permission persistence best-effort so an unsupported picker grant no longer blocks the selected file from being uploaded.
- Customer service cards now open a dedicated service detail screen (description, problems, symptoms, benefits, procedures) with `Booking layanan ini` preselection and a `Tanya admin` WhatsApp action. Back handling returns to the home tab, and the screen reuses the same catalog content as web.
- Added the service-detail strings to the English translation map and replaced hardcoded symptom/benefit tints with shared warning/success design tokens so both themes remain readable.

### Validation
- Both debug flavors compiled, passed unit-test tasks, passed lint, and assembled after the latest keyboard, file-picker, and refresh fixes. Lint reported zero errors (41/43 warnings and 8 hints per flavor).
- Both customer/admin release variants assembled successfully with the ARM64-host AAPT2 compatibility override. The release APKs were signed with the same local Android debug certificate as the previously shared APKs so they remain installable as updates.
- No production release signing configuration or keystore is present. These debug-key-signed APKs are suitable for device testing/distribution within the existing installation, but must be signed with the client's production key before publishing to Google Play.
- D8 still prints Kotlin metadata rewrite warnings while packaging.
- Device/emulator testing remains outstanding because the available Android `adb` executable is x86-64 and cannot run on this host.

*** Add File: docs/TEST_CHECKLIST.md
# HM MOTOR Manual Test Checklist

## Customer
- [ ] Sign up and sign in with email.
- [ ] Google sign-in success and cancellation.
- [ ] Complete each booking step and submit once.
- [ ] Rotate the device while booking and confirm draft restoration.
- [ ] Open booking status by code and by phone plus plate.
- [ ] Open and resend customer support conversation after network failure.
- [ ] Upload a payment proof and verify preview/progress/error states.
- [ ] Save profile text and avatar.
- [ ] Switch Indonesian/English and light/dark appearance.
- [ ] Verify login and payment forms with the keyboard open.

## Admin
- [ ] Sign in and verify staff role/access gate.
- [ ] Update booking status and refresh data.
- [ ] Create invoice and record payment.
- [ ] Verify/reject a payment proof.
- [ ] Create expense and inventory movement.
- [ ] Open and generate the AI support draft.
- [ ] Open staff management and AI settings as super admin.
- [ ] Upload QRIS and preview payment settings.
- [ ] Rotate and use the dashboard at 320 dp and tablet widths.
- [ ] Switch Indonesian/English and light/dark appearance.

## Accessibility and device
- [ ] 200% font scale.
- [ ] TalkBack focus order and control descriptions.
- [ ] Touch targets at least 48 dp.
- [ ] No clipped labels on narrow screens.
- [ ] Edge-to-edge status/navigation bar behavior.
- [ ] Reduced-motion behavior.

## Web customer portal and admin dashboard

### Shared service catalog and detail pages
- Added `src/lib/services.ts` as the single service catalog shared by the landing page and customer portal (IDs, titles, descriptions, problems, symptoms, benefits, procedures, illustration kind).
- Service cards on the landing page and portal now open a dedicated detail view instead of starting a booking immediately.
- Detail views include the description, problems addressed, common symptoms, benefits, procedures, and a "Booking layanan ini" action that preselects the service and keeps it selected through date/time selection.
- Duration and pricing are intentionally not displayed because the workshop has no published figures; the detail page states that the admin confirms both before work begins.
- Landing and portal detail views support browser back/forward and Escape/backdrop closing.
- Landing service cards and their detail hero now use a per-service icon from the shared catalog (engine, tune-up, oil, brakes, electrical, suspension) instead of one generic wrench illustration.

### Chat
- Added an authenticated customer-to-admin support conversation alongside the existing AI/FAQ assistant (`src/lib/support-chat.ts`, `src/CustomerSupportChat.tsx`).
- Added an admin support inbox (`src/AdminSupportChat.tsx`) with conversation list, newest-message ordering, unread/reply indicator, thread, and reply composer.
- Support threads poll for new messages while open so replies appear without reloading the page; the existing AI chat and WhatsApp fallback are unchanged.
- Chat bubbles use the required contrast: incoming messages on dark green with light text, outgoing messages on light green with dark text, with readable timestamps.
- The AI assistant thread keeps its content when switching between assistant and admin modes.

### Design tokens and uploads
- Consolidated the web palette on the HM MOTOR tokens (`#061D18`, `#143A30`, `#C5E1AD`, `#09251D`, `#F1F5EF`, `#A8B8AF`) in `index.css` and `mobile-app.css`, including light-theme overrides and the later `@media screen` token block that previously reverted to the legacy palette.
- Preserved and verified the file-picker history guard, draft persistence, preview, validation, and retry behavior for profile avatars and payment proofs.
- Added a working "Lupa password?" action to the customer portal login; the landing page already handles the recovery event and password update.

### Responsive customer portal
- Phone and tablet layouts keep the five-item bottom tab bar.
- From 1000 px the customer portal shows a labeled left navigation rail (Beranda, Booking, Riwayat, Chat, Akun) beside a wider scrollable content column; the service grid expands to three columns and the brand/language/theme/refresh bar spans the top.
- Deep links such as `#history` now select their tab before the last stored screen is restored, and browser back/forward still returns to the correct tab.

### Validation performed
- `npx tsc -b` passes.
- `npm run lint` passes.
- `npm run build` passes (Vite multi-entry: landing, customer portal, admin).
- Playwright chromium suites pass for landing service cards/detail/booking preselection, a full booking wizard (vehicle validation, calendar/time selection, selection preserved through and after those steps), browser back/forward overlay restore, customer tabs and active states, deep links, desktop rail vs. mobile/tablet bottom navigation with no horizontal overflow, chat quick prompts/replies/bubble colors, stable chat input, language switching, theme toggle, and admin login-gate translation. No console or page errors were recorded.
- Android Kotlin compilation passes for both flavors (`:app:compileCustomerDebugKotlin`, `:app:compileAdminDebugKotlin`) after aligning the Compose palette and Android resources with the same tokens and adding the native service detail screen.
- No production database, device, or live-browser verification was performed in this change; support chat polling uses the existing `support_conversations`/`support_messages` schema and RLS policies without schema changes.

### Billing proposals (customer and admin)
- Added customer billing-proposal support to the portal: proposals render with items, total, due date, payment method/instructions, QRIS image, attachments and proof; customers can accept/decline, confirm unpaid, and submit a JPG/PNG/PDF proof (max 5 MB) through `respond_to_billing_proposal`, `confirm_billing_proposal_unpaid` and `submit_billing_proposal_proof`.
- Added admin billing-proposal management: create proposals with an optional JPG/PNG/PDF attachment (`create_billing_proposal_with_attachments`), review pending proof (`review_billing_proposal_payment`), confirm paid/unpaid (`admin_set_billing_proposal_payment_status`) and issue the official invoice (`issue_invoice_from_billing_proposal`).
- Proposal proof objects follow the required `customerId/proposalId/uuid.ext` path in the `payment-proofs` bucket; admin attachments follow `adminId/uuid.ext` in `billing-attachments`. Failed RPCs after upload trigger best-effort object cleanup.
- Proposal reads use focus/visibility refresh plus a 15-second poll while the tab is visible, because `billing_proposals` is not in the `supabase_realtime` publication. This keeps customer and admin views in sync without a schema change.
- Live backend writes for these proposal flows remain unverified in this environment; type-check, lint and production build pass.

## Contrast, polling, and go-live follow-up (2026-12-13)

- Fixed light-theme landing service cards (dark text on unconditional Evergreen/Abyss surfaces) with explicit light surfaces, and gave payment errors a real danger token (`--hm-danger`: `#FF9A8B` dark / `#B3261E` light) instead of the repurposed pale `--red`.
- Android: light brand foreground is now Evergreen and dark `PaleRed` surfaces are Evergreen, restoring readable text/icons/chat bubbles in both themes; busy spinners use the theme primary so they stay visible on disabled buttons; hardcoded error/notice/pill colours now use shared status tokens; service detail is keyed by stable service id and Home/detail scroll survives rotation/back.
- Support chat (web): polling no longer resets on parent re-renders, pauses in hidden tabs, sequences responses so stale polls cannot overwrite newer threads or just-sent messages, and only auto-scrolls when the reader is near the bottom.
- History guards: post-file-picker grace is 2.5s (was 10s of swallowed Back presses); `?layanan=` values are de-duplicated and not re-applied after consumption; `#history`-style hash deep links now work in an already-mounted tab via `hashchange`.
- Removed dead `billing_proposals` realtime bindings (table is not in the realtime publication); the 15s visible-tab poll remains the proposal refresh mechanism.
- Added missing EN localization keys (refresh labels, admin note, proposal placeholders/aria-label, proof-draft errors, dynamic proposal-sent notice) and the Android `Segarkan data` entry; calendar/refresh content descriptions are localized.
- Landing service-detail dialog traps Tab, takes initial focus, and returns focus on close; admin sections share scroll-margin.
- Android: home scroll state is hoisted to the root composable so returning from a service detail (or switching tabs) restores the previous scroll position instead of resetting to the hero card; `rememberSaveable` inside `HomeScreen` only survives activity recreation, not branch exit/re-entry.
- Android home service cards now show minimalist monochrome looping illustrations drawn with Compose Canvas on the card surface (three-revolution piston cross-section with firing glow, corrected semicircular RPM gauge sweeping 0,8–6,2 ×1000 rpm, oil bottle with accelerating droplet particles and landing ripples, two-piece brake disc that slows under the caliper with sparks, plug/socket/bulb connection cycle, and a side-profile car whose wheel rolls over a travelling speed bump while the strut coil compresses). No yellow accent and no dark stage background; animations draw a static frame under reduced-motion or backgrounded-lifecycle conditions and stop when cards leave the composition.
- Android `versionName` finalized at `1.2` / `versionCode 3` for this release (previous APKs were `1.1` / `2`, before that `1.0` / `1`).
- Validation: `npm run lint`, `npx tsc -b`, `npm run build`, Android unit tests + lint (both flavors, debug) and release assembly (both flavors) pass. Web deployed to Cloudflare Pages production (`master` branch deployment; `/`, `/app`, `/admin` HTTP 200 with asset hashes matching `dist`). Release APKs (debug-certificate signed, unchanged signer) are in the project root as `HM-MOTOR-CUSTOMER-release.apk` and `HM-MOTOR-ADMIN-release.apk`. Physical-device runtime and live authenticated backend writes remain unverified.

## NEW RAJAWALI MOTOR rebranding (2026-12-14, in progress on `rebranding-rajawali`)

- Full visual identity change to pure black (#000000) × racing red (#E00027) via the existing design-token systems on Android and Web (light variants derived for contrast); supplied Rajawali logo used unmodified, with a mechanically derived white-wordmark variant for dark surfaces. Launcher/splash/favicon use the eagle-head mark cropped proportionally from the supplied logo.
- All visible HM MOTOR branding replaced (app labels, headers, login, splash, invoice/receipt printing, WhatsApp templates, AI/Telegram prompts, web titles/meta). Internal package IDs, database identifiers, and auth contracts unchanged.
- Service catalog extended from 6 to 9 entries with preserved IDs plus new `ac-service` (Servis AC Mobil), `car-modification`, and `body-repainting`, with matching Android entries and EN translations; no invented prices/durations.
- Official contact integration: WhatsApp 0812-1342-9736 (6281213429736), Jl. Kusuma No. 79, sebelah Jadi Baru, Kebumen, and Google Maps coordinates -7.665361,109.661494 across landing, customer portal, Android, and FAQ bots.
- Backend: new migration switches booking codes and invoice numbers from HM- to RJW-, updates the seeded CS number default and AI system prompt. Cutover data reset (total, including accounts, no backup per owner decision) is prepared in docs/REBRAND_CUTOVER.md and runs only after rebranded builds are live and separately confirmed.
