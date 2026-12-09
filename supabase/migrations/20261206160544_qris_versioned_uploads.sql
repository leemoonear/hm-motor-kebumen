drop policy if exists "Staff can upload customer QRIS" on storage.objects;

create policy "Staff can upload versioned customer QRIS"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'payment-qris'
    and (
      name = 'qris/current'
      or name ~ '^qris/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}[.](png|jpg|webp)$'
    )
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );