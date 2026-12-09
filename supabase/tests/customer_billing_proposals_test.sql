BEGIN;
SELECT plan(21);

SELECT has_table('public', 'billing_proposals');
SELECT has_column('public', 'billing_proposals', 'items');
SELECT has_column('public', 'billing_proposals', 'proof_object_path');
SELECT has_column('public', 'billing_proposals', 'invoice_id');
SELECT has_column('public', 'billing_proposals', 'customer_payment_status');
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.billing_proposals'::regclass),
  'billing proposal row-level security is enabled'
);
SELECT has_function(
  'public',
  'create_billing_proposal',
  ARRAY['text', 'text', 'jsonb', 'timestamp with time zone', 'text']
);
SELECT has_function('public', 'respond_to_billing_proposal', ARRAY['uuid', 'text']);
SELECT has_function('public', 'confirm_billing_proposal_unpaid', ARRAY['uuid']);
SELECT has_function(
  'public',
  'submit_billing_proposal_proof',
  ARRAY['uuid', 'text', 'numeric', 'timestamp with time zone', 'text']
);
SELECT has_function('public', 'review_billing_proposal_payment', ARRAY['uuid', 'text', 'text']);
SELECT has_function('public', 'issue_invoice_from_billing_proposal', ARRAY['uuid']);
SELECT ok(
  has_function_privilege(
    'authenticated',
    'public.issue_invoice_from_billing_proposal(uuid)',
    'EXECUTE'
  )
  AND NOT has_function_privilege(
    'anon',
    'public.issue_invoice_from_billing_proposal(uuid)',
    'EXECUTE'
  ),
  'only authenticated callers can invoke the role-checked invoice issuance RPC'
);
SELECT ok(
  has_function_privilege(
    'authenticated',
    'public.confirm_billing_proposal_unpaid(uuid)',
    'EXECUTE'
  )
  AND NOT has_function_privilege(
    'anon',
    'public.confirm_billing_proposal_unpaid(uuid)',
    'EXECUTE'
  ),
  'only authenticated customers can invoke the owner-checked unpaid confirmation RPC'
);
SELECT ok(
  EXISTS (
    SELECT 1 FROM pg_policies
    WHERE schemaname = 'public'
      AND tablename = 'billing_proposals'
      AND policyname = 'Customers and finance staff can read billing proposals'
  )
  AND NOT has_table_privilege('anon', 'public.billing_proposals', 'SELECT')
  AND NOT has_table_privilege('authenticated', 'public.billing_proposals', 'INSERT')
  AND NOT has_table_privilege('authenticated', 'public.billing_proposals', 'UPDATE'),
  'proposal rows are readable through ownership/staff RLS and writes use checked RPCs'
);
SELECT has_table('public', 'telegram_ops_commands');
SELECT has_column('public', 'telegram_ops_commands', 'telegram_update_id');
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.telegram_ops_commands'::regclass),
  'Telegram command audit records have row-level security enabled'
);
SELECT ok(
  EXISTS (
    SELECT 1
    FROM pg_indexes
    WHERE schemaname = 'public'
      AND tablename = 'telegram_ops_commands'
      AND indexdef ILIKE '%UNIQUE%telegram_update_id%'
  ),
  'Telegram command creation is idempotent per incoming update'
);
SELECT ok(
  has_table_privilege('service_role', 'public.telegram_ops_commands', 'SELECT')
  AND has_table_privilege('service_role', 'public.telegram_ops_commands', 'INSERT')
  AND has_table_privilege('service_role', 'public.telegram_ops_commands', 'UPDATE')
  AND NOT has_table_privilege('anon', 'public.telegram_ops_commands', 'SELECT')
  AND NOT has_table_privilege('authenticated', 'public.telegram_ops_commands', 'SELECT'),
  'only the service role can access Telegram command audit records'
);
SELECT ok(
  (
    SELECT count(*) = 5 AND bool_and(
      prosecdef
      AND has_function_privilege('service_role', oid, 'EXECUTE')
      AND NOT has_function_privilege('anon', oid, 'EXECUTE')
      AND NOT has_function_privilege('authenticated', oid, 'EXECUTE')
    )
    FROM pg_proc
    WHERE pronamespace = 'public'::regnamespace
      AND proname IN (
        'create_billing_proposal_as_telegram_admin',
        'issue_billing_proposal_invoice_as_telegram_admin',
        'review_billing_proposal_payment_as_telegram_admin',
        'review_payment_proof_as_telegram_admin',
        'confirm_manual_payment_as_telegram_admin'
      )
  ),
  'Telegram admin RPCs are security-definer functions restricted to service-role callers'
);

SELECT * FROM finish();
ROLLBACK;
