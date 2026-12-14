# HM MOTOR Android UI/UX and Bug Audit

**Audit date:** 2026-12-06
**Scope:** Android native source (`customer` and `admin` product flavors), web customer/admin applications, Android/web build configuration, and the Supabase calls/policies directly used by those clients. This document records source-level findings and implementation/validation status; it does not claim production database or device verification.

## 1. Architecture and screen map

### Entry point and shared code

- `android/app/src/main/java/com/hmmotor/app/MainActivity.kt` is the single Activity entry point. It dispatches to `HmMotorNativeApp` or `HmMotorAdminApp` using `BuildConfig.APP_KIND`.
- `android/app/build.gradle` defines `customer` (`com.hmmotor.app`) and `admin` (`com.hmmotor.admin`) product flavors over one shared Kotlin source set. Customer-only auth callback intent filtering is in `src/customer/AndroidManifest.xml`; no application IDs or callback contracts should change during the redesign.
- The source uses Jetpack Compose and Material 3. Shared behavior is in the `com.hmmotor.app` package rather than a separate design-system module. There are no ViewModel classes in the reviewed source; screen and request state is primarily held in composables.

### Customer navigation and screens

`HmMotorNativeApp.kt` owns authentication-session observation, theme/language preferences, the selected tab, booking state, customer data, and screen navigation.

| Screen / flow | Implementation | Current behavior |
|---|---|---|
| Home | `HmMotorNativeApp.kt:1080` | Welcome header, illustrated hero, service shortcuts, workshop information and navigation to booking/history/contact. |
| Booking | `HmMotorNativeApp.kt:1496` | Three steps: services, vehicle details, then date/time/contact; validates required fields, submits a booking, and shows its code. Calendar is `HmMotorCalendarDialog.kt`. |
| History / status lookup | `HmMotorNativeApp.kt:1999` | Looks up a booking by code or signed-in customer contact and lists signed-in booking history. |
| Chat | `HmMotorNativeApp.kt:1845`; live support in `SupportChat.kt:127` | FAQ/AI chat, quick questions and a separate authenticated customer-to-admin conversation. |
| Account | `HmMotorNativeApp.kt:2140` | Sign-in/sign-up, Google sign-in, profile/avatar, theme/language, booking history shortcut, proposals, invoices, payment methods and proof submission. |

Navigation uses a five-item bottom bar (`HmMotorNativeApp.kt:493`). The profile, account billing, and payment flows are sections of one long account list rather than separate destinations.

### Admin navigation and screens

`HmMotorAdminApp.kt:95` owns session and role checks, admin data, form/action state, and dashboard state.

| Screen / flow | Implementation | Current behavior |
|---|---|---|
| Sign-in and access gate | `HmMotorAdminApp.kt:95-300`, `:778`, `:3629` | Email/password sign-in, staff-role verification, and a restricted-access state for accounts without a staff role. |
| Booking operations | `HmMotorAdminApp.kt:840` and dashboard pager | Booking list, status actions and three summary counts. |
| Customer inbox | `SupportChat.kt:284` | Conversation list, unread/reply-needed indicator, AI-generated editable draft and manual reply. |
| Finance | `HmMotorAdminApp.kt:840` and nested finance pager | Daily report/PDF, billing proposals, invoice creation and proof verification, payment history, expenses, and payment settings. |
| Inventory | `HmMotorAdminApp.kt:840` | Supplier/item/movement forms, stock list, low-stock count and recent stock movements. |
| Staff management | `AdminStaffManagementCard` at `HmMotorAdminApp.kt:1933` | Staff invite flow, shown to `super_admin`. |
| AI and Telegram | `AdminAiAgentPanel` at `HmMotorAdminApp.kt:2257` | AI settings, provider test, secrets configuration, Telegram bindings and webhook setup; shown to `super_admin`. |
| Profile/preferences | `AdminProfileDialog` at `HmMotorAdminApp.kt:2186` | Staff avatar/name, language and theme settings. |

The outer admin navigation is a horizontally swiped pager with horizontally scrollable tab buttons. Finance has a second five-page pager. There is no separate tablet list/detail layout in the reviewed source.

### State, models, and data access

- Customer and invoice/booking models plus customer operations are in `CustomerData.kt`. Important operations include booking create/list/status lookup, invoice/proposal/payment/proof reads and writes, payment checkout, AI chat, and storage uploads.
- Admin models and operations are in `AdminData.kt`: staff roles/invites, bookings, invoices, proofs, proposals, daily reports, payments, expenses, suppliers, inventory, AI settings and Telegram webhook calls.
- Profile reads/writes/avatar storage are in `ProfileData.kt`; Google Credential Manager and Supabase ID-token exchange are in `GoogleSignIn.kt`.
- Support chat models and PostgREST operations are in `SupportChat.kt`; FAQ responses are in `FaqBot.kt`; invoice/report printing is in `InvoicePrinting.kt`.
- `SupabaseBackend.kt` is the shared Supabase client, installing Auth (PKCE), Postgrest, Functions and Storage. Android receives the Supabase URL and publishable key through generated `BuildConfig` values sourced from local environment configuration.
- The client uses PostgREST tables including `bookings`, `customer_profiles`, `staff_profiles`, `staff_roles`, `invoices`, `invoice_items`, `invoice_payments`, `payment_proofs`, `billing_proposals`, `payment_settings`, `support_conversations`, `support_messages`, `expenses`, `suppliers`, `inventory_items`, and `inventory_movements`. It also calls RPCs and Edge Functions for status lookup, payment, finance/stock actions, staff management, AI, and Telegram.
- Database migrations include RLS for the affected data. Examples reviewed include the customer/staff role and profile policies, proof ownership/finance policies, billing proposal policies, and support conversation/message policies. The client-side role gate is UX, not the authorization boundary; server RLS/function checks must remain authoritative.

