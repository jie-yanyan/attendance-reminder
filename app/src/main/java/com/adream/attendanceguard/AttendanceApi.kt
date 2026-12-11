package com.adream.attendanceguard

import android.util.Base64
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

data class AttendanceRecord(
    val source: String,
    val date: String,
    val type: String,
)

class ApiException(message: String) : Exception(message)

object AttendanceApi {
    private const val ENDPOINT = "https://moa.byd.com.cn:9011/moaas/services/sbiz/app/getindexdata"
    private const val AUTHENTICATION = "basic 2D418206FAC066056D888E78B0083561"
    private const val AES_KEY = "pfKAzja2rAoq6mHo"
    private const val AES_IV = "D0OFgTkPjsVMOHJ5"
    private const val MAX_RESPONSE_BYTES = 5 * 1024 * 1024

    fun query(employeeId: String): List<AttendanceRecord> {
        require(employeeId.isNotBlank()) { "请先在 App 中填写员工号" }
        val body = encrypt(JSONObject().put("empid", employeeId.trim()).toString())
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            useCaches = false
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept-Language", "zh")
            setRequestProperty("osType", "Android")
            setRequestProperty("appVersion", "6.3.0")
            setRequestProperty("authentication", AUTHENTICATION)
        }
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.US_ASCII)) }
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) {
                throw IOException("服务器返回 HTTP $status")
            }
            val raw = readLimited(connection)
            return parseResponse(raw)
        } finally {
            connection.disconnect()
        }
    }

    private fun readLimited(connection: HttpURLConnection): String {
        val output = ByteArrayOutputStream()
        connection.inputStream.use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (output.size() + count > MAX_RESPONSE_BYTES) throw IOException("服务器响应异常大")
                output.write(buffer, 0, count)
            }
        }
        return output.toString(Charsets.UTF_8.name()).trim()
    }

    private fun parseResponse(raw: String): List<AttendanceRecord> {
        val plaintext = runCatching { decrypt(raw) }.getOrElse { raw }
        val result = runCatching { JSONObject(plaintext) }.getOrElse {
            throw ApiException("无法解析服务器响应")
        }
        if (result.optString("code") != "0") {
            throw ApiException("查询被拒绝：${result.optString("msg").take(200)}")
        }
        val message = result.optJSONObject("msg") ?: throw ApiException("响应缺少考勤数据")
        return buildList {
            for (source in listOf("atts", "signs")) {
                val records = message.optJSONArray(source) ?: continue
                for (index in 0 until records.length()) {
                    val record = records.optJSONObject(index) ?: continue
                    add(
                        AttendanceRecord(
                            source = source,
                            date = record.optString("ATTDATE"),
                            type = record.optString("LOCATIONTYPE"),
                        )
                    )
                }
            }
        }
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(AES_KEY.toByteArray(Charsets.US_ASCII), "AES"), IvParameterSpec(AES_IV.toByteArray(Charsets.US_ASCII)))
        return Base64.encodeToString(cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    private fun decrypt(ciphertext: String): String {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(AES_KEY.toByteArray(Charsets.US_ASCII), "AES"), IvParameterSpec(AES_IV.toByteArray(Charsets.US_ASCII)))
        val decrypted = cipher.doFinal(Base64.decode(ciphertext, Base64.DEFAULT))
        return decrypted.toString(Charsets.UTF_8)
    }
}
