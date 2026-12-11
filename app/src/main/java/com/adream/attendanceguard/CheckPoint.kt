package com.adream.attendanceguard

import org.json.JSONObject

data class CheckPoint(
    val id: Long = System.currentTimeMillis(),
    val name: String = "",
    val hour: Int,
    val minute: Int,
    val lookbackMinutes: Int,
    val enabled: Boolean = true,
) {
    val timeText: String
        get() = "%02d:%02d".format(hour, minute)

    val displayName: String
        get() = name.ifBlank { "每天 $timeText 检查" }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("hour", hour)
        put("minute", minute)
        put("lookbackMinutes", lookbackMinutes)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(json: JSONObject): CheckPoint = CheckPoint(
            id = json.getLong("id"),
            name = json.optString("name"),
            hour = json.getInt("hour").coerceIn(0, 23),
            minute = json.getInt("minute").coerceIn(0, 59),
            lookbackMinutes = json.getInt("lookbackMinutes").coerceIn(1, 720),
            enabled = json.optBoolean("enabled", true),
        )
    }
}