## 2. Findings

No confirmed critical data-loss or authorization bypass was established by this source-only pass. Items below are actionable defects, maintainability risks, or hardening gaps; device-level behavior and deployed database policy state have not been independently exercised.

| # | Severity | Location | Symptom / evidence | Likely cause | Recommended action |
|---|---|---|---|---|---|
| 1 | Medium | `android/app/src/main/java/com/hmmotor/app/SupportChat.kt:34,127-458`; `HmMotorCalendarDialog.kt:27,53-180`; `UiLanguage.kt:426-491` | English mode could show Indonesian text in live chat/calendar. The components imported Material 3 `Text` directly and bypassed the translating wrapper. | Localization is a hand-maintained string-to-string map rather than enforced Android string resources. | Phase 1 routes chat/calendar text through the wrapper, adds missing translations, and derives calendar weekday labels from the selected locale. Dynamic text coverage and a full screen-by-screen locale review remain. |
| 2 | Medium | `android/app/src/main/java/com/hmmotor/app/HmMotorNativeApp.kt:288,1496-1778`; `supabase/migrations/20261121153000_create_bookings.sql:16`; `CustomerData.kt:516-520` | All time choices are enabled without checking current availability. The database's unique `(date, time)` constraint rejects a conflict only after final submit, so a customer can fill the whole form before discovering a slot is occupied. | UI uses a fixed slot list; availability is not loaded before selection. | First confirm whether a supported availability endpoint/query already exists. If not, propose a compatible backend contract separately; show unavailable slots before submit and retain server-side conflict handling. |
| 3 | Medium | `android/app/src/main/java/com/hmmotor/app/HmMotorNativeApp.kt:327-362`; `HmMotorAdminApp.kt:95-150`; multiple admin forms | At audit time, most root customer and admin state used `remember`; rotation/process recreation could discard in-progress work. | State ownership is concentrated in large composables and is not consistently saveable. | Phase 1 now saves the customer booking wizard, booking lookup inputs, customer/staff profile drafts, admin invoice/payment/expense/inventory forms, report dates, support draft/selection, and proof rejection note. Other operational forms and device-level restoration tests remain. |
| 4 | Medium | `android/app/src/main/java/com/hmmotor/app/CustomerData.kt:281-292`; `AdminData.kt:174-209,446-463` | Several reads fetch whole tables and decode/sort on the device; admin refresh loads many collections, with no pagination in these methods. Customer invoice child collections also use unfiltered `select()` and rely on RLS for row scoping. | Fetch APIs have no explicit paging/order/limit in the client. | Preserve RLS and add server-side pagination/filters for growing operational lists; verify customer child-table policies with tests before changing client filters. |
| 5 | Medium | `android/app/src/main/java/com/hmmotor/app/HmMotorAdminApp.kt:151-177`; `HmMotorNativeApp.kt:377-430,740-800` | Initial admin/customer refreshes perform multiple network reads sequentially. This increases time-to-content as network latency and data volume grow. Loading status is surfaced, but the requests are serial. | Each collection is loaded one after another in the composable callback/effect. | Measure current request timings, then parallelize only independent reads and retain explicit per-section errors/loading so partial failures remain understandable. |
| 6 | Medium | `android/app/src/main/java/com/hmmotor/app/SupportChat.kt:127-175,220-242` | Initial customer support conversation loading previously had no retry action. | The initial fetch had no retry trigger. | Phase 1 adds a retry action that re-runs conversation loading. Device-level failure/recovery testing remains. |
| 7 | Medium | `android/app/src/main/AndroidManifest.xml:5`; `android/app/build.gradle:60-66` | At audit time, app backup was enabled without reviewed exclusions. Release builds also have `minifyEnabled false`. These were hardening gaps, not evidence that a secret was exposed or that release was debuggable. | Backup and release shrinking rules had not been tailored for the app's stored session/data and release needs. | Backup was disabled in the shared manifest after security review. Evaluate R8 with keep rules and release tests before enabling shrinking. Release `debuggable` is not explicitly enabled in the manifest/build type. |
| 8 | Low | `android/app/src/main/java/com/hmmotor/app/HmMotorNativeApp.kt:193-197,493,1121`; `HmMotorAdminApp.kt:840-1100` | Typography only registers regular/bold DM Sans and bold Manrope; the customer home hero uses a fixed 330dp height; navigation/layout is phone-oriented. No dynamic-color, reduced-motion, adaptive window-size, navigation-rail, or shared-element implementation was found in the reviewed Kotlin source. | Visual system and layout are implemented locally in the two large UI files without responsive tokens or system-motion adaptation. | Add semantic design tokens and intermediate font weights; validate 320dp, large font scale, tablet, contrast, TalkBack, RTL and reduced-motion behavior before claiming support. |
| 9 | Low | `android/app/src/test/java/com/hmmotor/app/FaqBotTest.kt`; `android/app/build.gradle:121-123` | The only project-specific JVM test found covers FAQ responses. No tests were found for booking validation, payment/invoice calculations, data mapping, localization completeness, or lifecycle restoration. `detekt` and `ktlint` Gradle plugins/tasks are not configured. | Test/static-analysis coverage is narrow and tooling has not been configured. | Add a small set of business-rule and regression tests alongside each approved phase; do not add tooling without agreeing on the project convention. |

