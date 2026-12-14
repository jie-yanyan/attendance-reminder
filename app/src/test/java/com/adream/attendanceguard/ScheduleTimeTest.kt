package com.adream.attendanceguard

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

class ScheduleTimeTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).apply {
        timeZone = TimeZone.getTimeZone(zone)
    }

    private fun nextWorkday(now: String, overrides: Map<LocalDate, Boolean>): String {
        val calendar = ChineseWorkdayCalendar(overrides)
        return format.format(
            ScheduleTime.nextTrigger(
                hour = 9,
                minute = 30,
                nowMillis = format.parse(now)!!.time,
                shouldRun = calendar::isWorkday,
                zoneId = zone,
            ),
        )
    }

    @Test
    fun futureTimeUsesToday() {
        val now = format.parse("2026-12-10 08:00:00")!!.time
        assertEquals(
            "2026-12-10 09:30:00",
            format.format(ScheduleTime.nextTrigger(9, 30, now, zoneId = zone)),
        )
    }

    @Test
    fun pastTimeUsesTomorrow() {
        val now = format.parse("2026-12-10 10:00:00")!!.time
        assertEquals(
            "2026-12-11 09:30:00",
            format.format(ScheduleTime.nextTrigger(9, 30, now, zoneId = zone)),
        )
    }

    @Test
    fun dailyScheduleDoesNotSkipHoliday() {
        val now = format.parse("2026-12-31 10:00:00")!!.time
        assertEquals(
            "2027-01-01 09:30:00",
            format.format(ScheduleTime.nextTrigger(9, 30, now, zoneId = zone)),
        )
    }

    @Test
    fun workdayScheduleSkipsNewYearHolidayAndWeekend() {
        assertEquals(
            "2027-01-04 09:30:00",
            nextWorkday(
                now = "2026-12-31 10:00:00",
                overrides = mapOf(LocalDate.parse("2027-01-01") to true),
            ),
        )
    }

    @Test
    fun workdayScheduleSkipsWeekdayHoliday() {
        assertEquals(
            "2026-06-22 09:30:00",
            nextWorkday(
                now = "2026-06-18 10:00:00",
                overrides = mapOf(LocalDate.parse("2026-06-19") to true),
            ),
        )
    }

    @Test
    fun makeupWeekendCountsAsWorkday() {
        assertEquals(
            "2027-01-31 09:30:00",
            nextWorkday(
                now = "2027-01-30 10:00:00",
                overrides = mapOf(LocalDate.parse("2027-01-31") to false),
            ),
        )
    }
}
