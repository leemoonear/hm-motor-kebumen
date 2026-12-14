package com.rajawalimotor.app

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

internal fun isValidBookingPhone(value: String): Boolean {
    val phone = value.trim()
    if (phone.isEmpty() || phone.any { !it.isDigit() && it !in "+- ()" }) return false
    if (phone.count { it == '+' } > 1 || ('+' in phone && !phone.startsWith('+'))) return false
    return phone.count(Char::isDigit) in 8..15
}

internal fun isBookingSlotInFuture(
    date: LocalDate,
    time: LocalTime,
    currentDateTime: LocalDateTime
): Boolean = LocalDateTime.of(date, time).isAfter(currentDateTime)