### Security and release notes

- Customer list queries for invoice items, payments, proofs, and support messages must continue to be restricted by database RLS; a client-side `select()` is not an authorization control. The migrations reviewed contain customer/staff-specific policies for these areas, but live policy state was not queried in this audit.
- Admin role checks in Compose must not replace the staff-role checks in RLS and Edge Functions.
- The base manifest now sets `android:allowBackup="false"` to avoid restoring persisted authentication state through standard Android backup.
- The release build is not marked debuggable in the reviewed manifest/build type. `minifyEnabled false` means R8 shrinking/obfuscation is not active; this is a release-hardening/performance item, not by itself a demonstrated vulnerability.
- No biometric implementation or `USE_BIOMETRIC` permission was found in the reviewed Android source/configuration. Google sign-in is implemented through Credential Manager.

## 3. UX review by screen

| Area | Current strengths | Gaps to address in later phases |
|---|---|---|
| Customer home | Clear branded hero, primary booking CTA, service shortcuts, and scrollable content. | Customer navigation now changes to a labeled rail at 600 dp and above. Hero/font-scale fit and home loading/refresh states still need device review; the home is not yet a booking-progress dashboard. |
| Customer booking | Four-step wizard with a final summary/review, required-field checks, WhatsApp format validation, keyboard padding, bounded calendar, disabled past times for today, submission feedback and booking code. | Live availability is not exposed by the existing public API; booking conflicts remain authoritative at submit and retain server-side uniqueness protection. |
| History/status | Provides lookup and history empty states, refresh for signed-in bookings, customer booking cards, search across booking/customer/vehicle/service/status/date, and status filters for active/completed/cancelled. | No month grouping or detailed timeline view. Verify long lists and status/error states at accessibility font sizes. |
| Customer chat | FAQ suggestions, AI fallback and a separate authenticated support inbox, with retry for conversation loading. | No explicit offline state or typing/read indicators; dynamic localization coverage still needs review. |
| Customer account/payments | Separate Profile, Payments, and Settings sections; profile editing, avatar, language/theme controls, invoice/proposal cards, payment and proof flows, and email password recovery with a validated password-update form. | No biometric sign-in was found. Verify empty/loading/error/success states for every payment and profile transition. |
| Admin booking | Operational list, status controls, summary counts, manual refresh, local status filters, search by customer/vehicle/service/status, wider booking cards, and a selectable list-detail pane at wide window sizes. | No calendar/list toggle, bulk action, or swipe workflow. Verify the tablet pane and status controls on device. |
| Admin finance | Daily report/PDF, proposal/invoice/payment/proof workflows, expenses and payment configuration are present. Payment history now supports search by invoice/reference/method/status/amount/date and filters pending/paid transactions. | Several workflows are nested in a second pager; history lists are still client-loaded and one payment list is capped at 20 visible rows. Verify errors and loading for every subsection. |
| Admin inventory | Stock threshold summary, supplier/item/movement forms, recent movement list, search across item/SKU/category/unit/supplier, and low-stock-only filter. | No visible inline quick `+/-` adjustment. Lists/forms need narrow-screen and large-font validation. |
| Admin chat | Reply-needed indicator and AI drafts that are reviewed before sending. | No visible typing/read state or quick-reply set. Verify polling, keyboard visibility and retry behavior on real devices. |
| Admin staff/settings | Super-admin staff management, AI settings and Telegram configuration; profile/theme/language dialog. | Super-admin-only controls are enforced in UI and must remain protected server-side. Validate dialog/accessibility and dynamic error localization. |
| Calendar dialog | Locale-aware month title, weekday abbreviations, bounds, disabled out-of-range days, and full-date/selected semantics for assistive technology. | Verify focus order and localized screen-reader output on a device. |

### Loading, empty, error, and success states

Some screens already provide explicit loading indicators, empty cards, errors, and success notices. Phase 1 now shares empty/error/loading/status components across both flavors, adds a retry action to admin data errors and customer support conversation loading, and keeps the original state-specific messages. This source/build work does not replace device-level testing of individual form and network failure flows.

## 4. Validation performed

