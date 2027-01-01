package com.androidcode.app.shell

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.util.concurrent.TimeUnit

object ShizukuShell {
    const val PACKAGE = "moe.shizuku.privileged.api"
    private const val REQUEST = 4231
    private const val MAX = 200_000

    var state by mutableStateOf("unknown")
        private set

    private var listening = false

    private val received = Shizuku.OnBinderReceivedListener { refresh(null) }
    private val dead = Shizuku.OnBinderDeadListener { state = "stopped" }
    private val result = Shizuku.OnRequestPermissionResultListener { code, granted ->
        if (code == REQUEST) state = if (granted == PackageManager.PERMISSION_GRANTED) "granted" else "denied"
    }

    fun listen() {
        if (listening) return
        listening = true
        Shizuku.addBinderReceivedListenerSticky(received)
        Shizuku.addBinderDeadListener(dead)
        Shizuku.addRequestPermissionResultListener(result)
    }

    fun installed(context: Context) =
        runCatching { context.packageManager.getPackageInfo(PACKAGE, 0); true }.getOrDefault(false)

    fun refresh(context: Context?): String {
        state = when {
            context != null && !installed(context) && !Shizuku.pingBinder() -> "missing"
            !Shizuku.pingBinder() -> "stopped"
            Shizuku.isPreV11() -> "old"
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> "granted"
            Shizuku.shouldShowRequestPermissionRationale() -> "denied"
            else -> "ask"
        }
        return state
    }

    val ready get() = runCatching { Shizuku.pingBinder() && !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false)

    fun request() {
        runCatching { if (Shizuku.pingBinder()) Shizuku.requestPermission(REQUEST) }
    }

    fun open(context: Context) {
        val launch = context.packageManager.getLaunchIntentForPackage(PACKAGE)
        val intent = launch ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun uid(): Int = runCatching { Shizuku.getUid() }.getOrDefault(-1)

    private fun spawn(command: String): Process {
        val m = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
        m.isAccessible = true
        return m.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
    }

    suspend fun run(command: String, workdir: String? = null, timeoutMs: Long = 120_000): ShellResult = withContext(Dispatchers.IO) {
        if (!Shizuku.pingBinder()) return@withContext ShellResult("", "", -1, "Shizuku no está en ejecución. Abre Shizuku e inícialo")
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED)
            return@withContext ShellResult("", "", -1, "AndroidCode no tiene permiso de Shizuku. Concédelo en AndroidCode > Ajustes > Termux, root y ADB")
        val full = if (workdir.isNullOrBlank()) command else "cd '${workdir.replace("'", "'\\''")}' 2>/dev/null; $command"
        val process = runCatching { spawn(full) }.getOrElse {
            return@withContext ShellResult("", "", -1, "Shizuku no pudo iniciar el comando: ${it.cause?.message ?: it.message}")
        }
        runCatching { process.outputStream.close() }
        val readers = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val out = readers.async { readLimited(process.inputStream) }
        val err = readers.async { readLimited(process.errorStream) }
        try {
            val finished = runCatching { process.waitFor(timeoutMs, TimeUnit.MILLISECONDS) }.getOrDefault(false)
            if (!finished) {
                terminate(process)
                val stdout = withTimeoutOrNull(1000) { out.await() }.orEmpty()
                val stderr = withTimeoutOrNull(1000) { err.await() }.orEmpty()
                ShellResult(stdout.take(MAX), stderr.take(MAX), -1, "Tiempo de espera agotado tras ${timeoutMs / 1000} s")
            } else {
                val stdout = awaitOutput(out, process)
                val stderr = awaitOutput(err, process)
                ShellResult(stdout.take(MAX), stderr.take(MAX), runCatching { process.exitValue() }.getOrDefault(-1))
            }
        } finally {
            readers.cancel()
        }
    }

    private fun terminate(process: Process) {
        runCatching { process.destroy() }
        val stopped = runCatching { process.waitFor(300, TimeUnit.MILLISECONDS) }.getOrDefault(false)
        if (!stopped) {
            runCatching { process.destroyForcibly() }
            runCatching { process.waitFor(500, TimeUnit.MILLISECONDS) }
        }
        runCatching { process.inputStream.close() }
        runCatching { process.errorStream.close() }
        runCatching { process.outputStream.close() }
    }

    private suspend fun awaitOutput(job: Deferred<String>, process: Process): String {
        return withTimeoutOrNull(1500) { job.await() } ?: run {
            runCatching { process.inputStream.close() }
            runCatching { process.errorStream.close() }
            withTimeoutOrNull(500) { job.await() }.orEmpty()
        }
    }

    private fun readLimited(input: InputStream): String {
        val sb = StringBuilder()
        val buf = CharArray(4096)
        try {
            input.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    val n = reader.read(buf)
                    if (n < 0) break
                    if (sb.length < MAX) sb.append(buf, 0, minOf(n, MAX - sb.length))
                }
            }
        } catch (_: Exception) {
        }
        return sb.toString()
    }
}
