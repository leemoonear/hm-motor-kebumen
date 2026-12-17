-- Fix (2026-12-18): booking inserts returned 403 for anon and
-- authenticated customers because the booking_code column DEFAULT
-- calls nextval('public.booking_code_seq') as the inserting role, but
-- the master-fix migration that created the sequence never granted
-- USAGE on it. PostgREST maps the resulting 42501 to HTTP 403.
-- The invoice/payment/expense sequences are granted defensively too
-- (they are normally only touched inside SECURITY DEFINER functions,
-- but an invoker-rights path would hit the same class of bug).

grant usage, select on sequence public.booking_code_seq to anon, authenticated;
grant usage, select on sequence public.invoice_number_seq to authenticated;
grant usage, select on sequence public.payment_txn_seq to authenticated;
grant usage, select on sequence public.expense_txn_seq to authenticated;
