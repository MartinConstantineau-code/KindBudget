package com.example

import com.example.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinanceBackupCodecTest {
    private val password = "test-only long passphrase".toCharArray()
    private val input = FinanceBackup("owner-1", 1_700_000_000_000L, listOf(
        BackupRecord(BackupCollection.REGISTERED_ACCOUNTS, "a", mapOf("recordType" to "account", "name" to "TFSA private", "type" to "TFSA")),
        BackupRecord(BackupCollection.REGISTERED_ENTRIES, "b", mapOf("recordType" to "entry", "accountId" to "a", "type" to "TFSA",
            "kind" to "CONTRIBUTION", "amountCents" to 250L, "date" to "2026-01-01"))
    ))

    @Test fun encryptedRoundTripAndTamperResistance() {
        val encrypted = FinanceBackupCodec.encrypt(input, password)
        assertFalse(encrypted.toString(Charsets.UTF_8).contains("TFSA private"))
        val regenerated = FinanceBackupCodec.encrypt(input, password)
        assertFalse(encrypted.contentEquals(regenerated))
        val decoded = FinanceBackupCodec.decrypt(encrypted, password)
        assertEquals(input.owner, decoded.owner)
        assertEquals("TFSA private", decoded.records.first().fields["name"])
        assertEquals(250L, (decoded.records.last().fields["amountCents"] as Number).toLong())
        assertTrue(runCatching { FinanceBackupCodec.decrypt(encrypted, "different long passphrase".toCharArray()) }.isFailure)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertTrue(runCatching { FinanceBackupCodec.decrypt(encrypted, password) }.isFailure)
    }

    @Test fun invalidIdsUnknownFieldsAndDuplicatePathsAreRejected() {
        val row = input.records.first()
        assertTrue(runCatching { row.copy(id = "../wrong").validate() }.isFailure)
        assertTrue(runCatching { row.copy(fields = row.fields + ("bankPassword" to "no")).validate() }.isFailure)
        assertTrue(runCatching { input.copy(records = listOf(row, row)).validate() }.isFailure)
    }
}
