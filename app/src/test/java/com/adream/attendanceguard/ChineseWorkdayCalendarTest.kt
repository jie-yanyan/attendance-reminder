package com.adream.attendanceguard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ChineseWorkdayCalendarTest {
    @Test
    fun ordinaryWeekdayIsWorkday() {
        val calendar = ChineseWorkdayCalendar(emptyMap())
        assertTrue(calendar.isWorkday(LocalDate.parse("2026-12-14")))
    }

    @Test
    fun ordinaryWeekendIsNotWorkday() {
        val calendar = ChineseWorkdayCalendar(emptyMap())
        assertFalse(calendar.isWorkday(LocalDate.parse("2026-12-13")))
    }

    @Test
    fun explicitHolidayOverridesWeekday() {
        val date = LocalDate.parse("2027-01-01")
        val calendar = ChineseWorkdayCalendar(mapOf(date to true))
        assertFalse(calendar.isWorkday(date))
    }

    @Test
    fun explicitMakeupDayOverridesWeekend() {
        val date = LocalDate.parse("2027-02-14")
        val calendar = ChineseWorkdayCalendar(mapOf(date to false))
        assertTrue(calendar.isWorkday(date))
    }
}
