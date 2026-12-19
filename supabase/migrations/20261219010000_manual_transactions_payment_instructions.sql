-- NEW RAJAWALI MOTOR: transaksi manual/walk-in, instruksi pembayaran per
-- transaksi, dan integrasi ke satu sistem pembukuan.
--
-- Prinsip:
--   * Transaksi aplikasi tetap memakai invoices/invoice_payments.
--   * Transaksi walk-in masuk ke manual_transactions + items + payments.
--   * Kas masuk/keluar kedua sumber dibaca dari view yang SAMA
--     (finance_income_events / finance_expense_events), sehingga dashboard,
--     ringkasan harian, dan ekspor PDF/Excel/Word tidak menghitung ganda.
--   * Hanya pembayaran yang benar-benar diterima yang menjadi arus kas.
--     Sisa tagihan manual menjadi piutang/utang, bukan kas.
--   * Tidak ada data lama yang diubah atau dihapus.

-- ---------------------------------------------------------------------------
-- 1. Penomoran transaksi manual
-- ---------------------------------------------------------------------------
create sequence if not exists public.manual_txn_seq;

-- ---------------------------------------------------------------------------
-- 2. Tabel transaksi manual
-- ---------------------------------------------------------------------------
create table if not exists public.manual_transactions (
  id uuid primary key default gen_random_uuid(),
  transaction_number text not null unique,
  kind text not null check (kind in ('income', 'expense')),
  source text not null default 'manual' check (source in ('manual', 'adjustment')),
  status text not null default 'recorded' check (status in ('recorded', 'voided')),
  customer_id uuid references auth.users (id) on delete set null,
  customer_name text,
  customer_phone text,
  customer_address text,
  vehicle_brand text,
  vehicle_model text,
  vehicle_plate text,
  vehicle_notes text,
  description text not null check (char_length(trim(description)) between 1 and 500),
  category text,
  total_amount numeric(14, 0) not null check (total_amount > 0),
  paid_amount numeric(14, 0) not null default 0 check (paid_amount >= 0),
  payment_status text not null default 'unpaid' check (payment_status in ('paid', 'partial', 'unpaid')),
  due_at timestamptz,
  notes text check (notes is null or char_length(notes) <= 1000),
  attachment_path text,
  created_by uuid references auth.users (id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  voided_at timestamptz,
  voided_by uuid references auth.users (id) on delete set null,
  void_reason text,
  constraint manual_transactions_paid_lte_total check (paid_amount <= total_amount),
  constraint manual_transactions_void_consistent check (
    (status = 'recorded' and voided_at is null and voided_by is null)
    or (status = 'voided' and voided_at is not null and void_reason is not null)
  )
);

create index if not exists manual_transactions_created_idx
  on public.manual_transactions (created_at desc);
create index if not exists manual_transactions_kind_created_idx
  on public.manual_transactions (kind, created_at desc);
create index if not exists manual_transactions_plate_idx
  on public.manual_transactions (upper(vehicle_plate));
create index if not exists manual_transactions_customer_name_idx
  on public.manual_transactions (lower(customer_name));

create table if not exists public.manual_transaction_items (
  id uuid primary key default gen_random_uuid(),
  transaction_id uuid not null references public.manual_transactions (id) on delete cascade,
  category text not null check (char_length(trim(category)) between 1 and 100),
  description text not null check (char_length(trim(description)) between 1 and 250),
  quantity numeric(12, 3) not null default 1 check (quantity > 0),
  unit_price numeric(14, 2) not null check (unit_price >= 0),
  discount numeric(14, 2) not null default 0 check (discount >= 0),
  tax numeric(14, 2) not null default 0 check (tax >= 0),
  line_total numeric(14, 0) not null check (line_total >= 0),
  created_at timestamptz not null default now()
);

create index if not exists manual_transaction_items_transaction_idx
  on public.manual_transaction_items (transaction_id);

create table if not exists public.manual_transaction_payments (
  id uuid primary key default gen_random_uuid(),
  transaction_id uuid not null references public.manual_transactions (id) on delete cascade,
  amount numeric(14, 0) not null check (amount > 0),
  payment_method text not null check (payment_method in ('cash', 'bank_transfer', 'qris', 'e_wallet', 'credit_card', 'other')),
  status text not null default 'paid' check (status in ('paid', 'voided')),
  paid_at timestamptz not null default now(),
  reference text,
  notes text,
  created_by uuid references auth.users (id) on delete set null,
  created_at timestamptz not null default now(),
  voided_at timestamptz,
  voided_by uuid references auth.users (id) on delete set null
);

create index if not exists manual_transaction_payments_transaction_idx
  on public.manual_transaction_payments (transaction_id, paid_at);
create index if not exists manual_transaction_payments_event_idx
  on public.manual_transaction_payments (status, paid_at);

create table if not exists public.manual_transaction_audit (
  id bigint generated always as identity primary key,
  transaction_id uuid not null references public.manual_transactions (id) on delete cascade,
  action text not null check (action in ('created', 'payment_added', 'updated', 'voided')),
  actor_id uuid references auth.users (id) on delete set null,
  reason text,
  details jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create index if not exists manual_transaction_audit_transaction_idx
  on public.manual_transaction_audit (transaction_id, created_at desc);

-- ---------------------------------------------------------------------------
-- 3. RLS: staf keuangan dapat membaca; semua penulisan lewat RPC di bawah.
-- ---------------------------------------------------------------------------
alter table public.manual_transactions enable row level security;
alter table public.manual_transaction_items enable row level security;
alter table public.manual_transaction_payments enable row level security;
alter table public.manual_transaction_audit enable row level security;

revoke all on public.manual_transactions, public.manual_transaction_items,
  public.manual_transaction_payments, public.manual_transaction_audit
  from anon, authenticated;

grant select on public.manual_transactions, public.manual_transaction_items,
  public.manual_transaction_payments, public.manual_transaction_audit
  to authenticated;

drop policy if exists "Finance staff and linked customers read manual transactions" on public.manual_transactions;
create policy "Finance staff and linked customers read manual transactions"
  on public.manual_transactions for select to authenticated
  using (
    customer_id = (select auth.uid())
    or exists (
      select 1 from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

drop policy if exists "Finance staff read manual transaction items" on public.manual_transaction_items;
create policy "Finance staff read manual transaction items"
  on public.manual_transaction_items for select to authenticated
  using (exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ));

drop policy if exists "Finance staff read manual transaction payments" on public.manual_transaction_payments;
create policy "Finance staff read manual transaction payments"
  on public.manual_transaction_payments for select to authenticated
  using (exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ));

drop policy if exists "Finance staff read manual transaction audit" on public.manual_transaction_audit;
create policy "Finance staff read manual transaction audit"
  on public.manual_transaction_audit for select to authenticated
  using (exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ));

-- ---------------------------------------------------------------------------
-- 4. Helper: total dibayar & status pembayaran diturunkan dari payments.
-- ---------------------------------------------------------------------------
create or replace function private.refresh_manual_transaction_totals(p_transaction_id uuid)
returns void
language plpgsql
set search_path = ''
as $$
declare
  v_total numeric;
  v_paid numeric;
begin
  select total_amount into v_total
  from public.manual_transactions where id = p_transaction_id;
  if v_total is null then return; end if;

  select coalesce(sum(amount), 0) into v_paid
  from public.manual_transaction_payments
  where transaction_id = p_transaction_id and status = 'paid';

  update public.manual_transactions
  set paid_amount = least(v_paid, v_total),
      payment_status = case
        when v_paid <= 0 then 'unpaid'
        when v_paid >= v_total then 'paid'
        else 'partial'
      end,
      updated_at = now()
  where id = p_transaction_id;
end;
$$;

revoke all on function private.refresh_manual_transaction_totals(uuid) from public, anon, authenticated;

-- ---------------------------------------------------------------------------
-- 5. RPC: catat transaksi manual (pemasukan/pengeluaran/penyesuaian)
-- ---------------------------------------------------------------------------
create or replace function public.record_manual_transaction(
  p_kind text,
  p_description text,
  p_items jsonb,
  p_customer_name text default null,
  p_customer_phone text default null,
  p_customer_address text default null,
  p_customer_id uuid default null,
  p_vehicle_brand text default null,
  p_vehicle_model text default null,
  p_vehicle_plate text default null,
  p_vehicle_notes text default null,
  p_due_at timestamptz default null,
  p_initial_payment numeric default 0,
  p_payment_method text default 'cash',
  p_paid_at timestamptz default null,
  p_notes text default null,
  p_source text default 'manual',
  p_attachment_path text default null
)
returns table (transaction_id uuid, transaction_number text, total_amount numeric)
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_id uuid := gen_random_uuid();
  v_number text;
  v_total numeric := 0;
  v_item record;
  v_paid_at timestamptz := coalesce(p_paid_at, now());
  v_initial numeric := coalesce(p_initial_payment, 0);
  v_category text;
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception using errcode = '42501', message = 'Manual transaction access denied';
  end if;
  if p_kind is null or p_kind not in ('income', 'expense') then
    raise exception using errcode = '22023', message = 'Transaction kind must be income or expense';
  end if;
  if p_source is null or p_source not in ('manual', 'adjustment') then
    raise exception using errcode = '22023', message = 'Invalid transaction source';
  end if;
  if p_description is null or char_length(trim(p_description)) not between 1 and 500 then
    raise exception using errcode = '22023', message = 'Description must contain 1 to 500 characters';
  end if;
  if p_notes is not null and char_length(p_notes) > 1000 then
    raise exception using errcode = '22023', message = 'Notes are too long';
  end if;
  if p_items is null or jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) not between 1 and 50 then
    raise exception using errcode = '22023', message = 'A transaction must contain 1 to 50 items';
  end if;
  if exists (
    select 1 from jsonb_to_recordset(p_items) as x(
      category text, description text, quantity numeric, unit_price numeric,
      discount numeric, tax numeric
    )
    where x.category is null or char_length(trim(x.category)) not between 1 and 100
      or x.description is null or char_length(trim(x.description)) not between 1 and 250
      or x.quantity is null or x.quantity <= 0
      or x.unit_price is null or x.unit_price < 0
      or coalesce(x.discount, 0) < 0 or coalesce(x.tax, 0) < 0
  ) then
    raise exception using errcode = '22023', message = 'One or more transaction items are invalid';
  end if;

  select coalesce(sum(round(x.quantity * x.unit_price - coalesce(x.discount, 0) + coalesce(x.tax, 0), 0)), 0),
         min(trim(x.category))
    into v_total, v_category
  from jsonb_to_recordset(p_items) as x(
    category text, description text, quantity numeric, unit_price numeric,
    discount numeric, tax numeric
  );

  if v_total <= 0 then
    raise exception using errcode = '22023', message = 'Transaction total must be greater than zero';
  end if;
  if v_total > 9999999999 then
    raise exception using errcode = '22023', message = 'Transaction total exceeds the system limit';
  end if;
  if v_initial < 0 or v_initial > v_total or v_initial <> trunc(v_initial) then
    raise exception using errcode = '22023', message = 'Received payment must be whole rupiah between zero and the total';
  end if;
  if v_initial > 0 and (
    p_payment_method is null
    or p_payment_method not in ('cash', 'bank_transfer', 'qris', 'e_wallet', 'credit_card', 'other')
  ) then
    raise exception using errcode = '22023', message = 'Select a valid payment method for the received payment';
  end if;
  if v_initial > 0 and v_paid_at > now() + interval '5 minutes' then
    raise exception using errcode = '22023', message = 'Payment date must not be in the future';
  end if;

  v_number := 'RJW-MAN-' || case when p_kind = 'income' then 'IN' else 'OUT' end
    || '-' || to_char(now() at time zone 'Asia/Jakarta', 'YYYYMM')
    || '-' || lpad(nextval('public.manual_txn_seq')::text, 5, '0');

  insert into public.manual_transactions (
    id, transaction_number, kind, source, customer_id, customer_name,
    customer_phone, customer_address, vehicle_brand, vehicle_model,
    vehicle_plate, vehicle_notes, description, category, total_amount,
    due_at, notes, created_by, attachment_path
  ) values (
    v_id, v_number, p_kind, p_source, p_customer_id, nullif(trim(coalesce(p_customer_name, '')), ''),
    nullif(trim(coalesce(p_customer_phone, '')), ''), nullif(trim(coalesce(p_customer_address, '')), ''),
    nullif(trim(coalesce(p_vehicle_brand, '')), ''), nullif(trim(coalesce(p_vehicle_model, '')), ''),
    upper(nullif(trim(coalesce(p_vehicle_plate, '')), '')), nullif(trim(coalesce(p_vehicle_notes, '')), ''),
    trim(p_description), v_category, v_total,
    p_due_at, nullif(trim(coalesce(p_notes, '')), ''), (select auth.uid()),
    nullif(trim(coalesce(p_attachment_path, '')), '')
  );

  for v_item in
    select * from jsonb_to_recordset(p_items) as x(
      category text, description text, quantity numeric, unit_price numeric,
      discount numeric, tax numeric
    )
  loop
    insert into public.manual_transaction_items (
      transaction_id, category, description, quantity, unit_price,
      discount, tax, line_total
    ) values (
      v_id, trim(v_item.category), trim(v_item.description), v_item.quantity,
      v_item.unit_price, coalesce(v_item.discount, 0), coalesce(v_item.tax, 0),
      round(v_item.quantity * v_item.unit_price - coalesce(v_item.discount, 0) + coalesce(v_item.tax, 0), 0)
    );
  end loop;

  if v_initial > 0 then
    insert into public.manual_transaction_payments (
      transaction_id, amount, payment_method, paid_at, created_by
    ) values (v_id, v_initial, p_payment_method, v_paid_at, (select auth.uid()));
  end if;

  perform private.refresh_manual_transaction_totals(v_id);

  insert into public.manual_transaction_audit (transaction_id, action, actor_id, details)
  values (v_id, 'created', (select auth.uid()), jsonb_build_object(
    'kind', p_kind, 'source', p_source, 'total_amount', v_total,
    'initial_payment', v_initial, 'payment_method', p_payment_method
  ));

  return query select v_id, v_number, v_total;
