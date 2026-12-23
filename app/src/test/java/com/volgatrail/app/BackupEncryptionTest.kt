package com.volgatrail.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.crypto.AEADBadTagException

class BackupEncryptionTest {
    @Test
    fun encryptedEnvelopeRoundTripsAndUsesFreshRandomness() {
        val plain = """{"format":"volgatrail-backup","schemaVersion":2,"trips":[]}"""
            .toByteArray(Charsets.UTF_8)
        val password = "correct horse battery".toCharArray()

        val first = BackupEncryption.encrypt(plain, password)
        val second = BackupEncryption.encrypt(plain, password)

        assertArrayEquals(plain, BackupEncryption.decrypt(first, password))
        assertNotEquals(first.toList(), second.toList())
    }

    @Test
    fun encryptionAndDecryptionDoNotMutateCallerOwnedBuffersOrPassword() {
        val plaintext = "private local travel data".toByteArray(Charsets.UTF_8)
        val originalPlaintext = plaintext.copyOf()
        val password = "correct-password".toCharArray()
        val originalPassword = password.copyOf()

        val encrypted = BackupEncryption.encrypt(plaintext, password)
        val originalEnvelope = encrypted.copyOf()
        val decrypted = BackupEncryption.decrypt(encrypted, password)

        assertArrayEquals(originalPlaintext, plaintext)
        assertArrayEquals(originalPassword, password)
        assertArrayEquals(originalEnvelope, encrypted)
        assertArrayEquals(originalPlaintext, decrypted)
    }

    @Test
    fun wrongPasswordCannotDecryptBackup() {
        val encrypted = BackupEncryption.encrypt(byteArrayOf(1, 2, 3), "correct-password".toCharArray())

        assertThrows(AEADBadTagException::class.java) {
            BackupEncryption.decrypt(encrypted, "incorrect-password".toCharArray())
        }
    }

    @Test
    fun ciphertextTamperingIsDetected() {
        val encrypted = BackupEncryption.encrypt("private trip data".toByteArray(), "correct-password".toCharArray())
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()

        assertThrows(AEADBadTagException::class.java) {
            BackupEncryption.decrypt(encrypted, "correct-password".toCharArray())
        }
    }

