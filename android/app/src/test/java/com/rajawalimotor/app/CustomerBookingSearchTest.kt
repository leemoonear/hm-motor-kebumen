package com.rajawalimotor.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerBookingSearchTest {
    @Test
    fun filtersByBookingStatusAndKeepsReadyForPickupActive() {
        val bookings = listOf(
            booking("active", "Sedang diperbaiki"),
            booking("ready", "Siap Diambil"),
            booking("done", "Selesai"),
            booking("cancelled", "Dibatalkan")
        )

        assertEquals(
            listOf("active", "ready"),
            filterCustomerBookings(bookings, "", CustomerBookingFilter.ACTIVE).map(BookingRecord::id)
        )
        assertEquals(
            listOf("done"),
            filterCustomerBookings(bookings, "", CustomerBookingFilter.COMPLETED).map(BookingRecord::id)
        )
        assertEquals(
            listOf("cancelled"),
            filterCustomerBookings(bookings, "", CustomerBookingFilter.CANCELLED).map(BookingRecord::id)
        )
    }

    @Test
    fun searchesCustomerVehicleServiceAndStatusWithoutCaseSensitivity() {
        val bookings = listOf(booking("HM-123", "Sedang diperbaiki"))

        assertEquals(
            listOf("HM-123"),
            filterCustomerBookings(bookings, " b 1234 ", CustomerBookingFilter.ALL).map(BookingRecord::id)
        )
        assertEquals(
            listOf("HM-123"),
            filterCustomerBookings(bookings, "TOYOTA", CustomerBookingFilter.ALL).map(BookingRecord::id)
        )
        assertEquals(
            listOf("HM-123"),
            filterCustomerBookings(bookings, "diperbaiki", CustomerBookingFilter.ALL).map(BookingRecord::id)
        )
        assertTrue(filterCustomerBookings(bookings, "Honda", CustomerBookingFilter.ALL).isEmpty())
    }

    private fun booking(id: String, status: String) = BookingRecord(
        id = id,
        name = "Sari",
        phone = "081234567890",
        vehicleType = "Mobil",
        brand = "Toyota",
        model = "Avanza",
        plate = "B 1234 XX",
        service = "Servis mesin",
        complaint = "",
        date = "2026-12-10",
        time = "09:30:00",
        status = status,
        createdAt = "2026-12-01T10:00:00Z"
    )
}
