# NEW RAJAWALI MOTOR — staging, cutover & data-safety runbook

Status: **prepared, not executed.** This supersedes the earlier total-reset
draft. Current policy (master prompt final, Section 14/23): production data
is **not** indiscriminately truncated; the pitching environment is a separate
staging Supabase project. Any production record deletion requires explicit
record criteria, a backup/recovery point, counts, and separate approval.

Prerequisite for every step below: a fresh `supabase login` (the stored CLI
token on the dev machine returned 401 on 2026-12-14).

## 1. Staging / pitching environment (recommended path)

1. Create a new Supabase project for pitching (separate from production).
2. Apply all migrations in order (`supabase db push --linked` against the
   staging project ref), including
   `20261214094429_rajawali_rebrand_prefixes.sql` and
   `20261214134346_rajawali_finance_upgrade.sql`.
3. Deploy Edge Functions to staging (`ai-chat`, `ai-agent-config`,
   `staff-management`, `payment-create`, `payment-notification`,
   `telegram-ops --no-verify-jwt`) with staging secrets only (Midtrans
   sandbox if payment demos are needed; AI keys optional — FAQ fallback works
   without them).
4. Bootstrap one pitching `super_admin` (Auth → Add user, then insert the
   `staff_roles` row). Configure `payment_settings` for the demo
   (WhatsApp `6281213429736`; bank/QRIS left blank until the demo admin sets
   them) and upload the official QRIS image if a payment demo needs it.
5. Build web with staging `VITE_SUPABASE_URL` / publishable key and deploy to
   a Cloudflare preview/staging deployment on the
   **saefulmunir704@gmail.com** account; build demo APKs against the staging
   project (`android/app/build.gradle` reads `../.env.local`).
6. Verify the pitching targets: income Rp0, expenses Rp0, net Rp0,
   receivables Rp0, transaction count 0, empty booking/chat/payment history.

## 2. Production deployment (no data deletion)

1. Merge the feature branch, apply `db push` on production, deploy the
   changed functions (`ai-chat`, `payment-create`, `telegram-ops`), deploy
   web production (`--branch master`), publish Android 2.0 APKs.
2. Confirm `RJW-` booking lookup and invoice numbering with one real
   booking and one invoice before announcing.

## 3. Targeted production cleanup (only if explicitly approved later)

Preconditions, all mandatory:

- Owner supplies explicit record criteria (for example: specific auth user
  UUIDs/emails of demo accounts, booking codes, or a date range). The schema
  has **no demo flag**, so criteria cannot be inferred from the data alone.
- Backup/recovery point created first (logical dump via the Supabase CLI
  `db dump` against the linked project, stored outside the repo) and row
  counts per affected table recorded.
- Deletion order respects FKs (`support_messages` before conversations;
  payment proofs/proposals/payments before invoices; invoice items cascade;
  inventory movements before items; archive entries before batches).
  Targeted `DELETE … WHERE <approved criteria>` inside one transaction per
  entity group — never unrestricted `TRUNCATE … CASCADE` on production.
- Storage objects are deleted only when their owning records are deleted,
  after checking every DB reference (`proof_object_path`,
  `receipt_object_path`, proposal attachment paths, `avatar_path`,
  `expenses.attachment_path`, and the QRIS URL in `payment_settings`).
  Official QRIS and logo assets are preserved.
- Administrator/staff accounts, business settings, catalog-related code,
  roles, schema, RLS, payment gateway and storage configuration are
  preserved.

## 4. Domain migration (separate decision, not yet selected)

Keep serving the current `*.pages.dev` deployment. When a domain is chosen
(candidate recommendation: `newrajawalimotor.com`, availability checked via
Verisign RDAP 404 on 2026-12-14; `.id` availability must be re-verified at a
PANDI registrar), follow this order: attach domain in Cloudflare → add new
origin entries to Supabase Auth URL configuration (dashboard is
authoritative; mirror in `supabase/config.toml`) → preview-test OAuth/reset
→ flip `site_url` → smoke-test signup confirmation, staff invite, and
Android password-reset emails → only then retire old entries.

## 5. Verification queries (counts/examples, no data values)

```sql
select 'bookings', count(*) from public.bookings
union all select 'support_messages', count(*) from public.support_messages
union all select 'invoices', count(*) from public.invoices
union all select 'invoice_payments_paid', count(*) from public.invoice_payments where status = 'paid'
union all select 'expenses_recorded', count(*) from public.expenses where status = 'recorded';
```
