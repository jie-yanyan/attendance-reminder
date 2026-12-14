package com.adream.attendanceguard

import org.json.JSONObject

enum class RepeatMode {
    DAILY,
    WORKDAYS,
}

data class CheckPoint(
    val id: Long = System.currentTimeMillis(),
    val name: String = "",
    val hour: Int,
    val minute: Int,
    val lookbackMinutes: Int,
    val repeatMode: RepeatMode = RepeatMode.DAILY,
    val enabled: Boolean = true,
) {
    val timeText: String
        get() = "%02d:%02d".format(hour, minute)

    val displayName: String
        get() = name.ifBlank {
            val frequency = if (repeatMode == RepeatMode.WORKDAYS) "工作日" else "每天"
            "$frequency $timeText 检查"
        }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("hour", hour)
        put("minute", minute)
        put("lookbackMinutes", lookbackMinutes)
        put("repeatMode", repeatMode.name)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(json: JSONObject): CheckPoint = CheckPoint(
            id = json.getLong("id"),
            name = json.optString("name"),
            hour = json.getInt("hour").coerceIn(0, 23),
            minute = json.getInt("minute").coerceIn(0, 59),
            lookbackMinutes = json.getInt("lookbackMinutes").coerceIn(1, 720),
            repeatMode = json.optString("repeatMode").let { raw ->
                runCatching { RepeatMode.valueOf(raw) }.getOrDefault(RepeatMode.DAILY)
            },
            enabled = json.optBoolean("enabled", true),
        )
    }
}
