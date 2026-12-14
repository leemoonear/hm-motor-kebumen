alter table public.staff_roles
  drop constraint if exists staff_roles_role_check;

alter table public.staff_roles
  add constraint staff_roles_role_check
  check (role in (
    'super_admin',
    'owner',
    'manager',
    'admin',
    'cashier',
    'mechanic',
    'mekanik'
  ));

alter table public.invoices
  drop constraint if exists invoices_payment_status_check;

alter table public.invoices
  add constraint invoices_payment_status_check
  check (payment_status in (
    'Draft',
    'Belum Bayar',
    'Sebagian',
    'Dibayar',
    'Kedaluwarsa',
    'Gagal',
    'Dibatalkan',
    'Refund'
  ));

create sequence if not exists public.invoice_number_seq;

create table public.invoice_items (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid not null references public.invoices (id) on delete cascade,
  item_type text not null check (item_type in ('service', 'part', 'labor', 'fee', 'discount', 'tax')),
  description text not null check (char_length(trim(description)) between 1 and 250),
  quantity numeric(12, 3) not null check (quantity > 0),
  unit_price numeric(12, 2) not null check (unit_price >= 0),
  line_total numeric(12, 2) generated always as (
    round(quantity * unit_price, 2) *
    case when item_type = 'discount' then -1 else 1 end
  ) stored,
  created_at timestamptz not null default now()
);

create index invoice_items_invoice_id_idx
  on public.invoice_items (invoice_id, created_at, id);

alter table public.invoice_items enable row level security;
revoke all on public.invoice_items from anon, authenticated;
grant select, insert on public.invoice_items to authenticated;

