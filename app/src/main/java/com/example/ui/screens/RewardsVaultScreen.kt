package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.LocalAiStatus
import com.example.data.CalmPalette
import com.example.data.RewardAnimation
import com.example.data.ThemeMode
import com.example.ui.KindBudgetUiState
import com.example.ui.components.CalmProgressBar
import com.example.ui.theme.LocalKindBudgetColors
import com.example.ui.theme.MistDeep
import com.example.ui.theme.MistSoft
import com.example.ui.theme.SageDeep
import com.example.ui.theme.SageSoft
import com.example.ui.theme.SandDeep
import com.example.ui.theme.SandSoft
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RewardsVaultScreen(
    state: KindBudgetUiState.Ready,
    onBack: () -> Unit,
    onUnlockOrEquipAnimation: (RewardAnimation) -> Unit,
    onPreviewAnimation: (RewardAnimation) -> Unit,
    onToggleLowStimMode: (Boolean) -> Unit,
    onToggleFocusMode: (Boolean) -> Unit,
    onSelectCalmPalette: (CalmPalette) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onUpdateTaxSettings: (enabled: Boolean, setAsidePercent: Double) -> Unit,
    onToggleDyslexiaSpacing: (Boolean) -> Unit,
    onSelectTextScaleLevel: (Long) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onUpdateOverviewVisibility: (
        showLoggingStrip: Boolean?,
        showImpulseCard: Boolean?,
        showSnapshotTrio: Boolean?,
        showRecentMoments: Boolean?,
        showSavingsReminderCard: Boolean?,
        showStreakCalendar: Boolean?
    ) -> Unit,
    onToggleReserveBills: (Boolean) -> Unit,
    onUpdateMonthlyIncome: (Double) -> Unit,
    onUpdateDefaultCoolingHours: (Long) -> Unit,
    onToggleGentleReminders: (Boolean) -> Unit,
    onSendTestReminder: () -> Unit,
    onPinHomeWidget: () -> Unit,
    onOpenFreshStartPayday: () -> Unit,
    onReopenSetupWizard: () -> Unit,
    localAiStatus: LocalAiStatus,
    preferOnDeviceAi: Boolean,
    onTogglePreferOnDeviceAi: (Boolean) -> Unit,
    onDownloadLocalAi: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extended = LocalKindBudgetColors.current
    val profile = state.profile
    var incomeInput by remember(profile.monthlyIncome) {
        mutableStateOf(profile.monthlyIncome.toInt().toString())
    }
    var taxPercentSlider by remember(profile.taxSetAsidePercent) {
        mutableFloatStateOf(profile.taxSetAsidePercent.toFloat().coerceIn(5f, 50f))
    }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    // Collapsible accordion state — keeps Settings calm & scannable for ADHD brains
    var expandedSection by remember { mutableStateOf("appearance") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onToggleGentleReminders(true)
        } else {
            permissionDeniedNote = true
            onToggleGentleReminders(false)
        }
    }

    val nextThreshold = profile.nextLevelThreshold().coerceAtLeast(1L)
    val levelProgress = (profile.totalTokensEarned.toFloat() / nextThreshold.toFloat()).coerceIn(0f, 1f)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Calm Settings & Vault") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("rewards_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Spark Token Balance Hero
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = extended.sparkGoldContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(extended.sparkGold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = extended.sparkGold,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${profile.sparkTokens} Spark Tokens",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = extended.onSparkGoldContainer
                                    )
                                    Text(
                                        text = "${profile.levelTitle()} • ${profile.totalTokensEarned} lifetime earned",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.onSparkGoldContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            CalmProgressBar(
                                progress = levelProgress,
                                fillColor = extended.sparkGold,
                                trackColor = extended.onSparkGoldContainer.copy(alpha = 0.14f),
                                height = 8.dp
                            )
                        }
                    }
                }

                // 1. Appearance, Dark Mode & Sensory Comfort
                item {
                    CollapsibleSettingsSection(
                        title = "Appearance & Sensory",
                        subtitle = "${profile.currentThemeMode().label} theme • ${profile.currentPalette().label}",
                        icon = Icons.Rounded.Palette,
                        expanded = expandedSection == "appearance",
                        onToggle = {
                            expandedSection = if (expandedSection == "appearance") "" else "appearance"
                        },
                        testTag = "settings_section_appearance"
                    ) {
                        // Dark / Light / Auto Theme Mode Selector
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Theme Mode",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                ThemeMode.entries.forEachIndexed { idx, mode ->
                                    SegmentedButton(
                                        selected = profile.currentThemeMode() == mode,
                                        onClick = { onSelectThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                        modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                                    ) {
                                        Text(mode.label, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }

                        // Calm Color Palette
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Calm Color Palette",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CalmPalette.entries.forEach { palette ->
                                    val selected = profile.currentPalette() == palette
                                    val (dot, bg) = when (palette) {
                                        CalmPalette.SAGE -> SageDeep to SageSoft
                                        CalmPalette.SAND -> SandDeep to SandSoft
                                        CalmPalette.MIST -> MistDeep to MistSoft
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 56.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onSelectCalmPalette(palette) }
                                            .testTag("settings_palette_${palette.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(bg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(dot)
                                                )
                                            }
                                            Text(
                                                text = palette.label.substringAfter(" "),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        SettingsSwitchRow(
                            title = "Dyslexia-Friendly Spacing",
                            subtitle = "Adds gentle letter & line breathing room with Lexend.",
                            checked = profile.dyslexiaSpacing,
                            onCheckedChange = onToggleDyslexiaSpacing
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Reading Text Size",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(0L to "Normal", 1L to "Comfy", 2L to "Large").forEach { (lvl, label) ->
                                    FilterChip(
                                        selected = profile.textScaleLevel == lvl,
                                        onClick = { onSelectTextScaleLevel(lvl) },
                                        label = { Text(label, maxLines = 1, softWrap = false) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        SettingsSwitchRow(
                            title = "Gentle Tactile Haptics",
                            subtitle = "Soft vibration tap on rewards, logs & milestones.",
                            checked = profile.hapticsEnabled,
                            onCheckedChange = onToggleHaptics
                        )

                        SettingsSwitchRow(
                            title = "Low-Stimulation Mode",
                            subtitle = "Softens contrast and replaces burst animations with calm badges.",
                            checked = profile.lowStimMode,
                            onCheckedChange = onToggleLowStimMode
                        )
                    }
                }

                // 2. Tax-Aware Budgeting
                item {
                    val taxSummary = if (profile.taxAwareEnabled) {
                        "Active • ${profile.taxSetAsidePercent.toInt()}% tax set-aside"
                    } else {
                        "Off • Tag write-offs & reserve freelance taxes"
                    }
                    CollapsibleSettingsSection(
                        title = "Tax-Aware Budgeting",
                        subtitle = taxSummary,
                        icon = Icons.Rounded.AccountBalance,
                        expanded = expandedSection == "tax",
                        onToggle = {
                            expandedSection = if (expandedSection == "tax") "" else "tax"
                        },
                        testTag = "settings_section_tax"
                    ) {
                        SettingsSwitchRow(
                            title = "Enable Tax-Aware Mode",
                            subtitle = "Tag tax-deductible write-offs, auto-reserve a tax cushion on pre-tax/1099 income, and unlock YTD Tax Summary & CSV export.",
                            checked = profile.taxAwareEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateTaxSettings(enabled, taxPercentSlider.roundToInt().toDouble())
                            }
                        )

                        if (profile.taxAwareEnabled) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tax Set-Aside Rate",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${taxPercentSlider.roundToInt()}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(15, 20, 25, 30, 35).forEach { pct ->
                                        FilterChip(
                                            selected = taxPercentSlider.roundToInt() == pct,
                                            onClick = {
                                                taxPercentSlider = pct.toFloat()
                                                onUpdateTaxSettings(true, pct.toDouble())
                                            },
                                            label = { Text("$pct%", maxLines = 1, softWrap = false) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                Slider(
                                    value = taxPercentSlider,
                                    onValueChange = { taxPercentSlider = it },
                                    onValueChangeFinished = {
                                        onUpdateTaxSettings(true, taxPercentSlider.roundToInt().toDouble())
                                    },
                                    valueRange = 5f..45f,
                                    steps = 7
                                )
                                Text(
                                    text = "Whenever you log pre-tax income, ${taxPercentSlider.roundToInt()}% is automatically held out of Safe-to-Spend so tax time feels calm.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 3. Overview Cards & Focus View
                item {
                    val activeCards = listOf(
                        profile.showLoggingStrip,
                        profile.showImpulseCard,
                        profile.showSavingsReminderCard,
                        profile.showStreakCalendar,
                        profile.showSnapshotTrio,
                        profile.showRecentMoments
                    ).count { it }
                    CollapsibleSettingsSection(
                        title = "Overview Cards & Focus",
                        subtitle = if (profile.focusMode) "One-Number Focus On" else "$activeCards of 6 cards visible",
                        icon = Icons.Rounded.ViewAgenda,
                        expanded = expandedSection == "overview",
                        onToggle = {
                            expandedSection = if (expandedSection == "overview") "" else "overview"
                        },
                        testTag = "settings_section_overview"
                    ) {
                        SettingsSwitchRow(
                            title = "One-Number Focus View",
                            subtitle = "Hides secondary cards on Overview so you only see Safe-to-Spend Today.",
                            checked = profile.focusMode,
                            onCheckedChange = onToggleFocusMode
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        SettingsSwitchRow(
                            title = "Quick Capture Strip",
                            subtitle = "Smart Drop, Can I Afford?, 1-tap favorites & quick amounts.",
                            checked = profile.showLoggingStrip,
                            onCheckedChange = { onUpdateOverviewVisibility(it, null, null, null, null, null) }
                        )
                        SettingsSwitchRow(
                            title = "Impulse Shield Card",
                            subtitle = "Live cooling timer & sanctuary link on Overview.",
                            checked = profile.showImpulseCard,
                            onCheckedChange = { onUpdateOverviewVisibility(null, it, null, null, null, null) }
                        )
                        SettingsSwitchRow(
                            title = "Visual Savings Reminder",
                            subtitle = "Keeps your closest savings milestone visible with a 1-tap boost.",
                            checked = profile.showSavingsReminderCard,
                            onCheckedChange = { onUpdateOverviewVisibility(null, null, null, null, it, null) }
                        )
                        SettingsSwitchRow(
                            title = "Weekly Check-In Rhythm",
                            subtitle = "Shame-free 7-day consistency calendar & 60s check-in.",
                            checked = profile.showStreakCalendar,
                            onCheckedChange = { onUpdateOverviewVisibility(null, null, null, null, null, it) }
                        )
                        SettingsSwitchRow(
                            title = "Calm Snapshot Bar",
                            subtitle = "Monthly Spent, Saved & Debt quick summary.",
                            checked = profile.showSnapshotTrio,
                            onCheckedChange = { onUpdateOverviewVisibility(null, null, it, null, null, null) }
                        )
                        SettingsSwitchRow(
                            title = "Recent Moments",
                            subtitle = "Latest logged transactions preview on Overview.",
                            checked = profile.showRecentMoments,
                            onCheckedChange = { onUpdateOverviewVisibility(null, null, null, it, null, null) }
                        )
                    }
                }

                // 4. Budget Baseline, Nudges & Home Widget
                item {
                    val nudgeLabel = if (profile.gentleRemindersEnabled) "Nudges on" else "Nudges off"
                    CollapsibleSettingsSection(
                        title = "Budget, Nudges & Widget",
                        subtitle = "$${profile.monthlyIncome.toInt()}/mo • ${profile.defaultCoolingHours}h pause • $nudgeLabel",
                        icon = Icons.Rounded.Tune,
                        expanded = expandedSection == "budget",
                        onToggle = {
                            expandedSection = if (expandedSection == "budget") "" else "budget"
                        },
                        testTag = "settings_section_budget"
                    ) {
                        SettingsSwitchRow(
                            title = "Reserve Upcoming Radar Bills",
                            subtitle = "Holds unhandled monthly bills out of Safe-to-Spend so renewals never surprise you.",
                            checked = profile.reserveBillsInSafeToSpend,
                            onCheckedChange = onToggleReserveBills
                        )

                        SettingsSwitchRow(
                            title = "Gentle Opt-In Nudges",
                            subtitle = "Quiet notifications near 75%/95% bucket caps, finished pause timers & upcoming bills.",
                            checked = profile.gentleRemindersEnabled,
                            onCheckedChange = { wantEnabled ->
                                if (!wantEnabled) {
                                    permissionDeniedNote = false
                                    onToggleGentleReminders(false)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        permissionDeniedNote = false
                                        onToggleGentleReminders(true)
                                    } else {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    permissionDeniedNote = false
                                    onToggleGentleReminders(true)
                                }
                            }
                        )
                        if (permissionDeniedNote) {
                            Text(
                                text = "Notifications are off in Android settings. Enable them anytime for gentle nudges.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.gentleAlert
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onPinHomeWidget,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pin_home_widget_button")
                            ) {
                                Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Widget", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onSendTestReminder,
                                enabled = profile.gentleRemindersEnabled,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("send_test_nudge_button")
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Test Nudge", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Default Impulse Shield Timer",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(12L, 24L, 48L, 72L).forEach { hrs ->
                                    FilterChip(
                                        selected = profile.defaultCoolingHours == hrs,
                                        onClick = { onUpdateDefaultCoolingHours(hrs) },
                                        label = { Text("${hrs}h", maxLines = 1, softWrap = false) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Monthly Baseline Budget ($)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = incomeInput,
                                    onValueChange = { incomeInput = it },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        incomeInput.toDoubleOrNull()?.let {
                                            if (it >= 0.0) onUpdateMonthlyIncome(it)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Text("Save")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onOpenFreshStartPayday,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Fresh Start", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onReopenSetupWizard,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Setup Wizard", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // 5. Local On-Device AI
                item {
                    val aiSummary = when (localAiStatus) {
                        LocalAiStatus.Ready -> if (preferOnDeviceAi) "On-device AI active" else "Cloud AI preferred"
                        LocalAiStatus.Downloadable -> "Local AI ready to download"
                        is LocalAiStatus.Downloading -> "Downloading local AI..."
                        LocalAiStatus.Checking -> "Checking device support..."
                        LocalAiStatus.Unavailable -> "Cloud AI active • OCR stays local"
                    }
                    CollapsibleSettingsSection(
                        title = "Local On-Device AI",
                        subtitle = aiSummary,
                        icon = Icons.Rounded.Memory,
                        expanded = expandedSection == "ai",
                        onToggle = {
                            expandedSection = if (expandedSection == "ai") "" else "ai"
                        },
                        testTag = "settings_section_ai"
                    ) {
                        SettingsSwitchRow(
                            title = "Prefer On-Device AI",
                            subtitle = "Runs Calm Coach & reflections locally on supported phones with automatic cloud backup. OCR & read-aloud always run locally.",
                            checked = preferOnDeviceAi,
                            onCheckedChange = onTogglePreferOnDeviceAi
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = if (localAiStatus is LocalAiStatus.Ready) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    val statusHeadline = when (localAiStatus) {
                                        LocalAiStatus.Checking -> "Checking device support..."
                                        LocalAiStatus.Ready -> "On-device AI ready"
                                        LocalAiStatus.Downloadable -> "Local AI ready to download"
                                        is LocalAiStatus.Downloading -> {
                                            val pct = localAiStatus.progressPercent
                                            if (pct != null) "Downloading local AI ($pct%)" else "Downloading local AI..."
                                        }
                                        LocalAiStatus.Unavailable -> "Cloud backup active"
                                    }
                                    val statusBody = when (localAiStatus) {
                                        LocalAiStatus.Checking -> "Looking for on-device AI support on this phone."
                                        LocalAiStatus.Ready -> "Coach and reflections run locally on this device first."
                                        LocalAiStatus.Downloadable -> "Download once for fast, private local replies."
                                        is LocalAiStatus.Downloading -> "Downloading on-device model via Android system services."
                                        LocalAiStatus.Unavailable -> "This phone uses cloud AI for Coach while OCR & voice stay local."
                                    }
                                    Text(
                                        text = statusHeadline,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = statusBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (localAiStatus is LocalAiStatus.Downloadable) {
                                    FilledTonalButton(
                                        onClick = onDownloadLocalAi,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("download_local_ai_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Get", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Celebration Animations Vault
                item {
                    CollapsibleSettingsSection(
                        title = "Celebration Animations",
                        subtitle = "Active: ${profile.currentAnimation().title}",
                        icon = Icons.Rounded.AutoAwesome,
                        expanded = expandedSection == "vault",
                        onToggle = {
                            expandedSection = if (expandedSection == "vault") "" else "vault"
                        },
                        testTag = "settings_section_vault"
                    ) {
                        RewardAnimation.entries.forEach { anim ->
                            val unlocked = profile.unlockedAnimations.contains(anim.name)
                            val equipped = profile.currentAnimation() == anim
                            val canAfford = profile.sparkTokens >= anim.costTokens

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = if (equipped) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = anim.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = anim.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (equipped) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = "Active",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = { onPreviewAnimation(anim) },
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("preview_anim_${anim.name.lowercase()}")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Preview", maxLines = 1, softWrap = false)
                                        }
                                        Button(
                                            onClick = { onUnlockOrEquipAnimation(anim) },
                                            enabled = !equipped && (unlocked || canAfford),
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1.25f)
                                                .heightIn(min = 48.dp)
                                                .testTag("equip_anim_${anim.name.lowercase()}")
                                        ) {
                                            when {
                                                equipped -> {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Equipped", maxLines = 1, softWrap = false)
                                                }
                                                unlocked -> Text("Equip", maxLines = 1, softWrap = false)
                                                else -> {
                                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Unlock (${anim.costTokens})", maxLines = 1, softWrap = false)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sign Out
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleSettingsSection(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag(testTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
