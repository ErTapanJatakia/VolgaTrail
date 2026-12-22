package com.volgatrail.app

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test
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
}
