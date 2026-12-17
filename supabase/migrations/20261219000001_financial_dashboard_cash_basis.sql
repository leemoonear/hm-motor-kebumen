-- Samakan get_financial_dashboard dengan basis kas get_daily_financial_summary:
-- pemasukan memakai created_at (waktu pencatatan pembayaran), pengeluaran hanya
-- yang sudah terbayar (status recorded + payment_status paid). Sebelumnya dashboard
-- memakai paid_at dan menghitung pengeluaran belum dibayar, sehingga angka di layar
-- laporan bisa berbeda dari tabel ringkasan harian untuk periode yang sama.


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
      where status = 'paid' and created_at >= v_start_at and created_at < v_end_at),
    (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and payment_status = 'paid' and incurred_at >= v_start_at and incurred_at < v_end_at),
    (select coalesce(sum(amount), 0) from public.invoice_payments
      where status = 'paid' and created_at >= v_start_at and created_at < v_end_at)
      - (select coalesce(sum(amount), 0) from public.expenses
      where status = 'recorded' and payment_status = 'paid' and incurred_at >= v_start_at and incurred_at < v_end_at),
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
      where status = 'paid' and created_at >= v_start_at and created_at < v_end_at group by payment_method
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
      where status = 'recorded' and payment_status = 'paid' and incurred_at >= v_start_at and incurred_at < v_end_at group by category
    ) e);
end;
$$;

revoke all on function public.get_financial_dashboard(date, date) from public, anon;
grant execute on function public.get_financial_dashboard(date, date) to authenticated;
