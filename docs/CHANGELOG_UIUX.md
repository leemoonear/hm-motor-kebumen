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
