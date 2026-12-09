BEGIN;
SELECT plan(13);

SELECT has_table('public', 'payment_proofs');
SELECT has_column('public', 'payment_proofs', 'object_path');
SELECT has_column('public', 'payment_proofs', 'reviewer_note');
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.payment_proofs'::regclass),
  'payment proof row-level security is enabled'
);
SELECT has_function(
  'public',
  'submit_payment_proof',
  ARRAY['uuid', 'uuid', 'text', 'numeric', 'text', 'timestamp with time zone', 'text']
);
SELECT has_function('public', 'review_payment_proof', ARRAY['uuid', 'text', 'text']);
SELECT ok(
  has_function_privilege(
    'authenticated',
    'public.submit_payment_proof(uuid,uuid,text,numeric,text,timestamptz,text)',
    'EXECUTE'
  )
  AND NOT has_function_privilege(
    'anon',
    'public.submit_payment_proof(uuid,uuid,text,numeric,text,timestamptz,text)',
    'EXECUTE'
  )
  AND has_function_privilege(
    'authenticated',
    'public.review_payment_proof(uuid,text,text)',
    'EXECUTE'
  )
  AND NOT has_function_privilege(
    'anon',
    'public.review_payment_proof(uuid,text,text)',
    'EXECUTE'
  ),
  'only authenticated callers can invoke the role-checked payment proof RPCs'
);
SELECT ok(
  (SELECT NOT public FROM storage.buckets WHERE id = 'payment-proofs')
  AND (SELECT file_size_limit = 5242880 FROM storage.buckets WHERE id = 'payment-proofs')
  AND (SELECT allowed_mime_types = ARRAY['image/jpeg', 'image/png', 'application/pdf']::text[] FROM storage.buckets WHERE id = 'payment-proofs'),
  'payment proof bucket is private and limited to 5 MB images or PDFs'
);
SELECT ok(
  EXISTS (
    SELECT 1 FROM pg_policies
    WHERE schemaname = 'storage'
      AND tablename = 'objects'
      AND policyname = 'Customers upload their own payment proofs'
  )
  AND EXISTS (
    SELECT 1 FROM pg_policies
    WHERE schemaname = 'storage'
      AND tablename = 'objects'
      AND policyname = 'Customers and finance staff read payment proofs'
  ),
  'payment proof uploads and reads are restricted by storage policies'
);
SELECT ok(
  EXISTS (
    SELECT 1
    FROM pg_publication_tables
    WHERE pubname = 'supabase_realtime'
      AND schemaname = 'public'
      AND tablename = 'invoice_payments'
  ),
  'invoice payment receipts are published for customer realtime updates'
);
SELECT ok(
  EXISTS (
    SELECT 1
    FROM pg_policies
    WHERE schemaname = 'storage'
      AND tablename = 'objects'
      AND policyname = 'Customers delete unsubmitted payment proof uploads'
      AND position('invoice_payments' IN COALESCE(qual, '')) > 0
  ),
  'linked invoice receipts cannot be deleted as orphaned uploads'
);
SELECT ok(
  EXISTS (
    SELECT 1
    FROM pg_index i
    JOIN pg_class c ON c.oid = i.indexrelid
    WHERE i.indrelid = 'public.invoice_payments'::regclass
      AND i.indisunique
      AND pg_get_indexdef(c.oid) LIKE '%payment-proof:%'
  ),
  'verified payment proof references cannot be recorded twice'
);
SELECT ok(
  position(
    'public.payment_proofs'
    in pg_get_functiondef('public.apply_invoice_payment()'::regprocedure)
  ) > 0,
  'invoice payment ledger trigger reserves pending payment proofs'
);

SELECT * FROM finish();
ROLLBACK;
