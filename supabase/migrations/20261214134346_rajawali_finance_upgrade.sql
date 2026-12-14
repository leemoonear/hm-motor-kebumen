-- NEW RAJAWALI MOTOR finance upgrade: controlled categories, transaction
-- numbers, paid_at, snapshots, dashboard RPC v2, expense void, invoice
-- draft edit/cancel, and an expense-receipts bucket. No data is deleted.

create sequence if not exists public.payment_txn_seq;
create sequence if not exists public.expense_txn_seq;

alter table public.invoices
  add column if not exists created_by uuid references auth.users (id) on delete set null,
  add column if not exists customer_name_snapshot text,
  add column if not exists customer_phone_snapshot text,
  add column if not exists customer_address_snapshot text,
  add column if not exists vehicle_brand_snapshot text,
  add column if not exists vehicle_model_snapshot text,
  add column if not exists vehicle_plate_snapshot text,
  add column if not exists cancelled_at timestamptz,
  add column if not exists cancelled_by uuid references auth.users (id) on delete set null,
  add column if not exists cancellation_reason text;

alter table public.invoice_items
  add column if not exists category text,
  add column if not exists unit text;

alter table public.invoice_items
  add constraint invoice_items_category_allowed check (
    category is null or category in (
      'Servis Umum', 'Servis Mesin', 'Servis AC', 'Modifikasi', 'Body & Cat',
      'Kelistrikan', 'Sparepart', 'Aksesori', 'Jasa Tenaga Kerja', 'Lainnya'
    )
  ) not valid;

alter table public.invoice_payments
  add column if not exists transaction_number text,
  add column if not exists paid_at timestamptz,
  add column if not exists notes text;

alter table public.expenses
  add column if not exists transaction_number text,
  add column if not exists supplier_id uuid references public.suppliers (id) on delete set null,
  add column if not exists recipient_name text,
  add column if not exists attachment_path text,
  add column if not exists status text not null default 'recorded'
    check (status in ('recorded', 'voided')),
  add column if not exists payment_status text not null default 'paid'
    check (payment_status in ('paid', 'unpaid')),
  add column if not exists notes text,
  add column if not exists voided_at timestamptz,
  add column if not exists voided_by uuid references auth.users (id) on delete set null,
  add column if not exists void_reason text;

alter table public.expenses
  add constraint expenses_category_allowed check (
    category in (
      'Sparepart', 'Perlengkapan Bengkel', 'Peralatan', 'Perawatan Peralatan',
      'Gaji Karyawan', 'Insentif Staf', 'Listrik', 'Air', 'Internet', 'Sewa',
      'Transportasi', 'Operasional Kendaraan', 'Marketing', 'Iklan',
      'Administrasi', 'Pajak & Retribusi', 'Pembayaran Supplier',
      'Perawatan Operasional', 'Lainnya'
    )
  ) not valid;

create unique index if not exists invoice_payments_transaction_number_idx
  on public.invoice_payments (transaction_number) where transaction_number is not null;
create unique index if not exists expenses_transaction_number_idx
  on public.expenses (transaction_number) where transaction_number is not null;

create or replace function public.set_finance_transaction_defaults()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if tg_table_name = 'invoice_payments' then
    if new.transaction_number is null then
      new.transaction_number := 'PAY-' || to_char(now() at time zone 'UTC', 'YYYYMM')
        || '-' || lpad(nextval('public.payment_txn_seq')::text, 6, '0');
    end if;
    if new.status = 'paid' and new.paid_at is null then
      new.paid_at := now();
    end if;
  elsif tg_table_name = 'expenses' then
    if new.transaction_number is null then
      new.transaction_number := 'EXP-' || to_char(now() at time zone 'UTC', 'YYYYMM')
        || '-' || lpad(nextval('public.expense_txn_seq')::text, 6, '0');
    end if;
    if new.status = 'voided' and new.voided_at is null then
      new.voided_at := now();
      new.voided_by := (select auth.uid());
    end if;
  end if;
  return new;
end;
$$;

drop trigger if exists set_finance_transaction_defaults on public.invoice_payments;
create trigger set_finance_transaction_defaults
  before insert or update on public.invoice_payments
  for each row execute function public.set_finance_transaction_defaults();

drop trigger if exists set_finance_transaction_defaults on public.expenses;
create trigger set_finance_transaction_defaults
  before insert or update on public.expenses
  for each row execute function public.set_finance_transaction_defaults();

