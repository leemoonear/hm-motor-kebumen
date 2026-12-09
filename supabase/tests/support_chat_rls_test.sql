begin;
select plan(10);

select ok(
  (select relrowsecurity from pg_class where oid = 'public.support_conversations'::regclass),
  'support conversations enforce row-level security'
);
select ok(
  (select relrowsecurity from pg_class where oid = 'public.support_messages'::regclass),
  'support messages enforce row-level security'
);
select ok(
  not has_table_privilege('anon', 'public.support_conversations', 'SELECT')
    and not has_table_privilege('anon', 'public.support_messages', 'SELECT'),
  'anonymous visitors cannot read support chats'
);
select ok(
  has_table_privilege('authenticated', 'public.support_conversations', 'SELECT')
    and has_column_privilege('authenticated', 'public.support_conversations', 'customer_id', 'INSERT')
    and not has_column_privilege('authenticated', 'public.support_conversations', 'last_message_at', 'INSERT'),
  'signed-in users can read and open conversations subject to RLS'
);
select ok(
  has_table_privilege('authenticated', 'public.support_messages', 'SELECT')
    and has_column_privilege('authenticated', 'public.support_messages', 'conversation_id', 'INSERT')
    and has_column_privilege('authenticated', 'public.support_messages', 'sender_id', 'INSERT')
    and has_column_privilege('authenticated', 'public.support_messages', 'body', 'INSERT')
    and not has_column_privilege('authenticated', 'public.support_messages', 'id', 'INSERT')
    and not has_column_privilege('authenticated', 'public.support_messages', 'created_at', 'INSERT'),
  'signed-in users can read and send messages subject to RLS'
);
select ok(
  not has_table_privilege('authenticated', 'public.support_messages', 'UPDATE')
    and not has_table_privilege('authenticated', 'public.support_messages', 'DELETE'),
  'clients cannot edit or delete chat history'
);
select ok(
  exists (
    select 1
    from pg_policies
    where schemaname = 'public'
      and tablename = 'support_messages'
      and policyname = 'Customers and staff send support messages'
  ),
  'message inserts are restricted by participant policies'
);
select ok(
  exists (
    select 1
    from pg_trigger
    where tgrelid = 'public.support_messages'::regclass
      and tgname = 'support_messages_update_conversation'
      and not tgisinternal
  ),
  'new messages update their conversation notification metadata'
);
select ok(
  not has_function_privilege(
    'anon',
    'private.update_support_conversation_after_message()',
    'EXECUTE'
  ),
  'anonymous visitors cannot invoke the metadata trigger function'
);
select ok(
  not has_function_privilege(
    'authenticated',
    'private.update_support_conversation_after_message()',
    'EXECUTE'
  ),
  'signed-in clients cannot invoke the metadata trigger function directly'
);

select * from finish();
rollback;