end;
$$;

revoke all on function public.record_manual_transaction(text, text, jsonb, text, text, text, uuid, text, text, text, text, timestamptz, numeric, text, timestamptz, text, text, text)
  from public, anon;
grant execute on function public.record_manual_transaction(text, text, jsonb, text, text, text, uuid, text, text, text, text, timestamptz, numeric, text, timestamptz, text, text, text)
  to authenticated;

-- ---------------------------------------------------------------------------
-- 6. RPC: tambah pembayaran (pelunasan / cicilan)
-- ---------------------------------------------------------------------------
create or replace function public.add_manual_transaction_payment(
  p_transaction_id uuid,
  p_amount numeric,
  p_payment_method text,
  p_paid_at timestamptz default null,
  p_reference text default null,
  p_notes text default null
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_status text;
  v_total numeric;
  v_paid numeric;
  v_payment_id uuid;
  v_paid_at timestamptz := coalesce(p_paid_at, now());
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception using errcode = '42501', message = 'Manual payment access denied';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> trunc(p_amount) then
    raise exception using errcode = '22023', message = 'Payment amount must be a positive whole rupiah value';
  end if;
  if p_payment_method is null
     or p_payment_method not in ('cash', 'bank_transfer', 'qris', 'e_wallet', 'credit_card', 'other') then
    raise exception using errcode = '22023', message = 'Select a valid payment method';
  end if;
  if v_paid_at > now() + interval '5 minutes' then
    raise exception using errcode = '22023', message = 'Payment date must not be in the future';
  end if;

  select status, total_amount into v_status, v_total
  from public.manual_transactions where id = p_transaction_id for update;
  if v_status is null then
    raise exception using errcode = '22023', message = 'Transaction not found';
  end if;
  if v_status <> 'recorded' then
    raise exception using errcode = '22023', message = 'A voided transaction cannot receive payments';
  end if;

  select coalesce(sum(amount), 0) into v_paid
  from public.manual_transaction_payments
  where transaction_id = p_transaction_id and status = 'paid';
  if v_paid + p_amount > v_total then
    raise exception using errcode = '22023', message = 'Payment exceeds the remaining amount';
  end if;

  insert into public.manual_transaction_payments (
    transaction_id, amount, payment_method, paid_at, reference, notes, created_by
  ) values (
    p_transaction_id, p_amount, p_payment_method, v_paid_at,
    nullif(trim(coalesce(p_reference, '')), ''), nullif(trim(coalesce(p_notes, '')), ''),
    (select auth.uid())
  ) returning id into v_payment_id;

  perform private.refresh_manual_transaction_totals(p_transaction_id);

  insert into public.manual_transaction_audit (transaction_id, action, actor_id, details)
  values (p_transaction_id, 'payment_added', (select auth.uid()), jsonb_build_object(
    'payment_id', v_payment_id, 'amount', p_amount, 'payment_method', p_payment_method,
    'paid_at', v_paid_at, 'reference', p_reference
  ));

  return v_payment_id;
end;
$$;

revoke all on function public.add_manual_transaction_payment(uuid, numeric, text, timestamptz, text, text)
  from public, anon;
grant execute on function public.add_manual_transaction_payment(uuid, numeric, text, timestamptz, text, text)
  to authenticated;

-- ---------------------------------------------------------------------------
-- 7. RPC: edit keterangan (bukan nominal) dengan audit trail
-- ---------------------------------------------------------------------------
create or replace function public.update_manual_transaction(
  p_transaction_id uuid,
  p_description text,
  p_customer_name text default null,
  p_customer_phone text default null,
  p_customer_address text default null,
  p_vehicle_brand text default null,
  p_vehicle_model text default null,
  p_vehicle_plate text default null,
  p_due_at timestamptz default null,
  p_notes text default null,
  p_reason text default null
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_before jsonb;
  v_status text;
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin')
  ) then
    raise exception using errcode = '42501', message = 'Manual transaction edit access denied';
  end if;
  if p_reason is null or char_length(trim(p_reason)) not between 1 and 500 then
    raise exception using errcode = '22023', message = 'A reason is required for every change';
  end if;
  if p_description is null or char_length(trim(p_description)) not between 1 and 500 then
    raise exception using errcode = '22023', message = 'Description must contain 1 to 500 characters';
  end if;

  select status, jsonb_build_object(
    'description', description, 'customer_name', customer_name, 'customer_phone', customer_phone,
    'customer_address', customer_address, 'vehicle_brand', vehicle_brand, 'vehicle_model', vehicle_model,
    'vehicle_plate', vehicle_plate, 'due_at', due_at, 'notes', notes
  ) into v_status, v_before
  from public.manual_transactions where id = p_transaction_id for update;
  if v_status is null then
    raise exception using errcode = '22023', message = 'Transaction not found';
  end if;
  if v_status <> 'recorded' then
    raise exception using errcode = '22023', message = 'A voided transaction cannot be edited';
  end if;

  update public.manual_transactions
  set description = trim(p_description),
      customer_name = nullif(trim(coalesce(p_customer_name, '')), ''),
      customer_phone = nullif(trim(coalesce(p_customer_phone, '')), ''),
      customer_address = nullif(trim(coalesce(p_customer_address, '')), ''),
      vehicle_brand = nullif(trim(coalesce(p_vehicle_brand, '')), ''),
      vehicle_model = nullif(trim(coalesce(p_vehicle_model, '')), ''),
      vehicle_plate = upper(nullif(trim(coalesce(p_vehicle_plate, '')), '')),
      due_at = p_due_at,
      notes = nullif(trim(coalesce(p_notes, '')), ''),
      updated_at = now()
  where id = p_transaction_id;

  insert into public.manual_transaction_audit (transaction_id, action, actor_id, reason, details)
  values (p_transaction_id, 'updated', (select auth.uid()), trim(p_reason),
    jsonb_build_object('before', v_before, 'after', jsonb_build_object(
      'description', trim(p_description), 'customer_name', p_customer_name,
      'customer_phone', p_customer_phone, 'customer_address', p_customer_address,
      'vehicle_brand', p_vehicle_brand, 'vehicle_model', p_vehicle_model,
      'vehicle_plate', p_vehicle_plate, 'due_at', p_due_at, 'notes', p_notes
    )));
end;
$$;

revoke all on function public.update_manual_transaction(uuid, text, text, text, text, text, text, text, timestamptz, text, text)
  from public, anon;
grant execute on function public.update_manual_transaction(uuid, text, text, text, text, text, text, text, timestamptz, text, text)
  to authenticated;

-- ---------------------------------------------------------------------------
-- 8. RPC: batalkan transaksi (audit tetap tersimpan)
-- ---------------------------------------------------------------------------
create or replace function public.void_manual_transaction(p_transaction_id uuid, p_reason text)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_status text;
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin')
  ) then
    raise exception using errcode = '42501', message = 'Manual transaction void access denied';
  end if;
  if p_reason is null or char_length(trim(p_reason)) not between 1 and 500 then
    raise exception using errcode = '22023', message = 'A void reason is required';
  end if;

  select status into v_status
  from public.manual_transactions where id = p_transaction_id for update;
  if v_status is null then
    raise exception using errcode = '22023', message = 'Transaction not found';
  end if;
  if v_status <> 'recorded' then
    raise exception using errcode = '22023', message = 'Transaction is already voided';
  end if;

  update public.manual_transaction_payments
  set status = 'voided', voided_at = now(), voided_by = (select auth.uid())
  where transaction_id = p_transaction_id and status = 'paid';

  update public.manual_transactions
  set status = 'voided', voided_at = now(), voided_by = (select auth.uid()),
      void_reason = trim(p_reason), updated_at = now()
  where id = p_transaction_id;

  perform private.refresh_manual_transaction_totals(p_transaction_id);

  insert into public.manual_transaction_audit (transaction_id, action, actor_id, reason)
  values (p_transaction_id, 'voided', (select auth.uid()), trim(p_reason));

  return p_transaction_id;
