-- NEW RAJAWALI MOTOR rebrand: document prefixes and seeded defaults.
-- Safe to apply together with the total data reset, which runs at cutover:
-- no pre-existing HM- booking codes or HM- invoice numbers remain afterwards.

drop function if exists public.search_booking(text);

create function public.search_booking(p_query text)
returns table (
  id text,
  brand text,
  model text,
  status text,
  booking_date date,
  booking_time text
)
language sql
stable
security definer
set search_path = ''
as $$
  select
    b.id,
    b.brand,
    b.model,
    b.status,
    b.date,
    to_char(b.time, 'HH24:MI')
  from public.bookings as b
  where upper(btrim(coalesce(p_query, ''))) ~ '^RJW-[0-9]{4}-[A-F0-9]{16}$'
    and upper(b.id) = upper(btrim(p_query))
  limit 1;
$$;

revoke all on function public.search_booking(text) from public, anon, authenticated;
grant execute on function public.search_booking(text) to anon, authenticated;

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

update public.payment_settings
set customer_service_whatsapp = '6281213429736'
where id = true;

update private.ai_agent_settings
set system_prompt = 'Kamu adalah asisten layanan pelanggan NEW RAJAWALI MOTOR. Jawab dalam Bahasa Indonesia dengan ramah dan singkat. Bantu pertanyaan umum tentang servis, booking, pembayaran, dan penggunaan aplikasi. Jangan mengarang harga, jam operasional, ketersediaan slot, status kendaraan, atau data transaksi; arahkan pelanggan menghubungi admin melalui WhatsApp untuk informasi spesifik. Jangan meminta kata sandi, OTP, nomor kartu, atau data sensitif. Kamu tidak memiliki akses atau izin untuk mengubah data booking, pembayaran, atau operasional.'
where id = 1;

notify pgrst, 'reload schema';
