package com.androidcode.app.engine

import com.androidcode.app.data.readTextLimited
import com.androidcode.app.data.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.coroutineContext

class ApiError(val code: Int, message: String) : Exception(message)

class Api(private val engine: Engine) {
    private fun open(path: String, directory: String? = null): HttpURLConnection {
        val c = URL("${engine.base}$path").openConnection() as HttpURLConnection
        c.connectTimeout = 5_000
        c.readTimeout = 120_000
        c.setRequestProperty("Authorization", engine.auth())
        if (!directory.isNullOrBlank()) c.setRequestProperty("x-opencode-directory", directory)
        return c
    }

    suspend fun call(method: String, path: String, body: JSONObject? = null, readTimeoutMs: Int = 120_000, directory: String? = null): JSONObject = withContext(Dispatchers.IO) {
        val c = open(path, directory)
        c.readTimeout = readTimeoutMs
        try {

            c.requestMethod = method
            if (body != null) {
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.use { it.readTextLimited(MAX_RESPONSE_BYTES) }.orEmpty()
            if (code !in 200..299) {
                val o = runCatching { JSONObject(text) }.getOrNull()
                throw ApiError(code, o?.str("message") ?: o?.optJSONObject("error")?.str("message") ?: text.take(400).ifEmpty { "HTTP $code" })
            }
            if (text.isBlank()) JSONObject() else runCatching { JSONObject(text) }.getOrElse { JSONObject().put("text", text) }
        } finally {
            c.disconnect()
        }
    }

    suspend fun get(path: String, directory: String? = null) = call("GET", path, directory = directory)
    suspend fun post(path: String, body: JSONObject = JSONObject(), directory: String? = null) = call("POST", path, body, directory = directory)
    suspend fun delete(path: String, directory: String? = null) = call("DELETE", path, directory = directory)

    suspend fun interrupt(sessionID: String) =
        call("POST", "/api/session/$sessionID/interrupt", JSONObject(), readTimeoutMs = 6_000)

    suspend fun events(on: (JSONObject) -> Unit) = withContext(Dispatchers.IO) {
        val c = open("/api/event")
        c.readTimeout = 0
        c.setRequestProperty("Accept", "text/event-stream")
        val hook = coroutineContext.job.invokeOnCompletion { runCatching { c.disconnect() } }
        try {
            if (c.responseCode != 200) throw ApiError(c.responseCode, "events: HTTP ${c.responseCode}")
            val data = StringBuilder()
            fun emit() {
                if (data.isNotEmpty()) runCatching { JSONObject(data.toString()) }.getOrNull()?.let(on)
                data.clear()
            }
            c.inputStream.bufferedReader().use { r ->
                while (true) {
                    val line = r.readLine() ?: break
                    when {
                        line.isEmpty() -> emit()
                        line.startsWith("data:") -> {
                            val chunk = line.substring(5).trimStart()
                            if (data.isNotEmpty()) data.append('\n')
                            data.append(chunk)
                        }
                    }
                }
            }
            emit()
        } finally {
            hook.dispose()
            c.disconnect()
        }
    }

    companion object {
        private const val MAX_RESPONSE_BYTES = 16 * 1024 * 1024
        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    }
}