    @Test
    fun malformedEnvelopeAndWeakPasswordAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.encrypt(byteArrayOf(1), "short".toCharArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(byteArrayOf(1, 2, 3), "long-enough-password".toCharArray())
        }
    }

    @Test
    fun streamPasswordValidationHappensBeforeReadingInput() {
        var readAttempts = 0
        val unreadableInput = object : java.io.InputStream() {
            override fun read(): Int {
                readAttempts++
                throw java.io.IOException("input should not be read for an invalid password")
            }
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                readAttempts++
                throw java.io.IOException("input should not be read for an invalid password")
            }
        }

        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.encryptStream(unreadableInput, ByteArrayOutputStream(), "short".toCharArray())
        }
        assertEquals(0, readAttempts)

        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decryptStream(unreadableInput, ByteArrayOutputStream(), "short".toCharArray())
        }
        assertEquals("Invalid passwords must be rejected before consuming backup input", 0, readAttempts)
    }

    @Test
    fun interruptedInputStreamsNeverWritePartialEncryptedOrDecryptedOutput() {
        val plaintext = "complete backup payload".toByteArray(Charsets.UTF_8)
        val encrypted = BackupEncryption.encrypt(plaintext, "correct-password".toCharArray())

        fun interruptedAfterPrefix(bytes: ByteArray): java.io.InputStream =
            object : java.io.InputStream() {
                private var delivered = false

                override fun read(): Int {
                    if (delivered) throw java.io.IOException("simulated interrupted backup read")
                    delivered = true
                    return bytes[0].toInt() and 0xff
                }

                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    if (delivered) throw java.io.IOException("simulated interrupted backup read")
                    delivered = true
                    buffer[offset] = bytes[0]
                    return 1
                }
            }

        val encryptedOutput = ByteArrayOutputStream().apply { write(byteArrayOf(21, 22)) }
        assertThrows(java.io.IOException::class.java) {
            BackupEncryption.encryptStream(
                interruptedAfterPrefix(plaintext), encryptedOutput, "correct-password".toCharArray()
            )
        }
        assertArrayEquals(byteArrayOf(21, 22), encryptedOutput.toByteArray())

        val decryptedOutput = ByteArrayOutputStream().apply { write(byteArrayOf(31, 32, 33)) }
        assertThrows(java.io.IOException::class.java) {
            BackupEncryption.decryptStream(
                interruptedAfterPrefix(encrypted), decryptedOutput, "correct-password".toCharArray()
            )
        }
        assertArrayEquals(byteArrayOf(31, 32, 33), decryptedOutput.toByteArray())
    }

    @Test
    fun streamEncryptionAndDecryptionRoundTrip() {
        val plain = "VolgaTrail protected backup".toByteArray()
        val encrypted = ByteArrayOutputStream()
        BackupEncryption.encryptStream(
            ByteArrayInputStream(plain), encrypted, "correct-password".toCharArray()
        )
        val restored = ByteArrayOutputStream()
        BackupEncryption.decryptStream(
            ByteArrayInputStream(encrypted.toByteArray()), restored, "correct-password".toCharArray()
        )
        assertArrayEquals(plain, restored.toByteArray())
    }

    @Test
    fun streamEncryptionAndDecryptionSafelyGrowWipingBuffers() {
        val plain = ByteArray(512 * 1024) { index -> (index % 251).toByte() }
        val encrypted = ByteArrayOutputStream()
        BackupEncryption.encryptStream(
            ByteArrayInputStream(plain), encrypted, "correct-password".toCharArray()
        )
        val restored = ByteArrayOutputStream()
        BackupEncryption.decryptStream(
            ByteArrayInputStream(encrypted.toByteArray()), restored, "correct-password".toCharArray()
        )

        assertArrayEquals(plain, restored.toByteArray())
        plain.fill(0)
    }

    @Test
    fun streamDecryptionWritesNothingUntilAuthenticationSucceeds() {
        val encrypted = BackupEncryption.encrypt(
            "do not release unauthenticated plaintext".toByteArray(), "correct-password".toCharArray()
        )
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        val output = ByteArrayOutputStream()

        assertThrows(AEADBadTagException::class.java) {
            BackupEncryption.decryptStream(
                ByteArrayInputStream(encrypted), output, "correct-password".toCharArray()
            )
        }
        assertTrue(output.toByteArray().isEmpty())
    }

    @Test
    fun streamDecryptionPreservesExistingOutputWhenAuthenticationFails() {
        val encrypted = BackupEncryption.encrypt(
            "sensitive backup payload".toByteArray(), "correct-password".toCharArray()
        )
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        val output = ByteArrayOutputStream().apply { write(byteArrayOf(11, 12, 13)) }

        assertThrows(AEADBadTagException::class.java) {
            BackupEncryption.decryptStream(
                ByteArrayInputStream(encrypted), output, "correct-password".toCharArray()
            )
        }
        assertArrayEquals(byteArrayOf(11, 12, 13), output.toByteArray())
    }

    @Test
    fun excessiveKdfIterationCountIsRejectedBeforeKeyDerivation() {
        val encrypted = BackupEncryption.encrypt(byteArrayOf(1, 2, 3), "correct-password".toCharArray())
        // Header stores the big-endian iteration count at byte offset 5.
        val excessive = 600_001
        encrypted[5] = (excessive ushr 24).toByte()
        encrypted[6] = (excessive ushr 16).toByte()
        encrypted[7] = (excessive ushr 8).toByte()
        encrypted[8] = excessive.toByte()

        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(encrypted, "correct-password".toCharArray())
        }
    }

    @Test
    fun oversizedStreamIsRejectedBeforeAnyOutputIsWritten() {
        val oversized = ByteArray(10 * 1024 * 1024 + 1)
        val output = ByteArrayOutputStream()
        output.write(byteArrayOf(7, 8, 9))

        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.encryptStream(
                ByteArrayInputStream(oversized), output, "correct-password".toCharArray()
            )
        }
        assertArrayEquals(byteArrayOf(7, 8, 9), output.toByteArray())
    }

    @Test
    fun unsupportedEnvelopeHeaderVersionIsRejected() {
        val encrypted = BackupEncryption.encrypt(byteArrayOf(1, 2), "correct-password".toCharArray())
        encrypted[4] = 99

        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(encrypted, "correct-password".toCharArray())
        }
    }

    @Test
    fun encryptionRejectsOversizedByteArray() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.encrypt(ByteArray(10 * 1024 * 1024 + 1), "correct-password".toCharArray())
        }
    }
    @Test
    fun unsafeKdfIterationCountIsRejectedBeforeKeyDerivation() {
        val encrypted = BackupEncryption.encrypt(byteArrayOf(1, 2, 3), "correct-password".toCharArray())
        // Envelope: 4-byte magic, 1-byte version, then a big-endian KDF iteration count.
        encrypted[5] = 0
        encrypted[6] = 0
        encrypted[7] = 0
        encrypted[8] = 1 // Below the minimum accepted 100,000 iterations.

        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(encrypted, "correct-password".toCharArray())
        }
    }

    @Test
    fun truncatedEnvelopeAndInvalidMagicAreRejected() {
        val encrypted = BackupEncryption.encrypt(byteArrayOf(1, 2, 3), "correct-password".toCharArray())
        assertThrows(AEADBadTagException::class.java) {
            BackupEncryption.decrypt(encrypted.copyOf(encrypted.size - 1), "correct-password".toCharArray())
        }
        encrypted[0] = 'X'.code.toByte()
        assertThrows(IllegalArgumentException::class.java) {
            BackupEncryption.decrypt(encrypted, "correct-password".toCharArray())
        }
    }

}