| Check | Result |
|---|---|
| Source/configuration review | Completed for Android flavors, shared Compose screens, data access, build configuration, and relevant migration policies. |
| `./gradlew lint detekt ktlintCheck test` | Failed before running tests because Gradle reports `Task 'detekt' not found`. The task list shows the unit-test tasks; detekt/ktlint are not configured. |
| Customer/admin debug lint | Latest `:app:lintCustomerDebug` and `:app:lintAdminDebug` passed with zero errors after the keyboard, picker, and refresh fixes. Lint reports 41 customer warnings/8 hints and 43 admin warnings/8 hints. |
| Android build environment | The host is ARM64 while the default Android AAPT2 executable is x86-64. A compatible AAPT2 wrapper is available at `/tmp/hm-motor-aapt2/aapt2`. |
| Kotlin compilation | Customer/admin debug compilation passed after the current fixes. Both customer/admin release variants also compiled and assembled successfully using the ARM64-host AAPT2 compatibility override. |
| Unit tests | Passed for `:app:testCustomerDebugUnitTest` and `:app:testAdminDebugUnitTest` with the AAPT2 override, including customer booking-history filters/search, admin payment-history filters/search, password reset validation, and localization. |
| APK packaging | Customer/admin debug and release APKs were rebuilt. Release APKs use the same local Android debug certificate as the previously shared files to preserve update compatibility. No production signing configuration/keystore is provided, so these are not Google Play production artifacts. D8 emits Kotlin metadata rewrite warnings. |
| `git diff --check` | The workspace-wide check reports trailing whitespace in `android/build.gradle` and CRLF lines in `android/gradlew.bat`; these unrelated files were not changed during this follow-up. |
| Device/emulator validation | Not performed. The discovered `adb` executable is x86-64 and cannot execute on this ARM64 host; no emulator binary is installed. No runtime interaction, screen-size, rotation, TalkBack, font-scale, reduced-motion, or visual contrast testing is claimed. |

## 5. Proposed phased plan

1. **Phase 1 — Design-system foundation:** Extract semantic brand tokens, typography weights, spacing/shapes and shared UI states/components. Preserve existing brand colors and both flavor IDs. Complete localization coverage as part of this foundation.
2. **Phase 2 — Customer UX:** Improve the booking review/availability experience, account/payment information architecture, retry/error states, and accessibility while preserving existing API contracts.
3. **Phase 3 — Admin UX:** Improve operational navigation, booking triage, finance and inventory density, and tablet layouts without changing business rules or backend contracts.
4. **Phase 4 — Motion and interaction:** Add restrained Compose-native transitions and reduced-motion handling; keep essential interactions usable without animation.
5. **Phase 5 — Bug fixes and verification:** Address approved audit items, add focused regression tests, verify auth/lifecycle/upload/payment flows, and run both flavors' debug/release builds plus supported static analysis.

**Implementation status:** Phase 0 review is complete. Phase 1 shared foundation is implemented: semantic light/dark palettes, reusable state components, localization wrapper, saveable customer/admin forms, retry states, wide-layout constraints and Android backup hardening are present. Phase 2 includes the booking review step, customer navigation rail at 600 dp and above, accessible calendar semantics, Profile/Payments/Settings account sections, email password recovery, phone format checks, prevention of choosing elapsed service times, and customer booking-history search/status filters. Live slot availability is not exposed by the existing customer API; preserving the existing backend contract means server-side uniqueness remains authoritative at submit. Phase 3 includes booking status filters/search, adaptive wide booking cards, inventory search/low-stock filters, payment-history search/status filters, and a wide-window booking list-detail pane. Phase 4 disables decorative infinite customer animations, entry transitions, and press/selection scaling when Android's animator duration scale is zero; state/color/progress updates remain immediate. Recent fixes hide navigation while the keyboard is open, stop repeated customer data reloads on tab changes, make picker permission persistence best-effort, and suppress transient errors from background chat polling. Both debug and release flavors compile; customer/admin unit tests and lint pass, and current customer/admin release APKs were rebuilt. The APKs use the local debug certificate, not a production signing key. Device/emulator, full accessibility and end-to-end checks remain outstanding; the installed adb executable is incompatible with this ARM64 host. Live slot availability remains a separate backend task.

## 6. Cross-platform follow-up (2026-12-06)

- Customer payment-proof drafts restored from IndexedDB were held in React state while the native file input remained empty; its `required` constraint could block submission. Submission now validates the restored state directly. The admin payment form's duplicated `paymentReceipt` input was removed.
- Customer avatar changes now show a local preview and require an explicit save in both web and native Android. Avatar removal first clears the profile reference, then removes the private Storage object; cleanup errors are surfaced. A production account was not available to exercise these Storage operations.
- React console warnings about missing keys were reproduced in the admin browser smoke test. `localizeUiNode` now maps child arrays through `React.Children.map`; a fresh admin-page smoke test showed no such warnings.
- The public site contained clearly labeled sample testimonials with fabricated quotes. That sample section was removed instead of presenting invented customer reviews.
- Telegram operational approvals now retain the displayed preview and completion audit data. If a target record changes after approval is shown, execution is cancelled and the operator is asked to review the updated details.
- Native Android uses Compose from `MainActivity`; the app theme inherits `NoActionBar`, disables the window title, and preserves Android status/navigation bars. No web-app manifest was found in the customer web assets, and the customer page title is not rendered as an in-app header. A local browser smoke test showed the intended single HM MOTOR UI.
- Cloudflare Pages `https://hm-motor-kebumen-app-3hh.pages.dev` returned HTTP 200 for `/`, `/app`, and `/admin`. The canonical production domain is `hm-motor-kebumen-app-3hh.pages.dev`.
- `npm run lint` and `npm run build` pass. Android customer/admin debug and release builds and customer/admin debug unit-test tasks pass using the ARM64-compatible AAPT2 wrapper. FAQ/WhatsApp tests pass under Node's TypeScript stripping; all four Telegram action tests pass under Deno, and the Telegram Edge Function passes `deno check`. Database pgTAP tests could not run because Docker and `psql` are unavailable; no Supabase access token is configured, so tests were not run against production.
- Device/emulator testing remains unavailable: this host is `aarch64`, while its installed `adb` executable is x86-64. No live Supabase account was used to verify uploads, payment settings, RLS or AI agent configuration.

