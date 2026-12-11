package com.adream.attendanceguard

import android.content.Context
import org.json.JSONArray

class CheckPointStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("attendance_guard", Context.MODE_PRIVATE)

    var employeeId: String
        get() = preferences.getString("employee_id", "").orEmpty()
        set(value) = preferences.edit().putString("employee_id", value.trim()).apply()

    fun all(): List<CheckPoint> {
        val raw = preferences.getString("checkpoints", "[]").orEmpty()
        val array = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        return buildList {
            for (index in 0 until array.length()) {
                runCatching { CheckPoint.fromJson(array.getJSONObject(index)) }.getOrNull()?.let(::add)
            }
        }.sortedWith(compareBy<CheckPoint> { it.hour }.thenBy { it.minute }.thenBy { it.id })
    }

    fun find(id: Long): CheckPoint? = all().firstOrNull { it.id == id }

    fun upsert(checkPoint: CheckPoint) {
        val updated = all().filterNot { it.id == checkPoint.id } + checkPoint
        saveAll(updated)
    }

    fun delete(id: Long) {
        saveAll(all().filterNot { it.id == id })
    }

    private fun saveAll(checkPoints: List<CheckPoint>) {
        val array = JSONArray()
        checkPoints.forEach { array.put(it.toJson()) }
        preferences.edit().putString("checkpoints", array.toString()).apply()
    }
}
