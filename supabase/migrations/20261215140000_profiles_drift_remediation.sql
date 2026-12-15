-- Phase 4 drift remediation (audit Addendum 2): the production-only table
-- public.profiles (RLS disabled, no policies, 1 row) is not created by any
-- migration and is not used by the application (the app uses staff_roles,
-- customer_profiles and staff_profiles). Revoke API access, enable RLS, then
-- drop the orphaned table. Guarded by to_regclass so re-runs are safe no-ops.

do $$
begin
  if to_regclass('public.profiles') is not null then
    execute 'revoke all on table public.profiles from anon, authenticated';
    execute 'alter table public.profiles enable row level security';
    execute 'drop table public.profiles';
  end if;
end;
$$;
