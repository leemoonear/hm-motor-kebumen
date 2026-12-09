create table public.billing_proposals (
  id uuid primary key default gen_random_uuid(),
  booking_id text not null references public.bookings (id) on delete restrict,
  customer_id uuid not null references auth.users (id) on delete restrict,
  description text not null check (char_length(trim(description)) between 1 and 500),
  items jsonb not null check (jsonb_typeof(items) = 'array'),
  amount numeric(12, 2) not null check (amount > 0 and amount = trunc(amount)),
  due_at timestamptz,
  payment_method text not null check (payment_method in ('bank_transfer', 'qris')),
  payment_instructions text not null default '',
  qris_image_url text not null default '',
  status text not null default 'sent'
    check (status in ('sent', 'accepted', 'declined', 'invoiced', 'cancelled')),
  customer_payment_status text not null default 'unconfirmed'
    check (customer_payment_status in ('unconfirmed', 'unpaid', 'paid')),
  customer_payment_confirmed_at timestamptz,
  payment_status text not null default 'unpaid'
    check (payment_status in ('unpaid', 'pending', 'verified', 'rejected')),
  payment_amount numeric(12, 2) not null default 0
    check (payment_amount >= 0 and payment_amount = trunc(payment_amount)),
  proof_object_path text unique,
  transaction_at timestamptz,
  customer_note text check (char_length(customer_note) <= 500),
  reviewer_note text check (char_length(reviewer_note) <= 500),
  reviewed_by uuid references auth.users (id) on delete set null,
  reviewed_at timestamptz,
  invoice_id uuid unique references public.invoices (id) on delete restrict,
  created_by uuid not null references auth.users (id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (
    (customer_payment_status = 'unconfirmed' and customer_payment_confirmed_at is null)
    or (customer_payment_status in ('unpaid', 'paid') and customer_payment_confirmed_at is not null)
  ),
  check (
    (payment_status = 'unpaid' and proof_object_path is null and transaction_at is null and payment_amount = 0)
    or (payment_status in ('pending', 'verified', 'rejected')
      and proof_object_path is not null and transaction_at is not null and payment_amount > 0)
  ),
  check (
    (payment_status in ('unpaid', 'pending') and reviewed_by is null and reviewed_at is null)
    or (payment_status in ('verified', 'rejected') and reviewed_by is not null and reviewed_at is not null)
  ),
  check (
    proof_object_path is null
    or proof_object_path ~ (
      '^' || customer_id::text || '/' || id::text || '/[0-9a-f-]{36}\.(jpg|jpeg|png|pdf)$'
    )
  )
);

create index billing_proposals_customer_created_idx
  on public.billing_proposals (customer_id, created_at desc);
create index billing_proposals_status_created_idx
  on public.billing_proposals (status, created_at desc);
create index billing_proposals_booking_idx
  on public.billing_proposals (booking_id);

alter table public.billing_proposals enable row level security;
revoke all on public.billing_proposals from anon, authenticated;
grant select on public.billing_proposals to authenticated;

create policy "Customers and finance staff can read billing proposals"
  on public.billing_proposals for select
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

create or replace function public.create_billing_proposal(
  p_booking_id text,
  p_description text,
  p_items jsonb,
  p_due_at timestamptz,
  p_payment_method text
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_customer_id uuid;
  v_proposal_id uuid := gen_random_uuid();
  v_amount numeric(12, 2);
  v_item_count integer;
  v_enabled_methods text[];
  v_payment_instructions text;
  v_qris_image_url text;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception 'Billing proposal access denied' using errcode = '42501';
  end if;
  if p_description is null or char_length(trim(p_description)) not between 1 and 500 then
    raise exception 'Proposal description must contain 1 to 500 characters';
  end if;
  if p_items is null or jsonb_typeof(p_items) <> 'array'
    or jsonb_array_length(p_items) not between 1 and 50 then
    raise exception 'A proposal must contain 1 to 50 valid items';
  end if;
  if p_payment_method is null or p_payment_method not in ('bank_transfer', 'qris') then
    raise exception 'Select bank transfer or QRIS for the proposal';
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
    raise exception 'One or more proposal items are invalid';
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
  if v_item_count = 0 or v_amount <= 0 or v_amount <> trunc(v_amount) or v_amount > 9999999999 then
    raise exception 'Proposal total must be positive and use whole rupiah';
  end if;

  select b.customer_id
    into v_customer_id
    from public.bookings b
    where b.id = p_booking_id
    for update;
  if v_customer_id is null then
    raise exception 'Booking must belong to a registered customer';
  end if;

  select enabled_methods, qris_image_url,
    concat_ws(E'\n',
      nullif(trim(bank_name), ''),
      case
        when nullif(trim(bank_account_number), '') is not null
          then 'Nomor rekening: ' || trim(bank_account_number)
        else null
      end,
      case
        when nullif(trim(bank_account_name), '') is not null
          then 'Atas nama: ' || trim(bank_account_name)
        else null
      end,
      nullif(trim(instructions), '')
    )
    into v_enabled_methods, v_qris_image_url, v_payment_instructions
    from public.payment_settings
    where id = true;

  if not (p_payment_method = any(coalesce(v_enabled_methods, '{}'::text[]))) then
    raise exception 'This payment method is not currently available';
  end if;
  if p_payment_method = 'qris' and nullif(trim(v_qris_image_url), '') is null then
    raise exception 'QRIS image is not configured';
  end if;

  insert into public.billing_proposals (
    id, booking_id, customer_id, description, items, amount, due_at,
    payment_method, payment_instructions, qris_image_url, created_by
  ) values (
    v_proposal_id, p_booking_id, v_customer_id, trim(p_description), p_items,
    v_amount, p_due_at, p_payment_method, coalesce(v_payment_instructions, ''),
    coalesce(v_qris_image_url, ''), (select auth.uid())
  );
  return v_proposal_id;
end;
$$;

create or replace function public.respond_to_billing_proposal(
  p_proposal_id uuid,
  p_decision text
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null or p_decision not in ('accepted', 'declined') then
    raise exception 'Proposal response is invalid' using errcode = '42501';
  end if;

  update public.billing_proposals
    set status = p_decision, updated_at = now()
    where id = p_proposal_id
      and customer_id = (select auth.uid())
      and status = 'sent';
  if not found then
    raise exception 'Proposal is not available for response' using errcode = '42501';
  end if;
end;
$$;

create or replace function public.confirm_billing_proposal_unpaid(
  p_proposal_id uuid
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null then
    raise exception 'Sign in to confirm this proposal' using errcode = '42501';
  end if;

  update public.billing_proposals
    set customer_payment_status = 'unpaid',
        customer_payment_confirmed_at = now(),
        updated_at = now()
    where id = p_proposal_id
      and customer_id = (select auth.uid())
      and status = 'accepted'
      and payment_status in ('unpaid', 'rejected')
      and invoice_id is null;
  if not found then
    raise exception 'Proposal is not available for payment confirmation' using errcode = '42501';
  end if;
end;
$$;

create or replace function public.submit_billing_proposal_proof(
  p_proposal_id uuid,
  p_object_path text,
  p_amount numeric,
  p_transaction_at timestamptz,
  p_customer_note text default null
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_proposal public.billing_proposals%rowtype;
begin
  if auth.uid() is null
    or p_amount is null
    or p_amount <= 0
    or p_amount <> trunc(p_amount)
    or p_transaction_at is null
    or p_transaction_at > now()
    or p_customer_note is not null and char_length(p_customer_note) > 500 then
    raise exception 'Payment proof details are invalid';
  end if;

  select * into v_proposal
    from public.billing_proposals
    where id = p_proposal_id
      and customer_id = (select auth.uid())
    for update;
  if not found
    or v_proposal.status <> 'accepted'
    or v_proposal.payment_status not in ('unpaid', 'rejected')
    or p_amount > v_proposal.amount
    or p_object_path is null
    or p_object_path !~ (
      '^' || (select auth.uid())::text || '/' || p_proposal_id::text || '/[0-9a-f-]{36}\.(jpg|jpeg|png|pdf)$'
    ) then
    raise exception 'Proposal is not available for this payment proof' using errcode = '42501';
  end if;

  update public.billing_proposals
    set payment_status = 'pending',
        customer_payment_status = 'paid',
        customer_payment_confirmed_at = now(),
        payment_amount = p_amount,
        proof_object_path = p_object_path,
        transaction_at = p_transaction_at,
        customer_note = nullif(trim(p_customer_note), ''),
        reviewer_note = null,
        reviewed_by = null,
        reviewed_at = null,
        updated_at = now()
    where id = p_proposal_id;
end;
$$;

create or replace function public.review_billing_proposal_payment(
  p_proposal_id uuid,
  p_decision text,
  p_reviewer_note text default null
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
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

  update public.billing_proposals
    set payment_status = p_decision,
        customer_payment_status = case when p_decision = 'rejected' then 'unconfirmed' else 'paid' end,
        customer_payment_confirmed_at = case when p_decision = 'rejected' then null else customer_payment_confirmed_at end,
        reviewer_note = nullif(trim(p_reviewer_note), ''),
        reviewed_by = (select auth.uid()),
        reviewed_at = now(),
        updated_at = now()
    where id = p_proposal_id
      and status = 'accepted'
      and payment_status = 'pending';
  if not found then
    raise exception 'Only pending proposal payments can be reviewed';
  end if;
end;
$$;

create or replace function public.issue_invoice_from_billing_proposal(
  p_proposal_id uuid
)
returns table (invoice_id uuid, invoice_number text)
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_proposal public.billing_proposals%rowtype;
  v_invoice_id uuid;
  v_invoice_number text;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception 'Invoice access denied' using errcode = '42501';
  end if;

  select * into v_proposal
    from public.billing_proposals
    where id = p_proposal_id
    for update;
  if not found
    or v_proposal.status <> 'accepted'
    or v_proposal.payment_status = 'pending'
    or (v_proposal.payment_status in ('unpaid', 'rejected') and v_proposal.customer_payment_status <> 'unpaid')
    or v_proposal.invoice_id is not null then
    raise exception 'Proposal must be accepted and any submitted payment reviewed before issuing an invoice';
  end if;

  select created.invoice_id, created.invoice_number
    into v_invoice_id, v_invoice_number
    from public.create_invoice(
      v_proposal.booking_id,
      v_proposal.description,
      v_proposal.items,
      v_proposal.due_at,
      case when v_proposal.payment_status = 'verified' then v_proposal.payment_amount else 0 end,
      case when v_proposal.payment_status = 'verified' then v_proposal.payment_method else null end,
      case when v_proposal.payment_status = 'verified'
        then 'billing-proposal:' || v_proposal.id::text
        else null
      end
    ) created;

  update public.billing_proposals
    set status = 'invoiced', invoice_id = v_invoice_id, updated_at = now()
    where id = p_proposal_id;

  invoice_id := v_invoice_id;
  invoice_number := v_invoice_number;
  return next;
end;
$$;

revoke all on function public.create_billing_proposal(text, text, jsonb, timestamptz, text)
  from public, anon;
revoke all on function public.respond_to_billing_proposal(uuid, text)
  from public, anon;
revoke all on function public.confirm_billing_proposal_unpaid(uuid)
  from public, anon;
revoke all on function public.submit_billing_proposal_proof(uuid, text, numeric, timestamptz, text)
  from public, anon;
revoke all on function public.review_billing_proposal_payment(uuid, text, text)
  from public, anon;
revoke all on function public.issue_invoice_from_billing_proposal(uuid)
  from public, anon;

grant execute on function public.create_billing_proposal(text, text, jsonb, timestamptz, text)
  to authenticated;
grant execute on function public.respond_to_billing_proposal(uuid, text)
  to authenticated;
grant execute on function public.confirm_billing_proposal_unpaid(uuid)
  to authenticated;
grant execute on function public.submit_billing_proposal_proof(uuid, text, numeric, timestamptz, text)
  to authenticated;
grant execute on function public.review_billing_proposal_payment(uuid, text, text)
  to authenticated;
grant execute on function public.issue_invoice_from_billing_proposal(uuid)
  to authenticated;

drop policy if exists "Customers delete unsubmitted payment proof uploads" on storage.objects;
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
    and not exists (
      select 1
      from public.billing_proposals p
      where p.proof_object_path = name
    )
  );

create table public.telegram_ops_commands (
  id uuid primary key default gen_random_uuid(),
  telegram_update_id bigint not null unique check (telegram_update_id >= 0),
  telegram_user_id text not null check (telegram_user_id ~ '^[0-9]{1,24}$'),
  admin_user_id uuid not null,
  action jsonb not null check (jsonb_typeof(action) = 'object'),
  status text not null default 'pending'
    check (status in ('pending', 'executing', 'completed', 'cancelled', 'failed')),
  expires_at timestamptz not null default now() + interval '10 minutes',
  created_at timestamptz not null default now(),
  completed_at timestamptz
);

create index telegram_ops_commands_pending_idx
  on public.telegram_ops_commands (telegram_user_id, status, expires_at desc);

alter table public.telegram_ops_commands enable row level security;
revoke all on public.telegram_ops_commands from public, anon, authenticated;
grant select, insert, update on public.telegram_ops_commands to service_role;

create or replace function public.create_billing_proposal_as_telegram_admin(
  p_admin_user_id uuid,
  p_booking_id text,
  p_description text,
  p_items jsonb,
  p_due_at timestamptz,
  p_payment_method text
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.jwt() ->> 'role') is distinct from 'service_role'
    or p_admin_user_id is null
    or not exists (
      select 1
      from public.staff_roles r
      where r.user_id = p_admin_user_id
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    ) then
    raise exception 'Telegram proposal access denied' using errcode = '42501';
  end if;

  perform set_config('request.jwt.claim.sub', p_admin_user_id::text, true);
  perform set_config(
    'request.jwt.claims',
    jsonb_build_object('sub', p_admin_user_id, 'role', 'authenticated')::text,
    true
  );
  if (select auth.uid()) is distinct from p_admin_user_id then
    raise exception 'Telegram admin identity could not be established' using errcode = '42501';
  end if;
  return public.create_billing_proposal(
    p_booking_id, p_description, p_items, p_due_at, p_payment_method
  );
end;
$$;

create or replace function public.issue_billing_proposal_invoice_as_telegram_admin(
  p_admin_user_id uuid,
  p_proposal_id uuid
)
returns table (invoice_id uuid, invoice_number text)
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.jwt() ->> 'role') is distinct from 'service_role'
    or p_admin_user_id is null
    or not exists (
      select 1
      from public.staff_roles r
      where r.user_id = p_admin_user_id
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    ) then
    raise exception 'Telegram invoice access denied' using errcode = '42501';
  end if;

  perform set_config('request.jwt.claim.sub', p_admin_user_id::text, true);
  perform set_config(
    'request.jwt.claims',
    jsonb_build_object('sub', p_admin_user_id, 'role', 'authenticated')::text,
    true
  );
  if (select auth.uid()) is distinct from p_admin_user_id then
    raise exception 'Telegram admin identity could not be established' using errcode = '42501';
  end if;
  return query
    select issued.invoice_id, issued.invoice_number
    from public.issue_invoice_from_billing_proposal(p_proposal_id) issued;
end;
$$;

create or replace function public.review_billing_proposal_payment_as_telegram_admin(
  p_admin_user_id uuid,
  p_proposal_id uuid,
  p_decision text,
  p_reviewer_note text default null
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.jwt() ->> 'role') is distinct from 'service_role'
    or p_admin_user_id is null
    or not exists (
      select 1
      from public.staff_roles r
      where r.user_id = p_admin_user_id
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    ) then
    raise exception 'Telegram payment review access denied' using errcode = '42501';
  end if;

  perform set_config('request.jwt.claim.sub', p_admin_user_id::text, true);
  perform set_config(
    'request.jwt.claims',
    jsonb_build_object('sub', p_admin_user_id, 'role', 'authenticated')::text,
    true
  );
  if (select auth.uid()) is distinct from p_admin_user_id then
    raise exception 'Telegram admin identity could not be established' using errcode = '42501';
  end if;
  perform public.review_billing_proposal_payment(p_proposal_id, p_decision, p_reviewer_note);
end;
$$;

create or replace function public.review_payment_proof_as_telegram_admin(
  p_admin_user_id uuid,
  p_proof_id uuid,
  p_decision text,
  p_reviewer_note text default null
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.jwt() ->> 'role') is distinct from 'service_role'
    or p_admin_user_id is null
    or not exists (
      select 1
      from public.staff_roles r
      where r.user_id = p_admin_user_id
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    ) then
    raise exception 'Telegram payment review access denied' using errcode = '42501';
  end if;

  perform set_config('request.jwt.claim.sub', p_admin_user_id::text, true);
  perform set_config(
    'request.jwt.claims',
    jsonb_build_object('sub', p_admin_user_id, 'role', 'authenticated')::text,
    true
  );
  if (select auth.uid()) is distinct from p_admin_user_id then
    raise exception 'Telegram admin identity could not be established' using errcode = '42501';
  end if;
  perform public.review_payment_proof(p_proof_id, p_decision, p_reviewer_note);
end;
$$;

create or replace function public.confirm_manual_payment_as_telegram_admin(
  p_admin_user_id uuid,
  p_payment_id uuid
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.jwt() ->> 'role') is distinct from 'service_role'
    or p_admin_user_id is null
    or not exists (
      select 1
      from public.staff_roles r
      where r.user_id = p_admin_user_id
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    ) then
    raise exception 'Telegram payment confirmation access denied' using errcode = '42501';
  end if;

  perform set_config('request.jwt.claim.sub', p_admin_user_id::text, true);
  perform set_config(
    'request.jwt.claims',
    jsonb_build_object('sub', p_admin_user_id, 'role', 'authenticated')::text,
    true
  );
  if (select auth.uid()) is distinct from p_admin_user_id then
    raise exception 'Telegram admin identity could not be established' using errcode = '42501';
  end if;
  perform public.confirm_manual_payment(p_payment_id);
end;
$$;

revoke all on function public.create_billing_proposal_as_telegram_admin(uuid, text, text, jsonb, timestamptz, text)
  from public, anon, authenticated;
revoke all on function public.issue_billing_proposal_invoice_as_telegram_admin(uuid, uuid)
  from public, anon, authenticated;
revoke all on function public.review_billing_proposal_payment_as_telegram_admin(uuid, uuid, text, text)
  from public, anon, authenticated;
revoke all on function public.review_payment_proof_as_telegram_admin(uuid, uuid, text, text)
  from public, anon, authenticated;
revoke all on function public.confirm_manual_payment_as_telegram_admin(uuid, uuid)
  from public, anon, authenticated;

grant execute on function public.create_billing_proposal_as_telegram_admin(uuid, text, text, jsonb, timestamptz, text)
  to service_role;
grant execute on function public.issue_billing_proposal_invoice_as_telegram_admin(uuid, uuid)
  to service_role;
grant execute on function public.review_billing_proposal_payment_as_telegram_admin(uuid, uuid, text, text)
  to service_role;
grant execute on function public.review_payment_proof_as_telegram_admin(uuid, uuid, text, text)
  to service_role;
grant execute on function public.confirm_manual_payment_as_telegram_admin(uuid, uuid)
  to service_role;

notify pgrst, 'reload schema';