create table if not exists public.bookings (
  id text primary key,
  name text not null,
  phone text not null,
  vehicle_type text not null,
  brand text not null,
  model text not null,
  plate text not null,
  year text,
  service text not null,
  complaint text not null,
  date date not null,
  time time not null,
  status text not null default 'Menunggu konfirmasi',
  created_at timestamptz not null default timezone('utc', now()),
  unique (date, time)
);

alter table public.bookings enable row level security;

create policy "Public can create bookings"
  on public.bookings
  for insert
  to anon, authenticated
  with check (true);

create policy "Only authenticated staff can read bookings"
  on public.bookings
  for select
  to authenticated
  using (true);

create policy "Only authenticated staff can update bookings"
  on public.bookings
  for update
  to authenticated
  using (true)
  with check (true);

create policy "Only authenticated staff can delete bookings"
  on public.bookings
  for delete
  to authenticated
  using (true);

grant insert on public.bookings to anon, authenticated;
grant select, update, delete on public.bookings to authenticated;
