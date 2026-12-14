package com.rajawalimotor.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class BookingValidationTest {
    @Test
    fun acceptsCommonLocalAndInternationalPhoneFormats() {
        assertTrue(isValidBookingPhone("0812 3456 7890"))
        assertTrue(isValidBookingPhone("+62 812-3456-7890"))
        assertTrue(isValidBookingPhone("(021) 5555 1234"))
    }

    @Test
    fun rejectsMissingMalformedAndOutOfRangePhoneNumbers() {
        assertFalse(isValidBookingPhone(""))
        assertFalse(isValidBookingPhone("1234567"))
        assertFalse(isValidBookingPhone("0812-abc-7890"))
        assertFalse(isValidBookingPhone("08+12 3456 7890"))
        assertFalse(isValidBookingPhone("+62 812 3456 7890 1234"))
    }

    @Test
    fun rejectsSlotsAtOrBeforeNowAndAcceptsFutureSlots() {
        val now = LocalDateTime.of(2026, 12, 5, 14, 30)
        val today = LocalDate.of(2026, 12, 5)

        assertFalse(isBookingSlotInFuture(today, LocalTime.of(14, 30), now))
        assertFalse(isBookingSlotInFuture(today, LocalTime.of(9, 0), now))
        assertTrue(isBookingSlotInFuture(today, LocalTime.of(16, 0), now))
        assertTrue(isBookingSlotInFuture(today.plusDays(1), LocalTime.of(8, 0), now))
    }
}
