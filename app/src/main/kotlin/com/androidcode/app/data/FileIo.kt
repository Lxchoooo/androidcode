package com.androidcode.app.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

fun writeTextAtomic(file: File, text: String) {
    val target = file.absoluteFile
    val parent = target.parentFile ?: File(".").absoluteFile
    parent.mkdirs()
    val tmp = File(parent, ".${target.name}.${UUID.randomUUID()}.tmp")
    try {
        tmp.writeText(text)
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (_: Exception) {
            try {
                Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            } catch (_: Exception) {
                tmp.copyTo(target, overwrite = true)
            }
        }
    } finally {
        if (tmp.exists()) tmp.delete()
    }
}

fun InputStream.readTextLimited(maxBytes: Int): String {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (true) {
        val n = read(buf)
        if (n < 0) break
        if (out.size() + n > maxBytes) throw IOException("respuesta demasiado grande")
        out.write(buf, 0, n)
    }
    return out.toString("UTF-8")
}
