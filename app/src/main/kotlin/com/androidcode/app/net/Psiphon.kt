package com.androidcode.app.net

import android.content.Context
import com.androidcode.app.data.writeTextAtomic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit

class Psiphon(private val context: Context) {
    @Volatile
    var httpPort = 0
        private set
    private var process: Process? = null
    private val dataDir get() = File(context.filesDir, "psiphon-data")
    private val configFile get() = File(context.filesDir, "psiphon.config.json")
    private val libs get() = context.applicationInfo.nativeLibraryDir

    fun embedded(): Boolean = File(libs, "libpsiphon.so").exists()

    fun running(): Boolean = process?.isAlive == true

    fun proxyReachable(): Boolean {
        if (process?.isAlive != true || httpPort !in 1..65535) return false
        return runCatching {
            Socket().use { it.connect(InetSocketAddress("127.0.0.1", httpPort), 1500) }
            true
        }.getOrDefault(false)
    }

    private fun freePort(): Int = runCatching {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }
    }.getOrElse { 18121 }

    private fun writeConfig() {
        dataDir.mkdirs()
        val urls = JSONArray().apply {
            for ((url, after, skip) in REMOTE_SERVER_LIST_URLS)
                put(JSONObject().put("URL", url).put("OnlyAfterAttempts", after).put("SkipVerify", skip))
        }
        val osl = JSONArray().apply {
            for ((url, after, skip) in OBFUSCATED_SERVER_LIST_ROOT_URLS)
                put(JSONObject().put("URL", url).put("OnlyAfterAttempts", after).put("SkipVerify", skip))
        }
        val config = JSONObject()
            .put("ClientPlatform", "Android")
            .put("ClientVersion", CLIENT_VERSION)
            .put("PropagationChannelId", PROPAGATION_CHANNEL_ID)
            .put("SponsorId", SPONSOR_ID)
            .put("RemoteServerListURLs", urls)
            .put("ObfuscatedServerListRootURLs", osl)
            .put("RemoteServerListSignaturePublicKey", REMOTE_SERVER_LIST_SIGNATURE_PUBLIC_KEY)
            .put("ServerEntrySignaturePublicKey", SERVER_ENTRY_SIGNATURE_PUBLIC_KEY)
            .put("DataRootDirectory", dataDir.absolutePath)
            .put("EmitDiagnosticNotices", true)
            .put("UseIndistinguishableTLS", true)
            .put("DisableTactics", false)
            .put("LocalHttpProxyPort", httpPort)
            .put("DisableLocalHttpProxy", false)
            .put("LocalSocksProxyPort", 0)
            .put("DisableLocalSocksProxy", true)
        writeTextAtomic(configFile, config.toString())
    }

    suspend fun start() = withContext(Dispatchers.IO) {
        if (process?.isAlive == true && proxyReachable()) return@withContext
        stop()
        httpPort = freePort()
        writeConfig()
        val exe = File(libs, "libpsiphon.so")
        if (!exe.exists()) error("psiphon-tunnel-core binary not found")
        val pb = ProcessBuilder(exe.absolutePath, "-config", configFile.absolutePath, "-formatNotices")
            .redirectErrorStream(true)
            .redirectOutput(File(context.filesDir, "psiphon.log"))
        pb.environment()["TMPDIR"] = context.cacheDir.absolutePath
        process = pb.start()
    }

    suspend fun waitForProxy(timeoutMs: Long = 60_000): Boolean = withContext(Dispatchers.IO) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (process?.isAlive != true) return@withContext false
            if (proxyReachable()) return@withContext true
            delay(1500)
        }
        false
    }

    fun stop() {
        val p = process
        process = null
        httpPort = 0
        if (p != null) {
            runCatching { p.destroy() }
            if (!runCatching { p.waitFor(500, TimeUnit.MILLISECONDS) }.getOrDefault(false)) {
                runCatching { p.destroyForcibly() }
                runCatching { p.waitFor(500, TimeUnit.MILLISECONDS) }
            }
            runCatching { p.inputStream.close() }
            runCatching { p.errorStream.close() }
            runCatching { p.outputStream.close() }
        }
    }

    fun clearData() {
        stop()
        dataDir.deleteRecursively()
    }

    companion object {
        private const val CLIENT_VERSION = "45"
        private const val PROPAGATION_CHANNEL_ID = "92AACC5BABE0944C"
        private const val SPONSOR_ID = "1BC527D3D09985CF"
        private const val REMOTE_SERVER_LIST_SIGNATURE_PUBLIC_KEY = "MIICIDANBgkqhkiG9w0BAQEFAAOCAg0AMIICCAKCAgEAt7Ls+/39r+T6zNW7GiVpJfzq/xvL9SBH5rIFnk0RXYEYavax3WS6HOD35eTAqn8AniOwiH+DOkvgSKF2caqk/y1dfq47Pdymtwzp9ikpB1C5OfAysXzBiwVJlCdajBKvBZDerV1cMvRzCKvKwRmvDmHgphQQ7WfXIGbRbmmk6opMBh3roE42KcotLFtqp0RRwLtcBRNtCdsrVsjiI1Lqz/lH+T61sGjSjQ3CHMuZYSQJZo/KrvzgQXpkaCTdbObxHqb6/+i1qaVOfEsvjoiyzTxJADvSytVtcTjijhPEV6XskJVHE1Zgl+7rATr/pDQkw6DPCNBS1+Y6fy7GstZALQXwEDN/qhQI9kWkHijT8ns+i1vGg00Mk/6J75arLhqcodWsdeG/M/moWgqQAnlZAGVtJI1OgeF5fsPpXu4kctOfuZlGjVZXQNW34aOzm8r8S0eVZitPlbhcPiR4gT/aSMz/wd8lZlzZYsje/Jr8u/YtlwjjreZrGRmG8KMOzukV3lLmMppXFMvl4bxv6YFEmIuTsOhbLTwFgh7KYNjodLj/LsqRVfwz31PgWQFTEPICV7GCvgVlPRxnofqKSjgTWI4mxDhBpVcATvaoBl1L/6WLbFvBsoAUBItWwctO2xalKxF5szhGm8lccoc5MZr8kfE0uxMgsxz4er68iCID+rsCAQM="
        private const val SERVER_ENTRY_SIGNATURE_PUBLIC_KEY = "sHuUVTWaRyh5pZwy4UguSgkwmBe0EHtJJkoF5WrxmvA="

        private val REMOTE_SERVER_LIST_URLS = listOf(
            Triple("aHR0cHM6Ly9zMy5hbWF6b25hd3MuY29tL3BzaXBob24vd2ViL21qcjQtcDIzci1wdXdsL3NlcnZlcl9saXN0X2NvbXByZXNzZWQ=", 0, false),
            Triple("aHR0cHM6Ly93d3cucmFjZWVnZ3V4ZGFzLmNvbS93ZWIvbWpyNC1wMjNyLXB1d2wvc2VydmVyX2xpc3RfY29tcHJlc3NlZA==", 2, true),
            Triple("aHR0cHM6Ly93d3cuc3lzdGVtc2FmYXJpdW5pdmVyc2l0eWRlYnQuY29tL3dlYi9tanI0LXAyM3ItcHV3bC9zZXJ2ZXJfbGlzdF9jb21wcmVzc2Vk", 2, true),
            Triple("aHR0cHM6Ly93d3cuYmxvZ3NmbWNhbmNlcmNpdGl6ZW4uY29tL3dlYi9tanI0LXAyM3ItcHV3bC9zZXJ2ZXJfbGlzdF9jb21wcmVzc2Vk", 2, true),
        )

        private val OBFUSCATED_SERVER_LIST_ROOT_URLS = listOf(
            Triple("aHR0cHM6Ly9zMy5hbWF6b25hd3MuY29tL3BzaXBob24vd2ViL21qcjQtcDIzci1wdXdsL29zbA==", 0, false),
            Triple("aHR0cHM6Ly93d3cucmFjZWVnZ3V4ZGFzLmNvbS93ZWIvbWpyNC1wMjNyLXB1d2wvb3Ns", 2, true),
            Triple("aHR0cHM6Ly93d3cuc3lzdGVtc2FmYXJpdW5pdmVyc2l0eWRlYnQuY29tL3dlYi9tanI0LXAyM3ItcHV3bC9vc2w=", 2, true),
            Triple("aHR0cHM6Ly93d3cuYmxvZ3NmbWNhbmNlcmNpdGl6ZW4uY29tL3dlYi9tanI0LXAyM3ItcHV3bC9vc2w=", 2, true),
        )
    }
}
