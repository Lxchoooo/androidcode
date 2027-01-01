package com.androidcode.app.shell

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit

object Root {
    private val candidates = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/debug_ramdisk/su", "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su")

    val su: String
        get() = candidates.firstOrNull { File(it).exists() } ?: "su"

    @Volatile
    var granted: Boolean? = null
        private set

    fun present(): Boolean = candidates.any { File(it).exists() } ||
        (System.getenv("PATH") ?: "").split(':').any { File(it, "su").exists() }

    suspend fun check(): Boolean {
        val r = run("id -u", timeoutMs = 20_000)
        granted = r.exitCode == 0 && r.stdout.trim() == "0"
        return granted == true
    }

    suspend fun run(command: String, workdir: String? = null, timeoutMs: Long = 120_000): ShellResult = withContext(Dispatchers.IO) {
        val process = runCatching {
            val pb = ProcessBuilder(su, "-c", if (workdir != null) "cd '${workdir.replace("'", "'\\''")}' 2>/dev/null; $command" else command)
            pb.start()
        }.getOrElse { return@withContext ShellResult("", "", -1, "su no está disponible: ${it.message}") }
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

    private const val MAX = 200_000
}
