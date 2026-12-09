alter function public.search_booking_by_contact(text, text)
  security invoker;

revoke all on function public.search_booking_by_contact(text, text)
  from public, anon, authenticated;
grant execute on function public.search_booking_by_contact(text, text)
  to authenticated;

notify pgrst, 'reload schema';