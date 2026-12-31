package com.androidcode.app.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecretVault {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "androidcode.prefs.v1"
    private const val PREFIX = "enc:v1:"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private val lock = Any()

    fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(value: String): String {
        if (value.isEmpty() || isEncrypted(value)) return value
        return synchronized(lock) {
            try {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, key())
                val iv = cipher.iv
                val body = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
                val blob = ByteArray(1 + iv.size + body.size)
                blob[0] = iv.size.toByte()
                System.arraycopy(iv, 0, blob, 1, iv.size)
                System.arraycopy(body, 0, blob, 1 + iv.size, body.size)
                PREFIX + Base64.encodeToString(blob, Base64.NO_WRAP)
            } catch (_: Exception) {
                value
            }
        }
    }

    fun decrypt(value: String): String {
        if (!isEncrypted(value)) return value
        return synchronized(lock) {
            try {
                val blob = Base64.decode(value.removePrefix(PREFIX), Base64.NO_WRAP)
                if (blob.isEmpty()) return@synchronized ""
                val ivLength = blob[0].toInt() and 0xFF
                if (ivLength !in 12..16 || blob.size <= 1 + ivLength) return@synchronized ""
                val iv = blob.copyOfRange(1, 1 + ivLength)
                val body = blob.copyOfRange(1 + ivLength, blob.size)
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
                String(cipher.doFinal(body), Charsets.UTF_8)
            } catch (_: Exception) {
                ""
            }
        }
    }
}
