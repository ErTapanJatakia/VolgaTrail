package com.volgatrail.app

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-protected, offline backup envelope.
 *
 * The caller supplies the plaintext JSON produced by LocalTripStore and writes the
 * returned bytes to the user-selected document URI. This helper never stores a password
 * or key. The envelope authenticates its header and ciphertext with AES-256-GCM.
 */
object BackupEncryption {
    private const val MAGIC = "VGBK"
    private const val VERSION: Byte = 1
    private const val ITERATIONS = 210_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val MAX_PLAINTEXT_BYTES = 10 * 1024 * 1024
    private const val HEADER_BYTES = 4 + 1 + 4 + SALT_BYTES + IV_BYTES

    private val random = SecureRandom()

    @Throws(GeneralSecurityException::class)
    fun encrypt(plaintext: ByteArray, password: CharArray): ByteArray {
        require(plaintext.size <= MAX_PLAINTEXT_BYTES) { "Backup exceeds the 10 MB safety limit" }
        require(password.size >= 8) { "Backup password must contain at least 8 characters" }

        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val header = ByteBuffer.allocate(HEADER_BYTES).order(ByteOrder.BIG_ENDIAN)
            .put(MAGIC.toByteArray(Charsets.US_ASCII))
            .put(VERSION)
            .putInt(ITERATIONS)
            .put(salt)
            .put(iv)
            .array()
        var keyBytes: ByteArray? = null
        try {
            keyBytes = deriveKeyBytes(password, salt, ITERATIONS)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(header)
            val encrypted = cipher.doFinal(plaintext)
            val envelope = WipingBufferOutputStream(HEADER_BYTES + MAX_PLAINTEXT_BYTES + 16)
            try {
                envelope.write(header)
                envelope.write(encrypted)
                return envelope.takeBytesAndWipe()
            } finally {
                envelope.wipe()
                encrypted.fill(0)
            }
        } finally {
            keyBytes?.fill(0)
            header.fill(0)
            salt.fill(0)
            iv.fill(0)
        }
    }

    @Throws(GeneralSecurityException::class)
    fun decrypt(envelope: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 8) { "Backup password must contain at least 8 characters" }
        require(envelope.size in (HEADER_BYTES + 16)..(HEADER_BYTES + MAX_PLAINTEXT_BYTES + 16)) {
            "Encrypted backup has an invalid size"
        }

        val header = envelope.copyOfRange(0, HEADER_BYTES)
        var salt: ByteArray? = null
        var iv: ByteArray? = null
        var keyBytes: ByteArray? = null
        try {
            val buffer = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
            val magic = ByteArray(4).also(buffer::get).toString(Charsets.US_ASCII)
            require(magic == MAGIC) { "This is not a VolgaTrail encrypted backup" }
            require(buffer.get() == VERSION) { "Encrypted backup version is not supported" }
            val iterations = buffer.int
            require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) {
                "Encrypted backup uses unsafe key-derivation settings"
            }
            salt = ByteArray(SALT_BYTES).also(buffer::get)
            iv = ByteArray(IV_BYTES).also(buffer::get)
            keyBytes = deriveKeyBytes(password, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(header)
            return cipher.doFinal(envelope, HEADER_BYTES, envelope.size - HEADER_BYTES)
        } finally {
            keyBytes?.fill(0)
            salt?.fill(0)
            iv?.fill(0)
            header.fill(0)
        }
    }

    /**
     * Encrypts a bounded stream into the selected output stream. The input is read fully
     * before output is written, so an oversized source cannot leave a partial envelope.
     */
    @Throws(GeneralSecurityException::class, java.io.IOException::class)
    fun encryptStream(input: java.io.InputStream, output: java.io.OutputStream, password: CharArray) {
        require(password.size >= 8) { "Backup password must contain at least 8 characters" }
        val plaintext = readBounded(input, MAX_PLAINTEXT_BYTES)
        try {
            val envelope = encrypt(plaintext, password)
            try {
                output.write(envelope)
                output.flush()
            } finally {
                envelope.fill(0)
            }
        } finally {
            plaintext.fill(0)
        }
    }

    /**
     * Decrypts a bounded envelope and writes plaintext only after GCM authentication succeeds.
     * A wrong password or modified file therefore produces no plaintext output.
     */
    @Throws(GeneralSecurityException::class, java.io.IOException::class)
    fun decryptStream(input: java.io.InputStream, output: java.io.OutputStream, password: CharArray) {
        require(password.size >= 8) { "Backup password must contain at least 8 characters" }
        val envelope = readBounded(input, HEADER_BYTES + MAX_PLAINTEXT_BYTES + 16)
        try {
            val plaintext = decrypt(envelope, password)
            try {
                output.write(plaintext)
                output.flush()
            } finally {
                plaintext.fill(0)
            }
        } finally {
            envelope.fill(0)
        }
    }

    private class WipingBufferOutputStream(private val maxCapacity: Int) : java.io.OutputStream() {
        private var buffer = ByteArray(minOf(32 * 1024, maxCapacity))
        private var count = 0

        init {
            require(maxCapacity > 0) { "Maximum encrypted backup capacity must be positive" }
        }

        override fun write(value: Int) {
            ensureCapacity(count + 1)
            buffer[count++] = value.toByte()
        }

        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            require(offset >= 0 && length >= 0 && offset <= bytes.size - length) {
                "Invalid encrypted backup buffer range"
            }
            ensureCapacity(count + length)
            bytes.copyInto(buffer, count, offset, offset + length)
            count += length
        }

        fun takeBytesAndWipe(): ByteArray {
            val copy = buffer.copyOf(count)
            wipe()
            return copy
        }

        fun wipe() {
            buffer.fill(0)
            count = 0
        }

        private fun ensureCapacity(required: Int) {
            require(required <= maxCapacity) { "Backup file exceeds the safety limit" }
            if (required <= buffer.size) return
            val nextCapacity = maxOf(required, minOf(maxCapacity, maxOf(1, buffer.size) * 2))
            val replacement = buffer.copyOf(nextCapacity)
            // Clear superseded plaintext/envelope storage before it becomes unreachable.
            buffer.fill(0)
            buffer = replacement
        }
    }

    private fun readBounded(input: java.io.InputStream, maximum: Int): ByteArray {
        val output = WipingBufferOutputStream(maximum)
        val buffer = ByteArray(8192)
        try {
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count == 0) {
                    // Defensive fallback for streams that return zero without reaching EOF.
                    val singleByte = input.read()
                    if (singleByte < 0) break
                    require(total < maximum) { "Backup file exceeds the safety limit" }
                    output.write(singleByte)
                    total++
                    continue
                }
                require(total <= maximum - count) { "Backup file exceeds the safety limit" }
                total += count
                output.write(buffer, 0, count)
            }
            return output.takeBytesAndWipe()
        } finally {
            buffer.fill(0)
            output.wipe()
        }
    }

    private fun deriveKeyBytes(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private const val MIN_ITERATIONS = 100_000
    private const val MAX_ITERATIONS = 600_000
}