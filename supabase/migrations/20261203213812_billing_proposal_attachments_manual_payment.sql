alter table public.billing_proposals
  add column attachments jsonb not null default '[]'::jsonb
    check (jsonb_typeof(attachments) = 'array'),
  add column admin_payment_status text not null default 'unconfirmed'
    check (admin_payment_status in ('unconfirmed', 'unpaid', 'paid')),
  add column admin_payment_confirmed_at timestamptz,
  add column admin_payment_confirmed_by uuid references auth.users (id) on delete restrict,
  add constraint billing_proposals_admin_payment_confirmation_check check (
    (admin_payment_status = 'unconfirmed'
      and admin_payment_confirmed_at is null
      and admin_payment_confirmed_by is null)
    or (admin_payment_status in ('unpaid', 'paid')
      and admin_payment_confirmed_at is not null
      and admin_payment_confirmed_by is not null)
  );

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'billing-attachments',
  'billing-attachments',
  false,
  5242880,
  array['image/jpeg', 'image/png', 'application/pdf']
)
on conflict (id) do update
set public = false,
    file_size_limit = excluded.file_size_limit,
    allowed_mime_types = excluded.allowed_mime_types;

create policy "Finance staff upload billing attachments"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'billing-attachments'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

create policy "Customers and finance staff read billing attachments"
  on storage.objects for select
  to authenticated
  using (
    bucket_id = 'billing-attachments'
    and (
      exists (
        select 1
        from public.staff_roles r
        where r.user_id = (select auth.uid())
          and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
      )
      or exists (
        select 1
        from public.billing_proposals p
        where p.customer_id = (select auth.uid())
          and p.attachments @> jsonb_build_array(jsonb_build_object('path', name))
      )
    )
  );

create policy "Finance staff delete unlinked billing attachments"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id = 'billing-attachments'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
    and not exists (
      select 1
      from public.billing_proposals p
      where p.attachments @> jsonb_build_array(jsonb_build_object('path', name))
    )
  );

create or replace function public.create_billing_proposal_with_attachments(
  p_booking_id text,
  p_description text,
  p_items jsonb,
  p_due_at timestamptz,
  p_payment_method text,
  p_attachments jsonb
)
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_proposal_id uuid;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception 'Billing proposal access denied' using errcode = '42501';
  end if;
  if p_attachments is null
    or jsonb_typeof(p_attachments) <> 'array'
    or jsonb_array_length(p_attachments) > 3 then
    raise exception 'A proposal can include up to three valid attachments';
  end if;
  if exists (
    select 1
    from jsonb_to_recordset(p_attachments) as a(path text, file_name text, content_type text)
    where a.path is null
      or a.path !~ (
        '^' || (select auth.uid())::text || '/[0-9a-f-]{36}\.(jpg|jpeg|png|pdf)$'
      )
      or a.file_name is null
      or char_length(trim(a.file_name)) not between 1 and 250
      or a.content_type is null
      or a.content_type not in ('image/jpeg', 'image/png', 'application/pdf')
  ) then
    raise exception 'One or more billing attachments are invalid';
  end if;
  if exists (
    select a.path
    from jsonb_to_recordset(p_attachments) as a(path text)
    group by a.path
    having count(*) > 1
  ) then
    raise exception 'Billing attachment paths must be unique';
  end if;

  v_proposal_id := public.create_billing_proposal(
    p_booking_id,
    p_description,
    p_items,
    p_due_at,
    p_payment_method
  );

  update public.billing_proposals
    set attachments = p_attachments
    where id = v_proposal_id
      and created_by = (select auth.uid());
  if not found then
    raise exception 'Billing proposal attachments could not be saved';
  end if;

  return v_proposal_id;
end;
$$;