## 7. Master recovery follow-up (2026-12-06)

### Implemented and verified

- Web customer and admin applications now expose an explicit refresh action.
- Web admin now exposes archive and restore actions backed by the existing `archive_completed_history` and `restore_archived_history` RPCs.
- Customer public avatar flow now distinguishes preview from persistence: users select an avatar, preview it locally, and only save it explicitly with the profile.
- Public customer avatar removal is implemented and clears the database reference before removing the private Storage object.
- Verified customer payment proofs are not duplicated in the customer proof section after the corresponding paid payment row already represents the transaction.
- QRIS URLs saved from the admin settings flow are persisted without temporary cache-buster query strings.
- Native Android customer/admin debug unit tests and both debug APK assembly passed with the ARM64-compatible AAPT2 override.
- Native Android customer/admin release variants assembled successfully.
- `npm run lint` passed.
- `npm run build` passed.
- `deno check` for `telegram-ops/index.ts` passed.
- All 4 Telegram operation parser tests passed.
- The linked Supabase project migration history exactly matches all local migration filenames.
- The updated `telegram-ops` Edge Function was deployed to the linked production project and is active.
- Final browser smoke test loaded the current customer and admin production preview pages, and booking/profile interactions opened correctly.

### Production/security findings

- Linked Supabase advisors reported SECURITY DEFINER functions that are callable by `anon` or `authenticated`; several functions intentionally enforce role checks inside the function body. These findings require follow-up code review before changing grants because revoking too broadly could break customer/admin workflows.
- Linked database dry-run could not connect because `SUPABASE_DB_PASSWORD` was not configured for the temp CLI login role. No migrations were pending; this is a verification blocker, not evidence of a migration failure.
- No live account credentials were used for upload/payment/profile writes in the production database.
- No physical Android device or emulator was available for runtime interaction testing.
- Cloudflare Pages credentials and Wrangler account authentication were unavailable, so the latest web build was not published to Cloudflare from this session.

## 8. Master prompt phases 5-13 follow-through (2026-12-06)

### Phase 5 — Profile synchronization

- IMPLEMENTED, NOT FULLY VERIFIED: Customer and staff profile flows now keep avatar selection as a local preview until the profile is saved.
- IMPLEMENTED, NOT FULLY VERIFIED: Avatar removal clears the profile database reference and attempts private Storage cleanup.
- BLOCKED: Live production profile writes require an authenticated customer/admin account and were not performed without credentials.

### Phase 6 — QRIS

- IMPLEMENTED, NOT FULLY VERIFIED: Admin upload uses the `payment-qris/qris/current` private/public bucket configuration, replacement/upsert and explicit settings persistence.
- IMPLEMENTED, NOT FULLY VERIFIED: QRIS database URL is stored as the base public URL rather than a temporary cache-buster query.
- BLOCKED: Live replacement and customer refresh require an authenticated admin and production account.

### Phase 7 — Transaction display

- FIXED & VERIFIED from source/build review: Verified proof entries are hidden from the customer proof list when the paid payment row represents the same verified transaction.
- IMPLEMENTED, NOT FULLY VERIFIED: Payment instructions remain in the payment-settings section instead of being copied into payment history rows.

### Phase 8 — Navigation

- FIXED & VERIFIED from source review: Android customer/admin implement `BackHandler`; web customer history restoration guards the file-picker state and active overlay routes.
- NOT DEVICE-VERIFIED: Gesture, foldable, rotation and physical Android back behavior require a compatible emulator/device.

### Phase 9 — Notifications

- IMPLEMENTED, NOT FULLY VERIFIED: Alerts are scoped to account/admin/profile/payment contexts, with `role="alert"`/`role="status"` used for error/notice states.
- No unrelated global toast provider was found in the reviewed source.

### Phase 10 — Infrastructure

- FIXED & VERIFIED: Supabase linked project migration history exactly matches local migrations.
- Telegram `telegram-ops` is deployed and ACTIVE in the linked production project.
- BLOCKED: Cloudflare credential/Wrangler authentication and direct web deployment remain unavailable.
- BLOCKED: Remote DB dry-run needs `SUPABASE_DB_PASSWORD`.

### Phase 11 — Operational AI

