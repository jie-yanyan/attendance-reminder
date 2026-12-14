package com.adream.attendanceguard

import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate

/** 中国大陆工作日历：显式节假日和调休优先，其余日期按周一至周五判断。 */
class ChineseWorkdayCalendar internal constructor(
    private val offDayOverrides: Map<LocalDate, Boolean>,
) {
    fun isWorkday(date: LocalDate): Boolean {
        offDayOverrides[date]?.let { isOffDay -> return !isOffDay }
        return date.dayOfWeek != DayOfWeek.SATURDAY && date.dayOfWeek != DayOfWeek.SUNDAY
    }

    companion object {
        val EMPTY = ChineseWorkdayCalendar(emptyMap())

        fun fromJsonDocuments(documents: Iterable<String>): ChineseWorkdayCalendar {
            val overrides = mutableMapOf<LocalDate, Boolean>()
            for (document in documents) {
                val root = JSONObject(document)
                val days = root.getJSONArray("days")
                for (index in 0 until days.length()) {
                    val day = days.getJSONObject(index)
                    val date = LocalDate.parse(day.getString("date"))
                    overrides[date] = day.getBoolean("isOffDay")
                }
            }
            return ChineseWorkdayCalendar(overrides)
        }
    }
}
