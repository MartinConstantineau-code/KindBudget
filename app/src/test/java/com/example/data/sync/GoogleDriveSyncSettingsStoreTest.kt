package com.example.data.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GoogleDriveSyncSettingsStoreTest {
    private lateinit var context: Context
    private lateinit var store: GoogleDriveSyncSettingsStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = GoogleDriveSyncSettingsStore(context)
        store.clear()
    }

    @Test
    fun `corrupt configuration fails closed`() {
        context.getSharedPreferences("kindbudget_google_drive_sync", Context.MODE_PRIVATE)
            .edit().putString("configuration", "not-json").commit()

        var failure: Exception? = null
        try {
            store.loadMetadata()
        } catch (e: Exception) {
            failure = e
        }
        assertNotNull(failure)
    }
}
