create table public.payment_proofs (
  id uuid primary key default gen_random_uuid(),
  invoice_id uuid not null references public.invoices (id) on delete restrict,
  customer_id uuid not null references auth.users (id) on delete restrict,
  object_path text not null unique,
  amount numeric(12, 2) not null check (amount > 0 and amount = trunc(amount)),
  payment_method text not null check (payment_method in ('bank_transfer', 'qris')),
  transaction_at timestamptz not null,
  status text not null default 'pending'
    check (status in ('pending', 'verified', 'rejected')),
  customer_note text check (char_length(customer_note) <= 500),
  reviewer_note text check (char_length(reviewer_note) <= 500),
  reviewed_by uuid references auth.users (id) on delete set null,
  reviewed_at timestamptz,
  created_at timestamptz not null default now(),
  check (object_path ~ (
    '^' || customer_id::text || '/' || id::text || '\.(jpg|jpeg|png|pdf)$'
  )),
  check (
    (status = 'pending' and reviewed_by is null and reviewed_at is null)
    or (status <> 'pending' and reviewed_by is not null and reviewed_at is not null)
  )
);

create index payment_proofs_customer_created_idx
  on public.payment_proofs (customer_id, created_at desc);
create index payment_proofs_status_created_idx
  on public.payment_proofs (status, created_at desc);
create index payment_proofs_invoice_status_idx
  on public.payment_proofs (invoice_id, status);

create unique index invoice_payments_proof_reference_uidx
  on public.invoice_payments (reference)
  where reference like 'payment-proof:%';

alter table public.payment_proofs enable row level security;
revoke all on public.payment_proofs from anon, authenticated;
grant select on public.payment_proofs to authenticated;

create policy "Customers and finance staff can read payment proofs"
  on public.payment_proofs for select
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

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'payment-proofs',
  'payment-proofs',
  false,
  5242880,
  array['image/jpeg', 'image/png', 'application/pdf']
)
on conflict (id) do update
set public = false,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

create policy "Customers upload their own payment proofs"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'payment-proofs'
    and (storage.foldername(name))[1] = (select auth.uid())::text
  );

create policy "Customers and finance staff read payment proofs"
  on storage.objects for select
  to authenticated
  using (
    bucket_id = 'payment-proofs'
    and (
      (storage.foldername(name))[1] = (select auth.uid())::text
      or exists (
        select 1
        from public.staff_roles r
        where r.user_id = (select auth.uid())
          and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
      )
    )
  );

create policy "Customers delete unsubmitted payment proof uploads"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id = 'payment-proofs'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and not exists (
      select 1
      from public.payment_proofs p
      where p.object_path = name
    )
  );

do $$
begin
  if exists (select 1 from pg_publication where pubname = 'supabase_realtime')
    and not exists (
      select 1
      from pg_publication_tables
      where pubname = 'supabase_realtime'
        and schemaname = 'public'
        and tablename = 'payment_proofs'
    ) then
    execute 'alter publication supabase_realtime add table public.payment_proofs';
  end if;
end
$$;

