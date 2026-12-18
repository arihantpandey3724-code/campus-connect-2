package com.campusconnect.iiitg

import com.campusconnect.iiitg.utils.formatIsoDate
import com.campusconnect.iiitg.utils.getNationalHoliday
import com.campusconnect.iiitg.utils.matchesDate
import com.campusconnect.iiitg.utils.matchesDisplayMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilsTest {

    @Test
    fun formatIsoDate_padsMonthAndDay() {
        assertEquals("2026-01-05", formatIsoDate(2026, 1, 5))
        assertEquals("2026-12-19", formatIsoDate(2026, 12, 19))
    }

    @Test
    fun matchesDate_supportsBothPaddedAndLegacyUnpaddedFormats() {
        assertTrue(matchesDate("2026-01-05", 2026, 1, 5))
        assertTrue(matchesDate("2026-1-5", 2026, 1, 5))
        assertFalse(matchesDate("2026-01-06", 2026, 1, 5))
        assertFalse(matchesDate(null, 2026, 1, 5))
    }

    @Test
    fun matchesDisplayMonth_supportsBothPaddedAndLegacyUnpaddedPrefixes() {
        assertTrue(matchesDisplayMonth("2026-08-15", 2026, 8))
        assertTrue(matchesDisplayMonth("2026-8-15", 2026, 8))
        assertFalse(matchesDisplayMonth("2026-09-15", 2026, 8))
    }

    @Test
    fun getNationalHoliday_returnsExpectedHolidays() {
        assertEquals("Republic Day", getNationalHoliday(1, 26))
        assertEquals("Independence Day", getNationalHoliday(8, 15))
        assertNull(getNationalHoliday(3, 14))
    }
}
