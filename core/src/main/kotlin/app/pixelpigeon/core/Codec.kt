package app.pixelpigeon.core

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** URL-safe Base64 without padding. */
internal object Base64Url {
    private val encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder = Base64.getUrlDecoder()

    fun encode(bytes: ByteArray): String = encoder.encodeToString(bytes)

    fun decode(text: String): ByteArray? =
        try {
            decoder.decode(text)
        } catch (_: IllegalArgumentException) {
            null
        }
}

object Hashing {
    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

object Compression {
    fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(bytes.size / 2 + 32)
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    /** Returns null if the data is not gzip or expands past [maxSize] (a decompression bomb). */
    fun gunzip(bytes: ByteArray, maxSize: Int): ByteArray? =
        try {
            GZIPInputStream(ByteArrayInputStream(bytes)).use { input ->
                val out = ByteArrayOutputStream(minOf(maxSize, 1 shl 20))
                val buffer = ByteArray(8192)
                var n = input.read(buffer)
                while (n >= 0) {
                    if (out.size() + n > maxSize) return null
                    out.write(buffer, 0, n)
                    n = input.read(buffer)
                }
                out.toByteArray()
            }
        } catch (_: java.io.IOException) {
            null
        }
}

object Crypto {
    const val ITERATIONS = 210_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    class Sealed(val salt: ByteArray, val iv: ByteArray, val data: ByteArray)

    fun encrypt(plain: ByteArray, passphrase: CharArray): Sealed {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        return Sealed(salt, iv, cipher(Cipher.ENCRYPT_MODE, passphrase, salt, iv).doFinal(plain))
    }

    /** Returns null when the passphrase is wrong or the data was altered; GCM cannot tell which. */
    fun decrypt(sealed: Sealed, passphrase: CharArray): ByteArray? =
        try {
            cipher(Cipher.DECRYPT_MODE, passphrase, sealed.salt, sealed.iv).doFinal(sealed.data)
        } catch (_: GeneralSecurityException) {
            null
        }

    private fun cipher(mode: Int, passphrase: CharArray, salt: ByteArray, iv: ByteArray): Cipher {
        val spec = PBEKeySpec(passphrase, salt, ITERATIONS, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
        }
    }
}
