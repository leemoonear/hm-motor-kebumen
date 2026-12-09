BEGIN;
SELECT plan(11);

SELECT has_table('public', 'invoice_items');
SELECT has_table('public', 'invoice_payments');
SELECT has_table('public', 'expenses');
SELECT has_function(
  'public',
  'create_invoice',
  ARRAY['text', 'text', 'jsonb', 'timestamp with time zone', 'numeric', 'text', 'text']
);
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.invoice_items'::regclass),
  'invoice item row-level security is enabled'
);
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.invoice_payments'::regclass),
  'invoice payment row-level security is enabled'
);
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.expenses'::regclass),
  'expense row-level security is enabled'
);
SELECT ok(
  EXISTS (
    SELECT 1
    FROM pg_index i
    JOIN pg_class c ON c.oid = i.indexrelid
    WHERE i.indrelid = 'public.invoice_payments'::regclass
      AND i.indisunique
      AND pg_get_indexdef(c.oid) LIKE '%provider_transaction_id%'
  ),
  'gateway transaction identifiers are unique'
);
SELECT ok(
  NOT has_table_privilege('authenticated', 'public.invoices', 'INSERT')
  AND NOT has_table_privilege('authenticated', 'public.invoice_items', 'INSERT'),
  'invoice rows can only be created through the validated RPC'
);
SELECT ok(
  has_function_privilege(
    'authenticated',
    'public.create_invoice(text,text,jsonb,timestamptz,numeric,text,text)',
    'EXECUTE'
  ),
  'authenticated staff can execute the invoice RPC'
);
SELECT ok(
  NOT has_function_privilege(
    'anon',
    'public.create_invoice(text,text,jsonb,timestamptz,numeric,text,text)',
    'EXECUTE'
  ),
  'anonymous users cannot execute the invoice RPC'
);

SELECT * FROM finish();
ROLLBACK;
