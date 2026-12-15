-- Phase 4 data management: audited, server-side operational data reset.
--
-- Categories accepted by reset_operational_data:
--   telegram_ops, billing_proposals, payment_proofs, payments,
--   invoices, bookings, expenses, inventory_movements, support_chat, archives
-- ('payments' = invoice_payments + payment_transactions;
--  'support_chat' = support_conversations, messages cascade;
--  'archives' = history_archive_batches, entries cascade.)
--
-- Dependency expansion (FK-safe, same order as scripts/reset_demo_data.sql):
--   * invoices requested  -> also delete, for the affected invoices only,
--     billing_proposals / payment_proofs / invoice_payments /
--     payment_transactions / invoice_items first.
--   * bookings requested  -> also delete, for the affected bookings only,
--     billing_proposals first.
-- Prerequisite rows are scoped by their parent's id set; they do not need to
-- match the date/status filters themselves, otherwise an in-range parent
-- could not be deleted while an out-of-range child still references it.
--
-- Filters: rows match when (p_date_from is null or created_at >= p_date_from)
-- and (p_date_to is null or created_at <= p_date_to) [date_to inclusive].
-- p_status is applied only where a status column is part of the requested
-- category (bookings, payment_proofs, billing_proposals, invoice_payments,
-- payment_transactions, expenses); other tables ignore it.
-- History batches have no created_at column (verified live); archived_at is
-- used as their timestamp for date filtering. History archive entries have
-- no timestamp at all and are counted/deleted via their parent batch.
--
-- Storage object paths for every row about to be deleted are collected
-- BEFORE any delete and returned in the RPC result (and stored in the audit
-- row); physical removal happens in the data-management Edge Function.
-- billing_proposals.attachments is a jsonb array of objects carrying a
-- 'path' key (see 20261203213812), stored in bucket 'billing-attachments'.

create table public.data_reset_audit_logs (
  id uuid primary key default gen_random_uuid(),
  executed_by uuid references auth.users (id) on delete set null,
  categories text[] not null,
  date_from timestamptz,
  date_to timestamptz,
  status_filter text,
  restart_sequences boolean not null default false,
  counts_before jsonb not null default '{}'::jsonb,
  deleted_counts jsonb not null default '{}'::jsonb,
  storage_paths jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

alter table public.data_reset_audit_logs enable row level security;
revoke all on table public.data_reset_audit_logs from public, anon, authenticated;
grant select on table public.data_reset_audit_logs to authenticated;

create policy "Data admins read data reset audit logs"
  on public.data_reset_audit_logs for select
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles as roles
      where roles.user_id = (select auth.uid())
        and roles.role in ('super_admin', 'owner')
    )
  );

create or replace function private.is_data_admin()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
  select exists (
    select 1
    from public.staff_roles as roles
    where roles.user_id = (select auth.uid())
      and roles.role in ('super_admin', 'owner')
  );
$$;

revoke all on function private.is_data_admin() from public, anon, authenticated;

create or replace function public.preview_operational_counts(
  p_date_from timestamptz default null,
  p_date_to timestamptz default null,
  p_status text default null
)
returns table (category text, record_count bigint)
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not private.is_data_admin() then
    raise exception using
      errcode = '42501',
      message = 'Only super admins and owners may preview operational data.';
  end if;

  return query
    select 'telegram_ops_commands' as category, count(*)::bigint as record_count
    from public.telegram_ops_commands as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
    union all
    select 'billing_proposals', count(*)::bigint
    from public.billing_proposals as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
      and (p_status is null or t.status = p_status)
    union all
    select 'payment_proofs', count(*)::bigint
    from public.payment_proofs as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
      and (p_status is null or t.status = p_status)
    union all
    select 'invoice_payments', count(*)::bigint
    from public.invoice_payments as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
      and (p_status is null or t.status = p_status)
    union all
    select 'payment_transactions', count(*)::bigint
    from public.payment_transactions as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
      and (p_status is null or t.status = p_status)
    union all
    select 'invoice_items', count(*)::bigint
    from public.invoice_items as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
    union all
    select 'invoices', count(*)::bigint
    from public.invoices as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
    union all
    select 'bookings', count(*)::bigint
    from public.bookings as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
      and (p_status is null or t.status = p_status)
    union all
    select 'expenses', count(*)::bigint
    from public.expenses as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
      and (p_status is null or t.status = p_status)
    union all
    select 'inventory_movements', count(*)::bigint
    from public.inventory_movements as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
    union all
    select 'support_messages', count(*)::bigint
    from public.support_messages as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
    union all
    select 'support_conversations', count(*)::bigint
    from public.support_conversations as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to)
    union all
    select 'history_archive_batches', count(*)::bigint
    from public.history_archive_batches as t
    where (p_date_from is null or t.archived_at >= p_date_from)
      and (p_date_to is null or t.archived_at <= p_date_to)
    union all
    select 'history_archive_entries', count(*)::bigint
    from public.history_archive_entries as t;
end;
$$;

create or replace function public.reset_operational_data(
  p_categories text[],
  p_date_from timestamptz default null,
  p_date_to timestamptz default null,
  p_status text default null,
  p_restart_sequences boolean default false
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_categories text[] := coalesce(p_categories, '{}'::text[]);
  v_do_telegram boolean;
  v_do_billing_direct boolean;
  v_do_proofs_direct boolean;
  v_do_payments boolean;
  v_do_invoices boolean;
  v_do_bookings boolean;
  v_do_expenses boolean;
  v_do_movements boolean;
  v_do_support boolean;
  v_do_archives boolean;
  v_invoice_ids uuid[] := '{}'::uuid[];
  v_booking_ids text[] := '{}'::text[];
  v_billing_ids uuid[] := '{}'::uuid[];
  v_proof_ids uuid[] := '{}'::uuid[];
  v_invoice_payment_ids uuid[] := '{}'::uuid[];
  v_payment_txn_ids uuid[] := '{}'::uuid[];
  v_invoice_item_ids uuid[] := '{}'::uuid[];
  v_telegram_ids uuid[] := '{}'::uuid[];
  v_expense_ids uuid[] := '{}'::uuid[];
  v_movement_ids uuid[] := '{}'::uuid[];
  v_support_conversation_ids uuid[] := '{}'::uuid[];
  v_support_message_count bigint := 0;
  v_archive_batch_ids uuid[] := '{}'::uuid[];
  v_archive_entry_count bigint := 0;
  v_counts_before jsonb := '{}'::jsonb;
  v_deleted_counts jsonb := '{}'::jsonb;
  v_storage_paths jsonb;
  v_rows integer;
  v_audit_id uuid;
  v_sequence_name text;
begin
  if not private.is_data_admin() then
    raise exception using
      errcode = '42501',
      message = 'Only super admins and owners may reset operational data.';
  end if;

  if cardinality(v_categories) = 0 then
    raise exception using
      errcode = '22023',
      message = 'At least one category is required.';
  end if;

  if exists (
    select 1
    from unnest(v_categories) as requested(category)
    where requested.category not in (
      'telegram_ops',
      'billing_proposals',
      'payment_proofs',
      'payments',
      'invoices',
      'bookings',
      'expenses',
      'inventory_movements',
      'support_chat',
      'archives'
    )
  ) then
    raise exception using
      errcode = '22023',
      message = 'Unknown operational data category.';
  end if;

  v_do_telegram := 'telegram_ops' = any (v_categories);
  v_do_billing_direct := 'billing_proposals' = any (v_categories);
  v_do_proofs_direct := 'payment_proofs' = any (v_categories);
  v_do_payments := 'payments' = any (v_categories);
  v_do_invoices := 'invoices' = any (v_categories);
  v_do_bookings := 'bookings' = any (v_categories);
  v_do_expenses := 'expenses' = any (v_categories);
  v_do_movements := 'inventory_movements' = any (v_categories);
  v_do_support := 'support_chat' = any (v_categories);
  v_do_archives := 'archives' = any (v_categories);

  -- Affected invoice / booking id sets first: dependent (prerequisite) rows
  -- below are scoped to these sets.
  if v_do_invoices then
    select coalesce(array_agg(i.id), '{}'::uuid[]) into v_invoice_ids
    from public.invoices as i
    where (p_date_from is null or i.created_at >= p_date_from)
      and (p_date_to is null or i.created_at <= p_date_to);
  end if;

  if v_do_bookings then
    select coalesce(array_agg(b.id), '{}'::text[]) into v_booking_ids
    from public.bookings as b
    where (p_date_from is null or b.created_at >= p_date_from)
      and (p_date_to is null or b.created_at <= p_date_to)
      and (p_status is null or b.status = p_status);
  end if;

  if v_do_billing_direct or v_do_invoices or v_do_bookings then
    select coalesce(array_agg(bp.id), '{}'::uuid[]) into v_billing_ids
    from public.billing_proposals as bp
    where (
        v_do_billing_direct
        and (p_date_from is null or bp.created_at >= p_date_from)
        and (p_date_to is null or bp.created_at <= p_date_to)
        and (p_status is null or bp.status = p_status)
      )
      or (v_do_invoices and bp.invoice_id = any (v_invoice_ids))
      or (v_do_bookings and bp.booking_id = any (v_booking_ids));
  end if;

  if v_do_proofs_direct or v_do_invoices then
    select coalesce(array_agg(pp.id), '{}'::uuid[]) into v_proof_ids
    from public.payment_proofs as pp
    where (
        v_do_proofs_direct
        and (p_date_from is null or pp.created_at >= p_date_from)
        and (p_date_to is null or pp.created_at <= p_date_to)
        and (p_status is null or pp.status = p_status)
      )
      or (v_do_invoices and pp.invoice_id = any (v_invoice_ids));
  end if;

  if v_do_payments or v_do_invoices then
    select coalesce(array_agg(ip.id), '{}'::uuid[]) into v_invoice_payment_ids
    from public.invoice_payments as ip
    where (
        v_do_payments
        and (p_date_from is null or ip.created_at >= p_date_from)
        and (p_date_to is null or ip.created_at <= p_date_to)
        and (p_status is null or ip.status = p_status)
      )
      or (v_do_invoices and ip.invoice_id = any (v_invoice_ids));

    select coalesce(array_agg(pt.id), '{}'::uuid[]) into v_payment_txn_ids
    from public.payment_transactions as pt
    where (
        v_do_payments
        and (p_date_from is null or pt.created_at >= p_date_from)
        and (p_date_to is null or pt.created_at <= p_date_to)
        and (p_status is null or pt.status = p_status)
      )
      or (v_do_invoices and pt.invoice_id = any (v_invoice_ids));
  end if;

  if v_do_invoices then
    select coalesce(array_agg(ii.id), '{}'::uuid[]) into v_invoice_item_ids
    from public.invoice_items as ii
    where ii.invoice_id = any (v_invoice_ids);
  end if;

  if v_do_telegram then
    select coalesce(array_agg(t.id), '{}'::uuid[]) into v_telegram_ids
    from public.telegram_ops_commands as t
    where (p_date_from is null or t.created_at >= p_date_from)
      and (p_date_to is null or t.created_at <= p_date_to);
  end if;

  if v_do_expenses then
    select coalesce(array_agg(e.id), '{}'::uuid[]) into v_expense_ids
    from public.expenses as e
    where (p_date_from is null or e.created_at >= p_date_from)
      and (p_date_to is null or e.created_at <= p_date_to)
      and (p_status is null or e.status = p_status);
  end if;

  if v_do_movements then
    select coalesce(array_agg(m.id), '{}'::uuid[]) into v_movement_ids
    from public.inventory_movements as m
    where (p_date_from is null or m.created_at >= p_date_from)
      and (p_date_to is null or m.created_at <= p_date_to);
  end if;

  if v_do_support then
    select coalesce(array_agg(c.id), '{}'::uuid[]) into v_support_conversation_ids
    from public.support_conversations as c
    where (p_date_from is null or c.created_at >= p_date_from)
      and (p_date_to is null or c.created_at <= p_date_to);

    select count(*)::bigint into v_support_message_count
    from public.support_messages as m
    where m.conversation_id = any (v_support_conversation_ids);
  end if;

  if v_do_archives then
    select coalesce(array_agg(ab.id), '{}'::uuid[]) into v_archive_batch_ids
    from public.history_archive_batches as ab
    where (p_date_from is null or ab.archived_at >= p_date_from)
      and (p_date_to is null or ab.archived_at <= p_date_to);

    select count(*)::bigint into v_archive_entry_count
    from public.history_archive_entries as ae
    where ae.batch_id = any (v_archive_batch_ids);
  end if;

  -- Counts about to be deleted, per table actually in scope (computed inline
  -- from the same id sets used for the deletes below).
  if v_do_telegram then
    v_counts_before := v_counts_before
      || jsonb_build_object('telegram_ops_commands', cardinality(v_telegram_ids));
  end if;
  if v_do_billing_direct or v_do_invoices or v_do_bookings then
    v_counts_before := v_counts_before
      || jsonb_build_object('billing_proposals', cardinality(v_billing_ids));
  end if;
  if v_do_proofs_direct or v_do_invoices then
    v_counts_before := v_counts_before
      || jsonb_build_object('payment_proofs', cardinality(v_proof_ids));
  end if;
  if v_do_payments or v_do_invoices then
    v_counts_before := v_counts_before
      || jsonb_build_object('invoice_payments', cardinality(v_invoice_payment_ids))
      || jsonb_build_object('payment_transactions', cardinality(v_payment_txn_ids));
  end if;
  if v_do_invoices then
    v_counts_before := v_counts_before
      || jsonb_build_object('invoice_items', cardinality(v_invoice_item_ids))
      || jsonb_build_object('invoices', cardinality(v_invoice_ids));
  end if;
  if v_do_bookings then
    v_counts_before := v_counts_before
      || jsonb_build_object('bookings', cardinality(v_booking_ids));
  end if;
  if v_do_expenses then
    v_counts_before := v_counts_before
      || jsonb_build_object('expenses', cardinality(v_expense_ids));
  end if;
  if v_do_movements then
    v_counts_before := v_counts_before
      || jsonb_build_object('inventory_movements', cardinality(v_movement_ids));
  end if;
  if v_do_support then
    v_counts_before := v_counts_before
      || jsonb_build_object('support_messages', v_support_message_count)
      || jsonb_build_object(
           'support_conversations', cardinality(v_support_conversation_ids)
         );
  end if;
  if v_do_archives then
    v_counts_before := v_counts_before
      || jsonb_build_object('history_archive_entries', v_archive_entry_count)
      || jsonb_build_object(
           'history_archive_batches', cardinality(v_archive_batch_ids)
         );
  end if;

  -- Storage paths for affected rows only, collected BEFORE any delete.
  v_storage_paths := jsonb_build_object(
    'payment-proofs',
    coalesce(
      (
        select jsonb_agg(paths.path)
        from (
          select pp.object_path as path
          from public.payment_proofs as pp
          where pp.id = any (v_proof_ids)
            and pp.object_path is not null
            and btrim(pp.object_path) <> ''
          union
          select ip.receipt_object_path as path
          from public.invoice_payments as ip
          where ip.id = any (v_invoice_payment_ids)
            and ip.receipt_object_path is not null
            and btrim(ip.receipt_object_path) <> ''
          union
          select bp.proof_object_path as path
          from public.billing_proposals as bp
          where bp.id = any (v_billing_ids)
            and bp.proof_object_path is not null
            and btrim(bp.proof_object_path) <> ''
        ) as paths
      ),
      '[]'::jsonb
    ),
    'billing-attachments',
    coalesce(
      (
        select jsonb_agg(att.path)
        from (
          select distinct elem ->> 'path' as path
          from public.billing_proposals as bp
          cross join lateral jsonb_array_elements(bp.attachments) as elem
          where bp.id = any (v_billing_ids)
            and elem ->> 'path' is not null
            and btrim(elem ->> 'path') <> ''
        ) as att
      ),
      '[]'::jsonb
    ),
    'expense-receipts',
    coalesce(
      (
        select jsonb_agg(exp.path)
        from (
          select e.attachment_path as path
          from public.expenses as e
          where e.id = any (v_expense_ids)
            and e.attachment_path is not null
            and btrim(e.attachment_path) <> ''
        ) as exp
      ),
      '[]'::jsonb
    )
  );

  -- FK-safe delete order (mirrors scripts/reset_demo_data.sql).
  if v_do_telegram then
    delete from public.telegram_ops_commands
    where id = any (v_telegram_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('telegram_ops_commands', v_rows);
  end if;

  if v_do_billing_direct or v_do_invoices or v_do_bookings then
    delete from public.billing_proposals
    where id = any (v_billing_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('billing_proposals', v_rows);
  end if;

  if v_do_proofs_direct or v_do_invoices then
    delete from public.payment_proofs
    where id = any (v_proof_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('payment_proofs', v_rows);
  end if;

  if v_do_payments or v_do_invoices then
    delete from public.invoice_payments
    where id = any (v_invoice_payment_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('invoice_payments', v_rows);

    delete from public.payment_transactions
    where id = any (v_payment_txn_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('payment_transactions', v_rows);
  end if;

  if v_do_invoices then
    delete from public.invoice_items
    where id = any (v_invoice_item_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('invoice_items', v_rows);

    delete from public.invoices
    where id = any (v_invoice_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('invoices', v_rows);
  end if;

  if v_do_bookings then
    delete from public.bookings
    where id = any (v_booking_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('bookings', v_rows);
  end if;

  if v_do_expenses then
    delete from public.expenses
    where id = any (v_expense_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('expenses', v_rows);
  end if;

  if v_do_movements then
    delete from public.inventory_movements
    where id = any (v_movement_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('inventory_movements', v_rows);
  end if;

  if v_do_support then
    -- Messages are removed by the conversations cascade; their count was
    -- taken before the delete above.
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('support_messages', v_support_message_count);

    delete from public.support_conversations
    where id = any (v_support_conversation_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('support_conversations', v_rows);
  end if;

  if v_do_archives then
    -- Entries likewise cascade from their batches.
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('history_archive_entries', v_archive_entry_count);

    delete from public.history_archive_batches
    where id = any (v_archive_batch_ids);
    get diagnostics v_rows = row_count;
    v_deleted_counts := v_deleted_counts
      || jsonb_build_object('history_archive_batches', v_rows);
  end if;

  if coalesce(p_restart_sequences, false) then
    for v_sequence_name in
      select unnest(array[
        'invoice_number_seq',
        'payment_txn_seq',
        'expense_txn_seq',
        'booking_code_seq'
      ]) as name
    loop
      if to_regclass('public.' || v_sequence_name) is not null then
        execute format('alter sequence public.%I restart with 1', v_sequence_name);
      end if;
    end loop;
  end if;

  insert into public.data_reset_audit_logs (
    executed_by,
    categories,
    date_from,
    date_to,
    status_filter,
    restart_sequences,
    counts_before,
    deleted_counts,
    storage_paths
  )
  values (
    (select auth.uid()),
    v_categories,
    p_date_from,
    p_date_to,
    p_status,
    coalesce(p_restart_sequences, false),
    v_counts_before,
    v_deleted_counts,
    v_storage_paths
  )
  returning id into v_audit_id;

  return jsonb_build_object(
    'deleted', v_deleted_counts,
    'storage_paths', v_storage_paths,
    'audit_id', v_audit_id
  );
end;
$$;

revoke all on function public.preview_operational_counts(timestamptz, timestamptz, text)
  from public, anon, authenticated;
revoke all on function public.reset_operational_data(text[], timestamptz, timestamptz, text, boolean)
  from public, anon, authenticated;
grant execute on function public.preview_operational_counts(timestamptz, timestamptz, text)
  to authenticated;
grant execute on function public.reset_operational_data(text[], timestamptz, timestamptz, text, boolean)
  to authenticated;
