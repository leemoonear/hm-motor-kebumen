// Internal primary key for bookings.id. This legacy-format value stays the
// database PK (historical references keep working); it is NOT the
// customer-facing booking code.
export function createBookingId(): string {
  const suffix = crypto.randomUUID().replace(/-/g, '').slice(0, 16).toUpperCase()
  return `RJW-${new Date().getFullYear()}-${suffix}`
}

export type BookingCodeFields = {
  id: string
  booking_code?: string | null
}

// Customer-facing booking code: server-generated RJW-001, RJW-002, ...
// (bookings.booking_code via booking_code_seq). Falls back to the internal
// id for historical bookings created before that column existed.
export function bookingDisplayCode(booking: BookingCodeFields): string {
  return booking.booking_code || booking.id
}

// Best-effort: after insert, resolve the server-generated booking_code via
// search_booking (granted to anon, so guest bookings work too). Before the
// booking_code migration is applied the RPC simply returns no booking_code
// and the internal id is used instead — safe to run in any deploy order.
export async function withServerBookingCode<T extends BookingCodeFields>(
  booking: T,
  fetchCode: (id: string) => Promise<string | null>,
): Promise<T> {
  if (booking.booking_code) return booking
  try {
    const code = await fetchCode(booking.id)
    return code ? { ...booking, booking_code: code } : booking
  } catch {
    return booking
  }
}
