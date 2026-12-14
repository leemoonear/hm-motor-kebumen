create table public.suppliers (
  id uuid primary key default gen_random_uuid(),
  name text not null unique check (char_length(trim(name)) between 1 and 160),
  contact_name text,
  phone text,
  email text,
  address text,
  notes text,
  is_active boolean not null default true,
  created_by uuid not null default auth.uid() references auth.users (id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table public.inventory_items (
  id uuid primary key default gen_random_uuid(),
  sku text not null unique check (char_length(trim(sku)) between 1 and 80),
  name text not null check (char_length(trim(name)) between 1 and 180),
  category text not null check (char_length(trim(category)) between 1 and 100),
  unit text not null check (char_length(trim(unit)) between 1 and 32),
  stock_on_hand numeric(12, 3) not null default 0 check (stock_on_hand >= 0),
  reorder_point numeric(12, 3) not null default 0 check (reorder_point >= 0),
  cost_price numeric(12, 2) not null default 0 check (cost_price >= 0),
  sale_price numeric(12, 2) not null default 0 check (sale_price >= 0),
  supplier_id uuid references public.suppliers (id) on delete set null,
  is_active boolean not null default true,
  created_by uuid not null default auth.uid() references auth.users (id) on delete restrict,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index inventory_items_supplier_id_idx
  on public.inventory_items (supplier_id)
  where supplier_id is not null;
create index inventory_items_low_stock_idx
  on public.inventory_items (stock_on_hand, name)
  where is_active and stock_on_hand <= reorder_point;

create table public.inventory_movements (
  id uuid primary key default gen_random_uuid(),
  inventory_item_id uuid not null references public.inventory_items (id) on delete restrict,
  movement_type text not null check (movement_type in ('receipt', 'consumption', 'adjustment', 'return')),
  quantity_delta numeric(12, 3) not null check (quantity_delta <> 0),
  stock_before numeric(12, 3) not null check (stock_before >= 0),
  stock_after numeric(12, 3) not null check (stock_after >= 0),
  reason text not null check (char_length(trim(reason)) between 1 and 300),
  reference text,
  recorded_by uuid not null references auth.users (id) on delete restrict,
  created_at timestamptz not null default now(),
  check (stock_after = stock_before + quantity_delta),
  check (
    (movement_type in ('receipt', 'return') and quantity_delta > 0)
    or (movement_type = 'consumption' and quantity_delta < 0)
    or movement_type = 'adjustment'
  )
);

create index inventory_movements_item_id_created_at_idx
  on public.inventory_movements (inventory_item_id, created_at desc);
create index inventory_movements_created_at_idx
  on public.inventory_movements (created_at desc);

alter table public.suppliers enable row level security;
alter table public.inventory_items enable row level security;
alter table public.inventory_movements enable row level security;

revoke all on public.suppliers, public.inventory_items, public.inventory_movements from anon, authenticated;
grant select, insert, update on public.suppliers to authenticated;
grant select, insert, update on public.inventory_items to authenticated;
grant select on public.inventory_movements to authenticated;

grant update (name, contact_name, phone, email, address, notes, is_active, updated_at)
  on public.suppliers to authenticated;
revoke update on public.suppliers from authenticated;
grant update (
  name,
  category,
  unit,
  reorder_point,
  cost_price,
  sale_price,
  supplier_id,
  is_active,
  updated_at
) on public.inventory_items to authenticated;
revoke update on public.inventory_items from authenticated;

create policy "Staff can read suppliers"
  on public.suppliers for select
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Managers can create suppliers"
  on public.suppliers for insert
  to authenticated
  with check (
    created_by = (select auth.uid())
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Managers can update suppliers"
  on public.suppliers for update
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  )
  with check (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Staff can read inventory"
  on public.inventory_items for select
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
    )
  );

create policy "Managers can create inventory items"
  on public.inventory_items for insert
  to authenticated
  with check (
    stock_on_hand = 0
    and created_by = (select auth.uid())
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Managers can update inventory catalog"
  on public.inventory_items for update
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  )
  with check (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Managers can read inventory movements"
  on public.inventory_movements for select
  to authenticated
  using (
    exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create or replace function public.record_inventory_movement(
  p_inventory_item_id uuid,
  p_movement_type text,
  p_quantity_delta numeric,
  p_reason text,
  p_reference text default null
)
returns table (movement_id uuid, stock_before numeric, stock_after numeric)
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_item public.inventory_items%rowtype;
  v_stock_after numeric(12, 3);
  v_movement_id uuid;
begin
  if auth.uid() is null or not exists (
    select 1
    from public.staff_roles r
    where r.user_id = (select auth.uid())
      and r.role in ('super_admin', 'owner', 'manager', 'admin')
  ) then
    raise exception 'Inventory access denied' using errcode = '42501';
  end if;

  if p_movement_type is null
    or p_movement_type not in ('receipt', 'consumption', 'adjustment', 'return')
    or p_quantity_delta is null
    or p_quantity_delta = 0
    or p_reason is null
    or char_length(trim(p_reason)) not between 1 and 300 then
    raise exception 'Inventory movement details are invalid';
  end if;
  if p_movement_type in ('receipt', 'return') and p_quantity_delta < 0 then
    raise exception 'Stock receipt and return quantities must be positive';
  end if;
  if p_movement_type = 'consumption' and p_quantity_delta > 0 then
    raise exception 'Stock consumption quantities must be negative';
  end if;

  select *
    into v_item
    from public.inventory_items
    where id = p_inventory_item_id
      and is_active
    for update;
  if not found then
    raise exception 'Active inventory item not found';
  end if;

  v_stock_after := v_item.stock_on_hand + p_quantity_delta;
  if v_stock_after < 0 then
    raise exception 'Stock cannot fall below zero';
  end if;

  update public.inventory_items
    set stock_on_hand = v_stock_after,
        updated_at = now()
    where id = v_item.id;

  insert into public.inventory_movements (
    inventory_item_id,
    movement_type,
    quantity_delta,
    stock_before,
    stock_after,
    reason,
    reference,
    recorded_by
  ) values (
    v_item.id,
    p_movement_type,
    p_quantity_delta,
    v_item.stock_on_hand,
    v_stock_after,
    trim(p_reason),
    nullif(trim(p_reference), ''),
    (select auth.uid())
  )
  returning id into v_movement_id;

  return query select v_movement_id, v_item.stock_on_hand, v_stock_after;
end;
$$;

revoke all on function public.record_inventory_movement(uuid, text, numeric, text, text)
  from public, anon;
grant execute on function public.record_inventory_movement(uuid, text, numeric, text, text)
  to authenticated;