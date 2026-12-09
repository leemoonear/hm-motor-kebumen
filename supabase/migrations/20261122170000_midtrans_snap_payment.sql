alter table public.invoices
  add column if not exists payment_provider text,
  add column if not exists snap_redirect_url text,
  add column if not exists payment_order_id text;

create unique index if not exists invoices_payment_order_id_uidx
  on public.invoices (payment_order_id)
  where payment_order_id is not null;
