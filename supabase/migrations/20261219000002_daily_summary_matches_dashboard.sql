-- Ringkasan harian harus memakai aturan yang sama dengan get_financial_dashboard:
--   * pemasukan  = pembayaran berstatus 'paid', tanggal = paid_at (WIB)
--   * pengeluaran = pengeluaran 'recorded' DAN 'paid' (void dan utang tidak dihitung sebagai kas keluar)
--   * invoice Draft / Dibatalkan / Gagal / Refund tidak dihitung sebagai pembayaran historis
-- Sebelumnya fungsi ini menghitung pengeluaran void dan belum dibayar, serta memakai created_at
-- untuk pembayaran, sehingga angka ringkasan harian berbeda dari dashboard dan rincian.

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
    select 1
    from public.staff_roles as r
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
    from pg_catalog.generate_series(
      p_start_date::timestamp,
      p_end_date::timestamp,
      interval '1 day'
    ) as generated(day_value)
  ),
  paid_ledger as (
    select
      (coalesce(p.paid_at, p.created_at) at time zone 'Asia/Jakarta')::date as paid_day,
      p.amount
    from public.invoice_payments as p
    where p.status = 'paid'
      and coalesce(p.paid_at, p.created_at) >= v_start_at
      and coalesce(p.paid_at, p.created_at) < v_end_at
  ),
  legacy_payments as (
    select
      (i.created_at at time zone 'Asia/Jakarta')::date as paid_day,
      case when i.payment_status = 'Dibayar' then i.amount else i.deposit_amount end as amount
    from public.invoices as i
    where i.created_at >= v_start_at
      and i.created_at < v_end_at
      and i.payment_status not in ('Draft', 'Dibatalkan', 'Gagal', 'Refund')
      and not exists (
        select 1 from public.invoice_payments as p
        where p.invoice_id = i.id and p.status = 'paid'
      )
      and case when i.payment_status = 'Dibayar' then i.amount else i.deposit_amount end > 0
  ),
  daily_income as (
    select payments.paid_day, sum(payments.amount) as total, count(*) as transaction_count
    from (
      select paid_ledger.paid_day, paid_ledger.amount from paid_ledger
      union all
      select legacy_payments.paid_day, legacy_payments.amount from legacy_payments
    ) as payments
    group by payments.paid_day
  ),
  daily_expenses as (
    select
      (e.incurred_at at time zone 'Asia/Jakarta')::date as expense_day,
      sum(e.amount) as total,
      count(*) as transaction_count
    from public.expenses as e
    where e.status = 'recorded'
      and e.payment_status = 'paid'
      and e.incurred_at >= v_start_at
      and e.incurred_at < v_end_at
    group by (e.incurred_at at time zone 'Asia/Jakarta')::date
  )
  select
    days.report_day,
    coalesce(daily_income.total, 0)::numeric,
    coalesce(daily_expenses.total, 0)::numeric,
    (coalesce(daily_income.total, 0) - coalesce(daily_expenses.total, 0))::numeric,
    coalesce(daily_income.transaction_count, 0)::bigint,
    coalesce(daily_expenses.transaction_count, 0)::bigint
  from days
  left join daily_income on daily_income.paid_day = days.report_day
  left join daily_expenses on daily_expenses.expense_day = days.report_day
  order by days.report_day;
end;
$$;

revoke all on function public.get_daily_financial_summary(date, date) from public, anon, authenticated;
grant execute on function public.get_daily_financial_summary(date, date) to authenticated;
