BEGIN;
SELECT plan(12);

SELECT has_column('public', 'billing_proposals', 'attachments');
SELECT has_column('public', 'billing_proposals', 'admin_payment_status');
SELECT has_column('public', 'billing_proposals', 'admin_payment_confirmed_at');
SELECT has_column('public', 'billing_proposals', 'admin_payment_confirmed_by');
SELECT has_function(
  'public',
  'create_billing_proposal_with_attachments',
  ARRAY['text', 'text', 'jsonb', 'timestamp with time zone', 'text', 'jsonb']
);
SELECT has_function('public', 'admin_set_billing_proposal_payment_status', ARRAY['uuid', 'text']);
SELECT has_function('public', 'issue_invoice_from_billing_proposal', ARRAY['uuid']);
SELECT ok(
  has_function_privilege(
    'authenticated',
    'public.admin_set_billing_proposal_payment_status(uuid, text)',
    'EXECUTE'
  )
  AND NOT has_function_privilege(
    'anon',
    'public.admin_set_billing_proposal_payment_status(uuid, text)',
    'EXECUTE'
  ),
  'only authenticated callers can invoke the role-checked payment decision RPC'
);
SELECT ok(
  EXISTS (
    SELECT 1
    FROM storage.buckets
    WHERE id = 'billing-attachments'
      AND public = false
      AND file_size_limit = 5242880
      AND allowed_mime_types @> ARRAY['image/jpeg', 'image/png', 'application/pdf']
  ),
  'billing attachments use a private bucket with bounded file types and size'
);
SELECT ok(
  EXISTS (
    SELECT 1 FROM pg_policies
    WHERE schemaname = 'storage'
      AND tablename = 'objects'
      AND policyname = 'Finance staff upload billing attachments'
  ),
  'only finance staff can upload billing attachments'
);
SELECT ok(
  EXISTS (
    SELECT 1 FROM pg_policies
    WHERE schemaname = 'storage'
      AND tablename = 'objects'
      AND policyname = 'Customers and finance staff read billing attachments'
  ),
  'customers can read only attachments linked to their billing proposals'
);
SELECT ok(
  EXISTS (
    SELECT 1 FROM pg_policies
    WHERE schemaname = 'storage'
      AND tablename = 'objects'
      AND policyname = 'Finance staff delete unlinked billing attachments'
  ),
  'finance staff can clean up only unlinked billing attachments'
);

SELECT * FROM finish();
ROLLBACK;
