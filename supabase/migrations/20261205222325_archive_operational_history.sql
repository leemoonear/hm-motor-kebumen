create table public.history_archive_batches (
  id uuid primary key default gen_random_uuid(),
  archived_by uuid references auth.users (id) on delete set null,
  archived_at timestamptz not null default now(),
  restored_by uuid references auth.users (id) on delete set null,
  restored_at timestamptz
);

create table public.history_archive_entries (
  batch_id uuid not null references public.history_archive_batches (id) on delete cascade,
  record_type text not null check (
    record_type in (
      'booking',
      'invoice_payment',
      'payment_proof',
      'billing_proposal',
      'expense',
      'inventory_movement'
    )
  ),
  record_id text not null,
  primary key (batch_id, record_type, record_id)
);

create index history_archive_entries_record_idx
  on public.history_archive_entries (record_type, record_id, batch_id);

alter table public.history_archive_batches enable row level security;
alter table public.history_archive_entries enable row level security;
revoke all on public.history_archive_batches, public.history_archive_entries
  from public, anon, authenticated;

create or replace function public.archive_completed_history()
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_batch_id uuid;
  v_added integer := 0;
  v_rows integer;
begin
  if not exists (
    select 1
    from public.staff_roles
    where user_id = (select auth.uid())
      and role = 'super_admin'
  ) then
    raise exception using errcode = '42501', message = 'Hanya super admin yang dapat mengarsipkan riwayat.';
  end if;

  insert into public.history_archive_batches (archived_by)
  values ((select auth.uid()))
  returning id into v_batch_id;

  insert into public.history_archive_entries (batch_id, record_type, record_id)
  select v_batch_id, 'booking', b.id
  from public.bookings b
  where b.status in ('Selesai', 'Dibatalkan')
    and not exists (
      select 1
      from public.history_archive_entries e
      join public.history_archive_batches archive_batch on archive_batch.id = e.batch_id
      where archive_batch.restored_at is null
        and e.record_type = 'booking'
        and e.record_id = b.id
    );
  get diagnostics v_rows = row_count;
  v_added := v_added + v_rows;

  insert into public.history_archive_entries (batch_id, record_type, record_id)
  select v_batch_id, 'invoice_payment', p.id::text
  from public.invoice_payments p
  where p.status in ('paid', 'failed', 'refunded')
    and not exists (
      select 1
      from public.history_archive_entries e
      join public.history_archive_batches archive_batch on archive_batch.id = e.batch_id
      where archive_batch.restored_at is null
        and e.record_type = 'invoice_payment'
        and e.record_id = p.id::text
    );
  get diagnostics v_rows = row_count;
  v_added := v_added + v_rows;

  insert into public.history_archive_entries (batch_id, record_type, record_id)
  select v_batch_id, 'payment_proof', p.id::text
  from public.payment_proofs p
  where p.status in ('verified', 'rejected')
    and not exists (
      select 1
      from public.history_archive_entries e
      join public.history_archive_batches archive_batch on archive_batch.id = e.batch_id
      where archive_batch.restored_at is null
        and e.record_type = 'payment_proof'
        and e.record_id = p.id::text
    );
  get diagnostics v_rows = row_count;
  v_added := v_added + v_rows;

  insert into public.history_archive_entries (batch_id, record_type, record_id)
  select v_batch_id, 'billing_proposal', p.id::text
  from public.billing_proposals p
  where p.status in ('declined', 'cancelled')
    and not exists (
      select 1
      from public.history_archive_entries e
      join public.history_archive_batches archive_batch on archive_batch.id = e.batch_id
      where archive_batch.restored_at is null
        and e.record_type = 'billing_proposal'
        and e.record_id = p.id::text
    );
  get diagnostics v_rows = row_count;
  v_added := v_added + v_rows;

  insert into public.history_archive_entries (batch_id, record_type, record_id)
  select v_batch_id, 'expense', e.id::text
  from public.expenses e
  where not exists (
    select 1
    from public.history_archive_entries entry
    join public.history_archive_batches archive_batch on archive_batch.id = entry.batch_id
    where archive_batch.restored_at is null
      and entry.record_type = 'expense'
      and entry.record_id = e.id::text
  );
  get diagnostics v_rows = row_count;
  v_added := v_added + v_rows;

  insert into public.history_archive_entries (batch_id, record_type, record_id)
  select v_batch_id, 'inventory_movement', m.id::text
  from public.inventory_movements m
  where not exists (
    select 1
    from public.history_archive_entries entry
    join public.history_archive_batches archive_batch on archive_batch.id = entry.batch_id
    where archive_batch.restored_at is null
      and entry.record_type = 'inventory_movement'
      and entry.record_id = m.id::text
  );
  get diagnostics v_rows = row_count;
  v_added := v_added + v_rows;

  if v_added = 0 then
    raise exception 'Tidak ada riwayat selesai yang dapat diarsipkan.';
  end if;
end;
$$;

create or replace function public.restore_archived_history()
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.staff_roles
    where user_id = (select auth.uid())
      and role = 'super_admin'
  ) then
    raise exception using errcode = '42501', message = 'Hanya super admin yang dapat memulihkan riwayat.';
  end if;

  update public.history_archive_batches
  set restored_by = (select auth.uid()),
      restored_at = now()
  where restored_at is null;

  if not found then
    raise exception 'Tidak ada arsip riwayat untuk dipulihkan.';
  end if;
end;
$$;

create or replace function public.list_archived_history()
returns table (record_type text, record_id text)
language sql
stable
security definer
set search_path = ''
as $$
  select distinct e.record_type, e.record_id
  from public.history_archive_entries e
  join public.history_archive_batches archive_batch on archive_batch.id = e.batch_id
  where archive_batch.restored_at is null
    and (
      exists (
        select 1
        from public.staff_roles r
        where r.user_id = (select auth.uid())
          and r.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
      )
      or (
        e.record_type in ('booking', 'inventory_movement')
        and exists (
          select 1
          from public.staff_roles r
          where r.user_id = (select auth.uid())
            and r.role in ('mechanic', 'mekanik')
        )
      )
      or (
        e.record_type = 'booking'
        and exists (
          select 1
          from public.bookings b
          where b.id = e.record_id
            and b.customer_id = (select auth.uid())
        )
      )
      or (
        e.record_type = 'invoice_payment'
        and exists (
          select 1
          from public.invoice_payments p
          join public.invoices i on i.id = p.invoice_id
          where p.id::text = e.record_id
            and i.customer_id = (select auth.uid())
        )
      )
      or (
        e.record_type = 'payment_proof'
        and exists (
          select 1
          from public.payment_proofs p
          where p.id::text = e.record_id
            and p.customer_id = (select auth.uid())
        )
      )
      or (
        e.record_type = 'billing_proposal'
        and exists (
          select 1
          from public.billing_proposals p
          where p.id::text = e.record_id
            and p.customer_id = (select auth.uid())
        )
      )
    );
$$;

revoke all on function public.archive_completed_history() from public, anon, authenticated;
revoke all on function public.restore_archived_history() from public, anon, authenticated;
revoke all on function public.list_archived_history() from public, anon, authenticated;
grant execute on function public.archive_completed_history() to authenticated;
grant execute on function public.restore_archived_history() to authenticated;
grant execute on function public.list_archived_history() to authenticated;