end;
$$;

revoke all on function public.void_manual_transaction(uuid, text) from public, anon;
grant execute on function public.void_manual_transaction(uuid, text) to authenticated;

-- ---------------------------------------------------------------------------
-- 9. Instruksi pembayaran KHUSUS per transaksi
--    (dipisahkan dari metode pembayaran umum di beranda customer)
-- ---------------------------------------------------------------------------
create table if not exists public.payment_instructions (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid references public.invoices (id) on delete cascade,
  proposal_id uuid references public.billing_proposals (id) on delete cascade,
  manual_transaction_id uuid references public.manual_transactions (id) on delete cascade,
  method text not null check (method in ('bank_transfer', 'qris', 'e_wallet', 'cash', 'midtrans', 'other')),
  provider_name text,
  account_number text,
  account_name text,
  amount numeric(14, 0) check (amount is null or amount >= 0),
  notes text check (notes is null or char_length(notes) <= 1000),
  attachment_path text,
  is_active boolean not null default true,
  created_by uuid references auth.users (id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint payment_instructions_single_target check (
    num_nonnulls(invoice_id, proposal_id, manual_transaction_id) = 1
  ),
  constraint payment_instructions_bank_fields check (
    method not in ('bank_transfer', 'e_wallet', 'other')
    or account_number is not null
  )
);

create unique index if not exists payment_instructions_invoice_active_idx
  on public.payment_instructions (invoice_id) where invoice_id is not null and is_active;
create unique index if not exists payment_instructions_proposal_active_idx
  on public.payment_instructions (proposal_id) where proposal_id is not null and is_active;
create unique index if not exists payment_instructions_manual_active_idx
  on public.payment_instructions (manual_transaction_id) where manual_transaction_id is not null and is_active;

create or replace function public.set_payment_instructions_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists set_payment_instructions_updated_at on public.payment_instructions;
create trigger set_payment_instructions_updated_at
  before update on public.payment_instructions
  for each row execute function public.set_payment_instructions_updated_at();

alter table public.payment_instructions enable row level security;
revoke all on public.payment_instructions from anon, authenticated;
grant select, insert, update, delete on public.payment_instructions to authenticated;

drop policy if exists "Customers and staff read payment instructions" on public.payment_instructions;
create policy "Customers and staff read payment instructions"
  on public.payment_instructions for select to authenticated
  using (
    exists (
      select 1 from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
    or exists (
      select 1 from public.invoices i
      where i.id = payment_instructions.invoice_id and i.customer_id = (select auth.uid())
    )
    or exists (
      select 1 from public.billing_proposals b
      where b.id = payment_instructions.proposal_id and b.customer_id = (select auth.uid())
    )
    or exists (
      select 1 from public.manual_transactions m
      where m.id = payment_instructions.manual_transaction_id and m.customer_id = (select auth.uid())
    )
  );

drop policy if exists "Finance staff manage payment instructions" on public.payment_instructions;
create policy "Finance staff manage payment instructions"
  on public.payment_instructions for insert to authenticated
  with check (exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ));

drop policy if exists "Finance staff update payment instructions" on public.payment_instructions;
create policy "Finance staff update payment instructions"
  on public.payment_instructions for update to authenticated
  using (exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ))
  with check (exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ));