-- Backfill transaction numbers and receipt timestamps for existing rows.
do $$
declare r record;
begin
  for r in select id from public.invoice_payments where transaction_number is null order by created_at loop
    update public.invoice_payments
    set transaction_number = 'PAY-' || to_char(now() at time zone 'UTC', 'YYYYMM') || '-' || lpad(nextval('public.payment_txn_seq')::text, 6, '0')
    where id = r.id;
  end loop;
  for r in select id from public.expenses where transaction_number is null order by created_at loop
    update public.expenses
    set transaction_number = 'EXP-' || to_char(now() at time zone 'UTC', 'YYYYMM') || '-' || lpad(nextval('public.expense_txn_seq')::text, 6, '0')
    where id = r.id;
  end loop;
end;
$$;

update public.invoice_payments
set paid_at = created_at
where status = 'paid' and paid_at is null;

-- Backfill ledger rows for fully/partially paid legacy invoices that have no
-- paid payment row yet, so the legacy income fallback can be retired by the
-- dashboard RPC v2 without changing historical totals.
insert into public.invoice_payments (invoice_id, amount, payment_method, status, reference, paid_at, notes)
select
  i.id,
  case when i.payment_status = 'Dibayar' then i.amount else i.deposit_amount end,
  'other', 'paid', 'legacy-backfill', i.created_at,
  'Saldo awal hasil migrasi dashboard keuangan NEW RAJAWALI MOTOR'
from public.invoices i
where i.payment_status not in ('Draft', 'Dibatalkan', 'Gagal', 'Refund')
  and (case when i.payment_status = 'Dibayar' then i.amount else i.deposit_amount end) > 0
  and not exists (
    select 1 from public.invoice_payments p
    where p.invoice_id = i.id and p.status = 'paid'
  );

