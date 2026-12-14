BEGIN;
SELECT plan(8);

SELECT has_table('public', 'history_archive_batches');
SELECT has_table('public', 'history_archive_entries');
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.history_archive_batches'::regclass)
  AND
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.history_archive_entries'::regclass),
  'archive audit tables have row-level security enabled'
);
SELECT has_function('public', 'archive_completed_history', ARRAY[]::text[]);
SELECT has_function('public', 'restore_archived_history', ARRAY[]::text[]);
SELECT has_function('public', 'list_archived_history', ARRAY[]::text[]);
SELECT ok(
  has_function_privilege('authenticated', 'public.archive_completed_history()', 'EXECUTE')
  AND has_function_privilege('authenticated', 'public.restore_archived_history()', 'EXECUTE')
  AND has_function_privilege('authenticated', 'public.list_archived_history()', 'EXECUTE')
  AND NOT has_function_privilege('anon', 'public.archive_completed_history()', 'EXECUTE')
  AND NOT has_function_privilege('anon', 'public.restore_archived_history()', 'EXECUTE')
  AND NOT has_function_privilege('anon', 'public.list_archived_history()', 'EXECUTE'),
  'archive RPCs are available only to authenticated callers'
);
SELECT ok(
  NOT has_table_privilege('authenticated', 'public.history_archive_batches', 'SELECT')
  AND NOT has_table_privilege('authenticated', 'public.history_archive_entries', 'SELECT')
  AND NOT has_table_privilege('anon', 'public.history_archive_batches', 'SELECT')
  AND NOT has_table_privilege('anon', 'public.history_archive_entries', 'SELECT'),
  'archive metadata is accessible only through the scoped RPC'
);

SELECT * FROM finish();
ROLLBACK;
