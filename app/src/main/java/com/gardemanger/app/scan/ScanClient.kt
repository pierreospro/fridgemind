package com.gardemanger.app.scan

import android.util.Base64
import com.gardemanger.app.BuildConfig
import com.gardemanger.app.FRIDGEMIND_AI_BASE_URL
import com.gardemanger.app.appTokenHeader
import com.gardemanger.app.testerTokenHeader
import com.gardemanger.app.friendlyApiError
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class HttpScanApi {
    suspend fun analyze(
        mode: String,
        jpeg: ByteArray,
        fallback: String = "Could not analyze the photo.",
        tooLarge: String = "That photo is too large. Try another picture.",
    ): String = withContext(Dispatchers.IO) {
        val connection = (URL("$FRIDGEMIND_AI_BASE_URL/api/scan").openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15_000
            connection.readTimeout = 90_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            appTokenHeader(BuildConfig.FRIDGEMIND_APP_TOKEN)?.let { (name, value) ->
                connection.setRequestProperty(name, value)
            }
            testerTokenHeader(BuildConfig.FRIDGEMIND_TESTER_TOKEN)?.let { (name, value) ->
                connection.setRequestProperty(name, value)
            }
            val payload = scanRequestJson(mode, Base64.encodeToString(jpeg, Base64.NO_WRAP))
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException(
                    friendlyApiError(
                        statusCode = code,
                        responseText = text,
                        fallback = fallback,
                        tooLarge = tooLarge,
                    )
                )
            }
            text
        } finally {
            connection.disconnect()
        }
    }
}
