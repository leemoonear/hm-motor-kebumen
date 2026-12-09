create or replace function public.search_booking(p_query text)
returns table (
  id text,
  brand text,
  model text,
  plate text,
  status text,
  booking_date date,
  booking_time text
)
language sql
stable
security definer
set search_path = ''
as $$
  select
    b.id,
    b.brand,
    b.model,
    b.plate,
    b.status,
    b.date,
    to_char(b.time, 'HH24:MI')
  from public.bookings b
  where
    upper(btrim(b.id)) = upper(btrim(p_query))
    or upper(regexp_replace(coalesce(b.plate, ''), '[^A-Za-z0-9]', '', 'g'))
      = upper(regexp_replace(p_query, '[^A-Za-z0-9]', '', 'g'))
    or regexp_replace(coalesce(b.phone, ''), '[^0-9]', '', 'g')
      = regexp_replace(p_query, '[^0-9]', '', 'g')
  limit 10;
$$;

revoke all on function public.search_booking(text) from public, anon, authenticated;
grant execute on function public.search_booking(text) to anon, authenticated;
notify pgrst, 'reload schema';
