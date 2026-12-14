drop function if exists public.search_booking(text);

create function public.search_booking(p_query text)
returns table (
  id text,
  brand text,
  model text,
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
    b.status,
    b.date,
    to_char(b.time, 'HH24:MI')
  from public.bookings as b
  where upper(btrim(coalesce(p_query, ''))) ~ '^HM-[0-9]{4}-[A-F0-9]{16}$'
    and upper(b.id) = upper(btrim(p_query))
  limit 1;
$$;

revoke all on function public.search_booking(text) from public, anon, authenticated;
grant execute on function public.search_booking(text) to anon, authenticated;

notify pgrst, 'reload schema';