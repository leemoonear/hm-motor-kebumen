-- Integritas sistem keuangan NEW RAJAWALI MOTOR
--
-- Masalah yang diperbaiki:
--   1. Utang (pengeluaran belum dibayar) tidak bisa dilunasi -> tambah expenses.paid_at
--      dan RPC settle_expense. Kas keluar dicatat pada tanggal BAYAR, bukan tanggal tagihan.
--   2. Tidak ada saldo awal, sehingga saldo kas/bank bisa minus -> tabel finance_opening_balances.
--   3. Dashboard memakai aturan berbeda dari laporan harian (pengeluaran utang ikut dihitung,
--      saldo tidak per tanggal laporan, piutang terkurang dobel oleh deposit lama, utang tanpa
--      supplier tidak terhitung). Semua angka sekarang berasal dari dua view yang sama.
--   4. Laporan menampilkan rekonsiliasi: saldo awal + pemasukan - pengeluaran = saldo akhir.

-- ---------------------------------------------------------------------------
-- 1. Tanggal pelunasan pengeluaran
-- ---------------------------------------------------------------------------
alter table public.expenses add column if not exists paid_at timestamptz;

update public.expenses
set paid_at = incurred_at
where payment_status = 'paid' and paid_at is null;

create or replace function public.set_finance_transaction_defaults()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if tg_table_name = 'invoice_payments' then
    if new.transaction_number is null then
      new.transaction_number := 'PAY-' || to_char(now() at time zone 'Asia/Jakarta', 'YYYYMM')
        || '-' || lpad(nextval('public.payment_txn_seq')::text, 6, '0');
    end if;
    if new.status = 'paid' and new.paid_at is null then
      new.paid_at := now();
    end if;
  elsif tg_table_name = 'expenses' then
    if new.transaction_number is null then
      new.transaction_number := 'EXP-' || to_char(now() at time zone 'Asia/Jakarta', 'YYYYMM')
        || '-' || lpad(nextval('public.expense_txn_seq')::text, 6, '0');
    end if;
    if new.payment_status = 'paid' and new.paid_at is null then
      new.paid_at := coalesce(new.incurred_at, now());
    end if;
    if new.payment_status = 'unpaid' then
      new.paid_at := null;
    end if;
    if new.status = 'voided' and new.voided_at is null then
      new.voided_at := now();
      new.voided_by := (select auth.uid());
    end if;
  end if;
  return new;
end;
$$;

-- Pelunasan utang: mengubah unpaid -> paid dan mencatat metode serta tanggal bayar.
create or replace function public.settle_expense(
  p_expense_id uuid,
  p_payment_method text,
  p_paid_at timestamptz default null
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_status text;
  v_payment_status text;
  v_paid_at timestamptz := coalesce(p_paid_at, now());
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin')
  ) then
    raise exception using errcode = '42501', message = 'Expense settlement access denied';
  end if;
  if p_payment_method is null
     or p_payment_method not in ('cash', 'bank_transfer', 'qris', 'e_wallet', 'credit_card', 'other') then
    raise exception using errcode = '22023', message = 'A valid payment method is required';
  end if;
  if v_paid_at > now() + interval '5 minutes' then
    raise exception using errcode = '22023', message = 'The payment date must not be in the future';
  end if;

  select status, payment_status into v_status, v_payment_status
  from public.expenses where id = p_expense_id for update;
  if v_status is null then
    raise exception using errcode = '22023', message = 'Expense not found';
  end if;
  if v_status <> 'recorded' then
    raise exception using errcode = '22023', message = 'A voided expense cannot be settled';
  end if;
  if v_payment_status <> 'unpaid' then
    raise exception using errcode = '22023', message = 'Expense is already paid';
  end if;

  update public.expenses
  set payment_status = 'paid', payment_method = p_payment_method, paid_at = v_paid_at
  where id = p_expense_id;
  return p_expense_id;
end;
$$;

revoke all on function public.settle_expense(uuid, text, timestamptz) from public, anon;
grant execute on function public.settle_expense(uuid, text, timestamptz) to authenticated;

