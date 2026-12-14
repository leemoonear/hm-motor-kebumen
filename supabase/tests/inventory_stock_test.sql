BEGIN;
SELECT plan(14);

SELECT has_table('public', 'suppliers');
SELECT has_table('public', 'inventory_items');
SELECT has_table('public', 'inventory_movements');
SELECT has_function(
  'public',
  'record_inventory_movement',
  ARRAY['uuid', 'text', 'numeric', 'text', 'text']
);
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.suppliers'::regclass),
  'supplier row-level security is enabled'
);
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.inventory_items'::regclass),
  'inventory item row-level security is enabled'
);
SELECT ok(
  (SELECT relrowsecurity FROM pg_class WHERE oid = 'public.inventory_movements'::regclass),
  'inventory movement row-level security is enabled'
);
SELECT ok(
  NOT has_table_privilege('authenticated', 'public.inventory_movements', 'INSERT')
  AND NOT has_column_privilege('authenticated', 'public.inventory_items', 'stock_on_hand', 'UPDATE'),
  'stock can only change through the movement RPC'
);
SELECT ok(
  has_function_privilege(
    'authenticated',
    'public.record_inventory_movement(uuid,text,numeric,text,text)',
    'EXECUTE'
  ),
  'authenticated staff can execute the stock movement RPC'
);
SELECT ok(
  NOT has_function_privilege(
    'anon',
    'public.record_inventory_movement(uuid,text,numeric,text,text)',
    'EXECUTE'
  ),
  'anonymous users cannot execute the stock movement RPC'
);
SELECT ok(
  (SELECT prosecdef FROM pg_proc WHERE oid = 'public.record_inventory_movement(uuid,text,numeric,text,text)'::regprocedure),
  'stock changes run through the privileged atomic RPC'
);
SELECT ok(
  (SELECT proconfig @> ARRAY['search_path=""'] FROM pg_proc WHERE oid = 'public.record_inventory_movement(uuid,text,numeric,text,text)'::regprocedure),
  'the stock movement RPC pins an empty search path'
);
SELECT ok(
  NOT has_table_privilege('anon', 'public.inventory_items', 'SELECT')
  AND NOT has_table_privilege('anon', 'public.inventory_movements', 'SELECT'),
  'anonymous users cannot read inventory or movement data'
);
SELECT ok(
  EXISTS (
    SELECT 1
    FROM pg_index i
    JOIN pg_class c ON c.oid = i.indexrelid
    WHERE i.indrelid = 'public.inventory_items'::regclass
      AND i.indisvalid
      AND pg_get_indexdef(c.oid) LIKE '%stock_on_hand%'
  ),
  'stock levels are indexed for inventory queries'
);

SELECT * FROM finish();
ROLLBACK;
