package com.rajawalimotor.app

internal enum class CustomerBookingFilter(val label: String) {
    ALL("Semua"),
    ACTIVE("Aktif"),
    COMPLETED("Selesai"),
    CANCELLED("Dibatalkan")
}

internal fun filterCustomerBookings(
    bookings: List<BookingRecord>,
    query: String,
    filter: CustomerBookingFilter
): List<BookingRecord> = bookings.filter { booking ->
    val statusMatches = when (filter) {
        CustomerBookingFilter.ALL -> true
        CustomerBookingFilter.ACTIVE ->
            booking.status != "Selesai" && booking.status != "Dibatalkan"
        CustomerBookingFilter.COMPLETED -> booking.status == "Selesai"
        CustomerBookingFilter.CANCELLED -> booking.status == "Dibatalkan"
    }

    statusMatches && matchesAdminSearch(
        query,
        booking.id,
        booking.name,
        booking.phone,
        booking.plate,
        booking.brand,
        booking.model,
        booking.service,
        booking.status,
        booking.date
    )
}