-- Staff must not flip invoice payment status directly; the ledger trigger
-- remains the only path that derives payment_status from payments.
revoke update (payment_status) on public.invoices from authenticated;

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
  v_snap_name text;
  v_snap_phone text;
  v_snap_brand text;
  v_snap_model text;
  v_snap_plate text;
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

  select b.customer_id, b.name, b.phone, b.brand, b.model, b.plate
    into v_customer_id, v_snap_name, v_snap_phone, v_snap_brand, v_snap_model, v_snap_plate
    from public.bookings b
    where b.id = p_booking_id
    for update;

  if v_customer_id is null then
    raise exception 'Booking must belong to a registered customer';
  end if;

  v_invoice_number := 'RJW-' || to_char(now() at time zone 'UTC', 'YYYYMM')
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
    description,
    created_by,
    customer_name_snapshot,
    customer_phone_snapshot,
    vehicle_brand_snapshot,
    vehicle_model_snapshot,
    vehicle_plate_snapshot
  ) values (
    v_invoice_id,
    v_invoice_number,
    p_booking_id,
    v_customer_id,
    v_amount,
    0,
    'Belum Bayar',
    p_due_at,
    trim(p_description),
    (select auth.uid()),
    v_snap_name,
    v_snap_phone,
    v_snap_brand,
    v_snap_model,
    v_snap_plate
  );

  insert into public.invoice_items (invoice_id, item_type, description, quantity, unit_price, category, unit)
    select
      v_invoice_id,
      x.item_type,
      trim(x.description),
      x.quantity,
      x.unit_price,
      nullif(trim(coalesce(x.category, '')), ''),
      nullif(trim(coalesce(x.unit, '')), '')
    from jsonb_to_recordset(p_items) as x(
      item_type text,
      description text,
      quantity numeric,
      unit_price numeric,
      category text,
      unit text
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

create or replace function public.get_financial_dashboard(p_start_date date, p_end_date date)
returns table (
  income_cash numeric,
  expense_total numeric,
  net_total numeric,
  receivable_total numeric,
  payable_total numeric,
  cash_balance numeric,
  bank_balance numeric,
  qris_balance numeric,
  ewallet_balance numeric,
  other_balance numeric,
  income_by_method jsonb,
  revenue_by_category jsonb,
  expense_by_category jsonb
)
language plpgsql
stable
security invoker
set search_path = ''
as $$
declare
  v_start_at timestamptz;
  v_end_at timestamptz;
begin
  if p_start_date is null or p_end_date is null or p_start_date > p_end_date
     or p_end_date - p_start_date > 365 then
    raise exception using errcode = '22023', message = 'A valid range up to 366 days is required';
  end if;
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception using errcode = '42501', message = 'Financial report access denied';
  end if;

  v_start_at := p_start_date::timestamp at time zone 'Asia/Jakarta';
  v_end_at := (p_end_date + 1)::timestamp at time zone 'Asia/Jakarta';

  return query
  with paid_movements as (
    select payment_method, amount from public.invoice_payments where status = 'paid'
  ),
  paid_expenses as (
    select payment_method, amount from public.expenses
    where status = 'recorded' and payment_status = 'paid'
  )
  select
    (select coalesce(sum(amount), 0) from public.invoice_payments
      where status = 'paid' and paid_at >= v_start_at and paid_at < v_end_at),
    (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and incurred_at >= v_start_at and incurred_at < v_end_at),
    (select coalesce(sum(amount), 0) from public.invoice_payments
      where status = 'paid' and paid_at >= v_start_at and paid_at < v_end_at)
      - (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and incurred_at >= v_start_at and incurred_at < v_end_at),
    (select coalesce(sum(greatest(i.amount - coalesce(i.deposit_amount, 0) - coalesce(paid.amount, 0), 0)), 0)
      from public.invoices i
      left join (
        select invoice_id, sum(amount) amount from public.invoice_payments where status = 'paid' group by invoice_id
      ) paid on paid.invoice_id = i.id
      where i.payment_status in ('Belum Bayar', 'Sebagian')),
    (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and payment_status = 'unpaid' and supplier_id is not null),
    (select coalesce((select sum(amount) from paid_movements where payment_method = 'cash'), 0)
      - coalesce((select sum(amount) from paid_expenses where payment_method = 'cash'), 0)),
    (select coalesce((select sum(amount) from paid_movements where payment_method in ('bank_transfer', 'credit_card')), 0)
      - coalesce((select sum(amount) from paid_expenses where payment_method in ('bank_transfer', 'credit_card')), 0)),
    (select coalesce((select sum(amount) from paid_movements where payment_method = 'qris'), 0)
      - coalesce((select sum(amount) from paid_expenses where payment_method = 'qris'), 0)),
    (select coalesce((select sum(amount) from paid_movements where payment_method = 'e_wallet'), 0)
      - coalesce((select sum(amount) from paid_expenses where payment_method = 'e_wallet'), 0)),
    (select coalesce((select sum(amount) from paid_movements where payment_method = 'other'), 0)
      - coalesce((select sum(amount) from paid_expenses where payment_method = 'other'), 0)),
    (select coalesce(jsonb_object_agg(payment_method, total), '{}'::jsonb) from (
      select payment_method, sum(amount) total from public.invoice_payments
      where status = 'paid' and paid_at >= v_start_at and paid_at < v_end_at group by payment_method
    ) m),
    (select coalesce(jsonb_object_agg(category, total), '{}'::jsonb) from (
      select coalesce(it.category, 'Lainnya') category, sum(it.line_total) total
      from public.invoice_items it
      join public.invoices i on i.id = it.invoice_id
      where i.created_at >= v_start_at and i.created_at < v_end_at
        and i.payment_status not in ('Draft', 'Dibatalkan', 'Gagal', 'Refund')
      group by coalesce(it.category, 'Lainnya')
    ) c),
    (select coalesce(jsonb_object_agg(category, total), '{}'::jsonb) from (
      select category, sum(amount) total from public.expenses
      where status = 'recorded' and incurred_at >= v_start_at and incurred_at < v_end_at group by category
    ) e);
end;
$$;

revoke all on function public.get_financial_dashboard(date, date) from public, anon;
grant execute on function public.get_financial_dashboard(date, date) to authenticated;

create or replace function public.void_expense(p_expense_id uuid, p_reason text)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare v_status text;
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin')
  ) then
    raise exception using errcode = '42501', message = 'Expense void access denied';
  end if;
  if p_reason is null or char_length(trim(p_reason)) not between 1 and 500 then
    raise exception using errcode = '22023', message = 'Void reason is required';
  end if;
  select status into v_status from public.expenses where id = p_expense_id for update;
  if v_status is null then raise exception using errcode = '22023', message = 'Expense not found'; end if;
  if v_status <> 'recorded' then raise exception using errcode = '22023', message = 'Expense is already voided'; end if;
  update public.expenses
  set status = 'voided', voided_at = now(), voided_by = (select auth.uid()), void_reason = trim(p_reason)
  where id = p_expense_id;
  return p_expense_id;
end;
$$;

revoke all on function public.void_expense(uuid, text) from public, anon;
grant execute on function public.void_expense(uuid, text) to authenticated;

