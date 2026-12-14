insert into storage.buckets (
  id,
  name,
  public,
  file_size_limit,
  allowed_mime_types
)
values (
  'payment-qris',
  'payment-qris',
  true,
  5242880,
  array['image/png', 'image/jpeg', 'image/webp']
)
on conflict (id) do update
set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

create policy "Staff can view QRIS storage object for upsert"
  on storage.objects for select
  to authenticated
  using (
    bucket_id = 'payment-qris'
    and name = 'qris/current'
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Staff can upload customer QRIS"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'payment-qris'
    and name = 'qris/current'
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );

create policy "Staff can replace customer QRIS"
  on storage.objects for update
  to authenticated
  using (
    bucket_id = 'payment-qris'
    and name = 'qris/current'
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  )
  with check (
    bucket_id = 'payment-qris'
    and name = 'qris/current'
    and exists (
      select 1
      from public.staff_roles r
      where r.user_id = (select auth.uid())
        and r.role in ('super_admin', 'owner', 'manager', 'admin')
    )
  );