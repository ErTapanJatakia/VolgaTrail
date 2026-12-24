package com.volgatrail.app

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Offline authenticated encryption for VolgaTrail backups using
 * PBKDF2-HMAC-SHA256 key derivation and AES-256-GCM.
 */
object BackupEncryption {
    private val MAGIC = byteArrayOf('V'.code.toByte(), 'T'.code.toByte(), 'B'.code.toByte(), '1'.code.toByte())
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 120_000
    private const val HEADER_BYTES = 4 + 1 + 4 + SALT_BYTES + IV_BYTES

    fun encrypt(plaintext: ByteArray, password: CharArray): ByteArray {
        require(password.isNotEmpty()) { "Backup passphrase must not be empty" }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val keyBytes = deriveKey(password, salt, PBKDF2_ITERATIONS)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
            val header = buildHeader(PBKDF2_ITERATIONS, salt, iv)
            cipher.updateAAD(header)
            val ciphertext = cipher.doFinal(plaintext)
            return ByteArray(header.size + ciphertext.size).also { out ->
                header.copyInto(out, 0)
                ciphertext.copyInto(out, header.size)
            }
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decrypt(envelope: ByteArray, password: CharArray): ByteArray {
        require(password.isNotEmpty()) { "Backup passphrase must not be empty" }
        if (envelope.size < HEADER_BYTES + TAG_BITS / 8) {
            throw IllegalArgumentException("Encrypted backup file is truncated or invalid")
        }
        val magicSlice = envelope.copyOfRange(0, MAGIC.size)
        if (!magicSlice.contentEquals(MAGIC)) {
            throw IllegalArgumentException("Unrecognised encrypted backup format")
        }
        val version = envelope[4]
        if (version != FORMAT_VERSION) {
            throw IllegalArgumentException("Unsupported encrypted backup version: $version")
        }
        val iterations = ByteBuffer.wrap(envelope, 5, 4).int
        if (iterations < 10_000 || iterations > 2_000_000) {
            throw IllegalArgumentException("Invalid key derivation parameters in backup header")
        }
        val saltStart = 9
        val ivStart = saltStart + SALT_BYTES
        val ciphertextStart = ivStart + IV_BYTES
        val header = envelope.copyOfRange(0, ciphertextStart)
        val salt = envelope.copyOfRange(saltStart, ivStart)
        val iv = envelope.copyOfRange(ivStart, ciphertextStart)
        val ciphertext = envelope.copyOfRange(ciphertextStart, envelope.size)

        val keyBytes = deriveKey(password, salt, iterations)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(header)
            return cipher.doFinal(ciphertext)
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun buildHeader(iterations: Int, salt: ByteArray, iv: ByteArray): ByteArray {
        val buffer = ByteBuffer.allocate(HEADER_BYTES)
        buffer.put(MAGIC)
        buffer.put(FORMAT_VERSION)
        buffer.putInt(iterations)
        buffer.put(salt)
        buffer.put(iv)
        return buffer.array()
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

fun backupPayloadSha256(payload: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
    val chars = CharArray(digest.size * 2)
    val hex = "0123456789abcdef"
    digest.forEachIndexed { index, byte ->
        val value = byte.toInt() and 0xFF
        chars[index * 2] = hex[value ushr 4]
        chars[index * 2 + 1] = hex[value and 0x0F]
    }
    return String(chars)
}
