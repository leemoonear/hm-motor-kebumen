export function createBookingId(): string {
  const suffix = crypto.randomUUID().replace(/-/g, '').slice(0, 16).toUpperCase()
  return `HM-${new Date().getFullYear()}-${suffix}`
}
