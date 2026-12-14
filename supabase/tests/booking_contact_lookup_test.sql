BEGIN;
SELECT plan(8);

SELECT has_function(
  'public',
  'search_booking_by_contact',
  ARRAY['text', 'text']
);
SELECT ok(
  has_function_privilege(
    'authenticated',
    'public.search_booking_by_contact(text,text)',
    'EXECUTE'
  )
  AND NOT has_function_privilege(
    'anon',
    'public.search_booking_by_contact(text,text)',
    'EXECUTE'
  ),
  'only authenticated users can execute the contact lookup'
);

INSERT INTO auth.users (
  id, aud, role, email, encrypted_password, email_confirmed_at,
  raw_app_meta_data, raw_user_meta_data, created_at, updated_at
) VALUES (
  '00000000-0000-0000-0000-000000000001',
  'authenticated',
  'authenticated',
  'booking-lookup-test@example.invalid',
  '',
  now(),
  '{}'::jsonb,
  '{}'::jsonb,
  now(),
  now()
);

INSERT INTO public.bookings (
  id, name, phone, vehicle_type, brand, model, plate,
  service, complaint, date, time, customer_id
) VALUES (
  'RJW-2026-0123456789ABCDEF',
  'Lookup test',
  '+62 812-3456-7890',
  'Mobil',
  'Test',
  'Vehicle',
  'B 1234 XYZ',
  'Servis',
  '',
  DATE '2099-01-01',
  TIME '08:00',
  '00000000-0000-0000-0000-000000000001'
);

SET LOCAL ROLE authenticated;
SELECT set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000001', true);

SELECT is(
  (SELECT count(*)::integer FROM public.search_booking_by_contact('6281234567890', 'b-1234 xyz')),
  1,
  'an authenticated booking owner can match phone and plate after formatting normalization'
);
SELECT is(
  (SELECT count(*)::integer FROM public.search_booking_by_contact('6281234567890', 'B 9999 XYZ')),
  0,
  'matching phone without matching plate does not reveal the booking'
);
SELECT is(
  (SELECT count(*)::integer FROM public.search_booking_by_contact('6280000000000', 'B 1234 XYZ')),
  0,
  'matching plate without matching phone does not reveal the booking'
);
SELECT is(
  (SELECT count(*)::integer FROM public.search_booking_by_contact('invalid', 'B 1234 XYZ')),
  0,
  'invalid phone input cannot match a booking'
);
SELECT is(
  (SELECT count(*)::integer FROM public.search_booking_by_contact('6281234567890', '')),
  0,
  'empty plate input cannot match a booking'
);
SELECT set_config('request.jwt.claim.sub', '00000000-0000-0000-0000-000000000002', true);
SELECT is(
  (SELECT count(*)::integer
   FROM public.search_booking_by_contact('6281234567890', 'B 1234 XYZ')),
  0,
  'a different authenticated user cannot retrieve the booking'
);
RESET ROLE;

SELECT * FROM finish();
ROLLBACK;