- IMPLEMENTED, NOT FULLY VERIFIED: Telegram operations now include read-only inventory, financial summary and pending-payment-proof tools.
- FIXED & VERIFIED: 5 parser regression tests pass and the Edge Function passes Deno type-check.
- FIXED & VERIFIED: Telegram Edge Function deployed successfully and appears ACTIVE.
- Human confirmation, role checks, audit metadata, before/after preview and idempotent command lookup remain implemented for write operations.

### Phase 12 — Database integrity

- FIXED & VERIFIED from migration review: Migration history matches remote; RLS migrations, storage policies and transaction/payment triggers are present.
- BLOCKED: Live pgTAP/Docker execution and database write verification require local Docker/psql or a working DB password.
- IMPLEMENTED, NOT FULLY VERIFIED: Supabase security advisors reported SECURITY DEFINER grant warnings; each function requires case-by-case role review before grants are changed.

### Phase 13 — Full QA

- FIXED & VERIFIED: `npm run lint`, `npm run build`, 5 Telegram parser tests, Deno check, Android customer/admin unit tests, Android debug and release assembly.
- FIXED & VERIFIED: Signed customer/admin release APK package IDs and signatures.
- FIXED & VERIFIED: Local browser smoke loaded the customer and admin production pages.
- NOT FULLY VERIFIED: Live account uploads, live QRIS replacement, live profile writes, production RLS writes, mobile device interaction and Cloudflare publication.

## 9. Upload and scoped warning recovery (2026-12-06)

### AI warning scope

- FIXED & VERIFIED from source/build review: AI configuration errors now remain inside `#ai-agent-settings`.
- AI warning state no longer uses the general `adminError` banner.
- The warning can be dismissed explicitly and clears when focus leaves or the pointer leaves the AI settings section.
- Web build passed after the scope change.

### Web file-upload navigation guard

- FIXED & VERIFIED from source/build review: customer public and customer mobile file picker guards remain active for 10 seconds instead of 1.2 seconds.
- Customer/mobile popstate handlers restore the active overlay or screen when a file picker would trigger navigation.
- Admin avatar, QRIS and payment receipt file inputs now mark and release the file-picker guard on click/change.
- Payment proof draft state remains separate from the native input and is restored through IndexedDB/session draft logic.
- Live signed-upload success requires an authenticated production account and was not claimed without verification.

### Android file upload

- FIXED & VERIFIED: Android payment proof implementation uses 5 MB limit and JPG/PNG/PDF validation.
- Inconsistent Android copy that described 25 MB for invoice/payment proof selection was corrected to 5 MB.
- Android customer/admin unit tests and both release/debug APK assembly passed.
- A physical-device file picker/upload run remains outstanding.

### Staff invitation warning and QRIS publishing

- FIXED & VERIFIED by source review and web build: staff directory/invitation errors now render only in the staff-management section rather than the dashboard-wide error banner.
- QRIS uploads now use a unique object path, publish the URL to `payment_settings`, and enable the QRIS payment method after both the Storage upload and database update succeed. Upload/configuration errors stay in the payment-settings section.
- Added migration `20261206160544_qris_versioned_uploads.sql` to allow authorized staff to insert versioned QRIS objects while preserving the previous `qris/current` upload path. The migration was applied to the linked production project and confirmed present in its migration history.
- Customer web and mobile payment views already require both an enabled QRIS method and a non-empty image URL before rendering the QR image.
- Web lint/build and remote `public` schema lint pass. Remote security advisors reported no QRIS-specific findings. Remote `storage` lint reports errors in Supabase's existing `storage.list_objects_with_delimiter` and `storage.search` functions involving dynamic SQL; these are unrelated to the migration.
- Deployed to the selected Cloudflare account's `hm-motor-kebumen-app` production project at `https://hm-motor-kebumen-app-3hh.pages.dev` (deployment `1efeafd5-2fa1-42e6-8ab1-20c4e223c04a`). `/`, `/admin`, and `/app` return HTTP 200.
- The existing HM MOTOR QRIS object was connected to `payment_settings`, and QRIS was enabled. A live browser check confirms the image renders on the public homepage.
- Uploading a replacement QRIS with an authenticated production staff session has not yet been exercised. The upload path is deployed and the required Storage insert policy is active; a physical Android device is also still unavailable for runtime testing.

### Web customer portal and admin dashboard parity review

Implemented and verified by source review, type-check, lint, and production build:

- Shared service catalog (`src/lib/services.ts`) drives both the public landing page and the customer portal. Service cards open a dedicated detail view; the detail CTA preselects the service and keeps it selected through date/time selection.
- Customer web support chat (customer ↔ admin) via `support_conversations`/`support_messages` with polling, plus the existing AI/FAQ assistant preserved and switchable. Admin web support inbox added to `AdminApp`.
- Chat bubble contrast follows the required spec (incoming dark green/light text, outgoing light green/dark text) with readable timestamps.
- Web palette tokens aligned to `#061D18`, `#143A30`, `#C5E1AD`, `#09251D`, `#F1F5EF`, `#A8B8AF` in both `index.css` and `mobile-app.css`, including previously overriding legacy values.
- Customer portal login now exposes a working "Lupa password?" action using Supabase `resetPasswordForEmail`; the landing page already handles the `PASSWORD_RECOVERY` event and password update.
- File-picker history guard hardened: 10-second guard window, guard cleared on picker change/popstate, payment-proof draft removal action added.
- Android Compose palette and `colors.xml` aligned to the same tokens; both customer and admin Kotlin flavors compile.

