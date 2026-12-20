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
            "kind" to "CONTRIBUTION", "amountCents" to 250L, "date" to "2026-01-01")),
        BackupRecord(BackupCollection.FORECAST_EVENTS, "planned", mapOf(
            "title" to "Rent", "dateDay" to 20_807L, "kind" to "EXPENSE", "amountCents" to 120_000L,
            "reviewed" to false, "revision" to 3L, "editToken" to "a".repeat(32),
            "createdAt" to 1_700_000_000_000L, "updatedAt" to 1_700_000_001_000L))
    ))

    @Test fun encryptedRoundTripAndTamperResistance() {
        val encrypted = FinanceBackupCodec.encrypt(input, password)
        assertFalse(encrypted.toString(Charsets.UTF_8).contains("TFSA private"))
        val regenerated = FinanceBackupCodec.encrypt(input, password)
        assertFalse(encrypted.contentEquals(regenerated))
        val decoded = FinanceBackupCodec.decrypt(encrypted, password)
        assertEquals(input.owner, decoded.owner)
        assertEquals("TFSA private", decoded.records.first().fields["name"])
        assertEquals(250L, (decoded.records[1].fields["amountCents"] as Number).toLong())
        assertEquals("Rent", decoded.records.last().fields["title"])
        assertEquals(20_807L, (decoded.records.last().fields["dateDay"] as Number).toLong())
        assertTrue(runCatching { FinanceBackupCodec.decrypt(encrypted, "different long passphrase".toCharArray()) }.isFailure)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertTrue(runCatching { FinanceBackupCodec.decrypt(encrypted, password) }.isFailure)
    }

    @Test fun forecastRestorePayloadRestartsRevisionAndAddsOwner() {
        val payload = backupRestorePayload(input.records.last(), "owner-1")
        assertEquals(1L, payload["revision"])
        assertEquals("owner-1", payload["userId"])
        assertEquals(20_807L, payload["dateDay"])
        assertEquals("a".repeat(32), payload["editToken"])
        assertTrue(payload["createdAt"] is com.google.firebase.Timestamp)
    }

    @Test fun invalidIdsUnknownFieldsAndDuplicatePathsAreRejected() {
        val row = input.records.first()
        assertTrue(runCatching { row.copy(id = "../wrong").validate() }.isFailure)
        assertTrue(runCatching { row.copy(fields = row.fields + ("bankPassword" to "no")).validate() }.isFailure)
        assertTrue(runCatching { input.copy(records = listOf(row, row)).validate() }.isFailure)
        val forecast = input.records.last()
        assertTrue(runCatching { forecast.copy(fields = forecast.fields + ("revision" to 0L)).validate() }.isFailure)
        assertTrue(runCatching { forecast.copy(fields = forecast.fields + ("kind" to "TRANSFER")).validate() }.isFailure)
        assertTrue(runCatching { forecast.copy(fields = forecast.fields + ("editToken" to "bad")).validate() }.isFailure)
        assertTrue(runCatching { forecast.copy(fields = forecast.fields + ("userId" to "owner-1")).validate() }.isFailure)
    }
}
