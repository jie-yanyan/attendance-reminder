package com.adream.attendanceguard

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class RecordMatcherTest {
    private val trigger = timestamp("2026-12-10 09:00:00")

    @Test
    fun anyAttendanceTypeWithinRangeMatches() {
        val records = listOf(AttendanceRecord("atts", "2026-12-10 08:45:00", "任意类型"))
        assertEquals(RecordMatcher.Result.MATCH, RecordMatcher.evaluate(records, trigger, 30))
    }

    @Test
    fun signInAlsoMatches() {
        val records = listOf(AttendanceRecord("signs", "2026-12-10 08:59:59", "签到"))
        assertEquals(RecordMatcher.Result.MATCH, RecordMatcher.evaluate(records, trigger, 30))
    }

    @Test
    fun rangeBoundariesAreInclusive() {
        val records = listOf(AttendanceRecord("atts", "2026-12-10 08:30:00", "边界"))
        assertEquals(RecordMatcher.Result.MATCH, RecordMatcher.evaluate(records, trigger, 30))
    }

    @Test
    fun recordBeforeRangeMisses() {
        val records = listOf(AttendanceRecord("atts", "2026-12-10 08:29:59", "过早"))
        assertEquals(RecordMatcher.Result.MISS, RecordMatcher.evaluate(records, trigger, 30))
    }

    @Test
    fun emptyRecordsMiss() {
        assertEquals(RecordMatcher.Result.MISS, RecordMatcher.evaluate(emptyList(), trigger, 30))
    }

    @Test
    fun malformedDateReturnsUnknownInsteadOfRinging() {
        val records = listOf(AttendanceRecord("atts", "unexpected", "格式变化"))
        assertEquals(RecordMatcher.Result.UNKNOWN, RecordMatcher.evaluate(records, trigger, 30))
    }

    @Test
    fun crossMidnightReturnsUnknown() {
        assertEquals(RecordMatcher.Result.UNKNOWN, RecordMatcher.evaluate(emptyList(), timestamp("2026-12-10 00:10:00"), 30))
    }

    private fun timestamp(value: String): Long = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).parse(value)!!.time
}