-- ---------------------------------------------------------------------------
-- 2. Saldo awal per akun kas
-- ---------------------------------------------------------------------------
create table if not exists public.finance_opening_balances (
  account text primary key check (account in ('cash', 'bank', 'qris', 'ewallet', 'other')),
  amount numeric(14, 0) not null default 0 check (amount >= 0),
  updated_by uuid references auth.users (id) on delete set null,
  updated_at timestamptz not null default now()
);

alter table public.finance_opening_balances enable row level security;
revoke all on public.finance_opening_balances from anon, authenticated;
grant select on public.finance_opening_balances to authenticated;

drop policy if exists "Finance staff can view opening balances" on public.finance_opening_balances;
create policy "Finance staff can view opening balances"
  on public.finance_opening_balances for select to authenticated
  using (exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ));

insert into public.finance_opening_balances (account, amount)
values ('cash', 0), ('bank', 0), ('qris', 0), ('ewallet', 0), ('other', 0)
on conflict (account) do nothing;

create or replace function public.set_opening_balance(p_account text, p_amount numeric)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner')
  ) then
    raise exception using errcode = '42501', message = 'Only the owner can change opening balances';
  end if;
  if p_account is null or p_account not in ('cash', 'bank', 'qris', 'ewallet', 'other') then
    raise exception using errcode = '22023', message = 'Unknown account';
  end if;
  if p_amount is null or p_amount < 0 or p_amount <> trunc(p_amount) then
    raise exception using errcode = '22023', message = 'Opening balance must be a whole, non-negative rupiah amount';
  end if;
  insert into public.finance_opening_balances (account, amount, updated_by, updated_at)
  values (p_account, p_amount, (select auth.uid()), now())
  on conflict (account) do update
    set amount = excluded.amount, updated_by = excluded.updated_by, updated_at = excluded.updated_at;
end;
$$;

revoke all on function public.set_opening_balance(text, numeric) from public, anon;
grant execute on function public.set_opening_balance(text, numeric) to authenticated;

-- ---------------------------------------------------------------------------
-- 3. Sumber data tunggal untuk pemasukan dan kas keluar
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
    and case when i.payment_status = 'Dibayar' then i.amount else i.deposit_amount end > 0;

create or replace view public.finance_expense_events
with (security_invoker = true) as
  select
    e.id as source_id,
    coalesce(e.paid_at, e.incurred_at) as event_at,
    e.amount,
    e.payment_method,
    e.category
  from public.expenses as e
  where e.status = 'recorded' and e.payment_status = 'paid';

revoke all on public.finance_income_events, public.finance_expense_events from anon, authenticated;
grant select on public.finance_income_events, public.finance_expense_events to authenticated;

-- ---------------------------------------------------------------------------
-- 4. Dashboard keuangan v3 (satu aturan dengan ringkasan harian dan laporan cetak)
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
    -- Piutang: sisa tagihan invoice aktif. Deposit lama tidak dihitung dua kali
    -- bila sudah dipindahkan ke ledger oleh backfill migrasi.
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
      where i.payment_status in ('Belum Bayar', 'Sebagian')),
    -- Utang: semua pengeluaran aktif yang belum dibayar (dengan atau tanpa supplier).
    (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and payment_status = 'unpaid'),
    balances.cash, balances.bank, balances.qris, balances.ewallet, balances.other,
    (select coalesce(jsonb_object_agg(method, total), '{}'::jsonb) from (
      select payment_method as method, sum(amount) as total from inc
      where event_at >= v_start_at and event_at < v_end_at group by payment_method
    ) m),
    (select coalesce(jsonb_object_agg(category, total), '{}'::jsonb) from (
      select coalesce(it.category, 'Lainnya') as category, sum(it.line_total) as total
      from public.invoice_items it
      join public.invoices i on i.id = it.invoice_id
      where i.created_at >= v_start_at and i.created_at < v_end_at
        and i.payment_status not in ('Draft', 'Dibatalkan', 'Gagal', 'Refund')
      group by coalesce(it.category, 'Lainnya')
    ) c),
    (select coalesce(jsonb_object_agg(category, total), '{}'::jsonb) from (
      select category, sum(amount) as total from exp
      where event_at >= v_start_at and event_at < v_end_at group by category
    ) e),
    -- Saldo awal periode = saldo akhir hari sebelum tanggal mulai.
    (select cash + bank + qris + ewallet + other from opening)
      + coalesce((select sum(amount) from inc where event_at < v_start_at), 0)
      - coalesce((select sum(amount) from exp where event_at < v_start_at), 0),
    balances.cash + balances.bank + balances.qris + balances.ewallet + balances.other,
    (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and payment_status = 'unpaid'
        and incurred_at >= v_start_at and incurred_at < v_end_at)
  from balances, period;