Completed parity items:

- Customer billing proposals (`billing_proposals`) are available in the web customer portal: proposals are listed in the account payments area with items, total, due date, payment method/instructions, QRIS, attachments and the customer's proof; customers can accept/decline, confirm unpaid, and upload a JPG/PNG/PDF proof (max 5 MB). Proposal data is refreshed on focus/visibility and by a 15-second visible-tab poll because the table is not in the `supabase_realtime` publication.
- Admin billing-proposal management is available in the web AdminApp: create a proposal with an optional attachment, review pending proof, confirm paid/unpaid, and issue the official invoice through the existing RPCs. The section is limited to finance staff roles.
- Web admin navigation now covers Overview, Booking, Proposals, Customer chat, Finance, Stock, Staff and AI Agent, and highlights the active section while scrolling, matching the native tab set.
- Inventory, expenses and reports already exist in `AdminApp.tsx`, along with staff management, customer support chat, payment settings and AI agent settings. The native admin app does not expose a separate customer directory or service-catalog editor, so none was invented for the web.
- Web customer portal is responsive: phone/tablet keep the bottom tab bar, while screens from 1000 px use a labeled left navigation rail with a wider content column and a three-column service grid. No content or route behavior changes between layouts.
- Native Android customer service cards now open a dedicated service detail screen with the same catalog data as web (description, problems, symptoms, benefits, procedures), a `Booking layanan ini` CTA that preselects the service, and a `Tanya admin` WhatsApp action. Back handling and the service detail translation strings were added; warning/success tints now come from the shared design tokens so both themes stay readable.
- Deep links to customer portal screens (for example `#history`) now select the matching tab before falling back to the last stored screen.

Validation notes:

- `npx tsc -b`, `npm run lint` and `npm run build` pass; `dist` routes `/`, `/app.html` and `/admin.html` return HTTP 200 from a local static server.
- Playwright chromium smoke and responsive suites pass: landing service cards/detail/booking preselection, browser back/forward overlay restore, five customer tabs with active states, deep-link tab activation, desktop rail vs. mobile/tablet bottom navigation, no horizontal overflow, chat quick prompts/replies/bubble colors, stable chat input, ID/EN nav labels, theme toggle, and admin login-gate translation. No console or page errors were recorded.
- A full booking-wizard browser run passes: the detail CTA preselects the service, the vehicle step enables only after required fields are filled, calendar day and time slot selection work, the footer keeps the selected service through those steps, and stepping back preserves the selection.
- Android `:app:compileCustomerDebugKotlin` and `:app:compileAdminDebugKotlin` pass after the native service detail screen and token changes; both customer/admin debug unit-test tasks also pass.

Remaining intentional gaps:

- Duration and pricing on service detail pages remain intentionally hidden because no verified business data exists; the page states the admin confirms both before work begins.
- Support-chat attachments are not implemented because the schema has no attachment column; the native app is text-only as well.
- Android runtime/device verification of the palette and picker changes remains outstanding (no ARM64 device/adb in this environment); compilation passes.
- Live billing-proposal writes (create, accept/decline, proof upload, review, invoice issue) were not exercised against the production backend in this environment; they use the same RPCs/storage policies as the native app and pass type-check, lint and build only.

These gaps require dedicated, testable follow-up work against the live backend and were not claimed as complete.

## 10. Contrast, polling, and go-live follow-up (2026-12-13)

A source-level review of the uncommitted parity change set found that the Forest palette remap broke legibility in both themes, and that support-chat polling and history guards had correctness defects. Fixed and verified by build/test in this environment:

