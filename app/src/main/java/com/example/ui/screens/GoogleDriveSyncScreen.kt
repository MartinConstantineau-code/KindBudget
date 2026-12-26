@file:Suppress("DEPRECATION") // Material secure text-field migration is tracked separately.

package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PersonalFinanceStoreFactory
import com.example.data.sync.GoogleDriveAccountSelection
import com.example.data.sync.GoogleDriveAccountSelectionCancelled
import com.example.data.sync.GoogleDriveAccountSelectionUnavailable
import com.example.data.sync.GoogleDriveAuthorizationRequired
import com.example.data.sync.GoogleDriveSyncConfigurationException
import com.example.data.sync.GoogleDriveSyncNotPairedException
import com.example.data.sync.GoogleDriveSyncRuntime
import com.example.data.sync.GoogleDriveSyncSettings
import com.example.data.sync.SyncAuthenticationException
import com.example.data.sync.SyncQuotaException
import com.example.data.sync.SyncVaultAlreadyExistsException
import com.example.data.sync.SyncVaultNotFoundException
import com.example.data.sync.SyncVaultPassphraseException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class DrivePairingMode { CREATE, JOIN }
private enum class DrivePendingOperation { CREATE, JOIN, SYNC }

private data class DrivePendingAuthorization(
    val operation: DrivePendingOperation,
    val accountEmail: String,
)

