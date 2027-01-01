package com.androidcode.app.net

import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.androidcode.app.data.Prefs
import com.androidcode.app.data.writeTextAtomic
import com.androidcode.app.shell.Root
import com.androidcode.app.shell.Termux
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.URL

class ProbeResult(val ok: Boolean, val limit: Boolean, val message: String? = null)

class Infinite(private val context: Context, private val termux: Termux, private val prefs: () -> Prefs) {
    val gate = Gate()
    val warp = Warp(context)
    val psiphon = Psiphon(context)
    val lantern = Lantern(context)
    private var current: Job? = null
    private val lock = Any()

    private suspend fun <T> exclusive(block: suspend () -> T): T = coroutineScope {
        val me = coroutineContext[Job]!!
        val previous = synchronized(lock) { current.also { current = me } }
        if (previous != null) {
            previous.cancel()
            gate.release()
        }
        working = true
        try {
            block()
        } finally {
            synchronized(lock) {
                if (current === me) {
                    current = null
                    working = false
                }
            }
        }
    }

    fun stop() {
        val job = synchronized(lock) { current.also { current = null } }
        job?.cancel()
        gate.release()
        working = false
        note("Detenido. Sigue en ${label(active)}${ip?.let { " · $it" } ?: ""}. Elige una ruta para volver a intentarlo.")
    }

    fun clearCooldown() {
        failuresOnRoute = 0
        autoIndex = 0
    }
    private val historyFile get() = File(context.filesDir, "infinite-history.json")
    private val burnedFile get() = File(context.filesDir, "infinite-burned.json")
    private var freeList: List<String> = emptyList()
    private var proxyIndex = 0
    private var socksIndex = 0
    private var autoIndex = 0
    private var failuresOnRoute = 0

    var mode by mutableStateOf("direct")
        private set
    var active by mutableStateOf("direct")
        private set
    var ip by mutableStateOf<String?>(null)
        private set
    var working by mutableStateOf(false)
        private set
    var status by mutableStateOf("Conexión directa")
        private set
    val notes = mutableStateListOf<String>()

    fun start(): Int = gate.start()

    private fun note(s: String) {
        status = s
        notes.add(0, s)
        while (notes.size > 40) notes.removeAt(notes.lastIndex)
    }

    fun proxyEnv(): Map<String, String> {
        val p = gate.port
        if (p == 0) return emptyMap()
        val url = "http://127.0.0.1:$p"
        return mapOf(
            "HTTP_PROXY" to url, "HTTPS_PROXY" to url, "http_proxy" to url, "https_proxy" to url,
            "NO_PROXY" to "127.0.0.1,localhost,::1", "no_proxy" to "127.0.0.1,localhost,::1",
        )
    }

    suspend fun exitIp(timeoutMs: Int = 10_000): String? = withContext(Dispatchers.IO) {
        if (gate.port == 0) return@withContext null
        val proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", gate.port))
        for (u in listOf("https://api64.ipify.org", "https://www.cloudflare.com/cdn-cgi/trace", "https://api.ipify.org")) {
            val got = runCatching {
                val c = URL(u).openConnection(proxy) as HttpURLConnection
                c.connectTimeout = timeoutMs
                c.readTimeout = timeoutMs
                c.setRequestProperty("User-Agent", "curl/8.5.0")
                try {
                    if (c.responseCode != 200) null
                    else {
                        val text = readLimited(c.inputStream, 4096).trim()
                        if (text.contains("ip=")) text.lineSequence().firstOrNull { it.startsWith("ip=") }?.substringAfter("ip=")
                        else text.takeIf { it.length in 3..45 && !it.contains(' ') }
                    }
                } finally {
                    c.disconnect()
                }
            }.getOrNull()
            if (got != null) return@withContext got
        }
        null
    }