end;
$$;

revoke all on function public.get_financial_dashboard(date, date) from public, anon;
grant execute on function public.get_financial_dashboard(date, date) to authenticated;

-- ---------------------------------------------------------------------------
-- 5. Ringkasan harian: memakai view yang sama (kas keluar menurut tanggal bayar)
-- ---------------------------------------------------------------------------
create or replace function public.get_daily_financial_summary(
  p_start_date date,
  p_end_date date
)
returns table (
  report_date date,
  income_total numeric,
  expense_total numeric,
  net_total numeric,
  income_count bigint,
  expense_count bigint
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
  if p_start_date is null or p_end_date is null then
    raise exception using errcode = '22023', message = 'Both report dates are required';
  end if;
  if p_start_date > p_end_date then
    raise exception using errcode = '22023', message = 'The report start date must not be after the end date';
  end if;
  if p_end_date - p_start_date > 365 then
    raise exception using errcode = '22023', message = 'The report range must not exceed 366 days';
  end if;
  if (select auth.uid()) is null or not exists (
    select 1 from public.staff_roles as r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception using errcode = '42501', message = 'Financial report access denied';
  end if;

  v_start_at := p_start_date::timestamp at time zone 'Asia/Jakarta';
  v_end_at := (p_end_date + 1)::timestamp at time zone 'Asia/Jakarta';

  return query
  with days as (
    select generated.day_value::date as report_day
    from pg_catalog.generate_series(p_start_date::timestamp, p_end_date::timestamp, interval '1 day')
      as generated(day_value)
  ),
  daily_income as (
    select (event_at at time zone 'Asia/Jakarta')::date as d, sum(amount) as total, count(*) as n
    from public.finance_income_events
    where event_at >= v_start_at and event_at < v_end_at
    group by 1
  ),
  daily_expenses as (
    select (event_at at time zone 'Asia/Jakarta')::date as d, sum(amount) as total, count(*) as n
    from public.finance_expense_events
    where event_at >= v_start_at and event_at < v_end_at
    group by 1
  )
  select
    days.report_day,
    coalesce(daily_income.total, 0)::numeric,
    coalesce(daily_expenses.total, 0)::numeric,
    (coalesce(daily_income.total, 0) - coalesce(daily_expenses.total, 0))::numeric,
    coalesce(daily_income.n, 0)::bigint,
    coalesce(daily_expenses.n, 0)::bigint
  from days
  left join daily_income on daily_income.d = days.report_day
  left join daily_expenses on daily_expenses.d = days.report_day
  order by days.report_day;
end;
$$;

revoke all on function public.get_daily_financial_summary(date, date) from public, anon, authenticated;
grant execute on function public.get_daily_financial_summary(date, date) to authenticated;

-- ---------------------------------------------------------------------------
-- 6. Nama pelanggan pada invoice lama: isi snapshot dari data booking
-- ---------------------------------------------------------------------------
update public.invoices as i
set customer_name_snapshot = b.name
from public.bookings as b
where i.booking_id = b.id
  and (i.customer_name_snapshot is null or btrim(i.customer_name_snapshot) = '')
  and b.name is not null and btrim(b.name) <> '';