@Composable
internal fun GoogleDriveSyncScreen(userId: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val isLocalAccount = remember(userId) { PersonalFinanceStoreFactory.isLocalOwner(userId) }
    val runtime = remember(context) { GoogleDriveSyncRuntime(context.applicationContext) }

    var settings by remember(userId) { mutableStateOf<GoogleDriveSyncSettings?>(null) }
    var settingsLoaded by remember(userId) { mutableStateOf(false) }
    var configurationFailed by remember(userId) { mutableStateOf(false) }
    var mode by remember(userId) { mutableStateOf<DrivePairingMode?>(null) }
    var accountEmail by remember(userId) { mutableStateOf("") }
    var passphrase by remember(userId) { mutableStateOf("") }
    var repeatPassphrase by remember(userId) { mutableStateOf("") }
    var busy by remember(userId) { mutableStateOf(false) }
    var message by remember(userId) { mutableStateOf<String?>(null) }
    var confirmUnpair by remember(userId) { mutableStateOf(false) }
    var pendingAuthorization by remember(userId) { mutableStateOf<DrivePendingAuthorization?>(null) }
    val authorizationLauncherState = remember(userId) { mutableStateOf<((IntentSenderRequest) -> Unit)?>(null) }

    LaunchedEffect(userId) {
        settingsLoaded = false
        configurationFailed = false
        val loaded = withContext(Dispatchers.IO) {
            try {
                runtime.currentSettings()
            } catch (_: GoogleDriveSyncConfigurationException) {
                configurationFailed = true
                null
            }
        }
        settings = loaded
        accountEmail = loaded?.accountEmail.orEmpty()
        settingsLoaded = true
    }

    fun back() {
        if (!busy) {
            if (mode == null) onBack() else {
                mode = null
                passphrase = ""
                repeatPassphrase = ""
                message = null
            }
        }
    }
    BackHandler { back() }

    suspend fun runPairing(createVault: Boolean) {
        val email = accountEmail.trim()
        var waitingForAuthorization = false
        busy = true
        message = null
        try {
            val secret = passphrase.toCharArray()
            val paired = try {
                runtime.pair(userId, email, secret, createVault)
            } finally {
                secret.fill('\u0000')
            }
            settings = paired
            configurationFailed = false
            mode = null
            passphrase = ""
            repeatPassphrase = ""
            message = resources.getString(if (createVault) R.string.drive_sync_pair_created else R.string.drive_sync_pair_joined)
        } catch (required: GoogleDriveAuthorizationRequired) {
            val launchAuthorization = authorizationLauncherState.value
            if (launchAuthorization == null) {
                message = resources.getString(R.string.drive_sync_auth_failed)
            } else {
                waitingForAuthorization = true
                pendingAuthorization = DrivePendingAuthorization(
                    if (createVault) DrivePendingOperation.CREATE else DrivePendingOperation.JOIN,
                    email,
                )
                launchAuthorization(IntentSenderRequest.Builder(required.pendingIntent.intentSender).build())
            }
        } catch (_: SyncVaultAlreadyExistsException) {
            message = resources.getString(R.string.drive_sync_vault_exists)
        } catch (_: SyncVaultNotFoundException) {
            message = resources.getString(R.string.drive_sync_vault_missing)
        } catch (_: SyncVaultPassphraseException) {
            message = resources.getString(R.string.drive_sync_wrong_passphrase)
        } catch (_: SyncAuthenticationException) {
            message = resources.getString(R.string.drive_sync_auth_failed)
        } catch (_: SyncQuotaException) {
            message = resources.getString(R.string.drive_sync_quota_failed)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            message = resources.getString(R.string.drive_sync_failed)
        } finally {
            if (!waitingForAuthorization) busy = false
        }
    }

    suspend fun runManualSync() {
        val current = settings
        var waitingForAuthorization = false
        busy = true
        message = null
        try {
            val result = runtime.syncNow(userId)
            message = if (result.publish == null) {
                resources.getString(
                    R.string.drive_sync_sync_no_publish,
                    result.pull.batchesRead,
                    result.pull.applied,
                    result.pull.conflicts,
                )
            } else {
                resources.getString(
                    R.string.drive_sync_sync_result,
                    result.pull.batchesRead,
                    result.pull.applied,
                    result.pull.conflicts,
                    result.publish.operationCount,
                )
            }
        } catch (required: GoogleDriveAuthorizationRequired) {
            val email = current?.accountEmail.orEmpty()
            if (email.isBlank()) {
                message = resources.getString(R.string.drive_sync_auth_failed)
            } else {
                val launchAuthorization = authorizationLauncherState.value
                if (launchAuthorization == null) {
                    message = resources.getString(R.string.drive_sync_auth_failed)
                } else {
                    waitingForAuthorization = true
                    pendingAuthorization = DrivePendingAuthorization(DrivePendingOperation.SYNC, email)
                    launchAuthorization(IntentSenderRequest.Builder(required.pendingIntent.intentSender).build())
                }
            }
        } catch (_: SyncAuthenticationException) {
            message = resources.getString(R.string.drive_sync_auth_failed)
        } catch (_: SyncQuotaException) {
            message = resources.getString(R.string.drive_sync_quota_failed)
        } catch (_: GoogleDriveSyncConfigurationException) {
            configurationFailed = true
            settings = null
            message = resources.getString(R.string.drive_sync_config_failed)
        } catch (_: GoogleDriveSyncNotPairedException) {
            settings = null
            message = resources.getString(R.string.drive_sync_not_paired)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            message = resources.getString(R.string.drive_sync_failed)
        } finally {
            if (!waitingForAuthorization) busy = false
        }
    }

    val authorizationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val pending = pendingAuthorization
        val data = result.data
        pendingAuthorization = null
        if (pending == null || result.resultCode != Activity.RESULT_OK || data == null) {
            busy = false
            message = resources.getString(R.string.drive_sync_auth_cancelled)
        } else {
            scope.launch {
                try {
                    runtime.accessTokenProvider(pending.accountEmail).acceptAuthorizationResult(data)
                    when (pending.operation) {
                        DrivePendingOperation.CREATE -> runPairing(true)
                        DrivePendingOperation.JOIN -> runPairing(false)
                        DrivePendingOperation.SYNC -> runManualSync()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    busy = false
                    message = resources.getString(R.string.drive_sync_auth_failed)
                }
            }
        }
    }

    LaunchedEffect(authorizationLauncher) {
        authorizationLauncherState.value = { request -> authorizationLauncher.launch(request) }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = ::back,
                        enabled = !busy,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.drive_sync_back)
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.drive_sync_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.drive_sync_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                message?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }

                if (!isLocalAccount) {
                    Text(stringResource(R.string.drive_sync_local_only), style = MaterialTheme.typography.bodyLarge)
                } else if (!settingsLoaded) {
                    Text(stringResource(R.string.drive_sync_loading), style = MaterialTheme.typography.bodyLarge)
                } else if (settings == null) {
                    if (configurationFailed) {
                        Text(stringResource(R.string.drive_sync_config_failed), color = MaterialTheme.colorScheme.error)
                        OutlinedButton(
                            onClick = {
                                runtime.unpair()
                                configurationFailed = false
                                message = resources.getString(R.string.drive_sync_unpaired)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        ) { Text(stringResource(R.string.drive_sync_unpair)) }
                    } else {
                        NotPairedContent(
                            accountEmail = accountEmail,
                            mode = mode,
                            passphrase = passphrase,
                            repeatPassphrase = repeatPassphrase,
                            busy = busy,
                            onMode = {
                                mode = it
                                passphrase = ""
                                repeatPassphrase = ""
                                message = null
                            },
                            onPassphrase = { passphrase = it },
                            onRepeatPassphrase = { repeatPassphrase = it },
                            onChooseAccount = {
                                scope.launch {
                                    busy = true
                                    message = null
                                    try {
                                        accountEmail = GoogleDriveAccountSelection.chooseAccount(context)
                                    } catch (_: GoogleDriveAccountSelectionCancelled) {
                                        message = resources.getString(R.string.drive_sync_account_cancelled)
                                    } catch (_: GoogleDriveAccountSelectionUnavailable) {
                                        message = resources.getString(R.string.drive_sync_account_unavailable)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        message = resources.getString(R.string.drive_sync_account_unavailable)
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            onSubmit = {
                                val email = accountEmail.trim()
                                if (passphrase.length < 12) {
                                    message = resources.getString(R.string.drive_sync_passphrase_short)
                                } else if (mode == DrivePairingMode.CREATE && passphrase != repeatPassphrase) {
                                    message = resources.getString(R.string.drive_sync_passphrase_mismatch)
                                } else if (email.isBlank()) {
                                    message = resources.getString(R.string.drive_sync_account_missing)
                                } else {
                                    scope.launch { runPairing(mode == DrivePairingMode.CREATE) }
                                }
                            }
                        )
                    }
                } else {
                    PairedContent(
                        settings = settings!!,
                        busy = busy,
                        onSyncNow = { scope.launch { runManualSync() } },
                        onUnpair = { confirmUnpair = true }
                    )
                }
            }
        }
    }

    if (confirmUnpair) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmUnpair = false },
            title = { Text(stringResource(R.string.drive_sync_unpair_title)) },
            text = { Text(stringResource(R.string.drive_sync_unpair_body)) },
            confirmButton = {
                Button(onClick = {
                    runtime.unpair()
                    settings = null
                    configurationFailed = false
                    accountEmail = ""
                    passphrase = ""
                    repeatPassphrase = ""
                    mode = null
                    confirmUnpair = false
                    message = resources.getString(R.string.drive_sync_unpaired)
                }) { Text(stringResource(R.string.drive_sync_unpair_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnpair = false }) {
                    Text(stringResource(R.string.drive_sync_cancel))
                }
            }
        )
    }
}

