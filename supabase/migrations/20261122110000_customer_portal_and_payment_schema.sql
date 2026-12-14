create table if not exists public.staff_roles (
  user_id uuid primary key references auth.users (id) on delete cascade,
  role text not null check (role in ('super_admin', 'admin', 'mekanik'))
);

alter table public.staff_roles enable row level security;
drop policy if exists "Staff can view their own role" on public.staff_roles;
create policy "Staff can view their own role"
  on public.staff_roles for select
  to authenticated
  using ((select auth.uid()) = user_id);
revoke all on public.staff_roles from anon, authenticated;
grant select on public.staff_roles to authenticated;

alter table public.bookings
  add column if not exists customer_id uuid references auth.users (id) on delete set null;

create index if not exists bookings_customer_id_created_at_idx
  on public.bookings (customer_id, created_at desc);

do $$
begin
  if exists (select 1 from pg_publication where pubname = 'supabase_realtime')
    and not exists (
      select 1
      from pg_publication_tables
      where pubname = 'supabase_realtime'
        and schemaname = 'public'
        and tablename = 'bookings'
    )
  then
    alter publication supabase_realtime add table public.bookings;
  end if;
end
$$;

drop policy if exists "Public can create bookings" on public.bookings;
drop policy if exists "Only authenticated staff can read bookings" on public.bookings;
drop policy if exists "Only authenticated staff can update bookings" on public.bookings;
drop policy if exists "Only authenticated staff can delete bookings" on public.bookings;
drop policy if exists "Visitors can create guest bookings" on public.bookings;
drop policy if exists "Customers and staff can create bookings" on public.bookings;
drop policy if exists "Customers can read own bookings and staff can read all" on public.bookings;
drop policy if exists "Staff can update bookings" on public.bookings;
drop policy if exists "Staff can delete bookings" on public.bookings;

create policy "Visitors can create guest bookings"
  on public.bookings for insert
  to anon
  with check (customer_id is null);

create policy "Customers and staff can create bookings"
  on public.bookings for insert
  to authenticated
  with check (customer_id is null or customer_id = (select auth.uid()));

create policy "Customers can read own bookings and staff can read all"
  on public.bookings for select
  to authenticated
  using (
    customer_id = (select auth.uid())
    or exists (
      select 1
      from public.staff_roles
      where staff_roles.user_id = (select auth.uid())
    )
  );

create policy "Staff can update bookings"
  on public.bookings for update
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles
      where staff_roles.user_id = (select auth.uid())
    )
  )
  with check (
    exists (
      select 1
      from public.staff_roles
      where staff_roles.user_id = (select auth.uid())
    )
  );

create policy "Staff can delete bookings"
  on public.bookings for delete
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles
      where staff_roles.user_id = (select auth.uid())
        and staff_roles.role in ('super_admin', 'admin')
    )
  );

revoke all on public.bookings from anon, authenticated;
grant insert on public.bookings to anon, authenticated;
grant select, update, delete on public.bookings to authenticated;

create table if not exists public.customer_profiles (
  user_id uuid primary key references auth.users (id) on delete cascade,
  full_name text not null,
  phone text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.customer_profiles enable row level security;
drop policy if exists "Customers manage own profile" on public.customer_profiles;
create policy "Customers manage own profile"
  on public.customer_profiles for all
  to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

revoke all on public.customer_profiles from anon, authenticated;
grant select, insert, update, delete on public.customer_profiles to authenticated;

create table if not exists public.vehicles (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references auth.users (id) on delete cascade,
  plate text not null,
  vehicle_type text not null,
  brand text not null,
  model text not null,
  year smallint check (year is null or year between 1900 and 2100),
  created_at timestamptz not null default now(),
  unique (owner_id, plate)
);

create index if not exists vehicles_owner_id_created_at_idx
  on public.vehicles (owner_id, created_at desc);

alter table public.vehicles enable row level security;
drop policy if exists "Customers manage own vehicles" on public.vehicles;
create policy "Customers manage own vehicles"
  on public.vehicles for all
  to authenticated
  using ((select auth.uid()) = owner_id)
  with check ((select auth.uid()) = owner_id);

revoke all on public.vehicles from anon, authenticated;
grant select, insert, update, delete on public.vehicles to authenticated;

create table if not exists public.invoices (
  id uuid primary key default gen_random_uuid(),
  invoice_number text not null unique,
  booking_id text references public.bookings (id) on delete set null,
  customer_id uuid not null references auth.users (id) on delete restrict,
  amount numeric(12, 2) not null check (amount > 0),
  deposit_amount numeric(12, 2) not null default 0 check (deposit_amount >= 0 and deposit_amount <= amount),
  payment_status text not null default 'Belum Bayar'
    check (payment_status in ('Belum Bayar', 'Dibayar', 'Kedaluwarsa', 'Gagal')),
  due_at timestamptz,
  provider_reference text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists invoices_customer_id_created_at_idx
  on public.invoices (customer_id, created_at desc);
create index if not exists invoices_booking_id_idx
  on public.invoices (booking_id);

alter table public.invoices enable row level security;
drop policy if exists "Customers can read own invoices and staff can read all" on public.invoices;
create policy "Customers can read own invoices and staff can read all"
  on public.invoices for select
  to authenticated
  using (
    customer_id = (select auth.uid())
    or exists (
      select 1
      from public.staff_roles
      where staff_roles.user_id = (select auth.uid())
    )
  );
drop policy if exists "Staff can create invoices" on public.invoices;
create policy "Staff can create invoices"
  on public.invoices for insert
  to authenticated
  with check (
    exists (
      select 1
      from public.staff_roles
      where staff_roles.user_id = (select auth.uid())
        and staff_roles.role in ('super_admin', 'admin')
    )
  );
drop policy if exists "Staff can update invoices" on public.invoices;
create policy "Staff can update invoices"
  on public.invoices for update
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles
      where staff_roles.user_id = (select auth.uid())
        and staff_roles.role in ('super_admin', 'admin')
    )
  )
  with check (
    exists (
      select 1
      from public.staff_roles
      where staff_roles.user_id = (select auth.uid())
        and staff_roles.role in ('super_admin', 'admin')
    )
  );

revoke all on public.invoices from anon, authenticated;
grant select, insert, update on public.invoices to authenticated;

create table if not exists public.payment_transactions (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid not null references public.invoices (id) on delete restrict,
  provider text not null check (provider in ('midtrans', 'xendit')),
  provider_transaction_id text not null unique,
  amount numeric(12, 2) not null check (amount > 0),
  status text not null check (status in ('pending', 'paid', 'expired', 'failed', 'refunded')),
  created_at timestamptz not null default now()
);

create index if not exists payment_transactions_invoice_id_created_at_idx
  on public.payment_transactions (invoice_id, created_at desc);
alter table public.payment_transactions enable row level security;
revoke all on public.payment_transactions from public, anon, authenticated;