create or replace function public.admin_set_billing_proposal_payment_status(
  p_proposal_id uuid,
  p_decision text
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_proposal public.billing_proposals%rowtype;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception 'Billing payment access denied' using errcode = '42501';
  end if;
  if p_decision is null or p_decision not in ('paid', 'unpaid') then
    raise exception 'Choose paid or unpaid';
  end if;

  select *
    into v_proposal
    from public.billing_proposals
    where id = p_proposal_id
    for update;
  if not found
    or v_proposal.status <> 'accepted'
    or v_proposal.invoice_id is not null
    or v_proposal.payment_status = 'pending' then
    raise exception 'Proposal is not available for payment confirmation';
  end if;
  if v_proposal.payment_status = 'verified' then
    if p_decision = 'paid' then
      return;
    end if;
    raise exception 'A verified payment cannot be marked unpaid';
  end if;

  update public.billing_proposals
    set admin_payment_status = p_decision,
        admin_payment_confirmed_at = now(),
        admin_payment_confirmed_by = (select auth.uid()),
        updated_at = now()
    where id = p_proposal_id;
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
  v_paid_amount numeric(12, 2);
  v_payment_method text;
  v_payment_reference text;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
  ) then
    raise exception 'Invoice access denied' using errcode = '42501';
  end if;

  select *
    into v_proposal
    from public.billing_proposals
    where id = p_proposal_id
    for update;
  if not found
    or v_proposal.status <> 'accepted'
    or v_proposal.payment_status = 'pending'
    or (
      v_proposal.payment_status in ('unpaid', 'rejected')
      and v_proposal.customer_payment_status <> 'unpaid'
      and v_proposal.admin_payment_status not in ('paid', 'unpaid')
    )
    or v_proposal.invoice_id is not null then
    raise exception 'Proposal must be accepted and its payment status confirmed before issuing an invoice';
  end if;

  v_paid_amount := case
    when v_proposal.payment_status = 'verified' then v_proposal.payment_amount
    when v_proposal.admin_payment_status = 'paid' then v_proposal.amount
    else 0
  end;
  v_payment_method := case
    when v_paid_amount > 0 then v_proposal.payment_method
    else null
  end;
  v_payment_reference := case
    when v_proposal.payment_status = 'verified'
      then 'billing-proposal:' || v_proposal.id::text
    when v_proposal.admin_payment_status = 'paid'
      then 'billing-proposal-admin:' || v_proposal.id::text
    else null
  end;

  select created.invoice_id, created.invoice_number
    into v_invoice_id, v_invoice_number
    from public.create_invoice(
      v_proposal.booking_id,
      v_proposal.description,
      v_proposal.items,
      v_proposal.due_at,
      v_paid_amount,
      v_payment_method,
      v_payment_reference
    ) created;

  update public.billing_proposals
    set status = 'invoiced', invoice_id = v_invoice_id, updated_at = now()
    where id = p_proposal_id;

  invoice_id := v_invoice_id;
  invoice_number := v_invoice_number;
  return next;
end;
$$;

create or replace function public.prevent_conflicting_billing_proposal_payment()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  if old.admin_payment_status <> 'unconfirmed'
    and new.payment_status = 'pending'
    and old.payment_status <> 'pending' then
    raise exception 'Admin has already confirmed this proposal payment status';
  end if;
  return new;
end;
$$;

create trigger prevent_conflicting_billing_proposal_payment
  before update on public.billing_proposals
  for each row
  execute function public.prevent_conflicting_billing_proposal_payment();

revoke all on function public.create_billing_proposal_with_attachments(text, text, jsonb, timestamptz, text, jsonb)
  from public, anon;
revoke all on function public.admin_set_billing_proposal_payment_status(uuid, text)
  from public, anon;
revoke all on function public.issue_invoice_from_billing_proposal(uuid)
  from public, anon;

grant execute on function public.create_billing_proposal_with_attachments(text, text, jsonb, timestamptz, text, jsonb)
  to authenticated;
grant execute on function public.admin_set_billing_proposal_payment_status(uuid, text)
  to authenticated;
grant execute on function public.issue_invoice_from_billing_proposal(uuid)
  to authenticated;