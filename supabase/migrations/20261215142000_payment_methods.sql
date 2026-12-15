-- Phase 4 payment methods: free-form, admin-managed payment method catalogue
-- (replaces the hardcoded method list conceptually; the legacy singleton
-- public.payment_settings is untouched by this migration).
-- System rows are seeded INACTIVE so current production behaviour
-- (payment_settings.enabled_methods = []) is preserved until an admin
-- explicitly activates a method.

create table public.payment_methods (
  id uuid primary key default gen_random_uuid(),
  code text not null unique,
  label text not null
    check (char_length(btrim(label)) between 1 and 80),
  kind text not null
    check (kind in ('bank_transfer', 'qris', 'midtrans', 'custom')),
  instructions text not null default ''
    check (char_length(instructions) <= 500),
  image_url text not null default ''
    check (image_url = '' or image_url like 'https://%'),
  bank_name text not null default ''
    check (char_length(bank_name) <= 100),
  account_number text not null default ''
    check (char_length(account_number) <= 80),
  account_name text not null default ''
    check (char_length(account_name) <= 160),
  is_active boolean not null default true,
  is_system boolean not null default false,
  sort_order integer not null default 0,
  created_by uuid references auth.users (id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.payment_methods enable row level security;
revoke all on table public.payment_methods from public, anon, authenticated;
grant select on table public.payment_methods to anon, authenticated;
grant insert, update, delete on table public.payment_methods to authenticated;

-- Anonymous customers see only active methods (no staff_roles lookup on the
-- anon path); authenticated finance/admin roles additionally see inactive
-- ones so they can manage the catalogue.
create policy "Anyone reads active payment methods"
  on public.payment_methods for select
  to anon
  using (is_active);

create policy "Authenticated reads active payment methods"
  on public.payment_methods for select
  to authenticated
  using (
    is_active
    or exists (
      select 1
      from public.staff_roles as roles
      where roles.user_id = (select auth.uid())
        and roles.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Finance admins create payment methods"
  on public.payment_methods for insert
  to authenticated
  with check (
    exists (
      select 1
      from public.staff_roles as roles
      where roles.user_id = (select auth.uid())
        and roles.role in ('super_admin', 'owner', 'manager', 'admin')
    )
    and (created_by is null or created_by = (select auth.uid()))
  );

create policy "Finance admins update payment methods"
  on public.payment_methods for update
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles as roles
      where roles.user_id = (select auth.uid())
        and roles.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  )
  with check (
    exists (
      select 1
      from public.staff_roles as roles
      where roles.user_id = (select auth.uid())
        and roles.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Finance admins delete payment methods"
  on public.payment_methods for delete
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles as roles
      where roles.user_id = (select auth.uid())
        and roles.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

-- No shared updated_at trigger function exists in earlier migrations, so add
-- a dedicated one for this table.
create or replace function public.set_payment_methods_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

revoke all on function public.set_payment_methods_updated_at() from public, anon, authenticated;

drop trigger if exists payment_methods_set_updated_at on public.payment_methods;
create trigger payment_methods_set_updated_at
  before update on public.payment_methods
  for each row
  execute function public.set_payment_methods_updated_at();

insert into public.payment_methods (code, kind, label, sort_order, is_system, is_active)
values
  ('bank_transfer', 'bank_transfer', 'Transfer bank', 1, true, false),
  ('qris', 'qris', 'QRIS', 2, true, false),
  ('midtrans', 'midtrans', 'Pembayaran online (Midtrans)', 3, true, false)
on conflict (code) do nothing;