drop policy if exists "Finance staff delete payment instructions" on public.payment_instructions;
create policy "Finance staff delete payment instructions"
  on public.payment_instructions for delete to authenticated
  using (exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ));

-- ---------------------------------------------------------------------------
-- 10. Bucket lampiran instruksi pembayaran (privat)
-- ---------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'payment-instruction-attachments', 'payment-instruction-attachments', false, 5242880,
  array['image/jpeg', 'image/png', 'application/pdf']
)
on conflict (id) do update
set public = false,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "Finance staff upload payment instruction attachments" on storage.objects;
create policy "Finance staff upload payment instruction attachments"
  on storage.objects for insert to authenticated
  with check (
    bucket_id = 'payment-instruction-attachments'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and exists (
      select 1 from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

drop policy if exists "Finance staff and customers read payment instruction attachments" on storage.objects;
create policy "Finance staff and customers read payment instruction attachments"
  on storage.objects for select to authenticated
  using (
    bucket_id = 'payment-instruction-attachments'
    and (
      exists (
        select 1 from public.staff_roles r
        where r.user_id = (select auth.uid())
          and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
      )
      or (storage.foldername(name))[1] = (select auth.uid())::text
      -- Customer pemilik transaksi boleh membaca lampiran instruksinya.
      -- RLS payment_instructions membatasi subquery ke baris miliknya.
      or exists (
        select 1 from public.payment_instructions pi
        where pi.attachment_path = storage.objects.name
      )
    )
  );

drop policy if exists "Finance staff delete payment instruction attachments" on storage.objects;
create policy "Finance staff delete payment instruction attachments"
  on storage.objects for delete to authenticated
  using (
    bucket_id = 'payment-instruction-attachments'
    and (storage.foldername(name))[1] = (select auth.uid())::text
  );

-- ---------------------------------------------------------------------------
-- 11. Satu sumber data kas: view yang sudah ada + transaksi manual
-- ---------------------------------------------------------------------------
create or replace view public.finance_income_events
with (security_invoker = true) as
  select
    p.id as source_id,
    p.invoice_id,
    coalesce(p.paid_at, p.created_at) as event_at,
    p.amount,
    p.payment_method
  from public.invoice_payments as p
  where p.status = 'paid'
  union all
  -- Invoice lama yang dinyatakan lunas/sebagian tanpa baris pembayaran di ledger.
  select
    i.id,
    i.id,
    i.created_at,
    case when i.payment_status = 'Dibayar' then i.amount else i.deposit_amount end,
    'other'
  from public.invoices as i
  where i.payment_status not in ('Draft', 'Dibatalkan', 'Gagal', 'Refund')
    and not exists (
      select 1 from public.invoice_payments as p
      where p.invoice_id = i.id and p.status = 'paid'
    )
    and case when i.payment_status = 'Dibayar' then i.amount else i.deposit_amount end > 0
  union all
  -- Pembayaran transaksi manual/walk-in yang benar-benar diterima.
  select
    mp.id,
    null::uuid,
    coalesce(mp.paid_at, mp.created_at),
    mp.amount::numeric(12, 2),
    mp.payment_method
  from public.manual_transaction_payments as mp
  join public.manual_transactions as mt on mt.id = mp.transaction_id
  where mp.status = 'paid' and mt.status = 'recorded' and mt.kind = 'income';

create or replace view public.finance_expense_events
with (security_invoker = true) as
  select
    e.id as source_id,
    coalesce(e.paid_at, e.incurred_at) as event_at,
    e.amount,
    e.payment_method,
    e.category
  from public.expenses as e
  where e.status = 'recorded' and e.payment_status = 'paid'
  union all
  select
    mp.id,
    coalesce(mp.paid_at, mp.created_at),
    mp.amount::numeric(12, 2),
    mp.payment_method,
    coalesce(mt.category, 'Lainnya')
  from public.manual_transaction_payments as mp
  join public.manual_transactions as mt on mt.id = mp.transaction_id
  where mp.status = 'paid' and mt.status = 'recorded' and mt.kind = 'expense';

revoke all on public.finance_income_events, public.finance_expense_events from anon, authenticated;
grant select on public.finance_income_events, public.finance_expense_events to authenticated;

-- ---------------------------------------------------------------------------
-- 12. Dashboard v4: sama dengan v3 + transaksi manual di piutang/utang
--     dan analisis kategori pemasukan.
-- ---------------------------------------------------------------------------
drop function if exists public.get_financial_dashboard(date, date);

create function public.get_financial_dashboard(p_start_date date, p_end_date date)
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
  expense_by_category jsonb,
  opening_balance_total numeric,
  closing_balance_total numeric,
  unpaid_expense_period numeric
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
  with opening as (
    select
      coalesce(sum(amount) filter (where account = 'cash'), 0) as cash,
      coalesce(sum(amount) filter (where account = 'bank'), 0) as bank,
      coalesce(sum(amount) filter (where account = 'qris'), 0) as qris,
      coalesce(sum(amount) filter (where account = 'ewallet'), 0) as ewallet,
      coalesce(sum(amount) filter (where account = 'other'), 0) as other
    from public.finance_opening_balances
  ),
  inc as (
    select event_at, amount,
      case payment_method
        when 'cash' then 'cash'
        when 'bank_transfer' then 'bank'
        when 'credit_card' then 'bank'
        when 'qris' then 'qris'
        when 'e_wallet' then 'ewallet'
        else 'other'
      end as account,
      payment_method
    from public.finance_income_events
  ),
  exp as (
    select event_at, amount, category,
      case payment_method
        when 'cash' then 'cash'
        when 'bank_transfer' then 'bank'
        when 'credit_card' then 'bank'
        when 'qris' then 'qris'
        when 'e_wallet' then 'ewallet'
        else 'other'
      end as account
    from public.finance_expense_events
  ),
  balances as (
    select
      (select cash from opening)
        + coalesce((select sum(amount) from inc where account = 'cash' and event_at < v_end_at), 0)
        - coalesce((select sum(amount) from exp where account = 'cash' and event_at < v_end_at), 0) as cash,
      (select bank from opening)
        + coalesce((select sum(amount) from inc where account = 'bank' and event_at < v_end_at), 0)
        - coalesce((select sum(amount) from exp where account = 'bank' and event_at < v_end_at), 0) as bank,
      (select qris from opening)
        + coalesce((select sum(amount) from inc where account = 'qris' and event_at < v_end_at), 0)
        - coalesce((select sum(amount) from exp where account = 'qris' and event_at < v_end_at), 0) as qris,
      (select ewallet from opening)
        + coalesce((select sum(amount) from inc where account = 'ewallet' and event_at < v_end_at), 0)
        - coalesce((select sum(amount) from exp where account = 'ewallet' and event_at < v_end_at), 0) as ewallet,
      (select other from opening)
        + coalesce((select sum(amount) from inc where account = 'other' and event_at < v_end_at), 0)
        - coalesce((select sum(amount) from exp where account = 'other' and event_at < v_end_at), 0) as other
  ),
  period as (
    select
      coalesce((select sum(amount) from inc where event_at >= v_start_at and event_at < v_end_at), 0) as income,
      coalesce((select sum(amount) from exp where event_at >= v_start_at and event_at < v_end_at), 0) as spent
  )
  select
    period.income,
    period.spent,
    period.income - period.spent,
    -- Piutang: sisa tagihan invoice aktif + sisa transaksi manual pemasukan.
    (select coalesce(sum(greatest(
        i.amount
        - case when exists (
            select 1 from public.invoice_payments lp
            where lp.invoice_id = i.id and lp.status = 'paid' and lp.reference = 'legacy-backfill'
          ) then 0 else coalesce(i.deposit_amount, 0) end
        - coalesce(paid.amount, 0), 0)), 0)
      from public.invoices i
      left join (
        select invoice_id, sum(amount) as amount
        from public.invoice_payments where status = 'paid' group by invoice_id
      ) paid on paid.invoice_id = i.id
      where i.payment_status in ('Belum Bayar', 'Sebagian'))
      + (select coalesce(sum(greatest(total_amount - paid_amount, 0)), 0)
         from public.manual_transactions
         where kind = 'income' and status = 'recorded' and payment_status <> 'paid'),
    -- Utang: pengeluaran aktif yang belum dibayar + sisa transaksi manual pengeluaran.
    (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and payment_status = 'unpaid')
      + (select coalesce(sum(greatest(total_amount - paid_amount, 0)), 0)
         from public.manual_transactions
         where kind = 'expense' and status = 'recorded' and payment_status <> 'paid'),
    balances.cash, balances.bank, balances.qris, balances.ewallet, balances.other,
    (select coalesce(jsonb_object_agg(method, total), '{}'::jsonb) from (
      select payment_method as method, sum(amount) as total from inc
      where event_at >= v_start_at and event_at < v_end_at group by payment_method
    ) m),
    (select coalesce(jsonb_object_agg(category, total), '{}'::jsonb) from (
      select category, sum(total) as total from (
        select coalesce(it.category, 'Lainnya') as category, sum(it.line_total) as total
        from public.invoice_items it
        join public.invoices i on i.id = it.invoice_id
        where i.created_at >= v_start_at and i.created_at < v_end_at
          and i.payment_status not in ('Draft', 'Dibatalkan', 'Gagal', 'Refund')
        group by coalesce(it.category, 'Lainnya')
        union all
        select coalesce(mi.category, 'Lainnya'), sum(mi.line_total)
        from public.manual_transaction_items mi
        join public.manual_transactions mt on mt.id = mi.transaction_id
        where mt.kind = 'income' and mt.status = 'recorded'
          and mt.created_at >= v_start_at and mt.created_at < v_end_at
        group by coalesce(mi.category, 'Lainnya')
      ) combined
      group by category
    ) c),
    (select coalesce(jsonb_object_agg(category, total), '{}'::jsonb) from (
      select category, sum(amount) as total from exp
      where event_at >= v_start_at and event_at < v_end_at group by category
    ) e),
    (select cash + bank + qris + ewallet + other from opening)
      + coalesce((select sum(amount) from inc where event_at < v_start_at), 0)
      - coalesce((select sum(amount) from exp where event_at < v_start_at), 0),
    balances.cash + balances.bank + balances.qris + balances.ewallet + balances.other,
    (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and payment_status = 'unpaid'
        and incurred_at >= v_start_at and incurred_at < v_end_at)
      + (select coalesce(sum(greatest(total_amount - paid_amount, 0)), 0)
         from public.manual_transactions
         where kind = 'expense' and status = 'recorded' and payment_status <> 'paid'
           and created_at >= v_start_at and created_at < v_end_at)
  from balances, period;
end;
$$;

revoke all on function public.get_financial_dashboard(date, date) from public, anon;
grant execute on function public.get_financial_dashboard(date, date) to authenticated;

notify pgrst, 'reload schema';
