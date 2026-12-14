-- NEW RAJAWALI MOTOR — pitching demo-data reset (OPERATIONAL ONLY)
-- ============================================================================
-- PURPOSE: return the linked project to a clean pitching state:
--   dashboard income / expenses / net / cash / receivables / payables = Rp0,
--   transaction count = 0, demo bookings/invoices/payments = 0.
--
-- SAFETY CONTRACT (do not skip):
--   1. Verify a fresh backup exists first (dashboard backup or
--      `supabase db dump`). This script is NOT the backup.
--   2. Confirm counts below are demo/test records only. If real customer
--      records are present, STOP — real and demo rows cannot be told apart
--      by a flag in this schema.
--   3. Run in the Supabase SQL Editor (postgres role) or via
--      `supabase db query --remote --file supabase/scripts/reset_demo_data.sql`.
--      Everything runs in ONE transaction: any failure rolls back all deletes.
--   4. No TRUNCATE, no CASCADE abuse: deletes follow the real foreign keys
--      in dependency order (proposals/proofs/payments before invoices,
--      proposals before bookings).
--
-- PRESERVED (never touched by this script):
--   auth.users (all logins), staff_roles, staff_profiles, customer_profiles,
--   vehicles, suppliers, inventory_items (catalogue + stock levels stay),
--   payment_settings (bank/QRIS/methods/WhatsApp config), private.
--   ai_agent_settings, all schema/migrations/sequences definitions,
--   storage bucket configuration and policies.
--
-- NOT deleted here: physical storage objects (payment proofs, receipts,
-- avatars). Their DB references disappear with the rows above; remove the
-- orphaned objects afterwards from Dashboard > Storage (counts are printed
-- at the end of this script) or with the Storage API using the service key.
-- ============================================================================

begin;

-- Pre-flight counts (also the approval evidence: review before committing).
do $$
declare
  v record;
begin
  raise notice 'RESET PRE-FLIGHT COUNTS';
  for v in
    select 'bookings' as t, count(*) as c from public.bookings
    union all select 'billing_proposals', count(*) from public.billing_proposals
    union all select 'payment_proofs', count(*) from public.payment_proofs
    union all select 'invoice_payments', count(*) from public.invoice_payments
    union all select 'invoice_items', count(*) from public.invoice_items
    union all select 'payment_transactions (legacy)', count(*) from public.payment_transactions
    union all select 'invoices', count(*) from public.invoices
    union all select 'expenses', count(*) from public.expenses
    union all select 'inventory_movements', count(*) from public.inventory_movements
    union all select 'support_messages', count(*) from public.support_messages
    union all select 'support_conversations', count(*) from public.support_conversations
    union all select 'telegram_ops_commands', count(*) from public.telegram_ops_commands
    union all select 'history_archive_entries', count(*) from public.history_archive_entries
    union all select 'history_archive_batches', count(*) from public.history_archive_batches
    union all select 'staff_roles (PRESERVED)', count(*) from public.staff_roles
    union all select 'auth.users (PRESERVED)', count(*) from auth.users
  loop
    raise notice '%: %', v.t, v.c;
  end loop;
end;
$$;

-- Dependency-ordered deletes (FKs: billing_proposals.booking_id RESTRICT,
-- payment_proofs/invoice_payments/payment_transactions.invoice_id RESTRICT,
-- invoice_items.invoice_id CASCADE, conversations->messages CASCADE,
-- archive batches->entries CASCADE).
delete from public.telegram_ops_commands;
delete from public.billing_proposals;
delete from public.payment_proofs;
delete from public.invoice_payments;
delete from public.payment_transactions;
delete from public.invoice_items;
delete from public.invoices;
delete from public.bookings;
delete from public.expenses;
delete from public.inventory_movements;
delete from public.support_conversations; -- cascades support_messages
delete from public.history_archive_batches; -- cascades history_archive_entries

-- Restart numbering so the pitching environment starts at RJW-001,
-- RJW-<YYYYMM>-000001, PAY-...-000001, EXP-...-000001.
alter sequence public.invoice_number_seq restart with 1;
alter sequence public.payment_txn_seq restart with 1;
alter sequence public.expense_txn_seq restart with 1;
do $$
begin
  if to_regclass('public.booking_code_seq') is not null then
    execute 'alter sequence public.booking_code_seq restart with 1';
  end if;
end;
$$;

-- Post-reset verification: every operational/financial count must be 0,
-- preserved tables must be untouched.
select 'bookings' as t, count(*) as c from public.bookings
union all select 'invoices', count(*) from public.invoices
union all select 'invoice_payments', count(*) from public.invoice_payments
union all select 'payment_proofs', count(*) from public.payment_proofs
union all select 'billing_proposals', count(*) from public.billing_proposals
union all select 'expenses', count(*) from public.expenses
union all select 'inventory_movements', count(*) from public.inventory_movements
union all select 'staff_roles (preserved)', count(*) from public.staff_roles
union all select 'auth.users (preserved)', count(*) from auth.users;

-- Storage objects left behind after the reset (manual cleanup, see header).
select bucket_id, count(*) as objects
from storage.objects
where bucket_id in ('payment-proofs', 'billing-attachments', 'expense-receipts', 'profile-avatars', 'payment-qris')
group by bucket_id
order by bucket_id;

commit;
