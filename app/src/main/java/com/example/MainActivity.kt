package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.heightIn
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.SmartDropHistoryStore
import com.example.ai.configureAppCheck
import com.example.auth.signOutFromGoogle
import com.example.coach.ScreenGlanceService
import com.example.coach.ScreenGlanceStateHolder
import com.example.data.CalmPalette
import com.example.data.KindBudgetRepository
import com.example.data.MoodTag
import com.example.data.ThemeMode
import com.example.data.TransactionEntryType
import com.example.ui.KindBudgetUiState
import com.example.ui.KindBudgetViewModel
import com.example.ui.SnackbarActionType
import com.example.ui.components.ActionHistorySheet
import com.example.ui.components.AffordabilityPreviewSheet
import com.example.ui.components.DailyCheckInRitualSheet
import com.example.ui.components.DopamineRewardOverlay
import com.example.ui.components.FreshStartPaydaySheet
import com.example.ui.components.ImpulsePauseSheet
import com.example.ui.components.QuickSpendLogSheet
import com.example.ui.components.SmartDropSheet
import com.example.ui.components.VoiceBrainDumpSheet
import com.example.ui.screens.AdhdTaxRadarScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalmCoachChatScreen
import com.example.ui.screens.CalmOnboardingWizard
import com.example.ui.screens.GoalsDebtScreen
import com.example.ui.screens.ImpulseShieldScreen
import com.example.ui.screens.RewardsVaultScreen
import com.example.ui.screens.SpendBudgetScreen
import com.example.ui.screens.SpendingSummaryScreen
import com.example.ui.screens.TodayHomeScreen
import com.example.notifications.GentleReminderManager
import com.example.ui.theme.KindBudgetTheme
import com.example.widget.SafeToSpendWidgetProvider
import com.example.widget.SafeToSpendWidgetStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW("Overview", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPENSES("Expenses", Icons.Rounded.Wallet, Icons.Outlined.Wallet),
    SAVINGS("Savings", Icons.Rounded.Savings, Icons.Outlined.Savings),
    INSIGHTS("Insights", Icons.Rounded.Insights, Icons.Outlined.Insights),
    COACH("Coach", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline)
}

private data class PendingSharedDrop(
    val id: Int,
    val uris: List<Uri>,
    val sharedText: String?,
    val routeToCoach: Boolean = false
)

class MainActivity : ComponentActivity() {
    private val voiceDumpLaunchTick = mutableIntStateOf(0)
    private val quickLogLaunchTick = mutableIntStateOf(0)
    private val smartDropLaunchTick = mutableIntStateOf(0)
    private val coachScreenLaunchTick = mutableIntStateOf(0)
    private val pendingSharedDrop = mutableStateOf<PendingSharedDrop?>(null)
    private var nextSharedDropId = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        consumeLaunchIntent(intent)
        enableEdgeToEdge()
        setContent {
            KindBudgetRoot(
                voiceDumpLaunchTick = voiceDumpLaunchTick.intValue,
                quickLogLaunchTick = quickLogLaunchTick.intValue,
                smartDropLaunchTick = smartDropLaunchTick.intValue,
                coachScreenLaunchTick = coachScreenLaunchTick.intValue,
                pendingSharedDrop = pendingSharedDrop.value,
                onConsumeSharedDrop = { pendingSharedDrop.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeLaunchIntent(intent)
    }

    private fun consumeLaunchIntent(incoming: Intent?) {
        if (incoming == null) return
        if (incoming.getBooleanExtra(ScreenGlanceService.EXTRA_OPEN_COACH_WITH_SCREEN, false)) {
            incoming.removeExtra(ScreenGlanceService.EXTRA_OPEN_COACH_WITH_SCREEN)
            coachScreenLaunchTick.intValue += 1
            return
        }
        if (incoming.getBooleanExtra(SafeToSpendWidgetProvider.EXTRA_OPEN_VOICE_DUMP, false)) {
            incoming.removeExtra(SafeToSpendWidgetProvider.EXTRA_OPEN_VOICE_DUMP)
            voiceDumpLaunchTick.intValue += 1
            return
        }
        if (incoming.getBooleanExtra(SafeToSpendWidgetProvider.EXTRA_OPEN_QUICK_LOG, false)) {
            incoming.removeExtra(SafeToSpendWidgetProvider.EXTRA_OPEN_QUICK_LOG)
            quickLogLaunchTick.intValue += 1
            return
        }
        if (incoming.getBooleanExtra(SafeToSpendWidgetProvider.EXTRA_OPEN_SMART_DROP, false)) {
            incoming.removeExtra(SafeToSpendWidgetProvider.EXTRA_OPEN_SMART_DROP)
            smartDropLaunchTick.intValue += 1
            return
        }
        val action = incoming.action
        if (action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE) {
            val extractedUris = linkedSetOf<Uri>()
            if (action == Intent.ACTION_SEND) {
                val singleUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    incoming.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
                }
                if (singleUri != null) extractedUris.add(singleUri)
            } else {
                val multiUris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    incoming.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    incoming.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                }
                multiUris?.forEach { extractedUris.add(it) }
            }
            incoming.clipData?.let { clip ->
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let { extractedUris.add(it) }
                }
            }
            val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf { it.isNotEmpty() }
            val routeToCoach = incoming.component?.className?.endsWith("AskCalmCoachShareAlias") == true
            if (extractedUris.isNotEmpty() || sharedText != null) {
                pendingSharedDrop.value = PendingSharedDrop(
                    id = nextSharedDropId++,
                    uris = extractedUris.toList(),
                    sharedText = sharedText,
                    routeToCoach = routeToCoach
                )
            }
            incoming.action = Intent.ACTION_MAIN
        }
    }
}

