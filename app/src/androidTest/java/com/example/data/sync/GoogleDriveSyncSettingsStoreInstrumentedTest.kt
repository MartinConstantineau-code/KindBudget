package com.example.data.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GoogleDriveSyncSettingsStoreInstrumentedTest {
    private lateinit var context: Context
    private lateinit var store: GoogleDriveSyncSettingsStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = GoogleDriveSyncSettingsStore(context)
        store.clear()
    }

    @After
    fun tearDown() {
        store.clear()
    }

    @Test
    fun syncSettingsAndVaultKeyRoundTripThroughAndroidKeystore() {
        val settings = settings()
        val key = ByteArray(DosyncCrypto.VAULT_KEY_BYTES) { index -> (index * 17 + 3).toByte() }

        store.save(settings, key)
        val metadata = store.loadMetadata()
        val full = store.loadFull()

        assertEquals(settings, metadata)
        assertNotNull(full)
        assertEquals(settings, full!!.settings)
        assertTrue(key.contentEquals(full.vaultKey))
        val raw = context.getSharedPreferences("kindbudget_google_drive_sync", Context.MODE_PRIVATE)
            .getString("configuration", "")!!
        assertFalse(raw.contains(settings.accountEmail))
    }

    @Test
    fun clearRemovesPairingConfiguration() {
        store.save(settings(), ByteArray(DosyncCrypto.VAULT_KEY_BYTES) { 1 })
        store.clear()
        assertNull(store.loadMetadata())
        assertNull(store.loadFull())
    }

    private fun settings(): GoogleDriveSyncSettings = GoogleDriveSyncSettings(
        deviceId = "syncdev_" + "a".repeat(32),
        accountEmail = "owner@example.com",
        vaultOwnerId = "sync_" + "b".repeat(32),
        pairedAtMillis = 123456789L,
    )
}
