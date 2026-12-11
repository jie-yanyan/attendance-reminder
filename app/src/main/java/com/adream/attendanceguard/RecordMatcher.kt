package com.adream.attendanceguard

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object RecordMatcher {
    enum class Result { MATCH, MISS, UNKNOWN }

    fun evaluate(records: List<AttendanceRecord>, triggerAt: Long, lookbackMinutes: Int): Result {
        val rangeStart = triggerAt - lookbackMinutes * 60_000L
        if (!sameDay(rangeStart, triggerAt)) return Result.UNKNOWN

        var hasInvalidDate = false
        for (record in records) {
            val timestamp = parseTimestamp(record.date)
            if (timestamp == null) {
                hasInvalidDate = true
            } else if (timestamp in rangeStart..triggerAt) {
                return Result.MATCH
            }
        }
        return if (hasInvalidDate) Result.UNKNOWN else Result.MISS
    }

    private fun sameDay(first: Long, second: Long): Boolean {
        val a = Calendar.getInstance().apply { timeInMillis = first }
        val b = Calendar.getInstance().apply { timeInMillis = second }
        return a.get(Calendar.ERA) == b.get(Calendar.ERA) &&
            a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    private fun parseTimestamp(value: String): Long? {
        if (value.isBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd HH:mm:ss.SSS",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss",
        )
        for (pattern in patterns) {
            val parser = SimpleDateFormat(pattern, Locale.CHINA).apply { isLenient = false }
            val parsed = runCatching { parser.parse(value) }.getOrNull()
            if (parsed != null) return parsed.time
        }
        return null
    }
}
