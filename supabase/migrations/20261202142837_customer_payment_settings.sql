create table public.payment_settings (
  id boolean primary key default true check (id),
  bank_name text not null default '' check (char_length(bank_name) <= 100),
  bank_account_number text not null default '' check (char_length(bank_account_number) <= 80),
  bank_account_name text not null default '' check (char_length(bank_account_name) <= 160),
  qris_image_url text not null default ''
    check (
      char_length(qris_image_url) <= 2048
      and (qris_image_url = '' or qris_image_url ~* '^https://[^[:space:]]+$')
    ),
  instructions text not null default '' check (char_length(instructions) <= 500),
  updated_at timestamptz not null default now(),
  check (
    (bank_name = '' and bank_account_number = '' and bank_account_name = '')
    or (
      char_length(trim(bank_name)) > 0
      and char_length(trim(bank_account_number)) > 0
      and char_length(trim(bank_account_name)) > 0
    )
  )
);

insert into public.payment_settings (id) values (true);

alter table public.payment_settings enable row level security;
revoke all on public.payment_settings from anon, authenticated;
grant select (id, bank_name, bank_account_number, bank_account_name, qris_image_url, instructions, updated_at)
  on public.payment_settings to anon, authenticated;
grant update (bank_name, bank_account_number, bank_account_name, qris_image_url, instructions, updated_at)
  on public.payment_settings to authenticated;

create policy "Anyone can read payment settings"
  on public.payment_settings for select
  to anon, authenticated
  using (true);

create policy "Admins can update payment settings"
  on public.payment_settings for update
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  )
  with check (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );