-- Phase 4 chat soft-delete: support_messages gains deleted_at/deleted_by.
-- Deletion can be done by the sender or by finance staff, either directly
-- (column-limited UPDATE grant + RLS) or through the delete/restore RPCs
-- below. An AFTER UPDATE OF deleted_at trigger recomputes the conversation
-- last_message_* summary from the latest non-deleted message.
-- Note: the existing SELECT policy is intentionally unchanged; clients must
-- filter deleted_at is null when rendering a thread (keeps Undo able to see
-- and restore the row within its window).

alter table public.support_messages
  add column if not exists deleted_at timestamptz,
  add column if not exists deleted_by uuid
    references auth.users (id) on delete set null;

grant update (deleted_at, deleted_by) on table public.support_messages
  to authenticated;

drop policy if exists "Senders soft-delete their own support messages"
  on public.support_messages;
create policy "Senders soft-delete their own support messages"
  on public.support_messages for update
  to authenticated
  using (sender_id = (select auth.uid()))
  with check (sender_id = (select auth.uid()));

drop policy if exists "Finance staff moderate support messages"
  on public.support_messages;
create policy "Finance staff moderate support messages"
  on public.support_messages for update
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles as roles
      where roles.user_id = (select auth.uid())
        and roles.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  )
  with check (
    exists (
      select 1
      from public.staff_roles as roles
      where roles.user_id = (select auth.uid())
        and roles.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
    )
  );

create or replace function private.recompute_support_conversation_last_message()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_latest public.support_messages%rowtype;
begin
  select m.*
    into v_latest
  from public.support_messages as m
  where m.conversation_id = new.conversation_id
    and m.deleted_at is null
  order by m.created_at desc, m.id desc
  limit 1;

  update public.support_conversations
  set last_message_id = v_latest.id,
      last_message_sender_id = v_latest.sender_id,
      -- Keep the previous last_message_at when no visible message remains.
      last_message_at = coalesce(v_latest.created_at, last_message_at)
  where id = new.conversation_id;

  return new;
end;
$$;

revoke all on function private.recompute_support_conversation_last_message()
  from public, anon, authenticated;

drop trigger if exists support_messages_recompute_last_message
  on public.support_messages;
create trigger support_messages_recompute_last_message
  after update of deleted_at on public.support_messages
  for each row
  when (old.deleted_at is distinct from new.deleted_at)
  execute function private.recompute_support_conversation_last_message();

create or replace function public.delete_support_message(p_message_id bigint)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.support_messages as m
    where m.id = p_message_id
      and (
        m.sender_id = (select auth.uid())
        or exists (
          select 1
          from public.staff_roles as roles
          where roles.user_id = (select auth.uid())
            and roles.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
        )
      )
  ) then
    raise exception using
      errcode = '42501',
      message = 'Support message deletion denied.';
  end if;

  update public.support_messages
  set deleted_at = now(),
      deleted_by = (select auth.uid())
  where id = p_message_id
    and deleted_at is null;
end;
$$;

create or replace function public.restore_support_message(p_message_id bigint)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if not exists (
    select 1
    from public.support_messages as m
    where m.id = p_message_id
      and (
        m.sender_id = (select auth.uid())
        or exists (
          select 1
          from public.staff_roles as roles
          where roles.user_id = (select auth.uid())
            and roles.role in ('super_admin', 'owner', 'manager', 'admin', 'cashier')
        )
      )
  ) then
    raise exception using
      errcode = '42501',
      message = 'Support message restore denied.';
  end if;

  update public.support_messages
  set deleted_at = null,
      deleted_by = null
  where id = p_message_id;
end;
$$;

revoke all on function public.delete_support_message(bigint) from public, anon, authenticated;
revoke all on function public.restore_support_message(bigint) from public, anon, authenticated;
grant execute on function public.delete_support_message(bigint) to authenticated;
grant execute on function public.restore_support_message(bigint) to authenticated;