@Composable
private fun NotPairedContent(
    accountEmail: String,
    mode: DrivePairingMode?,
    passphrase: String,
    repeatPassphrase: String,
    busy: Boolean,
    onMode: (DrivePairingMode) -> Unit,
    onPassphrase: (String) -> Unit,
    onRepeatPassphrase: (String) -> Unit,
    onChooseAccount: () -> Unit,
    onSubmit: () -> Unit,
) {
    Text(stringResource(R.string.drive_sync_not_paired), style = MaterialTheme.typography.bodyLarge)
    Text(stringResource(R.string.drive_sync_privacy), style = MaterialTheme.typography.bodyMedium)
    Text(
        stringResource(R.string.drive_sync_manual_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedButton(
        onClick = onChooseAccount,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("drive_sync_choose_account")
    ) { Text(stringResource(R.string.drive_sync_choose_account)) }

    if (accountEmail.isNotBlank()) {
        Text(
            stringResource(R.string.drive_sync_account_label) + ": " + accountEmail,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { onMode(DrivePairingMode.CREATE) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("drive_sync_create_mode")
        ) { Text(stringResource(R.string.drive_sync_create_vault)) }
        OutlinedButton(
            onClick = { onMode(DrivePairingMode.JOIN) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("drive_sync_join_mode")
        ) { Text(stringResource(R.string.drive_sync_join_vault)) }
    }

    if (mode != null) {
        Text(
            stringResource(if (mode == DrivePairingMode.CREATE) R.string.drive_sync_create_description else R.string.drive_sync_join_description),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            stringResource(R.string.drive_sync_passphrase_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = passphrase,
            onValueChange = onPassphrase,
            label = { Text(stringResource(R.string.drive_sync_passphrase)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().testTag("drive_sync_passphrase")
        )
        if (mode == DrivePairingMode.CREATE) {
            OutlinedTextField(
                value = repeatPassphrase,
                onValueChange = onRepeatPassphrase,
                label = { Text(stringResource(R.string.drive_sync_repeat_passphrase)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().testTag("drive_sync_repeat_passphrase")
            )
        }
        Button(
            onClick = onSubmit,
            enabled = !busy,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("drive_sync_submit")
        ) {
            Text(
                stringResource(
                    when {
                        busy -> R.string.drive_sync_pairing
                        mode == DrivePairingMode.CREATE -> R.string.drive_sync_create_button
                        else -> R.string.drive_sync_join_button
                    }
                )
            )
        }
    }
}

@Composable
private fun PairedContent(
    settings: GoogleDriveSyncSettings,
    busy: Boolean,
    onSyncNow: () -> Unit,
    onUnpair: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.drive_sync_status_ready), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.drive_sync_account_label) + ": " + settings.accountEmail)
            Text(stringResource(R.string.drive_sync_device_label) + ": " + settings.deviceId.takeLast(8))
        }
    }
    Text(stringResource(R.string.drive_sync_privacy), style = MaterialTheme.typography.bodyMedium)
    Text(
        stringResource(R.string.drive_sync_manual_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
        stringResource(R.string.drive_sync_conflicts_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Button(
        onClick = onSyncNow,
        enabled = !busy,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("drive_sync_now")
    ) {
        Text(stringResource(if (busy) R.string.drive_sync_syncing else R.string.drive_sync_sync_now))
    }
    OutlinedButton(
        onClick = onUnpair,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("drive_sync_unpair")
    ) { Text(stringResource(R.string.drive_sync_unpair)) }
}
