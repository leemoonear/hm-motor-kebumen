BEGIN;
SELECT plan(6);

SELECT has_column('public', 'customer_profiles', 'avatar_path');
SELECT has_table('public', 'staff_profiles');
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.staff_profiles'::regclass),
  'staff profile row-level security is enabled'
);
SELECT ok(
  NOT has_table_privilege('anon', 'public.staff_profiles', 'SELECT')
  AND has_table_privilege('authenticated', 'public.staff_profiles', 'SELECT'),
  'staff profiles are only exposed to authenticated users'
);
SELECT is(
  (SELECT b.public::text FROM storage.buckets AS b WHERE b.id = 'profile-avatars'),
  'false',
  'avatar bucket is private'
);
SELECT is(
  (SELECT file_size_limit FROM storage.buckets WHERE id = 'profile-avatars'),
  2097152::bigint,
  'avatar uploads are limited to 2 MB'
);

SELECT * FROM finish();
ROLLBACK;