    private fun readLimited(input: java.io.InputStream, max: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        try {
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                if (out.size() + n > max) error("respuesta demasiado grande")
                out.write(buf, 0, n)
            }
        } finally {
            runCatching { input.close() }
        }
        return out.toString("UTF-8")
    }

    private fun history(): MutableMap<String, Long> = runCatching {
        val o = JSONObject(historyFile.readText())
        o.keys().asSequence().associateWith { o.getLong(it) }.toMutableMap()
    }.getOrDefault(mutableMapOf())

    private fun remember(ip: String) {
        val h = history()
        h[ip] = System.currentTimeMillis()
        val keep = h.entries.sortedByDescending { it.value }.take(200)
        runCatching { writeTextAtomic(historyFile, JSONObject(keep.associate { it.key to it.value }).toString()) }
    }

    private fun recentlyUsed(ip: String): Boolean {
        val t = history()[ip] ?: return false
        return System.currentTimeMillis() - t < 30 * 60_000
    }

    private val burned: MutableMap<String, Long>
        get() {
            val now = System.currentTimeMillis()
            return runCatching {
                val o = JSONObject(burnedFile.readText())
                o.keys().asSequence().mapNotNull { k -> runCatching { k to o.getLong(k) }.getOrNull() }
                    .filter { now - it.second < BURNED_TTL_MS }
                    .associate { it.first to it.second }.toMutableMap()
            }.getOrDefault(mutableMapOf())
        }

    private fun rememberBurned(ip: String) {
        if (ip.isBlank()) return
        val b = burned
        b[ip] = System.currentTimeMillis()
        val keep = b.entries.sortedByDescending { it.value }.take(BURNED_MAX)
        runCatching { writeTextAtomic(burnedFile, JSONObject(keep.associate { it.key to it.value }).toString()) }
    }

    fun isBurned(ip: String): Boolean = ip.isNotBlank() && burned.containsKey(ip)

    fun burnCurrent() {
        ip?.takeIf { it.isNotBlank() }?.let { rememberBurned(it) }
    }

    private fun freshIp(got: String?, before: String?): Boolean =
        got != null && got != before && !recentlyUsed(got) && !isBurned(got)

    fun usedIps(): List<String> = history().entries.sortedByDescending { it.value }.map { it.key }

    fun clearHistory() {
        historyFile.delete()
        burnedFile.delete()
    }

    fun rootAvailable() = Root.granted == true

    suspend fun select(newMode: String): Boolean = exclusive {
        mode = newMode
        autoIndex = 0
        failuresOnRoute = 0
        if (newMode == "auto") connectAuto(false) else connect(newMode, fresh = false)
    }

    suspend fun changeIp(): Boolean = exclusive {
        rotateOnce()
    }

    suspend fun rotateUntil(attempts: Int, testFirst: Boolean = true, test: suspend () -> ProbeResult): Boolean = exclusive {
        run {
            ip?.let { remember(it) }
            if (mode == "direct") {
                note("El modo directo no tiene IP que cambiar. Elige Automático o una ruta en la barra de red.")
                return@exclusive false
            }
            if (!testFirst) burnCurrent()
            if (testFirst) {
            note("Reenviando el chat con ${ip ?: "la IP actual"}…")
            val first = test()
            when {
                first.ok -> {
                    note("Uso disponible en ${ip ?: "la IP actual"} (${label(active)})")
                    return@exclusive true
                }
                first.limit -> {
                    burnCurrent()
                    note("${ip ?: "Esta IP"} no tiene uso disponible; cambiándola…")
                }
                else -> {
                    note("El chat falló sin un límite: ${first.message ?: "error desconocido"}. Se dejaron de cambiar IP.")
                    return@exclusive false
                }
            }
            } else note("${ip ?: "Esta IP"} no tiene uso disponible para este chat; cambiándola…")
            var stale = 0
            repeat(attempts) { n ->
                note("Cambiando IP, intento ${n + 1} de $attempts…")
                if (!rotateOnce()) {
                    stale++
                    if (mode != "auto" && stale >= 2) {
                        note("${label(mode)} sigue dando la misma IP (${ip ?: "desconocida"}). Elige Automático u otra ruta.")
                        return@exclusive false
                    }
                    return@repeat
                }
                stale = 0
                note("Reenviando el chat con ${ip ?: "la nueva IP"}…")
                val r = test()
                when {
                    r.ok -> {
                        note("Uso disponible en ${ip ?: "la nueva IP"} (${label(active)})")
                        return@exclusive true
                    }
                    r.limit -> {
                        burnCurrent()
                        note("${ip ?: "Esta IP"} no tiene uso disponible para este chat; siguiente")
                    }
                    else -> {
                        note("El chat falló sin un límite: ${r.message ?: "error desconocido"}. Se dejaron de cambiar IP.")
                        return@exclusive false
                    }
                }
            }
            note("Ninguna IP con uso tras $attempts intentos. Detenido.")
            false
        }
    }

    private suspend fun rotateOnce(): Boolean {
        if (mode == "direct") {
            note("El modo directo no tiene IP que cambiar. Elige una ruta o Automático.")
            return false
        }
        val before = ip
        val retryAuto = mode == "auto" && active == "direct"
        val connected = if (retryAuto) {
            autoIndex = 0
            failuresOnRoute = 0
            connectAuto(true)
        } else {
            connect(if (mode == "auto") active else mode, fresh = true, before = before)
        }
        val now = ip
        val fresh = connected && freshIp(now, before)
        now?.let { remember(it) }
        if (fresh) {
            failuresOnRoute = 0
            return true
        }
        if (connected && now != null) {
            val why = when {
                now == before -> "la misma IP"
                isBurned(now) -> "una IP marcada por límite"
                else -> "una IP usada recientemente"
            }
            note("${label(active)} dio $why ($now)")
        }
        if (mode == "auto") {
            if (retryAuto) {
                if (!connected) return false
                failuresOnRoute = 0
                autoIndex++
                if (autoIndex >= autoChain().size) autoIndex = 0
                if (connectAuto(true)) {
                    val got = ip
                    if (freshIp(got, before)) {
                        got?.let { remember(it) }
                        return true
                    }
                }
                return false
            }
            failuresOnRoute++
            if (failuresOnRoute >= 2 || !connected) {
                failuresOnRoute = 0
                autoIndex++
                if (autoIndex >= autoChain().size) autoIndex = 0
                if (connectAuto(true)) {
                    val got = ip
                    if (freshIp(got, before)) {
                        got?.let { remember(it) }
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun autoChain(): List<String> = buildList {
        add("warp")
        if (psiphon.embedded()) add("psiphon")
        if (lantern.installed()) add("lantern")
        if (rootAvailable()) add("airplane")
        add("tor")
        add("proxy")
    }

    private suspend fun connectAuto(fresh: Boolean): Boolean {
        val chain = autoChain()
        while (autoIndex < chain.size) {
            val m = chain[autoIndex]
            note("Automático: probando ${label(m)}…")
            if (connect(m, fresh)) return true
            autoIndex++
        }
        autoIndex = 0
        connect("direct", false)
        note("Automático: ninguna ruta se conectó; usando Directa")
        return false
    }

    private suspend fun connect(m: String, fresh: Boolean, before: String? = null): Boolean {
        if (m != "warp" && warp.up) warp.stop()
        if (m != "psiphon" && psiphon.running()) psiphon.stop()
        val ok = try {
            when (m) {
                "direct" -> { gate.use(Route.Direct); true }
                "warp" -> connectWarp(fresh, before)
                "psiphon" -> connectPsiphon(fresh)
                "lantern" -> connectLantern(fresh)
                "tor" -> connectTor(fresh)
                "proxy" -> connectProxy(fresh)
                "socks" -> connectSocks(fresh)
                "airplane" -> toggleRadio("airplane", fresh)
                "data" -> toggleRadio("data", fresh)
                else -> false
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            note("${label(m)}: ${e.message ?: e}")
            false
        }
        if (ok) {
            active = m
            ip = exitIp()
            if (m == "direct") note("Conexión directa${ip?.let { " · $it" } ?: ""}")
            else note("${label(m)} conectado${ip?.let { " · $it" } ?: ""}")
        }
        return ok
    }

    private suspend fun connectWarp(fresh: Boolean, before: String? = null): Boolean {
        gate.hold()
        try {
            if (fresh && warp.registrationBlocked()) {
                note("WARP: ${warp.blockedMessage()}")
                return false
            }
            val preferred = warp.preferredEndpoint()
            val profile = try {
                warp.prepareProfile(fresh)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                note("WARP: ${e.message ?: "no se pudo conectar"}")
                return false
            }
            val registered = profile.optString("endpoint").takeIf { it.isNotBlank() }
            val candidates = (listOfNotNull(preferred, registered) + Warp.endpoints).distinct()
            val tries = minOf(5, candidates.size)
            var working: String? = null
            var sameSeen = false
            for (i in 0 until tries) {
                val ep = candidates[i]
                note(if (fresh) "WARP: nueva salida ${i + 1} de $tries mediante $ep…" else "WARP: conectando mediante $ep…")
                warp.stop()
                gate.hold()
                val started = try {
                    warp.start(profile, ep)
                    true
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    note("WARP: $ep falló (${e.message ?: "error"})")
                    false
                }
                if (!started) continue
                gate.use(Route.Direct)
                var got: String? = null
                repeat(6) {
                    if (got == null) {
                        delay(1500)
                        got = exitIp(6000)
                    }
                }
                val g = got
                if (g == null) {
                    gate.hold()
                    warp.stop()
                    continue
                }
                ip = g
                working = g
                warp.markWorking(profile, ep)
                if (!fresh || freshIp(g, before)) return true
                sameSeen = sameSeen || g == before
                val why = when {
                    g == before -> "la misma IP de salida"
                    isBurned(g) -> "una IP marcada por límite"
                    else -> "una IP usada recientemente"
                }
                note("WARP dio $why ($g); probando otro extremo…")
                gate.hold()
            }
            if (working != null) {
                gate.use(Route.Direct)
                if (fresh) {
                    if (sameSeen) note("WARP mantiene la misma IP de salida en esta red. Para una IP realmente nueva usa Psiphon o Automático.")
                    else note("WARP solo dio IP ya usadas o marcadas por límite ($working). Prueba Psiphon o Automático.")
                }
                return true
            }
            warp.stop()
            note("WARP no pudo conectar por ningún extremo${if (warp.registrationBlocked()) ": ${warp.blockedMessage()}" else ""}")
            return false
        } finally {
            gate.release()
        }
    }

    private fun reachable(host: String, port: Int): Boolean = runCatching {
        Socket().use { it.connect(InetSocketAddress(host, port), 1500) }
        true
    }.getOrDefault(false)

    private suspend fun connectPsiphon(fresh: Boolean): Boolean {
        if (!psiphon.embedded()) error("El núcleo del túnel Psiphon no está incluido en esta compilación")
        if (fresh || !psiphon.proxyReachable()) {
            note("Psiphon: ${if (fresh) "reiniciando para una nueva IP" else "iniciando túnel"}…")
            if (fresh) psiphon.clearData()
            psiphon.start()
            if (!psiphon.waitForProxy(60_000)) {
                psiphon.stop()
                error("El túnel Psiphon no se conectó a tiempo")
            }
        }
        gate.use(Route.Http("127.0.0.1", psiphon.httpPort))
        repeat(10) {
            if (exitIp(8000) != null) return true
            delay(2000)
        }
        return false
    }

    private suspend fun connectLantern(fresh: Boolean): Boolean {
        if (!lantern.installed()) error("Lantern no está instalado. Instálalo desde Play Store o getlantern.org")
        if (!lantern.proxyReachable()) {
            note("Lantern: abriendo la app…")
            lantern.launch()
            if (!lantern.waitForProxy(45_000)) error("No se puede acceder al proxy de Lantern en 127.0.0.1:${lantern.httpPort}. Abre Lantern y asegúrate de que esté en ejecución")
        }
        if (fresh) {
            note("Lantern: reconectando para una nueva IP…")
            gate.hold()
            delay(2000)
        }
        gate.use(Route.Http("127.0.0.1", lantern.httpPort))
        repeat(10) {
            if (exitIp(8000) != null) return true
            delay(2000)
        }
        return false
    }

    private suspend fun connectTor(fresh: Boolean): Boolean {
        val p = prefs()
        val host = p.torHost.ifBlank { "127.0.0.1" }
        val port = p.torPort
        if (!withContext(Dispatchers.IO) { reachable(host, port) }) {
            if (termux.installed && termux.permitted) {
                note("Tor: iniciándolo en Termux…")
                termux.run("command -v tor >/dev/null || pkg install -y tor >/dev/null 2>&1; pgrep -x tor >/dev/null || tor --RunAsDaemon 1 --SocksPort $port >/dev/null 2>&1; echo started", timeoutMs = 300_000)
            } else {
                error("No hay Tor en $host:$port. Inicia Orbot o conecta Termux")
            }
            val deadline = System.currentTimeMillis() + 60_000
            while (!withContext(Dispatchers.IO) { reachable(host, port) }) {
                if (System.currentTimeMillis() >= deadline) error("Tor no abrió $host:$port")
                delay(2000)
            }
        }
        gate.use(Route.Socks(host, port, Route.randomCredential(), Route.randomCredential(), "tor"))
        repeat(15) {
            if (exitIp(15_000) != null) return true
            delay(3000)
        }
        return false
    }

    private suspend fun loadFreeList(): List<String> = withContext(Dispatchers.IO) {
        val url = prefs().proxyListUrl.ifBlank { DEFAULT_LIST }
        runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            try { readLimited(c.inputStream, 2 * 1024 * 1024).lines() } finally { c.disconnect() }
        }.getOrDefault(emptyList()).map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.shuffled().take(300)
    }

    private suspend fun connectProxy(fresh: Boolean): Boolean {
        val own = prefs().proxies
        if (freeList.isEmpty() || (fresh && proxyIndex >= own.size + freeList.size)) {
            note("Proxy: cargando la lista gratuita…")
            freeList = loadFreeList()
            proxyIndex = 0
        }
        val all = own + freeList
        if (all.isEmpty()) error("Sin proxies: agrega los tuyos o revisa la URL de la lista")
        if (fresh) proxyIndex++
        var tried = 0
        while (tried < 25 && tried < all.size) {
            val entry = all[(proxyIndex + tried) % all.size]
            val route = Route.parse(entry, socks = false)
            if (route == null) {
                tried++
                continue
            }
            note("Proxy: probando ${route.label}…")
            gate.use(route)
            val got = exitIp(8000)
            if (got != null && (!fresh || (got != ip && !recentlyUsed(got) && !isBurned(got)))) {
                proxyIndex = (proxyIndex + tried) % all.size
                return true
            }
            tried++
        }
        proxyIndex = (proxyIndex + tried) % maxOf(all.size, 1)
        gate.use(Route.Direct)
        return false
    }

    private suspend fun connectSocks(fresh: Boolean): Boolean {
        val list = prefs().socks
        if (list.isEmpty()) error("Agrega al menos un servidor SOCKS5 en los ajustes de Red")
        if (fresh) socksIndex++
        for (i in list.indices) {
            val entry = list[(socksIndex + i) % list.size]
            val route = Route.parse(entry, socks = true) ?: continue
            note("SOCKS5: probando ${route.label}…")
            gate.use(route)
            val got = exitIp(10_000)
            if (got != null && (!fresh || (got != ip && !recentlyUsed(got) && !isBurned(got)))) {
                socksIndex = (socksIndex + i) % list.size
                return true
            }
        }
        gate.use(Route.Direct)
        return false
    }

    private suspend fun toggleRadio(kind: String, fresh: Boolean): Boolean {
        if (Root.granted != true && !Root.check()) error("Necesita acceso root")
        gate.use(Route.Direct)
        if (!fresh) return true
        gate.hold()
        val cmd = if (kind == "airplane") {
            if (Build.VERSION.SDK_INT >= 30) "cmd connectivity airplane-mode enable; sleep 4; cmd connectivity airplane-mode disable"
            else "settings put global airplane_mode_on 1; am broadcast -a android.intent.action.AIRPLANE_MODE --ez state true; sleep 4; settings put global airplane_mode_on 0; am broadcast -a android.intent.action.AIRPLANE_MODE --ez state false"
        } else "svc data disable; sleep 3; svc data enable"
        note(if (kind == "airplane") "Activando y desactivando el modo avión…" else "Desactivando y activando los datos móviles…")
        val r = try { Root.run(cmd, timeoutMs = 30_000) } finally { gate.release() }
        if (r.exitCode != 0 && r.error != null) error(r.error)
        repeat(20) {
            delay(1500)
            val got = exitIp(5000)
            if (got != null) return true
        }
        return false
    }

    suspend fun shutdown() {
        runCatching { warp.stop() }
        runCatching { psiphon.stop() }
        gate.stop()
    }

    companion object {
        const val DEFAULT_LIST = "https://raw.githubusercontent.com/monosans/proxy-list/main/proxies/http.txt"
        const val BURNED_MAX = 200
        const val BURNED_TTL_MS = 24 * 60 * 60 * 1000L
        val modes = listOf("auto", "warp", "psiphon", "lantern", "tor", "proxy", "socks", "airplane", "data", "direct")

        fun label(m: String) = when (m) {
            "auto" -> "Automático"
            "warp" -> "WARP"
            "psiphon" -> "Psiphon"
            "lantern" -> "Lantern"
            "tor" -> "Tor"
            "proxy" -> "Proxy"
            "socks" -> "SOCKS5"
            "airplane" -> "Avión"
            "data" -> "Datos móviles"
            "direct" -> "Directa"
            else -> m
        }

        fun describe(m: String) = when (m) {
            "auto" -> "Prueba WARP, Psiphon, Lantern, Avión (root), Tor y proxies gratuitos, y pasa al siguiente cuando una ruta se queda sin IP limpias"
            "warp" -> "Cloudflare WARP dentro de la app (VPN por app). Cada cambio es un nuevo registro y una nueva IP de salida"
            "psiphon" -> "Túnel Psiphon integrado. Obtiene servidores de la red Psiphon y abre un proxy local. Cada reinicio consigue una IP de salida distinta"
            "lantern" -> "Usa la app Lantern como proxy HTTP. Instala Lantern desde Play Store"
            "tor" -> "Tor desde Orbot o Termux en un puerto SOCKS local. Cada cambio pide a Tor un circuito nuevo"
            "proxy" -> "Primero tus proxies HTTP y luego una lista pública gratuita. Se omiten las entradas muertas"
            "socks" -> "Tus servidores SOCKS5, por turnos"
            "airplane" -> "Root: activa y desactiva el modo avión para que el operador asigne una nueva IP"
            "data" -> "Root: desactiva y activa los datos móviles para obtener una nueva IP del operador"
            "direct" -> "Sin túnel, la conexión propia del teléfono"
            else -> ""
        }
    }
}
