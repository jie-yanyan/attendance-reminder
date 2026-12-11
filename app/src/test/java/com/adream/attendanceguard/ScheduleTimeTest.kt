package com.adream.attendanceguard

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class ScheduleTimeTest {
    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)

    @Test
    fun futureTimeUsesToday() {
        val now = format.parse("2026-12-10 08:00:00")!!.time
        assertEquals("2026-12-10 09:30:00", format.format(ScheduleTime.nextTrigger(9, 30, now)))
    }

    @Test
    fun pastTimeUsesTomorrow() {
        val now = format.parse("2026-12-10 10:00:00")!!.time
        assertEquals("2026-12-11 09:30:00", format.format(ScheduleTime.nextTrigger(9, 30, now)))
    }
}
