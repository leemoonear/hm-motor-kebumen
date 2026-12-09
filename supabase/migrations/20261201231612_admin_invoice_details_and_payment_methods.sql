alter table public.invoices
  add column if not exists description text not null default '',
  add column if not exists payment_method text not null default 'all'
    check (payment_method in ('all', 'bank_transfer', 'qris', 'e_wallet', 'credit_card'));

alter table public.invoices
  add constraint invoices_description_length_check
  check (char_length(description) <= 500);