create or replace function public.submit_payment_proof(
  p_proof_id uuid,
  p_invoice_id uuid,
  p_object_path text,
  p_amount numeric,
  p_payment_method text,
  p_transaction_at timestamptz,
  p_customer_note text default null
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_invoice public.invoices%rowtype;
  v_enabled_methods text[];
  v_paid numeric(12, 2);
  v_pending numeric(12, 2);
begin
  if auth.uid() is null then
    raise exception 'Sign in to submit a payment proof' using errcode = '42501';
  end if;
  if p_proof_id is null
    or p_invoice_id is null
    or p_amount is null
    or p_amount <= 0
    or p_amount <> trunc(p_amount)
    or p_payment_method not in ('bank_transfer', 'qris')
    or p_transaction_at is null
    or p_transaction_at > now() then
    raise exception 'Payment proof details are invalid';
  end if;
  if p_object_path is null or p_object_path !~ (
    '^' || (select auth.uid())::text || '/' || p_proof_id::text || '\.(jpg|jpeg|png|pdf)$'
  ) then
    raise exception 'Payment proof file path is invalid';
  end if;
  if p_customer_note is not null and char_length(p_customer_note) > 500 then
    raise exception 'Payment note is too long';
  end if;

  select *
    into v_invoice
    from public.invoices
    where id = p_invoice_id
      and customer_id = (select auth.uid())
    for update;
  if not found then
    raise exception 'Invoice not found' using errcode = '42501';
  end if;

  select enabled_methods into v_enabled_methods
    from public.payment_settings
    where id = true;
  if not (p_payment_method = any(coalesce(v_enabled_methods, '{}'::text[]))) then
    raise exception 'This payment method is not currently available';
  end if;

  select coalesce(sum(amount), 0)
    into v_paid
    from public.invoice_payments
    where invoice_id = p_invoice_id
      and status = 'paid';
  select coalesce(sum(amount), 0)
    into v_pending
    from (
      select amount
        from public.invoice_payments
        where invoice_id = p_invoice_id
          and status = 'pending'
      union all
      select amount
        from public.payment_proofs
        where invoice_id = p_invoice_id
          and status = 'pending'
    ) pending_payments;

  if v_invoice.deposit_amount + v_paid + v_pending + p_amount > v_invoice.amount then
    raise exception 'Payment exceeds the remaining invoice balance';
  end if;

  insert into public.payment_proofs (
    id,
    invoice_id,
    customer_id,
    object_path,
    amount,
    payment_method,
    transaction_at,
    customer_note
  ) values (
    p_proof_id,
    p_invoice_id,
    (select auth.uid()),
    p_object_path,
    p_amount,
    p_payment_method,
    p_transaction_at,
    nullif(trim(p_customer_note), '')
  );
  return p_proof_id;
end;
$$;

revoke all on function public.submit_payment_proof(uuid, uuid, text, numeric, text, timestamptz, text)
  from public, anon;
grant execute on function public.submit_payment_proof(uuid, uuid, text, numeric, text, timestamptz, text)
  to authenticated;

create or replace function public.review_payment_proof(
  p_proof_id uuid,
  p_decision text,
  p_reviewer_note text default null
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_proof public.payment_proofs%rowtype;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception 'Payment review access denied' using errcode = '42501';
  end if;
  if p_decision not in ('verified', 'rejected')
    or (p_reviewer_note is not null and char_length(p_reviewer_note) > 500)
    or (p_decision = 'rejected' and char_length(trim(coalesce(p_reviewer_note, ''))) = 0) then
    raise exception 'A valid decision and rejection note are required';
  end if;

  select *
    into v_proof
    from public.payment_proofs
    where id = p_proof_id
    for update;
  if not found then
    raise exception 'Payment proof not found';
  end if;
  if v_proof.status = p_decision then
    return;
  end if;
  if v_proof.status <> 'pending' then
    raise exception 'Only pending payment proofs can be reviewed';
  end if;

  perform 1
    from public.invoices
    where id = v_proof.invoice_id
    for update;

  if p_decision = 'verified' then
    insert into public.invoice_payments (
      invoice_id,
      amount,
      payment_method,
      status,
      reference,
      received_by
    ) values (
      v_proof.invoice_id,
      v_proof.amount,
      v_proof.payment_method,
      'paid',
      'payment-proof:' || v_proof.id::text,
      (select auth.uid())
    );
  end if;

  update public.payment_proofs
    set status = p_decision,
        reviewer_note = nullif(trim(p_reviewer_note), ''),
        reviewed_by = (select auth.uid()),
        reviewed_at = now()
    where id = v_proof.id;
end;
$$;

revoke all on function public.review_payment_proof(uuid, text, text)
  from public, anon;
grant execute on function public.review_payment_proof(uuid, text, text)
  to authenticated;

create or replace function public.apply_invoice_payment()
returns trigger
language plpgsql
set search_path = ''
as $$
declare
  v_invoice public.invoices%rowtype;
  v_paid numeric(12, 2);
  v_reserved numeric(12, 2);
  v_pending_proofs numeric(12, 2);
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
    select
        coalesce(sum(p.amount) filter (where p.status = 'paid'), 0),
        coalesce(sum(p.amount) filter (where p.status in ('paid', 'pending')), 0)
      into v_paid, v_reserved
      from public.invoice_payments p
      where p.invoice_id = new.invoice_id
        and p.id <> old.id;
  else
    select
        coalesce(sum(p.amount) filter (where p.status = 'paid'), 0),
        coalesce(sum(p.amount) filter (where p.status in ('paid', 'pending')), 0)
      into v_paid, v_reserved
      from public.invoice_payments p
      where p.invoice_id = new.invoice_id;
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

  if new.status in ('paid', 'pending') then
    select coalesce(sum(p.amount), 0)
      into v_pending_proofs
      from public.payment_proofs p
      where p.invoice_id = new.invoice_id
        and p.status = 'pending'
        and ('payment-proof:' || p.id::text) is distinct from new.reference;

    v_reserved := v_reserved + new.amount + v_pending_proofs;
    if v_invoice.deposit_amount + v_reserved > v_invoice.amount then
      raise exception 'Payment exceeds the invoice balance including pending payment proofs';
    end if;

    if new.status = 'paid' then
      v_paid := v_paid + new.amount;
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