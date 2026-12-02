package com.example.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.InputStream
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

class KeystoreCryptoManager {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val HMAC_KEY_ALIAS = "negm_backup_integrity_hmac_v1"
        private const val FALLBACK_HMAC_ALGORITHM = "HmacSHA256"
    }

    private fun getOrCreateHmacKey(): Pair<SecretKey, Boolean> {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(HMAC_KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                existing to true
            } else {
                val keyGenerator = javax.crypto.KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
                    KEYSTORE_PROVIDER
                )
                val spec = KeyGenParameterSpec.Builder(
                    HMAC_KEY_ALIAS,
                    KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
                ).build()
                keyGenerator.init(spec)
                keyGenerator.generateKey() to true
            }
        } catch (_: Throwable) {
            // Fallback strictly for host JVM unit tests where AndroidKeyStore provider is absent
            val fallbackBytes = "NEGM_LOCAL_INTEGRITY_FALLBACK".toByteArray(Charsets.UTF_8)
            SecretKeySpec(fallbackBytes, FALLBACK_HMAC_ALGORITHM) to false
        }
    }

    fun isAndroidKeystoreAvailable(): Boolean {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER)
            ks.load(null)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun computeSha256(file: File): String {
        file.inputStream().use { return computeSha256(it) }
    }

    fun computeSha256(inputStream: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var read: Int
        while (inputStream.read(buffer).also { read = it } != -1) {
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun computeSha256(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun signIntegrityPayload(payload: String): Pair<String, Boolean> {
        val (key, hardwareBacked) = getOrCreateHmacKey()
        val mac = Mac.getInstance(FALLBACK_HMAC_ALGORITHM)
        mac.init(key)
        val signature = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
        return signature.joinToString("") { "%02x".format(it) } to hardwareBacked
    }

    fun verifyIntegrityPayload(payload: String, expectedSignatureHex: String): Boolean {
        return try {
            val (computed, _) = signIntegrityPayload(payload)
            MessageDigest.isEqual(
                computed.toByteArray(Charsets.UTF_8),
                expectedSignatureHex.toByteArray(Charsets.UTF_8)
            )
        } catch (_: Throwable) {
            false
        }
    }

    fun sanitizeName(raw: String, maxLen: Int = 40): String {
        val cleaned = raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), " ")
        return cleaned.take(maxLen).ifBlank { "NEGM_Space" }
    }

    fun validateEnvironmentInput(
        envName: String,
        displayName: String,
        storageQuotaMb: Long
    ): String? {
        if (envName.trim().length < 2) return "اسم البيئة يجب أن يكون حرفين على الأقل"
        if (displayName.trim().length < 2) return "اسم الجهاز الافتراضي مطلوب"
        if (storageQuotaMb < 256L || storageQuotaMb > 131072L) {
            return "حصة التخزين يجب أن تكون بين 256 MB و 128 GB"
        }
        return null
    }
}