create or replace function public.cancel_invoice(p_invoice_id uuid, p_reason text)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare v_status text; v_paid numeric;
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin')
  ) then
    raise exception using errcode = '42501', message = 'Invoice cancel access denied';
  end if;
  if p_reason is null or char_length(trim(p_reason)) not between 1 and 500 then
    raise exception using errcode = '22023', message = 'Cancel reason is required';
  end if;
  select payment_status into v_status from public.invoices where id = p_invoice_id for update;
  if v_status is null then raise exception using errcode = '22023', message = 'Invoice not found'; end if;
  if v_status = 'Dibatalkan' then raise exception using errcode = '22023', message = 'Invoice is already cancelled'; end if;
  select coalesce(sum(amount), 0) into v_paid from public.invoice_payments
  where invoice_id = p_invoice_id and status = 'paid';
  if v_paid > 0 then
    raise exception using errcode = '22023', message = 'Invoice with paid payments cannot be cancelled; void the payments first';
  end if;
  update public.invoices
  set payment_status = 'Dibatalkan', cancelled_at = now(), cancelled_by = (select auth.uid()),
      cancellation_reason = trim(p_reason), updated_at = now()
  where id = p_invoice_id;
  return p_invoice_id;
end;
$$;

revoke all on function public.cancel_invoice(uuid, text) from public, anon;
grant execute on function public.cancel_invoice(uuid, text) to authenticated;

create or replace function public.update_invoice_draft(
  p_invoice_id uuid,
  p_description text,
  p_items jsonb,
  p_due_at timestamptz default null,
  p_payment_method text default null
)
returns table (invoice_id uuid, invoice_number text, amount numeric)
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_status text;
  v_number text;
  v_amount numeric;
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception using errcode = '42501', message = 'Invoice access denied';
  end if;
  if p_description is null or char_length(trim(p_description)) not between 1 and 500 then
    raise exception using errcode = '22023', message = 'Invoice description must contain 1 to 500 characters';
  end if;
  if p_items is null or jsonb_typeof(p_items) <> 'array' or jsonb_array_length(p_items) = 0 then
    raise exception 'At least one invoice item is required';
  end if;
  if p_payment_method is not null and p_payment_method not in ('all', 'bank_transfer', 'qris', 'e_wallet', 'credit_card') then
    raise exception using errcode = '22023', message = 'Invalid payment method';
  end if;

  select payment_status, invoice_number into v_status, v_number
  from public.invoices where id = p_invoice_id for update;
  if v_status is null then raise exception using errcode = '22023', message = 'Invoice not found'; end if;
  if v_status <> 'Draft' then
    raise exception using errcode = '22023', message = 'Only draft invoices can be edited';
  end if;

  delete from public.invoice_items where invoice_id = p_invoice_id;
  insert into public.invoice_items (invoice_id, item_type, description, quantity, unit_price, category, unit)
    select
      p_invoice_id,
      x.item_type,
      trim(x.description),
      x.quantity,
      x.unit_price,
      nullif(trim(coalesce(x.category, '')), ''),
      nullif(trim(coalesce(x.unit, '')), '')
    from jsonb_to_recordset(p_items) as x(
      item_type text,
      description text,
      quantity numeric,
      unit_price numeric,
      category text,
      unit text
    );

  select coalesce(sum(line_total), 0) into v_amount
  from public.invoice_items where invoice_id = p_invoice_id;
  if v_amount <= 0 or v_amount <> trunc(v_amount) then
    raise exception using errcode = '22023', message = 'Invoice totals must use whole rupiah';
  end if;

  update public.invoices
  set description = trim(p_description),
      amount = v_amount,
      due_at = p_due_at,
      payment_method = coalesce(nullif(trim(coalesce(p_payment_method, '')), ''), payment_method),
      updated_at = now()
  where id = p_invoice_id;

  return query select p_invoice_id, v_number, v_amount;
end;
$$;

revoke all on function public.update_invoice_draft(uuid, text, jsonb, timestamptz, text) from public, anon;
grant execute on function public.update_invoice_draft(uuid, text, jsonb, timestamptz, text) to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'expense-receipts', 'expense-receipts', false, 5242880,
  array['image/jpeg', 'image/png', 'application/pdf']
)
on conflict (id) do update
set public = false,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

create policy "Staff upload expense receipts"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'expense-receipts'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and exists (
      select 1 from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

create policy "Finance staff read expense receipts"
  on storage.objects for select
  to authenticated
  using (
    bucket_id = 'expense-receipts'
    and (
      (storage.foldername(name))[1] = (select auth.uid())::text
      or exists (
        select 1 from public.staff_roles r
        where r.user_id = (select auth.uid())
          and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
      )
    )
  );

create policy "Staff delete own expense receipts"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id = 'expense-receipts'
    and (storage.foldername(name))[1] = (select auth.uid())::text
  );

notify pgrst, 'reload schema';
