package com.adream.attendanceguard

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ScheduleTime {
    fun nextTrigger(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        shouldRun: (LocalDate) -> Boolean = { true },
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        require(hour in 0..23) { "hour must be in 0..23" }
        require(minute in 0..59) { "minute must be in 0..59" }
        val now = Instant.ofEpochMilli(nowMillis)
        var candidate = now.atZone(zoneId)
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)
        if (!candidate.toInstant().isAfter(now)) {
            candidate = candidate.plusDays(1)
        }
        repeat(370) {
            if (shouldRun(candidate.toLocalDate())) {
                return candidate.toInstant().toEpochMilli()
            }
            candidate = candidate.plusDays(1)
        }
        error("No eligible trigger date found within 370 days")
    }
}
