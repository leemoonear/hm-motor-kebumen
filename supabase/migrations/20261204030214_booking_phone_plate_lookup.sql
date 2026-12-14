create or replace function public.search_booking_by_contact(
  p_phone text,
  p_plate text
)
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
  where length(regexp_replace(coalesce(p_phone, ''), '[^0-9]', '', 'g')) between 9 and 15
    and length(regexp_replace(coalesce(p_plate, ''), '[^A-Za-z0-9]', '', 'g')) between 2 and 12
    and regexp_replace(coalesce(b.phone, ''), '[^0-9]', '', 'g') =
      regexp_replace(coalesce(p_phone, ''), '[^0-9]', '', 'g')
    and upper(regexp_replace(coalesce(b.plate, ''), '[^A-Za-z0-9]', '', 'g')) =
      upper(regexp_replace(coalesce(p_plate, ''), '[^A-Za-z0-9]', '', 'g'))
  order by b.created_at desc
  limit 1;
$$;

revoke all on function public.search_booking_by_contact(text, text)
  from public, anon, authenticated;
grant execute on function public.search_booking_by_contact(text, text)
  to anon, authenticated;

notify pgrst, 'reload schema';