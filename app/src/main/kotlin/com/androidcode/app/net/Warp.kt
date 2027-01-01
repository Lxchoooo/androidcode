package com.androidcode.app.net

import android.content.Context
import android.net.VpnService
import com.androidcode.app.data.writeTextAtomic
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import com.wireguard.crypto.KeyPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class Warp(private val context: Context) {
    private val backend by lazy { GoBackend(context) }
    private val tunnel = object : Tunnel {
        override fun getName() = "androidcode-warp"
        override fun onStateChange(newState: Tunnel.State) {}
    }
    private val profileFile get() = File(context.filesDir, "warp.json")
    private val stateFile get() = File(context.filesDir, "warp-state.json")

    @Volatile
    var up = false
        private set

    @Volatile
    private var blockedUntil = runCatching {
        JSONObject(stateFile.readText()).optLong("blockedUntil", 0L)
    }.getOrDefault(0L)

    fun needsPermission() = VpnService.prepare(context)

    fun hasProfile(): Boolean = profileFile.exists()

    fun registrationBlocked(): Boolean = System.currentTimeMillis() < blockedUntil

    fun blockedMessage(): String {
        val mins = ((blockedUntil - System.currentTimeMillis() + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
        return "Cloudflare rechazó nuevos registros WARP (HTTP 429). Espera ~$mins min; prueba Psiphon o Lantern, o rota WARP más tarde."
    }

    fun preferredEndpoint(): String? = runCatching {
        JSONObject(profileFile.readText()).optString("endpoint").takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun readLimited(input: InputStream, max: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        try {
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                if (out.size() + n > max) error("respuesta de WARP demasiado grande")
                out.write(buf, 0, n)
            }
        } finally {
            runCatching { input.close() }
        }
        return out.toString("UTF-8")
    }

    suspend fun register(): JSONObject = withContext(Dispatchers.IO) {
        if (registrationBlocked()) error(blockedMessage())
        val keys = KeyPair()
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val payload = JSONObject()
            .put("key", keys.publicKey.toBase64())
            .put("install_id", "")
            .put("fcm_token", "")
            .put("tos", fmt.format(Date()))
            .put("model", "PC")
            .put("serial_number", "")
            .put("locale", "en_US")
            .put("type", "Android")
            .put("warp_enabled", true)
        val c = URL("https://api.cloudflareclient.com/v0a2158/reg").openConnection() as HttpURLConnection
        c.connectTimeout = 20_000
        c.readTimeout = 30_000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("CF-Client-Version", "a-6.10-2158")
        c.setRequestProperty("User-Agent", "okhttp/3.12.1")
        c.setRequestProperty("Accept", "application/json")
        try {
            c.outputStream.use { it.write(payload.toString().toByteArray()) }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.let { readLimited(it, 512 * 1024) }.orEmpty()
            if (code !in 200..299) {
                if (code == 429) {
                    val until = System.currentTimeMillis() + REG_BLOCK_MS
                    blockedUntil = until
                    runCatching { writeTextAtomic(stateFile, JSONObject().put("blockedUntil", until).toString()) }
                    error(blockedMessage())
                }
                error("Cloudflare rechazó el registro de WARP (HTTP $code)")
            }
            val body = runCatching { JSONObject(text) }.getOrElse { error("Respuesta de WARP inválida") }
            val conf = body.optJSONObject("config") ?: error("Respuesta de WARP incompleta")
            val addresses = conf.optJSONObject("interface")?.optJSONObject("addresses") ?: error("Respuesta de WARP incompleta")
            val peer = conf.optJSONArray("peers")?.optJSONObject(0) ?: error("Respuesta de WARP incompleta")
            val v4 = addresses.optString("v4")
            val v6 = addresses.optString("v6")
            val peerKey = peer.optString("public_key")
            val endpoint = peer.optJSONObject("endpoint")?.optString("host").orEmpty()
            if (v4.isBlank() || peerKey.isBlank() || endpoint.isBlank()) error("Respuesta de WARP incompleta")
            JSONObject()
                .put("privateKey", keys.privateKey.toBase64())
                .put("address", v4)
                .put("address6", v6)
                .put("peerKey", peerKey)
                .put("endpoint", endpoint)
        } finally {
            c.disconnect()
        }
    }

    suspend fun prepareProfile(fresh: Boolean): JSONObject = withContext(Dispatchers.IO) {
        if (!fresh) {
            val cached = runCatching { JSONObject(profileFile.readText()) }.getOrNull()
            if (cached != null && cached.optString("privateKey").isNotBlank() &&
                cached.optString("peerKey").isNotBlank() && cached.optString("address").isNotBlank()) {
                return@withContext cached
            }
        }
        register()
    }

    private fun conf(p: JSONObject, endpoint: String): String {
        val addresses = listOfNotNull(p.optString("address").takeIf { it.isNotEmpty() }?.let { "$it/32" },
            p.optString("address6").takeIf { it.isNotEmpty() }?.let { "$it/128" }).joinToString(", ")
        return """
            [Interface]
            PrivateKey = ${p.getString("privateKey")}
            Address = $addresses
            DNS = 1.1.1.1, 1.0.0.1
            MTU = 1280
            IncludedApplications = ${context.packageName}

            [Peer]
            PublicKey = ${p.getString("peerKey")}
            AllowedIPs = 0.0.0.0/0, ::/0
            Endpoint = $endpoint
            PersistentKeepalive = 15
        """.trimIndent()
    }

    suspend fun start(profile: JSONObject, endpoint: String) = withContext(Dispatchers.IO) {
        if (VpnService.prepare(context) != null) error("WARP necesita el permiso de VPN: elige WARP o Automático y acéptalo")
        val config = Config.parse(conf(profile, endpoint).byteInputStream())
        backend.setState(tunnel, Tunnel.State.UP, config)
        up = true
    }

    fun markWorking(profile: JSONObject, endpoint: String) {
        runCatching {
            val p = JSONObject(profile.toString())
            p.put("endpoint", endpoint)
            writeTextAtomic(profileFile, p.toString())
        }
    }

    suspend fun stop() = withContext(Dispatchers.IO) {
        if (up) runCatching { backend.setState(tunnel, Tunnel.State.DOWN, null) }
        up = false
    }

    companion object {
        private const val REG_BLOCK_MS = 15 * 60_000L
        val endpoints = listOf(
            "162.159.192.1:2408",
            "162.159.195.1:2408",
            "162.159.192.1:4198",
            "162.159.192.1:1701",
            "188.114.97.1:4500",
            "162.159.192.1:4500",
            "162.159.193.1:2408",
            "188.114.96.1:2408",
            "162.159.192.1:500",
            "162.159.193.1:500",
            "162.159.193.1:4500",
            "162.159.192.1:854",
        )
    }
}
