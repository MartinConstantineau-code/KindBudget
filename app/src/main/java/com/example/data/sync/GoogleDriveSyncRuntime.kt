package com.example.data.sync

import android.content.Context
import com.example.data.PersonalFinanceStoreFactory
import com.example.data.local.LocalFinanceStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class GoogleDriveSyncNotPairedException : IllegalStateException("Google Drive sync is not paired")

/**
 * Runtime wiring for explicit Google Drive pairing and manual synchronization. The vault key is
 * decrypted only for the duration of pairing or a sync cycle.
 */
internal class GoogleDriveSyncRuntime(
    private val context: Context,
    private val settingsStore: GoogleDriveSyncSettingsStore = GoogleDriveSyncSettingsStore(context),
    private val store: LocalFinanceStore = LocalFinanceStore.get(context),
    private val transportOverride: ((String) -> SyncObjectTransport)? = null,
) {
    private val syncMutex = Mutex()
    private val tokenProviders = mutableMapOf<String, GoogleDriveAccessTokenProvider>()

    internal fun accessTokenProvider(accountEmail: String): GoogleDriveAccessTokenProvider =
        synchronized(tokenProviders) {
            tokenProviders.getOrPut(accountEmail) {
                GoogleDriveAccessTokenProvider(context, accountEmail = accountEmail)
            }
        }

    fun currentSettings(): GoogleDriveSyncSettings? = settingsStore.loadMetadata()

    fun unpair() {
        settingsStore.clear()
        synchronized(tokenProviders) { tokenProviders.clear() }
    }

    suspend fun pair(
        ownerId: String,
        accountEmail: String,
        passphrase: CharArray,
        createVault: Boolean,
    ): GoogleDriveSyncSettings = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            require(PersonalFinanceStoreFactory.isLocalOwner(ownerId)) { "Google Drive sync currently requires a local KindBudget account" }
            val transport = transport(accountEmail)
            val identity = if (createVault) {
                DosyncPairing.createVaultIdentity(transport, passphrase)
            } else {
                DosyncPairing.joinVaultIdentity(transport, passphrase)
            }
            try {
                val priorDeviceId = runCatching { settingsStore.loadMetadata()?.deviceId }.getOrNull()
                val settings = GoogleDriveSyncSettings(
                    deviceId = priorDeviceId ?: settingsStore.newDeviceId(),
                    accountEmail = accountEmail.trim(),
                    vaultOwnerId = identity.ownerId,
                    pairedAtMillis = System.currentTimeMillis(),
                )
                val engine = engine(transport, identity.vaultKey, settings)
                engine.initializeVault()
                settingsStore.save(settings, identity.vaultKey)
                settings
            } finally {
                identity.vaultKey.fill(0)
            }
        }
    }

    suspend fun syncNow(ownerId: String): DosyncCycleResult = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            require(PersonalFinanceStoreFactory.isLocalOwner(ownerId)) { "Google Drive sync currently requires a local KindBudget account" }
            val stored = settingsStore.loadFull() ?: throw GoogleDriveSyncNotPairedException()
            try {
                val transport = transport(stored.settings.accountEmail)
                engine(transport, stored.vaultKey, stored.settings).syncOnce(ownerId)
            } finally {
                stored.vaultKey.fill(0)
            }
        }
    }

    private fun engine(
        transport: SyncObjectTransport,
        vaultKey: ByteArray,
        settings: GoogleDriveSyncSettings,
    ): DosyncEngine = DosyncEngine(
        store = store,
        transport = transport,
        vaultKey = vaultKey,
        deviceId = settings.deviceId,
        vaultOwnerId = settings.vaultOwnerId,
    )

    private fun transport(accountEmail: String): SyncObjectTransport =
        transportOverride?.invoke(accountEmail) ?: GoogleDriveSyncTransport(accessTokenProvider(accountEmail))
}