@Composable
private fun KindBudgetRoot(
    voiceDumpLaunchTick: Int,
    quickLogLaunchTick: Int,
    smartDropLaunchTick: Int,
    coachScreenLaunchTick: Int,
    pendingSharedDrop: PendingSharedDrop?,
    onConsumeSharedDrop: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        KindBudgetTheme {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Friend"
        key(uid) {
            KindBudgetAuthenticatedShell(
                currentUserId = uid,
                initialDisplayName = displayName,
                voiceDumpLaunchTick = voiceDumpLaunchTick,
                quickLogLaunchTick = quickLogLaunchTick,
                smartDropLaunchTick = smartDropLaunchTick,
                coachScreenLaunchTick = coachScreenLaunchTick,
                pendingSharedDrop = pendingSharedDrop,
                onConsumeSharedDrop = onConsumeSharedDrop
            )
        }
    }
}

@Composable
private fun KindBudgetAuthenticatedShell(
    currentUserId: String,
    initialDisplayName: String,
    voiceDumpLaunchTick: Int,
    quickLogLaunchTick: Int,
    smartDropLaunchTick: Int,
    coachScreenLaunchTick: Int,
    pendingSharedDrop: PendingSharedDrop?,
    onConsumeSharedDrop: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: KindBudgetViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                KindBudgetViewModel(
                    repository = KindBudgetRepository(db),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                    smartDropHistoryStore = SmartDropHistoryStore(app.applicationContext)
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarEvent by viewModel.snackbarEvent.collectAsStateWithLifecycle()
    val undoStack by viewModel.undoStack.collectAsStateWithLifecycle()
    val redoStack by viewModel.redoStack.collectAsStateWithLifecycle()
    val isApplyingUndoRedo by viewModel.isApplyingUndoRedo.collectAsStateWithLifecycle()
    val brainDumpState by viewModel.brainDumpState.collectAsStateWithLifecycle()
    val smartDropState by viewModel.smartDropState.collectAsStateWithLifecycle()
    val smartDropAutoApply by viewModel.smartDropAutoApply.collectAsStateWithLifecycle()
    val smartDropHistory by viewModel.smartDropHistory.collectAsStateWithLifecycle()
    val undoingBatchId by viewModel.undoingBatchId.collectAsStateWithLifecycle()
    val kindMirrorMap by viewModel.kindMirrorMap.collectAsStateWithLifecycle()
    val weeklyStoryState by viewModel.weeklyStoryState.collectAsStateWithLifecycle()
    val coachMessages by viewModel.coachMessages.collectAsStateWithLifecycle()
    val isCoachResponding by viewModel.isCoachResponding.collectAsStateWithLifecycle()
    val localAiStatus by viewModel.localAiStatus.collectAsStateWithLifecycle()
    val preferOnDeviceAi by viewModel.preferOnDeviceAi.collectAsStateWithLifecycle()
    val lastCoachInferenceSource by viewModel.lastCoachInferenceSource.collectAsStateWithLifecycle()

    val readyState = uiState as? KindBudgetUiState.Ready
    var previewPalette by remember { mutableStateOf<CalmPalette?>(null) }
    var previewDyslexia by remember { mutableStateOf<Boolean?>(null) }
    var previewLowStim by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(readyState?.profile?.onboardingCompleted) {
        if (readyState?.profile?.onboardingCompleted == true) {
            previewPalette = null
            previewDyslexia = null
            previewLowStim = null
        }
    }

    val lowStimMode = previewLowStim ?: (readyState?.profile?.lowStimMode ?: false)
    val calmPalette = previewPalette ?: (readyState?.profile?.currentPalette() ?: CalmPalette.SAGE)
    val themeMode = readyState?.profile?.currentThemeMode() ?: ThemeMode.SYSTEM
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val dyslexiaSpacing = previewDyslexia ?: (readyState?.profile?.dyslexiaSpacing ?: false)
    val textScale = readyState?.profile?.textScaleMultiplier() ?: 1.0f
    val hapticsEnabled = readyState?.profile?.hapticsEnabled ?: true

    var activeTab by remember { mutableStateOf(MainTab.OVERVIEW) }
    var showRewardsVault by remember { mutableStateOf(false) }
    var showImpulseShield by remember { mutableStateOf(false) }
    var showTaxRadar by remember { mutableStateOf(false) }
    var showSpendLogSheet by remember { mutableStateOf(false) }
    var showVoiceDumpSheet by remember { mutableStateOf(false) }
    var autoLaunchVoiceDump by remember { mutableStateOf(false) }
    var showSmartDropSheet by remember { mutableStateOf(false) }
    var showAffordabilitySheet by remember { mutableStateOf(false) }
    var prefillSpendAmount by remember { mutableStateOf<Double?>(null) }
    var showImpulsePauseSheet by remember { mutableStateOf(false) }
    var showFreshStartSheet by remember { mutableStateOf(false) }
    var freshStartInitialTab by remember { mutableIntStateOf(0) }
    var showDailyCheckInSheet by remember { mutableStateOf(false) }
    var showActionHistorySheet by remember { mutableStateOf(false) }
    var localOnboardingDismissed by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }
    LaunchedEffect(snackbarEvent?.id) {
        val event = snackbarEvent ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(
            message = event.message,
            actionLabel = event.actionLabel,
            withDismissAction = true,
            duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        viewModel.clearSnackbar()
        if (result == SnackbarResult.ActionPerformed) {
            when (event.actionType) {
                SnackbarActionType.UNDO -> viewModel.undoLastAction()
                SnackbarActionType.REDO -> viewModel.redoLastAction()
                SnackbarActionType.NONE -> Unit
            }
        }
    }

    LaunchedEffect(voiceDumpLaunchTick) {
        if (voiceDumpLaunchTick > 0) {
            showRewardsVault = false
            showImpulseShield = false
            showTaxRadar = false
            autoLaunchVoiceDump = true
            showVoiceDumpSheet = true
        }
    }

    LaunchedEffect(quickLogLaunchTick) {
        if (quickLogLaunchTick > 0) {
            showRewardsVault = false
            showImpulseShield = false
            showTaxRadar = false
            prefillSpendAmount = null
            showSpendLogSheet = true
        }
    }

    LaunchedEffect(smartDropLaunchTick) {
        if (smartDropLaunchTick > 0) {
            showRewardsVault = false
            showImpulseShield = false
            showTaxRadar = false
            showSmartDropSheet = true
        }
    }

    LaunchedEffect(coachScreenLaunchTick) {
        if (coachScreenLaunchTick > 0) {
            showRewardsVault = false
            showImpulseShield = false
            showTaxRadar = false
            showSmartDropSheet = false
            activeTab = MainTab.COACH
        }
    }

    LaunchedEffect(pendingSharedDrop?.id, readyState != null) {
        val drop = pendingSharedDrop ?: return@LaunchedEffect
        if (readyState == null) return@LaunchedEffect
        showRewardsVault = false
        showImpulseShield = false
        showTaxRadar = false
        if (drop.routeToCoach) {
            showSmartDropSheet = false
            activeTab = MainTab.COACH
            viewModel.loadSharedScreenForCoach(context, drop.uris, drop.sharedText)
        } else {
            showSmartDropSheet = true
            viewModel.analyzeSmartDropUris(context, drop.uris, drop.sharedText)
        }
        onConsumeSharedDrop()
    }

    LaunchedEffect(
        readyState?.safeToSpendToday,
        readyState?.remainingThisMonth,
        readyState?.daysLeftInMonth
    ) {
        val ready = readyState ?: return@LaunchedEffect
        SafeToSpendWidgetStore.update(
            context = context,
            safeToSpendToday = ready.safeToSpendToday,
            remainingThisMonth = ready.remainingThisMonth,
            daysLeftInMonth = ready.daysLeftInMonth
        )
    }

    LaunchedEffect(
        readyState?.profile?.gentleRemindersEnabled,
        readyState?.activeCoolingItems,
        readyState?.radarSummary,
        readyState?.savingsGoals
    ) {
        val ready = readyState ?: return@LaunchedEffect
        GentleReminderManager.syncReminders(
            context = context,
            enabled = ready.profile.gentleRemindersEnabled,
            activeCoolingItems = ready.activeCoolingItems,
            radarSummary = ready.radarSummary,
            savingsGoals = ready.savingsGoals
        )
    }

    LaunchedEffect(
        readyState?.profile?.gentleRemindersEnabled,
        readyState?.budgetLimitCues
    ) {
        val ready = readyState ?: return@LaunchedEffect
        GentleReminderManager.notifyApproachingBudgetLimits(
            context = context,
            enabled = ready.profile.gentleRemindersEnabled,
            cues = ready.budgetLimitCues
        )
    }

    KindBudgetTheme(
        darkTheme = isDarkTheme,
        lowStimMode = lowStimMode,
        calmPalette = calmPalette,
        dyslexiaSpacing = dyslexiaSpacing,
        textScale = textScale,
        hapticsEnabled = hapticsEnabled
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val current = uiState) {
                is KindBudgetUiState.Loading -> {
                    var isSlowSync by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) {
                        delay(7_000L)
                        isSlowSync = true
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (isSlowSync) {
                                    "Firebase is taking longer than usual to respond..."
                                } else {
                                    "Opening your calm budget space..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (isSlowSync) {
                                Spacer(modifier = Modifier.height(18.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = {
                                            isSlowSync = false
                                            viewModel.retrySync()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Retry Sync", maxLines = 1, softWrap = false)
                                    }
                                    OutlinedButton(
                                        onClick = { signOutFromGoogle(credentialManager, scope) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Sign Out", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }

                is KindBudgetUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "We hit a brief sync pause",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = current.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { viewModel.retrySync() },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("error_retry_sync_button")
                                ) {
                                    Text("Retry Sync", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { signOutFromGoogle(credentialManager, scope) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Sign Out", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                is KindBudgetUiState.Ready -> {
                    if (!current.profile.onboardingCompleted && !localOnboardingDismissed) {
                        CalmOnboardingWizard(
                            profile = current.profile,
                            onPreviewPalette = { previewPalette = it },
                            onPreviewDyslexia = { previewDyslexia = it },
                            onPreviewLowStim = { previewLowStim = it },
                            onSkip = {
                                localOnboardingDismissed = true
                                previewPalette = null
                                previewDyslexia = null
                                previewLowStim = null
                                viewModel.skipOnboardingWizard()
                            },
                            onComplete = { palette, dyslexia, lowStim, income, cadence, hours, seedBuckets, jarName, jarTarget ->
                                localOnboardingDismissed = true
                                previewPalette = null
                                previewDyslexia = null
                                previewLowStim = null
                                viewModel.completeOnboardingWizard(
                                    palette = palette,
                                    dyslexiaSpacing = dyslexia,
                                    lowStimMode = lowStim,
                                    monthlyIncome = income,
                                    paydayCadence = cadence,
                                    defaultCoolingHours = hours,
                                    loadStarterBuckets = seedBuckets,
                                    starterJarName = jarName,
                                    starterJarTarget = jarTarget
                                )
                            }
                        )
                    } else if (showRewardsVault) {
                        RewardsVaultScreen(
                            state = current,
                            onBack = { showRewardsVault = false },
                            onUnlockOrEquipAnimation = { viewModel.unlockOrEquipAnimation(it) },
                            onPreviewAnimation = { viewModel.previewAnimation(it) },
                            onToggleLowStimMode = { viewModel.toggleLowStimMode(it) },
                            onToggleFocusMode = { viewModel.toggleFocusMode(it) },
                            onSelectCalmPalette = { viewModel.updateCalmPalette(it) },
                            onSelectThemeMode = { viewModel.updateThemeMode(it) },
                            onUpdateTaxSettings = { enabled, pct -> viewModel.updateTaxSettings(enabled, pct) },
                            onToggleDyslexiaSpacing = { viewModel.updateDyslexiaSpacing(it) },
                            onSelectTextScaleLevel = { viewModel.updateTextScaleLevel(it) },
                            onToggleHaptics = { viewModel.updateHapticsEnabled(it) },
                            onUpdateOverviewVisibility = { logging, impulse, snapshot, recent, savingsCard, streakCal ->
                                viewModel.updateOverviewVisibility(
                                    showLoggingStrip = logging,
                                    showImpulseCard = impulse,
                                    showSnapshotTrio = snapshot,
                                    showRecentMoments = recent,
                                    showSavingsReminderCard = savingsCard,
                                    showStreakCalendar = streakCal
                                )
                            },
                            onToggleReserveBills = { viewModel.updateReserveBillsInSafeToSpend(it) },
                            onUpdateMonthlyIncome = { viewModel.updateMonthlyIncome(it) },
                            onUpdateDefaultCoolingHours = { viewModel.updateDefaultCoolingHours(it) },
                            onToggleGentleReminders = { viewModel.updateGentleRemindersEnabled(it) },
                            onSendTestReminder = {
                                val sent = GentleReminderManager.sendTestGentleNudge(context)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (sent) {
                                            "Sent a gentle test nudge — check your notification shade."
                                        } else {
                                            "Notifications are paused in Android settings."
                                        }
                                    )
                                }
                            },
                            onPinHomeWidget = {
                                val pinned = SafeToSpendWidgetStore.requestPinWidget(context)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (pinned) {
                                            "Follow the launcher prompt to place your Safe-to-Spend widget."
                                        } else {
                                            "Long-press your home screen and add the KindBudget Safe-to-Spend widget."
                                        }
                                    )
                                }
                            },
                            onOpenFreshStartPayday = {
                                freshStartInitialTab = 0
                                showFreshStartSheet = true
                            },
                            onReopenSetupWizard = {
                                showRewardsVault = false
                                localOnboardingDismissed = false
                                viewModel.reopenOnboardingWizard()
                            },
                            localAiStatus = localAiStatus,
                            preferOnDeviceAi = preferOnDeviceAi,
                            onTogglePreferOnDeviceAi = { viewModel.togglePreferOnDeviceAi(it) },
                            onDownloadLocalAi = { viewModel.downloadLocalAiModel() },
                            onSignOut = {
                                showRewardsVault = false
                                signOutFromGoogle(credentialManager, scope)
                            }
                        )
                    } else if (showImpulseShield) {
                        ImpulseShieldScreen(
                            state = current,
                            kindMirrorMap = kindMirrorMap,
                            onRequestKindMirror = { viewModel.requestKindMirror(it) },
                            onOpenPauseSheet = { showImpulsePauseSheet = true },
                            onResistItem = { item, goal ->
                                viewModel.resistImpulsePurchase(item, goal)
                            },
                            onBuyItem = { viewModel.proceedToBuyImpulse(it) },
                            onExtendTimer = { item, hrs ->
                                viewModel.extendImpulseTimer(item, hrs)
                            },
                            onDeleteItem = { viewModel.deleteImpulseItem(it) },
                            onBack = { showImpulseShield = false }
                        )
                    } else if (showTaxRadar) {
                        AdhdTaxRadarScreen(
                            summary = current.radarSummary,
                            onAddReminder = { name, amt, dueDay, isTrial, trialEnd ->
                                viewModel.addSubscriptionReminder(name, amt, dueDay, isTrial, trialEnd)
                            },
                            onMarkHandled = { rem, logAsExpense ->
                                viewModel.markReminderHandled(rem, handled = true, logAsExpense = logAsExpense)
                            },
                            onDeleteReminder = { viewModel.deleteSubscriptionReminder(it) },
                            onOpenDebtTab = {
                                showTaxRadar = false
                                activeTab = MainTab.SAVINGS
                            },
                            onBack = { showTaxRadar = false }
                        )
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 600.dp

                            Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                contentWindowInsets = WindowInsets.safeDrawing,
                                floatingActionButton = {
                                    if (activeTab == MainTab.EXPENSES) {
                                        ExtendedFloatingActionButton(
                                            onClick = {
                                                autoLaunchVoiceDump = true
                                                showVoiceDumpSheet = true
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Mic,
                                                    contentDescription = null
                                                )
                                            },
                                            text = {
                                                Text(
                                                    text = "VoiceDump",
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.testTag("main_voice_dump_fab")
                                        )
                                    }
                                },
                                bottomBar = {
                                    if (!useRail) {
                                        Column {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                            )
                                            NavigationBar(
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                tonalElevation = 0.dp,
                                                windowInsets = WindowInsets.navigationBars
                                            ) {
                                                MainTab.entries.forEach { tab ->
                                                    val selected = tab == activeTab
                                                    NavigationBarItem(
                                                        selected = selected,
                                                        onClick = { activeTab = tab },
                                                        icon = {
                                                            Icon(
                                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = tab.label
                                                            )
                                                        },
                                                        label = {
                                                            Text(
                                                                text = tab.label,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        },
                                                        colors = NavigationBarItemDefaults.colors(
                                                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                        ),
                                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                        .consumeWindowInsets(innerPadding)
                                ) {
                                    if (useRail) {
                                        NavigationRail(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .statusBarsPadding()
                                                .windowInsetsPadding(WindowInsets.navigationBars)
                                        ) {
                                            Spacer(modifier = Modifier.height(16.dp))
                                            MainTab.entries.forEach { tab ->
                                                val selected = tab == activeTab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { activeTab = tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = tab.label
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = tab.label,
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    colors = NavigationRailItemDefaults.colors(
                                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        Crossfade(
                                            targetState = activeTab,
                                            animationSpec = tween(durationMillis = if (lowStimMode) 0 else 180),
                                            label = "mainTabCrossfade"
                                        ) { tab ->
                                            when (tab) {
                                                MainTab.OVERVIEW -> TodayHomeScreen(
                                                    state = current,
                                                    onToggleFocusMode = { viewModel.toggleFocusMode(it) },
                                                    onOpenDailyCheckIn = { showDailyCheckInSheet = true },
                                                    onLogNoSpendWin = { viewModel.completeDailyCheckIn(noSpendDay = true) },
                                                    onLogFavoriteSpend = { viewModel.logFavoriteSpend(it) },
                                                    onOpenQuickLog = { amt ->
                                                        prefillSpendAmount = amt
                                                        showSpendLogSheet = true
                                                    },
                                                    onOpenVoiceDump = { autoMic ->
                                                        autoLaunchVoiceDump = autoMic
                                                        showVoiceDumpSheet = true
                                                    },
                                                    onOpenSmartDrop = { showSmartDropSheet = true },
                                                    onOpenAffordabilityCheck = { showAffordabilitySheet = true },
                                                    onOpenTaxRadar = { showTaxRadar = true },
                                                    onOpenFreshStart = {
                                                        freshStartInitialTab = 0
                                                        showFreshStartSheet = true
                                                    },
                                                    onOpenImpulsePause = { showImpulsePauseSheet = true },
                                                    onOpenRewardsVault = { showRewardsVault = true },
                                                    onQuickBoostSavings = { goal, amt ->
                                                        viewModel.contributeToSavings(goal, amt)
                                                    },
                                                    onNavigateToSpend = { activeTab = MainTab.EXPENSES },
                                                    onNavigateToGoals = { activeTab = MainTab.SAVINGS },
                                                    onNavigateToShield = { showImpulseShield = true },
                                                    undoStack = undoStack,
                                                    redoStack = redoStack,
                                                    isApplyingUndoRedo = isApplyingUndoRedo,
                                                    onUndo = { viewModel.undoLastAction() },
                                                    onRedo = { viewModel.redoLastAction() },
                                                    onOpenActionHistory = { showActionHistorySheet = true }
                                                )

                                                MainTab.EXPENSES -> SpendBudgetScreen(
                                                    state = current,
                                                    onLoadStarterBuckets = { viewModel.loadStarterBuckets() },
                                                    onAddBucket = { name, icon, color, limit ->
                                                        viewModel.addBudgetBucket(name, icon, color, limit)
                                                    },
                                                    onUpdateBucketLimit = { id, limit ->
                                                        viewModel.updateBudgetLimit(id, limit)
                                                    },
                                                    onTransferBetweenBuckets = { from, to, amt ->
                                                        viewModel.transferBudgetBetweenBuckets(from, to, amt)
                                                    },
                                                    onDeleteBucket = { viewModel.deleteBudgetBucket(it) },
                                                    onOpenLogSpend = {
                                                        prefillSpendAmount = null
                                                        showSpendLogSheet = true
                                                    },
                                                    onOpenVoiceDump = { autoMic ->
                                                        autoLaunchVoiceDump = autoMic
                                                        showVoiceDumpSheet = true
                                                    },
                                                    onOpenSmartDrop = { showSmartDropSheet = true },
                                                    onOpenCalmSettings = { showRewardsVault = true },
                                                    onUpdateTransaction = { txId, title, amt, catId, catName, mood, note, entryType, isPreTax, isTaxDed, taxCat, occurredAt ->
                                                        viewModel.updateTransaction(
                                                            transactionId = txId,
                                                            title = title,
                                                            amount = amt,
                                                            categoryId = catId,
                                                            categoryName = catName,
                                                            moodTag = mood,
                                                            note = note,
                                                            entryType = entryType,
                                                            isPreTaxIncome = isPreTax,
                                                            isTaxDeductible = isTaxDed,
                                                            taxCategory = taxCat,
                                                            occurredAtMillis = occurredAt
                                                        )
                                                    },
                                                    onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                                    onShowMessage = { msg ->
                                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                                    },
                                                    onSweepToSavings = { goal, amt ->
                                                        viewModel.sweepUnspentRoomToSavings(goal, amt)
                                                    },
                                                    onRolloverToBucket = { bucket, amt ->
                                                        viewModel.rolloverSurplusToBucket(bucket, amt)
                                                    },
                                                    undoStack = undoStack,
                                                    redoStack = redoStack,
                                                    isApplyingUndoRedo = isApplyingUndoRedo,
                                                    onUndo = { viewModel.undoLastAction() },
                                                    onRedo = { viewModel.redoLastAction() },
                                                    onOpenActionHistory = { showActionHistorySheet = true },
                                                    onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                                    onLogRefundForTransaction = { viewModel.logRefundForTransaction(it) },
                                                    onBulkDeleteTransactions = { viewModel.bulkDeleteTransactions(it) },
                                                    onBulkMoveTransactions = { txs, bucket ->
                                                        viewModel.bulkMoveTransactionsToBucket(txs, bucket)
                                                    },
                                                    onBulkToggleTaxDeductible = { txs, isTax, cat ->
                                                        viewModel.bulkToggleTaxDeductible(txs, isTax, cat)
                                                    }
                                                )

                                                MainTab.SAVINGS -> GoalsDebtScreen(
                                                    state = current,
                                                    onAddSavingsGoal = { name, iconKey, target, initial, targetDateMillis ->
                                                        viewModel.addSavingsGoal(name, iconKey, target, initial, targetDateMillis)
                                                    },
                                                    onContributeToSavings = { goal, amt ->
                                                        viewModel.contributeToSavings(goal, amt)
                                                    },
                                                    onCelebrateMilestone = { goal, milestone ->
                                                        viewModel.celebrateSavingsMilestone(goal, milestone)
                                                    },
                                                    onDeleteSavingsGoal = { viewModel.deleteSavingsGoal(it) },
                                                    onOpenCalmSettings = { showRewardsVault = true },
                                                    onSelectDebtStrategy = { viewModel.setDebtStrategy(it) },
                                                    onAddDebt = { name, orig, curr, apr, minPay, due ->
                                                        viewModel.addDebt(name, orig, curr, apr, minPay, due)
                                                    },
                                                    onLogDebtPayment = { debt, amt ->
                                                        viewModel.logDebtPayment(debt, amt)
                                                    },
                                                    onDeleteDebt = { viewModel.deleteDebt(it) },
                                                    undoStack = undoStack,
                                                    redoStack = redoStack,
                                                    isApplyingUndoRedo = isApplyingUndoRedo,
                                                    onUndo = { viewModel.undoLastAction() },
                                                    onRedo = { viewModel.redoLastAction() },
                                                    onOpenActionHistory = { showActionHistorySheet = true }
                                                )

                                                MainTab.INSIGHTS -> SpendingSummaryScreen(
                                                    state = current,
                                                    weeklyStoryState = weeklyStoryState,
                                                    onGenerateWeeklyStory = { viewModel.generateWeeklyMoneyStory() },
                                                    onBack = { activeTab = MainTab.OVERVIEW },
                                                    onOpenQuickLog = {
                                                        prefillSpendAmount = null
                                                        showSpendLogSheet = true
                                                    },
                                                    onShowMessage = { msg ->
                                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                                    },
                                                    showBackButton = false
                                                )

                                                MainTab.COACH -> {
                                                    BackHandler { activeTab = MainTab.OVERVIEW }
                                                    val screenGlanceActive by ScreenGlanceStateHolder.isSessionActive.collectAsStateWithLifecycle()
                                                    val screenGlanceCapturing by ScreenGlanceStateHolder.isCapturing.collectAsStateWithLifecycle()
                                                    val screenGlanceSnapshot by ScreenGlanceStateHolder.latestSnapshot.collectAsStateWithLifecycle()
                                                    val screenGlanceNotice by ScreenGlanceStateHolder.statusNotice.collectAsStateWithLifecycle()
                                                    CalmCoachChatScreen(
                                                        state = current,
                                                        messages = coachMessages,
                                                        isResponding = isCoachResponding,
                                                        localAiStatus = localAiStatus,
                                                        preferOnDeviceAi = preferOnDeviceAi,
                                                        lastInferenceSource = lastCoachInferenceSource,
                                                        screenGlanceActive = screenGlanceActive,
                                                        screenGlanceCapturing = screenGlanceCapturing,
                                                        screenGlanceSnapshot = screenGlanceSnapshot,
                                                        screenGlanceNotice = screenGlanceNotice,
                                                        onSendMessage = { text, uris, snap ->
                                                            viewModel.sendCoachMessage(
                                                                rawMessage = text,
                                                                attachmentUris = uris,
                                                                context = context,
                                                                screenSnapshot = snap
                                                            )
                                                            if (snap != null) {
                                                                ScreenGlanceStateHolder.clearSnapshot()
                                                            }
                                                        },
                                                        onClearScreenSnapshot = { ScreenGlanceStateHolder.clearSnapshot() },
                                                        onDismissScreenNotice = { ScreenGlanceStateHolder.setStatusNotice(null) },
                                                        onExecuteAction = { viewModel.executeCoachAction(it) },
                                                        onRetryMessage = { id, prompt ->
                                                            viewModel.retryCoachMessage(id, prompt)
                                                        },
                                                        onStopResponse = { viewModel.stopCoachResponse() },
                                                        onClearChat = { viewModel.clearCoachChat() }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showSpendLogSheet) {
                        val spentByBucketId = remember(current.budgets, current.thisMonthTransactions) {
                            current.budgets.associate { it.id to current.spentForCategory(it) }
                        }
                        QuickSpendLogSheet(
                            budgets = current.budgets,
                            prefillAmount = prefillSpendAmount,
                            onDismiss = { showSpendLogSheet = false },
                            onSave = { title, amount, catId, catName, mood, note, entryType, isPreTax, isTaxDed, taxCat, occurredAt ->
                                viewModel.logTransaction(
                                    title = title,
                                    amount = amount,
                                    categoryId = catId,
                                    categoryName = catName,
                                    moodTag = mood,
                                    note = note,
                                    entryType = entryType,
                                    isPreTaxIncome = isPreTax,
                                    isTaxDeductible = isTaxDed,
                                    taxCategory = taxCat,
                                    occurredAtMillis = occurredAt
                                )
                                showSpendLogSheet = false
                            },
                            spentByBucketId = spentByBucketId,
                            taxAwareEnabled = current.profile.taxAwareEnabled,
                            taxSetAsidePercent = current.profile.taxSetAsidePercent
                        )
                    }

                    if (showVoiceDumpSheet) {
                        VoiceBrainDumpSheet(
                            budgets = current.budgets,
                            brainDumpState = brainDumpState,
                            onParse = { text, alternatives -> viewModel.parseBrainDump(text, alternatives) },
                            onCancelParse = { viewModel.cancelBrainDump() },
                            onConfirmDrafts = { viewModel.logBrainDumpDrafts(it) },
                            onReset = { viewModel.resetBrainDump() },
                            onDismiss = {
                                showVoiceDumpSheet = false
                                autoLaunchVoiceDump = false
                            },
                            autoLaunchVoice = autoLaunchVoiceDump
                        )
                    }

                    if (showAffordabilitySheet) {
                        AffordabilityPreviewSheet(
                            state = current,
                            onDismiss = { showAffordabilitySheet = false },
                            onLogPurchase = { title, amt, catId, catName, isTaxDed, taxCat ->
                                viewModel.logTransaction(
                                    title = title,
                                    amount = amt,
                                    categoryId = catId,
                                    categoryName = catName,
                                    moodTag = MoodTag.PLANNED,
                                    note = "Checked with Can I Afford?",
                                    entryType = TransactionEntryType.EXPENSE,
                                    isTaxDeductible = isTaxDed,
                                    taxCategory = taxCat
                                )
                                showAffordabilitySheet = false
                            },
                            onPauseInShield = { itemName, price, catName ->
                                viewModel.startImpulsePause(
                                    itemName = itemName,
                                    estimatedPrice = price,
                                    categoryName = catName,
                                    reasonOne = "Checking if I still want this tomorrow",
                                    reasonTwo = "Protecting my Safe-to-Spend cushion",
                                    reasonThree = "Zero-guilt pause",
                                    coolingHours = current.profile.defaultCoolingHours
                                )
                                showAffordabilitySheet = false
                            },
                            onSkipAndSave = { goal, amt ->
                                viewModel.contributeToSavings(goal, amt)
                                showAffordabilitySheet = false
                            }
                        )
                    }

                    if (showSmartDropSheet) {
                        SmartDropSheet(
                            budgets = current.budgets,
                            smartDropState = smartDropState,
                            autoApplyEnabled = smartDropAutoApply,
                            smartDropHistory = smartDropHistory,
                            undoingBatchId = undoingBatchId,
                            onUndoBatch = { batch -> viewModel.undoSmartDropBatch(batch) },
                            onToggleAutoApply = { viewModel.toggleSmartDropAutoApply(it) },
                            onDropUris = { uris -> viewModel.analyzeSmartDropUris(context, uris) },
                            onDropBitmap = { bmp -> viewModel.analyzeSmartDropBitmap(bmp) },
                            onDropText = { raw -> viewModel.analyzeSmartDropText(raw) },
                            onUpdatePlan = { transform -> viewModel.updateSmartDropPlan(transform) },
                            onApplyPlan = { plan -> viewModel.applySmartDropPlan(plan) },
                            onCancel = { viewModel.cancelSmartDrop() },
                            onReset = { viewModel.resetSmartDrop() },
                            onNavigateToExpenses = { activeTab = MainTab.EXPENSES },
                            onNavigateToRadar = { showTaxRadar = true },
                            onNavigateToSavings = { activeTab = MainTab.SAVINGS },
                            onDismiss = { showSmartDropSheet = false }
                        )
                    }

                    if (showImpulsePauseSheet) {
                        ImpulsePauseSheet(
                            defaultCoolingHours = current.profile.defaultCoolingHours,
                            budgets = current.budgets,
                            onDismiss = { showImpulsePauseSheet = false },
                            onActivatePause = { name, price, cat, r1, r2, r3, hrs ->
                                viewModel.startImpulsePause(name, price, cat, r1, r2, r3, hrs)
                                showImpulsePauseSheet = false
                            }
                        )
                    }

                    if (showFreshStartSheet) {
                        FreshStartPaydaySheet(
                            currentMonthlyIncome = current.profile.monthlyIncome,
                            currentCadence = current.profile.currentPaydayCadence(),
                            initialModeIndex = freshStartInitialTab,
                            onFreshStart = { newBaseline ->
                                viewModel.triggerFreshStartReset(newBaseline)
                                showFreshStartSheet = false
                            },
                            onPaydayCheckIn = { amount, cadence, resetFromToday ->
                                viewModel.logPaydayCheckIn(amount, cadence, resetFromToday)
                                showFreshStartSheet = false
                            },
                            onDismiss = { showFreshStartSheet = false }
                        )
                    }

                    if (showDailyCheckInSheet) {
                        DailyCheckInRitualSheet(
                            state = current,
                            onDismiss = { showDailyCheckInSheet = false },
                            onLogFavoriteSpend = { viewModel.logFavoriteSpend(it) },
                            onOpenVoiceDump = {
                                autoLaunchVoiceDump = true
                                showVoiceDumpSheet = true
                            },
                            onMarkBillHandled = { rem, logExpense ->
                                viewModel.markReminderHandled(rem, handled = true, logAsExpense = logExpense)
                            },
                            onOpenBucketsTab = { activeTab = MainTab.EXPENSES },
                            onOpenPaydayRitual = {
                                freshStartInitialTab = 1
                                showFreshStartSheet = true
                            },
                            onBoostSavings = { goal, amt ->
                                viewModel.contributeToSavings(goal, amt)
                            },
                            onCompleteCheckIn = { noSpend ->
                                viewModel.completeDailyCheckIn(noSpendDay = noSpend)
                            }
                        )
                    }

                    if (showActionHistorySheet) {
                        ActionHistorySheet(
                            undoStack = undoStack,
                            redoStack = redoStack,
                            isApplying = isApplyingUndoRedo,
                            onUndo = { viewModel.undoLastAction() },
                            onRedo = { viewModel.redoLastAction() },
                            onClearHistory = { viewModel.clearUndoHistory() },
                            onDismiss = { showActionHistorySheet = false }
                        )
                    }
                }
            }

            // Global snackbar visible across Onboarding, Calm Settings, Impulse Shield, Radar & Main Tabs
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )

            // Full-screen non-blocking ADHD dopamine celebration overlay
            DopamineRewardOverlay(
                celebration = celebration,
                lowStimMode = lowStimMode,
                onDismiss = { viewModel.dismissCelebration() }
            )
        }
    }
}
