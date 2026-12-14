package com.rajawalimotor.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminSearchTest {
    @Test
    fun matchesAcrossCustomerVehicleServiceAndStatusFields() {
        assertTrue(matchesAdminSearch(" b 1234 ", "Sari", "Toyota", "B 1234 XX"))
        assertTrue(matchesAdminSearch("mesin", "Servis mesin dan tune-up"))
        assertTrue(matchesAdminSearch("menunggu", "Menunggu konfirmasi"))
    }

    @Test
    fun trimsQueryAndLeavesEmptySearchUnfiltered() {
        assertTrue(matchesAdminSearch("  ", "Sari", "Toyota"))
        assertTrue(matchesAdminSearch("toyota", "Sari", "Toyota"))
        assertFalse(matchesAdminSearch("Honda", "Sari", "Toyota"))
    }
}