- **Android palette (`HmMotorDesignSystem.kt`):** light `brandRed` is now Evergreen `#143A30` (12.52:1 on white, was pale Accent at 1.42:1 as text/icons) with `onPrimary` Pale; dark `paleRed` is now Evergreen, so pale Ink/DeepRed text on it is 11.35:1 and Accent icons 8.79:1 (was Highlight at ~1.15:1, which made dark-theme chat bubbles, the booking code, and selected-service cards unreadable). Dark `onPrimaryContainer` now uses Pale to match the Evergreen container, and the dark text-field outline no longer matches the panel colour. The two `BrandHighlight` CTA buttons now use the theme primary container so their label keeps the `onPrimary` pairing in light theme.
- **Android busy spinners:** all 24 sites converted to `onPrimary` in the previous change set now use `colorScheme.primary`, because the host button is disabled while busy and `onPrimary` sat on the disabled container at ~1.4–2.0:1.
- **Android hardcoded colours:** error/notice text and the paid-invoice pill now use the shared `DangerTint`/`SuccessTint`/`SuccessSurface` tokens instead of fixed `#FF9B8E`/`#9CE0B3`/`#E7F6EC`/`#267A43`; the stray `#2A303B` divider uses `outlineVariant`.
- **Android service detail:** navigation is keyed by the stable service `id` (matching web `src/lib/services.ts`) instead of the Indonesian title, booking from detail goes through the shared `navigate()` path, Home/detail scroll positions are saveable, and the refresh/calendar content descriptions go through `localizedUiText` (with a new EN entry for "Segarkan data").
- **Web light theme (`index.css`):** landing service cards/section are now light surfaces in light theme (the unconditional Evergreen/Abyss rules put forest `--copy` text on dark cards at ~1.2:1). Admin support refresh/list icons and message timestamps get explicit light values.
- **Web danger colour:** new `--hm-danger` tokens (`#FF9A8B` dark, `#B3261E` light = 6.54:1 on white) replace the repurposed `--red` (pale accent) for payment-file errors; the always-dark file dialog keeps literal dark-safe colours.
- **Web mobile accent text:** service-detail headings/icons/step numbers and the chat sender label now use `--mobile-accent-text` (Evergreen in light) instead of the pale `--mobile-accent`; the symptom icon gold is overridden to a dark amber in light theme.
- **Support chat polling (web):** timers no longer reset on parent re-renders (translator routed through a ref), polling pauses while the tab is hidden and refreshes on becoming visible, responses are sequenced by request token (switching conversations or sending cannot be overwritten by a stale poll), optimistic sends are de-duplicated, and auto-scroll only follows the thread when the reader is near the bottom or just sent a message. Customer reset on account change and admin stale-selection correction were also fixed.
- **File-picker history guard:** the post-picker grace window is 2.5s instead of 10s (change/focus already signal that the picker closed), and the landing popstate guard now restores the service-detail overlay as well as booking/status/account.
- **`?layanan=` preselection:** duplicate ids are de-duplicated, an already-consumed query value is not re-applied on every popstate (which reopened booking after Back), and URL sync preserves `history.state` so toggling services inside the booking modal no longer wipes its overlay marker.
- **Deep links:** the customer portal now listens for `hashchange`, so `#history` also works when the hash changes in an already-mounted tab; stale service-detail state is cleared when navigating to a non-service screen.
- **Billing proposals realtime:** removed the dead `postgres_changes` bindings for `billing_proposals` in web customer and admin (the table is not in the `supabase_realtime` publication — verified against migrations); refresh remains the 15s visible-tab poll plus focus/visibility refresh.
- **Localization:** added the missing EN keys found by the review (`Segarkan`, `Segarkan data`, `Catatan admin`, the proposal rejection-note aria-label, both proposal placeholder examples, proof-draft errors) and a regex for the dynamic proposal-sent notice.
- **Accessibility:** the landing service-detail dialog now receives initial focus, traps Tab within the dialog, and returns focus to the invoking card on close; admin sections share a `scroll-margin-top`; the admin support conversation list uses plain buttons with `aria-current` instead of listbox/option roles, and the chat threads no longer carry a whole-history `aria-live` region.

Verified: `npm run lint`, `npx tsc -b`, `npm run build`, local `/`, `/app.html`, `/admin.html` HTTP 200; Android `:app:testCustomerDebugUnitTest`, `:app:testAdminDebugUnitTest`, `:app:lintCustomerDebug`, `:app:lintAdminDebug`, `:app:assembleCustomerRelease`, `:app:assembleAdminRelease` all pass. Release APKs were zipaligned and signed with the existing local debug certificate (signer SHA-256 `e0570da9…3eb4`, unchanged from the previous release APKs, so they install as updates) and copied to `HM-MOTOR-CUSTOMER-release.apk` / `HM-MOTOR-ADMIN-release.apk` in the project root; package ids remain `com.hmmotor.app` / `com.hmmotor.admin`.

Deployed to Cloudflare Pages production (`hm-motor-kebumen-app`, production branch `master`): `/`, `/app`, `/admin` return HTTP 200 and the served asset hashes match the local `dist` build. Earlier `--branch` preview deployments are not the production alias; only the `master` deployment is.

Still not verified: runtime behaviour on a physical Android device/emulator (none available for this ARM64 host), and live authenticated writes against production (proposal create/respond/proof upload, support-chat send/receive, avatar/QRIS uploads). The release APKs use the local debug certificate, not a Play production key.

## 11. Rebranding baseline (2026-12-14)

Phase 1 audit for the NEW RAJAWALI MOTOR rebrand. Baseline remains branch `hm-motor-kebumen` @ e5b075c (pushed). Architecture, feature inventory, branding surfaces (128 HM MOTOR source strings), contact/config sources, and backend contracts are documented in the session audit; implementation proceeds on branch `rebranding-rajawali` without changing package IDs, auth contracts, RLS, or payment integrations. The supplied logo is transparent 2172x724 PNG whose large wordmark is black, so dark surfaces use a derived variant with only wordmark pixels recolored white (geometry unchanged, original preserved). Approved defaults: RJW- document prefixes, catalog mapping with preserved IDs plus new ac-service/car-modification/body-repainting, short launcher label, derived light theme retained, existing hours retained. Total production data reset (including accounts, no backup) is sequenced at cutover per docs/REBRAND_CUTOVER.md and requires separate final confirmation plus a refreshed Supabase CLI login (stored token returned 401 during Phase 3).
