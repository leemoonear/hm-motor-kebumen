# HM MOTOR Manual Test Checklist

## Customer
- [ ] Sign up and sign in with email.
- [ ] Google sign-in success and cancellation.
- [ ] Request a password recovery email, open its Android deep link, and set a new password.
- [ ] Complete each booking step and submit once.
- [ ] Confirm invalid WhatsApp phone numbers are rejected before the review step.
- [ ] Confirm past service times for today are disabled in Jakarta time.
- [ ] Confirm a server-rejected time conflict asks the customer to select another date or time.
- [ ] Rotate the device while booking and confirm draft restoration.
- [ ] Open booking status by code and by phone plus plate.
- [ ] Search customer booking history by code, plate, vehicle, service, and status.
- [ ] Filter customer booking history to active, completed, and cancelled bookings.
- [ ] Open and resend customer support conversation after network failure.
- [ ] Upload a payment proof and verify preview/progress/error states.
- [ ] Choose a payment-proof file, return from the system picker, and confirm the selected file stays attached until submission.
- [ ] Save profile text and avatar.
- [ ] Switch between Profile, Payments, and Settings sections.
- [ ] Switch Indonesian/English and light/dark appearance.
- [ ] Verify login and payment forms with the keyboard open.
- [ ] Type in account, booking, history, and chat fields; confirm the active form remains visible and the app navigation does not cover it.
- [ ] Verify bottom navigation below 600 dp and navigation rail at 600 dp and above.
- [ ] Set Android animator duration scale to zero; confirm hero/entry/press animations are absent while booking and status state remains clear.

## Admin
- [ ] Sign in and verify staff role/access gate.
- [ ] Update booking status and refresh data.
- [ ] Filter the booking queue by active, awaiting-confirmation, completed, and cancelled status.
- [ ] Search admin bookings by customer name, phone, plate, service, and status.
- [ ] Verify admin booking cards switch to a two-column layout on wide screens.
- [ ] Select bookings in the wide admin list-detail layout and update the status from the detail pane.
- [ ] Search inventory and filter to low-stock items.
- [ ] Create invoice and record payment.
- [ ] Search payment history by invoice, reference, payment method, amount, and date; filter pending and paid transactions.
- [ ] Verify/reject a payment proof.
- [ ] Create expense and inventory movement.
- [ ] Open and generate the AI support draft.
- [ ] Open staff management and AI settings as super admin.
- [ ] Upload QRIS and preview payment settings.
- [ ] Choose a QRIS image and invoice attachment; confirm the form remains open and shows the selected file or upload result.
- [ ] Type in booking, inventory, finance, and support-chat forms with the keyboard open; confirm the active form remains visible.
- [ ] Rotate and use the dashboard at 320 dp and tablet widths.
- [ ] Switch Indonesian/English and light/dark appearance.

## Accessibility and device
- [ ] 200% font scale.
- [ ] TalkBack focus order, selected calendar dates, and control descriptions.
- [ ] Touch targets at least 48 dp.
- [ ] No clipped labels on narrow screens.
- [ ] Edge-to-edge status/navigation bar behavior.
- [ ] Reduced-motion behavior.
- [ ] In support chat, briefly disable network and verify background polling does not repeatedly display new errors; use refresh to show an actionable error if loading still fails.
