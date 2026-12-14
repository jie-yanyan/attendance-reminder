package com.adream.attendanceguard

import android.content.Context
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.ZoneId

/** 本地读取内置/缓存节假日，并从 holiday-cn 更新国务院公布的安排。 */
class HolidayCalendarStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("holiday_calendar", Context.MODE_PRIVATE)

    fun current(): ChineseWorkdayCalendar {
        val documents = mutableListOf<String>()
        val cachedYears = preferences.all.keys.mapNotNull { key ->
            key.removePrefix(YEAR_PREFIX).toIntOrNull().takeIf { key.startsWith(YEAR_PREFIX) }
        }
        val years = (BUNDLED_YEARS + cachedYears).distinct()
        for (year in years) {
            val cached = preferences.getString("$YEAR_PREFIX$year", null)
            val document = cached ?: runCatching {
                appContext.assets.open("holidays/$year.json").bufferedReader().use { it.readText() }
            }.getOrNull()
            if (document != null) documents += document
        }
        return runCatching { ChineseWorkdayCalendar.fromJsonDocuments(documents) }
            .getOrElse { ChineseWorkdayCalendar.EMPTY }
    }

    /** @return 至少一个年份更新成功时返回 true；次年安排尚未公布不阻碍当年数据生效。 */
    fun refresh(now: LocalDate = LocalDate.now(CHINA_ZONE)): Boolean {
        var anySucceeded = false
        for (year in now.year..now.year + 1) {
            val document = runCatching { download(year) }.getOrNull() ?: continue
            preferences.edit().putString("$YEAR_PREFIX$year", document).apply()
            anySucceeded = true
        }
        return anySucceeded
    }

    private fun download(year: Int): String {
        var lastError: Exception? = null
        for (template in ENDPOINTS) {
            try {
                val raw = get(String.format(template, year))
                val root = JSONObject(raw)
                if (root.getInt("year") != year || !root.has("days")) {
                    throw IOException("节假日数据格式不正确")
                }
                // 先完整解析，避免损坏的数据覆盖可用缓存。
                ChineseWorkdayCalendar.fromJsonDocuments(listOf(raw))
                return raw
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw IOException("节假日数据更新失败", lastError)
    }

    private fun get(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            useCaches = false
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("节假日服务返回 HTTP ${connection.responseCode}")
            }
            val output = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(4096)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (output.size() + count > MAX_RESPONSE_BYTES) throw IOException("节假日数据异常大")
                    output.write(buffer, 0, count)
                }
            }
            return output.toString(Charsets.UTF_8.name())
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val YEAR_PREFIX = "year_"
        private const val MAX_RESPONSE_BYTES = 512 * 1024
        private val CHINA_ZONE: ZoneId = ZoneId.of("Asia/Shanghai")
        private val BUNDLED_YEARS = listOf(2026, 2027)
        private val ENDPOINTS = listOf(
            "https://cdn.jsdelivr.net/gh/NateScarlet/holiday-cn@master/%d.json",
            "https://raw.githubusercontent.com/NateScarlet/holiday-cn/master/%d.json",
        )
    }
}
