# NEW RAJAWALI MOTOR — cutover & data-reset runbook

Status: **prepared, not executed.** Execute only after the rebranded builds are
deployed and verified, in a maintenance window, with (a) a fresh explicit
confirmation from the owner and (b) a working Supabase CLI login
(`supabase login` — the stored token on the dev machine expired 2026-12-14).

Owner decisions this runbook implements: total reset including accounts,
production target, **no backup** (permanent deletion).

## Order of operations

1. Announce maintenance; stop taking new bookings on the old build.
2. Ship rebranded web (Cloudflare Pages production), Edge Functions
   (`telegram-ops`, `payment-create`, `ai-chat`), and Android 2.0 APKs.
3. Apply the rebrand migration:
   `supabase db push` (adds `RJW-` booking lookup regex, `RJW-` invoice
   numbering in `create_invoice`, new CS WhatsApp default, Rajawali AI prompt).
4. Snapshot row counts per table (counts only, for the cutover log).
5. Reset data (below). After this point there is no rollback.
6. Bootstrap the new `super_admin`, configure `payment_settings`
   (WhatsApp `6281213429736`; bank/QRIS/methods left empty until the admin
   fills them), re-enter AI/Telegram secrets in the admin **AI Agent** tab,
   re-bind Telegram admin IDs.
7. Smoke test: fresh sign-up, booking with detail preselection, support chat
   first message, empty history/profile states, invoice number format `RJW-…`.

## Data reset (SQL, single transaction where possible)

```sql
begin;
truncate table
  public.support_messages,
  public.support_conversations,
  public.telegram_ops_commands,
  public.history_archive_entries,
  public.history_archive_batches,
  public.inventory_movements,
  public.invoice_payments,
  public.payment_proofs,
  public.billing_proposals,
  public.invoice_items,
  public.invoices,
  public.payment_transactions,
  public.expenses,
  public.inventory_items,
  public.suppliers,
  public.bookings,
  public.vehicles,
  public.customer_profiles,
  public.staff_profiles,
  public.staff_roles
restart identity cascade;

alter sequence public.invoice_number_seq restart with 1;

update public.payment_settings
set bank_name = null, bank_account_number = null, bank_account_name = null,
    qris_image_url = null, instructions = '',
    enabled_methods = '{}', customer_service_whatsapp = '6281213429736'
where id = true;

-- Reset AI/Telegram configuration to factory defaults (secrets are removed
-- from Vault separately in step "Storage & secrets" below).
update private.ai_agent_settings
set enabled = false, telegram_enabled = false,
    telegram_admin_bindings = '{}'::jsonb,
    system_prompt = 'Kamu adalah asisten layanan pelanggan NEW RAJAWALI MOTOR. Jawab dalam Bahasa Indonesia dengan ramah dan singkat. Bantu pertanyaan umum tentang servis, booking, pembayaran, dan penggunaan aplikasi. Jangan mengarang harga, jam operasional, ketersediaan slot, status kendaraan, atau data transaksi; arahkan pelanggan menghubungi admin melalui WhatsApp untuk informasi spesifik. Jangan meminta kata sandi, OTP, nomor kartu, atau data sensitif. Kamu tidak memiliki akses atau izin untuk mengubah data booking, pembayaran, atau operasional.',
    updated_by = null
where id = 1;
commit;
```

Notes:
- `payment_transactions` is a dormant v1 table (all revoked, unused); included
  for completeness.
- AI chat itself stores nothing server-side; "chat history" lives in
  `support_conversations`/`support_messages` (truncated above) and in client
  memory only.

## Storage & secrets

- Empty every object in buckets `payment-proofs`, `billing-attachments`,
  `payment-qris`, `profile-avatars` via Dashboard → Storage (or the Storage
  API with the service key from the server environment only). Deleting rows
  from `storage.objects` with SQL alone does **not** remove the underlying
  files.
- Delete the Vault secrets used by the AI/Telegram integration from
  Dashboard → Vault (names are the legacy `hm_*` ones in
  `20261204044112_admin_ai_agent_settings.sql`); they are re-entered by the
  super admin in the AI Agent tab. The names themselves are internal and are
  intentionally left unchanged in code to avoid breaking the integration.

## Accounts

After the truncate above, delete every user in Dashboard → Authentication →
Users (customers and staff). Then create the new super admin:

1. Dashboard → Authentication → Users → Add user (email + password, auto-confirm).
2. SQL Editor:
   ```sql
   insert into public.staff_roles (user_id, role)
   values ('<NEW_SUPER_ADMIN_UUID>', 'super_admin');
   ```

Old customer accounts and their Google sign-ins do not carry over; customers
register again under NEW RAJAWALI MOTOR.

## Client-side leftovers

- Web guest bookings (`localStorage`) and payment-proof drafts (IndexedDB)
  use new storage keys in the rebranded build (`rajawali-motor-*`), so old
  HM-era local data is ignored rather than resurrected.
- Android SharedPreferences hold only theme/language/tab preferences and the
  auth session; after the account reset, old sessions fail closed and users
  sign in again.

## Verification queries (counts must be 0 unless noted)

```sql
select 'bookings', count(*) from public.bookings
union all select 'support_messages', count(*) from public.support_messages
union all select 'invoices', count(*) from public.invoices
union all select 'staff_roles', count(*) from public.staff_roles; -- 1 after bootstrap
```