drop policy if exists "Customers can read own invoices and staff can read all" on public.invoices;
create policy "Customers and finance staff can read invoices"
  on public.invoices for select
  to authenticated
  using (
    customer_id = (select auth.uid())
    or exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

create policy "Customers and staff can read invoice items"
  on public.invoice_items for select
  to authenticated
  using (
    exists (
      select 1
      from public.invoices i
      where i.id = invoice_items.invoice_id
        and (
          i.customer_id = (select auth.uid())
          or exists (
            select 1
            from public.staff_roles r
            where r.user_id = (select auth.uid())
              and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
          )
        )
    )
  );

drop policy if exists "Staff can create invoices" on public.invoices;
drop policy if exists "Invoice staff can add invoice items" on public.invoice_items;
revoke insert on public.invoices, public.invoice_items from authenticated;

drop policy if exists "Staff can update invoices" on public.invoices;
create policy "Staff can update invoices"
  on public.invoices for update
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  )
  with check (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

revoke update on public.invoices from authenticated;
grant update (payment_status, updated_at) on public.invoices to authenticated;

create table public.invoice_payments (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid not null references public.invoices (id) on delete restrict,
  amount numeric(12, 2) not null check (amount > 0 and amount = trunc(amount)),
  payment_method text not null check (
    payment_method in ('cash', 'bank_transfer', 'qris', 'e_wallet', 'credit_card', 'other')
  ),
  status text not null default 'paid'
    check (status in ('pending', 'paid', 'failed', 'refunded')),
  provider text,
  provider_transaction_id text,
  reference text,
  expires_at timestamptz,
  received_by uuid default auth.uid() references auth.users (id) on delete set null,
  created_at timestamptz not null default now(),
  check (
    (provider is null and provider_transaction_id is null)
    or (provider is not null and provider_transaction_id is not null)
  )
);

create unique index invoice_payments_provider_transaction_uidx
  on public.invoice_payments (provider, provider_transaction_id)
  where provider is not null and provider_transaction_id is not null;
create unique index invoice_payments_one_pending_midtrans_uidx
  on public.invoice_payments (invoice_id)
  where provider = 'midtrans' and status = 'pending';
create index invoice_payments_invoice_id_created_at_idx
  on public.invoice_payments (invoice_id, created_at desc);

alter table public.invoice_payments enable row level security;
revoke all on public.invoice_payments from anon, authenticated;
grant select, insert, update on public.invoice_payments to authenticated;
revoke update on public.invoice_payments from authenticated;
grant update (status, reference)
  on public.invoice_payments to authenticated;

create policy "Customers and staff can read invoice payments"
  on public.invoice_payments for select
  to authenticated
  using (
    exists (
      select 1
      from public.invoices i
      where i.id = invoice_payments.invoice_id
        and (
          i.customer_id = (select auth.uid())
          or exists (
            select 1
            from public.staff_roles r
            where r.user_id = (select auth.uid())
              and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
          )
        )
    )
  );

create policy "Invoice staff can record payments"
  on public.invoice_payments for insert
  to authenticated
  with check (
    received_by = (select auth.uid())
    and
    provider is null
    and status = 'paid'
    and
    exists (
      select 1
      from public.invoices i
      join public.staff_roles r on r.user_id = (select auth.uid())
      where i.id = invoice_payments.invoice_id
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

create policy "Invoice managers can update payment records"
  on public.invoice_payments for update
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

create or replace function public.apply_invoice_payment()
returns trigger
language plpgsql
set search_path = ''
as $$
declare
  v_invoice public.invoices%rowtype;
  v_paid numeric(12, 2);
begin
  if tg_op = 'UPDATE' then
    if new.invoice_id <> old.invoice_id then
      raise exception 'A payment cannot be moved to another invoice';
    end if;
    if old.status = 'refunded' and new.status <> 'refunded' then
      raise exception 'A refunded payment cannot be reactivated';
    end if;
  end if;

  select *
    into v_invoice
    from public.invoices
    where id = new.invoice_id
    for update;

  if not found then
    raise exception 'Invoice not found';
  end if;

  if tg_op = 'UPDATE' then
    select coalesce(sum(p.amount), 0)
      into v_paid
      from public.invoice_payments p
      where p.invoice_id = new.invoice_id
        and p.status = 'paid'
        and p.id <> old.id;
  else
    select coalesce(sum(p.amount), 0)
      into v_paid
      from public.invoice_payments p
      where p.invoice_id = new.invoice_id
        and p.status = 'paid';
  end if;

  if new.status = 'paid' and new.provider is null and exists (
    select 1
    from public.invoice_payments p
    where p.invoice_id = new.invoice_id
      and p.provider = 'midtrans'
      and p.status = 'pending'
      and (p.expires_at is null or p.expires_at > now())
      and (tg_op <> 'UPDATE' or p.id <> new.id)
  ) then
    raise exception 'An active online checkout must finish or expire before recording an offline payment';
  end if;

  if new.status = 'pending' and new.provider = 'midtrans'
    and v_invoice.deposit_amount + v_paid + new.amount > v_invoice.amount then
    raise exception 'Invoice balance changed before checkout could be created';
  end if;

  if new.status = 'paid' then
    v_paid := v_paid + new.amount;
    if v_invoice.deposit_amount + v_paid > v_invoice.amount then
      raise exception 'Payment exceeds the invoice balance';
    end if;
  end if;

  update public.invoices
    set payment_status = case
      when v_invoice.deposit_amount + v_paid >= v_invoice.amount then 'Dibayar'
      when v_invoice.deposit_amount + v_paid > 0 then 'Sebagian'
      else 'Belum Bayar'
    end,
    updated_at = now()
    where id = new.invoice_id;

  return new;
end;
$$;

create trigger invoice_payments_apply_status
  before insert or update on public.invoice_payments
  for each row execute function public.apply_invoice_payment();

revoke all on function public.apply_invoice_payment() from public, anon, authenticated;

create or replace function public.create_invoice(
  p_booking_id text,
  p_description text,
  p_items jsonb,
  p_due_at timestamptz default null,
  p_initial_payment numeric default 0,
  p_payment_method text default null,
  p_payment_reference text default null
)
returns table (invoice_id uuid, invoice_number text)
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_customer_id uuid;
  v_invoice_id uuid;
  v_invoice_number text;
  v_amount numeric(12, 2);
  v_item_count integer;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception 'Invoice access denied' using errcode = '42501';
  end if;

  if p_description is null or char_length(trim(p_description)) not between 1 and 500 then
    raise exception 'Invoice description must contain 1 to 500 characters';
  end if;
  if p_items is null or jsonb_typeof(p_items) <> 'array' or jsonb_array_length(p_items) = 0 then
    raise exception 'At least one invoice item is required';
  end if;
  if p_initial_payment is null or p_initial_payment < 0 then
    raise exception 'Initial payment must not be negative';
  end if;
  if p_initial_payment <> trunc(p_initial_payment) then
    raise exception 'Payment amounts must use whole rupiah';
  end if;
  if p_initial_payment > 0 and (
    p_payment_method is null
    or p_payment_method not in ('cash', 'bank_transfer', 'qris', 'e_wallet', 'credit_card', 'other')
  ) then
    raise exception 'Select a valid method for the received payment';
  end if;

  if exists (
    select 1
    from jsonb_to_recordset(p_items) as x(
      item_type text,
      description text,
      quantity numeric,
      unit_price numeric
    )
    where x.item_type not in ('service', 'part', 'labor', 'fee', 'discount', 'tax')
      or x.description is null
      or char_length(trim(x.description)) not between 1 and 250
      or x.quantity is null
      or x.quantity <= 0
      or x.unit_price is null
      or x.unit_price < 0
  ) then
    raise exception 'One or more invoice items are invalid';
  end if;

  select count(*),
    coalesce(sum(
      round(x.quantity * x.unit_price, 2)
      * case when x.item_type = 'discount' then -1 else 1 end
    ), 0)
    into v_item_count, v_amount
    from jsonb_to_recordset(p_items) as x(
      item_type text,
      description text,
      quantity numeric,
      unit_price numeric
    );

  if v_item_count = 0 or v_amount <= 0 then
    raise exception 'Invoice total must be greater than zero';
  end if;
  if v_amount <> trunc(v_amount) then
    raise exception 'Invoice totals must use whole rupiah';
  end if;
  if p_initial_payment > v_amount then
    raise exception 'Initial payment cannot exceed the invoice total';
  end if;

  select b.customer_id
    into v_customer_id
    from public.bookings b
    where b.id = p_booking_id
    for update;

  if v_customer_id is null then
    raise exception 'Booking must belong to a registered customer';
  end if;

  v_invoice_number := 'HM-' || to_char(now() at time zone 'UTC', 'YYYYMM')
    || '-' || lpad(nextval('public.invoice_number_seq')::text, 6, '0');
  v_invoice_id := gen_random_uuid();

  insert into public.invoices (
    id,
    invoice_number,
    booking_id,
    customer_id,
    amount,
    deposit_amount,
    payment_status,
    due_at,
    description
  ) values (
    v_invoice_id,
    v_invoice_number,
    p_booking_id,
    v_customer_id,
    v_amount,
    0,
    'Belum Bayar',
    p_due_at,
    trim(p_description)
  );

  insert into public.invoice_items (invoice_id, item_type, description, quantity, unit_price)
    select
      v_invoice_id,
      x.item_type,
      trim(x.description),
      x.quantity,
      x.unit_price
    from jsonb_to_recordset(p_items) as x(
      item_type text,
      description text,
      quantity numeric,
      unit_price numeric
    );

  if p_initial_payment > 0 then
    insert into public.invoice_payments (
      invoice_id,
      amount,
      payment_method,
      status,
      reference,
      received_by
    ) values (
      v_invoice_id,
      p_initial_payment,
      p_payment_method,
      'paid',
      nullif(trim(p_payment_reference), ''),
      (select auth.uid())
    );
  end if;

  return query select v_invoice_id, v_invoice_number;
end;
$$;

revoke all on function public.create_invoice(text, text, jsonb, timestamptz, numeric, text, text)
  from public, anon;
grant execute on function public.create_invoice(text, text, jsonb, timestamptz, numeric, text, text)
  to authenticated;

create table public.expenses (
  id uuid primary key default gen_random_uuid(),
  category text not null check (char_length(trim(category)) between 1 and 100),
  description text not null check (char_length(trim(description)) between 1 and 500),
  amount numeric(12, 2) not null check (amount > 0 and amount = trunc(amount)),
  payment_method text not null check (
    payment_method in ('cash', 'bank_transfer', 'qris', 'e_wallet', 'credit_card', 'other')
  ),
  reference text,
  incurred_at timestamptz not null default now(),
  recorded_by uuid not null default auth.uid() references auth.users (id) on delete restrict,
  created_at timestamptz not null default now()
);

create index expenses_incurred_at_idx
  on public.expenses (incurred_at desc);

alter table public.expenses enable row level security;
revoke all on public.expenses from anon, authenticated;
grant select, insert on public.expenses to authenticated;

create policy "Managers can view expenses"
  on public.expenses for select
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

create policy "Managers can record expenses"
  on public.expenses for insert
  to authenticated
  with check (
    recorded_by = (select auth.uid())
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );