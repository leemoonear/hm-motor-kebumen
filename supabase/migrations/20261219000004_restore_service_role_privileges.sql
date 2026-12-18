-- Restore service_role privileges (2026-12-18)
--
-- Root cause: default privileges in schema public (for objects created by
-- role postgres) had been narrowed so that service_role only received
-- TRUNCATE/REFERENCES/TRIGGER/MAINTAIN on tables, nothing on sequences, and
-- no EXECUTE on functions. As a result Edge Functions using the service key
-- failed with 42501 "permission denied", e.g. data-management could not read
-- public.staff_roles ("Staff authorization could not be checked", HTTP 500).
--
-- service_role is a server-side key that bypasses RLS; restoring its DML,
-- sequence and function privileges matches the standard Supabase baseline.
-- anon/authenticated keep their deliberately narrow, per-table grants.

grant select, insert, update, delete on all tables in schema public to service_role;
grant usage, select on all sequences in schema public to service_role;
grant execute on all functions in schema public to service_role;

alter default privileges for role postgres in schema public
  grant select, insert, update, delete on tables to service_role;
alter default privileges for role postgres in schema public
  grant usage, select on sequences to service_role;
alter default privileges for role postgres in schema public
  grant execute on functions to service_role;
