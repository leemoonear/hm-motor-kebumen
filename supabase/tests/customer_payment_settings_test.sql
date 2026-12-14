BEGIN;
SELECT plan(24);

SELECT has_table('public', 'payment_settings');
SELECT has_column('public', 'payment_settings', 'bank_name');
SELECT has_column('public', 'payment_settings', 'bank_account_number');
SELECT has_column('public', 'payment_settings', 'bank_account_name');
SELECT has_column('public', 'payment_settings', 'qris_image_url');
SELECT has_column('public', 'payment_settings', 'enabled_methods');
SELECT has_column('public', 'payment_settings', 'customer_service_whatsapp');
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.payment_settings'::regclass),
  'payment settings row-level security is enabled'
);
SELECT ok(
  has_column_privilege('anon', 'public.payment_settings', 'bank_name', 'SELECT')
  AND NOT has_table_privilege('anon', 'public.payment_settings', 'INSERT,UPDATE,DELETE'),
  'customers can read payment settings but cannot change them'
);
SELECT ok(
  has_column_privilege('authenticated', 'public.payment_settings', 'bank_name', 'SELECT')
  AND has_column_privilege('authenticated', 'public.payment_settings', 'bank_name', 'UPDATE')
  AND NOT has_table_privilege('authenticated', 'public.payment_settings', 'INSERT,DELETE'),
  'signed-in clients can read settings and only update allowed columns'
);
SELECT ok(
  has_column_privilege('anon', 'public.payment_settings', 'enabled_methods', 'SELECT')
  AND has_column_privilege('anon', 'public.payment_settings', 'customer_service_whatsapp', 'SELECT')
  AND NOT has_column_privilege('anon', 'public.payment_settings', 'enabled_methods', 'UPDATE')
  AND NOT has_column_privilege('anon', 'public.payment_settings', 'customer_service_whatsapp', 'UPDATE'),
  'public clients can read published methods and contact number but cannot change them'
);
SELECT ok(
  has_column_privilege('authenticated', 'public.payment_settings', 'enabled_methods', 'UPDATE')
  AND has_column_privilege('authenticated', 'public.payment_settings', 'customer_service_whatsapp', 'UPDATE'),
  'authenticated clients receive column grants for admin-managed payment settings'
);
SELECT ok(
  EXISTS (
    SELECT 1
    FROM pg_policies
    WHERE schemaname = 'public'
      AND tablename = 'payment_settings'
      AND policyname = 'Anyone can read payment settings'
      AND qual = 'true'
  ),
  'the public read policy only exposes the intentionally public payment settings'
);
SELECT ok(
  (SELECT count(*) = 1
   FROM pg_policies
   WHERE schemaname = 'public'
     AND tablename = 'payment_settings'
     AND coalesce(qual, '') LIKE '%staff_roles%'),
  'only staff roles can update payment settings'
);
SELECT has_function('public', 'submit_manual_payment', ARRAY['uuid', 'numeric', 'text']);
SELECT ok(
  has_function_privilege('authenticated', 'public.submit_manual_payment(uuid,numeric,text)', 'EXECUTE')
  AND NOT has_function_privilege('anon', 'public.submit_manual_payment(uuid,numeric,text)', 'EXECUTE'),
  'only authenticated users can submit a manual payment report'
);
SELECT has_function('public', 'confirm_manual_payment', ARRAY['uuid']);
SELECT ok(
  has_function_privilege('authenticated', 'public.confirm_manual_payment(uuid)', 'EXECUTE')
  AND NOT has_function_privilege('anon', 'public.confirm_manual_payment(uuid)', 'EXECUTE'),
  'only authenticated users can invoke the role-checked payment confirmation RPC'
);
SELECT has_function('public', 'void_invoice_payment', ARRAY['uuid']);
SELECT ok(
  has_function_privilege('authenticated', 'public.void_invoice_payment(uuid)', 'EXECUTE')
  AND NOT has_function_privilege('anon', 'public.void_invoice_payment(uuid)', 'EXECUTE'),
  'only authenticated users can invoke the role-checked payment void RPC'
);
SELECT ok(
  (SELECT public FROM storage.buckets WHERE id = 'payment-qris')
  AND (SELECT file_size_limit = 5242880 FROM storage.buckets WHERE id = 'payment-qris')
  AND (SELECT allowed_mime_types = ARRAY['image/png', 'image/jpeg', 'image/webp']::text[] FROM storage.buckets WHERE id = 'payment-qris'),
  'QRIS bucket is public-read with a 5 MB image-only limit'
);
SELECT ok(
  (SELECT count(*) = 3
   FROM pg_policies
   WHERE schemaname = 'storage'
     AND tablename = 'objects'
     AND policyname IN (
       'Staff can view QRIS storage object for upsert',
       'Staff can upload customer QRIS',
       'Staff can replace customer QRIS'
     )),
  'QRIS upload and upsert operations have staff-only policies'
);
SELECT results_eq(
  $$SELECT count(*)::integer FROM public.payment_settings WHERE id = true$$,
  ARRAY[1],
  'exactly one public payment settings row is seeded'
);

SET LOCAL ROLE authenticated;
SELECT set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000001', true);
SELECT results_eq(
  $$WITH changed AS (
      UPDATE public.payment_settings
      SET bank_name = 'Unauthorized'
      WHERE id = true
      RETURNING 1
    )
    SELECT count(*)::integer FROM changed$$,
  ARRAY[0],
  'a signed-in customer without a staff role cannot change payment settings'
);
RESET ROLE;

SELECT * FROM finish();
ROLLBACK;
