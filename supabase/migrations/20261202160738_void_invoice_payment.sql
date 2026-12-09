alter table public.invoice_payments
  drop constraint if exists invoice_payments_status_check;

alter table public.invoice_payments
  add constraint invoice_payments_status_check
  check (status in ('pending', 'paid', 'failed', 'refunded', 'voided'));

alter table public.invoice_payments
  add column if not exists voided_at timestamptz,
  add column if not exists voided_by uuid references auth.users (id) on delete set null;

create or replace function public.void_invoice_payment(p_payment_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_payment public.invoice_payments%rowtype;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin')
  ) then
    raise exception 'Payment management access denied' using errcode = '42501';
  end if;

  select *
    into v_payment
    from public.invoice_payments
    where id = p_payment_id
    for update;

  if not found then
    raise exception 'Payment not found';
  end if;
  if v_payment.provider is not null or v_payment.status <> 'paid' then
    raise exception 'Only paid manual transactions can be voided';
  end if;

  update public.invoice_payments
    set status = 'voided',
        voided_at = now(),
        voided_by = (select auth.uid())
    where id = p_payment_id;
end;
$$;

revoke all on function public.void_invoice_payment(uuid)
  from public, anon, authenticated;
grant execute on function public.void_invoice_payment(uuid)
  to authenticated;

alter table public.payment_settings
  add column if not exists enabled_methods text[] not null default '{}',
  add column if not exists customer_service_whatsapp text not null default '6281249082558';

alter table public.payment_settings
  add constraint payment_settings_enabled_methods_check
  check (enabled_methods <@ ARRAY['bank_transfer', 'qris', 'midtrans']::text[]);

alter table public.payment_settings
  add constraint payment_settings_customer_service_whatsapp_check
  check (customer_service_whatsapp ~ '^[1-9][0-9]{7,14}$');

update public.payment_settings
set enabled_methods = array_remove(ARRAY[
  case when bank_account_number <> '' then 'bank_transfer' end,
  case when qris_image_url <> '' then 'qris' end
], null)
where enabled_methods = '{}';

grant select (enabled_methods) on public.payment_settings to anon, authenticated;
grant update (enabled_methods) on public.payment_settings to authenticated;
grant select (customer_service_whatsapp) on public.payment_settings to anon, authenticated;
grant update (customer_service_whatsapp) on public.payment_settings to authenticated;

create or replace function public.submit_manual_payment(
  p_invoice_id uuid,
  p_amount numeric,
  p_payment_method text
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_invoice public.invoices%rowtype;
  v_reserved numeric(12, 2);
  v_payment_id uuid;
  v_enabled_methods text[];
begin
  if auth.uid() is null then
    raise exception 'Sign in is required to submit a payment';
  end if;
  if p_payment_method not in ('bank_transfer', 'qris') then
    raise exception 'Select a supported manual payment method';
  end if;
  if p_amount is null or p_amount <= 0 or p_amount <> trunc(p_amount) then
    raise exception 'Payment amount must be a positive whole rupiah amount';
  end if;

  select enabled_methods into v_enabled_methods
    from public.payment_settings
    where id = true;
  if not (p_payment_method = any(coalesce(v_enabled_methods, '{}'::text[]))) then
    raise exception 'This payment method is not currently available';
  end if;

  select *
    into v_invoice
    from public.invoices
    where id = p_invoice_id
      and customer_id = (select auth.uid())
    for update;
  if not found then
    raise exception 'Invoice not found';
  end if;

  select coalesce(sum(amount), 0)
    into v_reserved
    from public.invoice_payments
    where invoice_id = p_invoice_id
      and status in ('paid', 'pending');
  if p_amount > v_invoice.amount - v_invoice.deposit_amount - v_reserved then
    raise exception 'Payment amount exceeds the outstanding invoice balance';
  end if;

  insert into public.invoice_payments (
    invoice_id,
    amount,
    payment_method,
    status,
    received_by
  ) values (
    p_invoice_id,
    p_amount,
    p_payment_method,
    'pending',
    null
  )
  returning id into v_payment_id;

  return v_payment_id;
end;
$$;

revoke all on function public.submit_manual_payment(uuid, numeric, text)
  from public, anon, authenticated;
grant execute on function public.submit_manual_payment(uuid, numeric, text)
  to authenticated;

create or replace function public.confirm_manual_payment(p_payment_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_payment public.invoice_payments%rowtype;
  v_invoice public.invoices%rowtype;
  v_reserved numeric(12, 2);
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin')
  ) then
    raise exception 'Payment management access denied' using errcode = '42501';
  end if;

  select *
    into v_payment
    from public.invoice_payments
    where id = p_payment_id
    for update;
  if not found then
    raise exception 'Payment not found';
  end if;
  if v_payment.provider is not null or v_payment.status <> 'pending' then
    raise exception 'Only pending manual payments can be confirmed';
  end if;

  select *
    into v_invoice
    from public.invoices
    where id = v_payment.invoice_id
    for update;
  if not found then
    raise exception 'Invoice not found';
  end if;

  select coalesce(sum(amount), 0)
    into v_reserved
    from public.invoice_payments
    where invoice_id = v_payment.invoice_id
      and status in ('paid', 'pending');
  if v_reserved > v_invoice.amount - v_invoice.deposit_amount then
    raise exception 'Pending payments exceed the outstanding invoice balance';
  end if;

  update public.invoice_payments
    set status = 'paid',
        received_by = (select auth.uid())
    where id = p_payment_id;
end;
$$;

revoke all on function public.confirm_manual_payment(uuid)
  from public, anon, authenticated;
grant execute on function public.confirm_manual_payment(uuid)
  to authenticated;