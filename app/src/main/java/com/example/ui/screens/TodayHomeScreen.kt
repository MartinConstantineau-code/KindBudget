package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ImpulseItem
import com.example.data.SavingsGoal
import com.example.data.SpendTransaction
import com.example.data.TransactionEntryType
import com.example.ui.FavoriteSpendTemplate
import com.example.ui.KindBudgetUiState
import com.example.ui.components.CalmProgressBar
import com.example.ui.components.GentleStreakCalendarCard
import com.example.ui.components.OverviewBudgetCuesCard
import com.example.ui.components.OverviewSavingsVisualReminderCard
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatCurrency
import com.example.ui.UndoRecord
import com.example.ui.components.UndoRedoQuickStrip
import com.example.ui.components.formatShortDate
import com.example.ui.theme.LocalKindBudgetColors
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun TodayHomeScreen(
    state: KindBudgetUiState.Ready,
    onToggleFocusMode: (Boolean) -> Unit,
    onOpenDailyCheckIn: () -> Unit,
    onLogNoSpendWin: () -> Unit,
    onLogFavoriteSpend: (FavoriteSpendTemplate) -> Unit,
    onOpenQuickLog: (Double?) -> Unit,
    onOpenVoiceDump: (autoStartMic: Boolean) -> Unit,
    onOpenSmartDrop: () -> Unit,
    onOpenAffordabilityCheck: () -> Unit,
    onOpenTaxRadar: () -> Unit,
    onOpenFreshStart: () -> Unit,
    onOpenImpulsePause: () -> Unit,
    onOpenRewardsVault: () -> Unit,
    onQuickBoostSavings: (SavingsGoal, Double) -> Unit,
    onNavigateToSpend: () -> Unit,
    onNavigateToGoals: () -> Unit,
    onNavigateToShield: () -> Unit,
    undoStack: List<UndoRecord> = emptyList(),
    redoStack: List<UndoRecord> = emptyList(),
    isApplyingUndoRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onOpenActionHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val extended = LocalKindBudgetColors.current
    val focusMode = state.profile.focusMode
    val lowStim = state.profile.lowStimMode
    val ambientTint = MaterialTheme.colorScheme.primaryContainer
    val borderStroke = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.activeCoolingItems.size) {
        if (state.activeCoolingItems.isNotEmpty()) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val firstName = state.profile.displayName.trim().substringBefore(" ").ifEmpty { "Friend" }
    val radar = state.radarSummary

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                if (!lowStim) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ambientTint.copy(alpha = if (extended.isDark) 0.14f else 0.36f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.05f),
                            radius = size.width * 0.78f
                        )
                    )
                }
            }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Calm Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Breathe easy, $firstName",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${state.daysLeftInMonth} days left • ${state.profile.levelTitle()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = extended.sparkGoldContainer,
                        border = BorderStroke(1.dp, extended.sparkGold.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onOpenRewardsVault)
                            .testTag("open_rewards_vault_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Spark Tokens and Rewards",
                                tint = extended.sparkGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${state.profile.sparkTokens}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.onSparkGoldContainer
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenRewardsVault,
                        modifier = Modifier.testTag("open_calm_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Rewards & Calm Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Practical Undo / Redo safety strip (only appears once user performs an action)
            if (undoStack.isNotEmpty() || redoStack.isNotEmpty()) {
                item {
                    UndoRedoQuickStrip(
                        undoStack = undoStack,
                        redoStack = redoStack,
                        isApplying = isApplyingUndoRedo,
                        onUndo = onUndo,
                        onRedo = onRedo,
                        onOpenHistory = onOpenActionHistory
                    )
                }
            }

            // Single-row Calm Bar (3 essential controls — all 3 fit onscreen without clipping)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !state.checkedInToday,
                        onClick = onOpenDailyCheckIn,
                        label = {
                            Text(
                                text = if (state.checkedInToday) "Checked In" else "Check-In",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_daily_checkin_chip")
                    )
                    FilterChip(
                        selected = radar.urgentCount > 0,
                        onClick = onOpenTaxRadar,
                        label = {
                            val radarLabel = when {
                                radar.urgentCount > 0 -> "Radar (${radar.urgentCount})"
                                radar.detectedRecurringCount > 0 -> "Radar (${radar.detectedRecurringCount})"
                                else -> "Radar"
                            }
                            Text(
                                text = radarLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Radar,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = extended.sparkGoldContainer,
                            selectedLabelColor = extended.onSparkGoldContainer,
                            selectedLeadingIconColor = extended.sparkGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_tax_radar_tile")
                    )
                    FilterChip(
                        selected = focusMode,
                        onClick = { onToggleFocusMode(!focusMode) },
                        label = {
                            Text(
                                text = if (focusMode) "Focus On" else "Focus",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CenterFocusStrong,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("toggle_focus_mode_chip")
                    )
                }
            }

            // Zero-Shame Welcome Back / Fresh Start Card (shown only after 3+ day gaps or shifted budget)
            if (state.shouldShowWelcomeBackBanner) {
                item {
                    WelcomeBackFreshStartCard(
                        daysSinceLastLog = state.daysSinceLastLog,
                        budgetShifted = state.remainingThisMonth < 0.0,
                        onFreshStart = onOpenFreshStart,
                        onVoiceCatchUp = { onOpenVoiceDump(true) }
                    )
                }
            }

            // Signature Hero Card: Safe-to-Spend Today + Unified Primary Action Row
            item {
                val spentRatio = if (state.totalMonthlyBudget > 0.0) {
                    (state.totalSpentThisMonth / state.totalMonthlyBudget).toFloat().coerceIn(0f, 1f)
                } else 0f
                val heroGradient = Brush.linearGradient(
                    colors = listOf(extended.heroStart, extended.heroEnd)
                )
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(heroGradient)
                            .drawBehind {
                                if (!lowStim) {
                                    drawCircle(
                                        color = extended.onHero.copy(alpha = 0.07f),
                                        radius = size.width * 0.42f,
                                        center = Offset(size.width * 0.92f, size.height * 0.14f)
                                    )
                                    drawCircle(
                                        color = extended.onHero.copy(alpha = 0.05f),
                                        radius = size.width * 0.30f,
                                        center = Offset(size.width * 0.10f, size.height * 0.94f)
                                    )
                                }
                            }
                            .padding(24.dp)
                    ) {
                        Column {
                            Text(
                                text = "SAFE TO SPEND TODAY",
                                style = MaterialTheme.typography.labelMedium,
                                color = extended.onHero.copy(alpha = 0.8f),
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formatCurrency(state.safeToSpendToday),
                                style = MaterialTheme.typography.displayLarge,
                                color = extended.onHero
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val gentleLine = when {
                                state.remainingThisMonth >= 0.0 ->
                                    "${formatCurrency(state.remainingThisMonth)} left in your ${formatCurrency(state.totalMonthlyBudget, false)} plan"
                                else ->
                                    "Shifted by ${formatCurrency(abs(state.remainingThisMonth))} — zero shame, tomorrow is fresh"
                            }
                            Text(
                                text = gentleLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = extended.onHero.copy(alpha = 0.9f)
                            )
                            if (state.thisMonthIncome > 0.0 || state.thisMonthRefunds > 0.0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                val credits = state.thisMonthIncome + state.thisMonthRefunds
                                Text(
                                    text = "+${formatCurrency(credits, false)} extra income & refunds credited",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.onHero.copy(alpha = 0.85f)
                                )
                            }
                            if (state.reservedUpcomingBills > 0.0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = extended.onHero.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenTaxRadar)
                                        .testTag("hero_reserved_bills_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Radar,
                                            contentDescription = null,
                                            tint = extended.onHero,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        val billCount = state.upcomingBillsThisMonth.size
                                        Text(
                                            text = "${formatCurrency(state.reservedUpcomingBills, false)} set aside for $billCount upcoming ${if (billCount == 1) "bill" else "bills"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = extended.onHero,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (state.taxSetAsideThisMonth > 0.0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = extended.onHero.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(onClick = onOpenRewardsVault)
                                        .testTag("hero_tax_reserve_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalance,
                                            contentDescription = null,
                                            tint = extended.onHero,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${formatCurrency(state.taxSetAsideThisMonth, false)} set aside for taxes (${state.profile.taxSetAsidePercent.toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = extended.onHero,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            CalmProgressBar(
                                progress = spentRatio,
                                fillColor = extended.heroButtonBg,
                                trackColor = extended.onHero.copy(alpha = 0.2f),
                                height = 8.dp
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            // Single decisive action row: Voice + Log + Pause (zero text truncation)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenVoiceDump(true) },
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.heroButtonBg,
                                        contentColor = extended.heroButtonText
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("home_voice_dump_tile")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Voice",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { onOpenQuickLog(null) },
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.onHero.copy(alpha = 0.16f),
                                        contentColor = extended.onHero
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("home_quick_log_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Log",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = onOpenImpulsePause,
                                    shape = RoundedCornerShape(18.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = extended.onHero.copy(alpha = 0.16f),
                                        contentColor = extended.onHero
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("home_impulse_pause_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PauseCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Pause",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Streamlined Single-Row Quick Capture Strip (Scan Receipt + Favorites + Quick Amounts)
            if (state.profile.showLoggingStrip) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Quick Capture",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = extended.sparkGoldContainer,
                                    border = BorderStroke(1.dp, extended.sparkGold.copy(alpha = 0.30f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onOpenSmartDrop)
                                        .testTag("home_smart_drop_tile")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = extended.sparkGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Smart Drop",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = extended.onSparkGoldContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = borderStroke,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onOpenAffordabilityCheck)
                                        .testTag("home_affordability_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Calculate,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Can I Afford?",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            items(state.favoriteSpends.indices.toList()) { idx ->
                                val fav = state.favoriteSpends[idx]
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onLogFavoriteSpend(fav) }
                                        .testTag("favorite_spend_chip_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${fav.title} • ${formatCurrency(fav.amount, false)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            val quickAmounts = listOf(5.0, 12.0, 20.0, 35.0)
                            items(quickAmounts) { amt ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = borderStroke,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenQuickLog(amt) }
                                        .testTag("quick_amount_${amt.toInt()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = "+$${amt.toInt()}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Active Impulse Shield Sanctuary Card (compact when idle, prominent when cooling)
            if (state.profile.showImpulseCard) {
                item {
                    ImpulseHomeCallout(
                        activeItems = state.activeCoolingItems,
                        nowMillis = nowMillis,
                        totalImpulseSaved = state.profile.totalImpulseSaved,
                        onOpenShield = onNavigateToShield
                    )
                }
            }

            if (!focusMode) {
                // Subtle visual cues when any budget bucket approaches 75%+ of its monthly cushion
                if (state.budgetLimitCues.isNotEmpty()) {
                    item {
                        OverviewBudgetCuesCard(
                            cues = state.budgetLimitCues,
                            lowStimMode = lowStim,
                            gentleRemindersEnabled = state.profile.gentleRemindersEnabled,
                            onOpenBuckets = onNavigateToSpend,
                            onOpenCalmSettings = onOpenRewardsVault
                        )
                    }
                }

                // Visual Savings Goals Reminder (Toggleable in Calm Settings)
                if (state.profile.showSavingsReminderCard) {
                    item {
                        OverviewSavingsVisualReminderCard(
                            goals = state.savingsGoals,
                            lowStimMode = lowStim,
                            onQuickBoost = onQuickBoostSavings,
                            onNavigateToGoals = onNavigateToGoals
                        )
                    }
                }

                // Gentle Weekly Check-In Streak Calendar (Toggleable in Calm Settings)
                if (state.profile.showStreakCalendar) {
                    item {
                        GentleStreakCalendarCard(
                            activeDayKeys = state.activeCheckInDayKeys,
                            checkedInToday = state.checkedInToday,
                            onStartCheckIn = onOpenDailyCheckIn,
                            onLogNoSpendWin = onLogNoSpendWin
                        )
                    }
                }

                // Calm Unified Snapshot Bar (single surface, zero clutter)
                if (state.profile.showSnapshotTrio) {
                    item {
                        CalmSnapshotBar(
                            spent = state.totalSpentThisMonth,
                            saved = state.totalSavedAcrossJars,
                            debt = state.totalDebtRemaining,
                            borderStroke = borderStroke,
                            onOpenSpend = onNavigateToSpend,
                            onOpenGoals = onNavigateToGoals
                        )
                    }
                }

                // Unified Recent Moments Card (Toggleable in Calm Settings)
                if (state.profile.showRecentMoments) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Recent Moments",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (state.transactions.isNotEmpty()) {
                                    TextButton(
                                        onClick = onNavigateToSpend,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("See all", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                            if (state.transactions.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = borderStroke,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(extended.sparkGoldContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = extended.sparkGold
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Log your first spend for +15 Sparks",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "No perfection needed — even a $4 coffee counts.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                val recent = state.transactions.take(3)
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = borderStroke,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        recent.forEachIndexed { index, tx ->
                                            RecentTransactionRow(
                                                tx = tx,
                                                onClick = onNavigateToSpend
                                            )
                                            if (index < recent.lastIndex) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(horizontal = 16.dp),
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalmSnapshotBar(
    spent: Double,
    saved: Double,
    debt: Double,
    borderStroke: BorderStroke,
    onOpenSpend: () -> Unit,
    onOpenGoals: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = borderStroke,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SnapshotCell(
                label = "Spent",
                value = formatCurrency(spent, false),
                onClick = onOpenSpend,
                modifier = Modifier.weight(1f)
            )
            VerticalDivider(
                modifier = Modifier.height(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
            SnapshotCell(
                label = "Saved",
                value = formatCurrency(saved, false),
                onClick = onOpenGoals,
                modifier = Modifier.weight(1f)
            )
            VerticalDivider(
                modifier = Modifier.height(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
            SnapshotCell(
                label = "Debt",
                value = formatCurrency(debt, false),
                onClick = onOpenGoals,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SnapshotCell(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WelcomeBackFreshStartCard(
    daysSinceLastLog: Int?,
    budgetShifted: Boolean,
    onFreshStart: () -> Unit,
    onVoiceCatchUp: () -> Unit
) {
    val extended = LocalKindBudgetColors.current
    val headline = when {
        daysSinceLastLog != null && daysSinceLastLog >= 3 -> "Welcome back — zero guilt for taking a break!"
        budgetShifted -> "A bumpy stretch? You can reset anytime."
        else -> "Pick up gently right where you are."
    }
    val body = when {
        daysSinceLastLog != null && daysSinceLastLog >= 3 ->
            "It's been ${daysSinceLastLog}d since your last log. Want a clean Fresh Start from today or a quick voice catch-up?"
        else ->
            "Start a Fresh Start slate from today without losing history, or drop a quick voice catch-up."
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = extended.sparkGoldContainer,
        border = BorderStroke(1.dp, extended.sparkGold.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("welcome_back_fresh_start_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = extended.onSparkGoldContainer
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = extended.onSparkGoldContainer.copy(alpha = 0.88f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onFreshStart,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fresh Start", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onVoiceCatchUp,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Voice Catch-Up", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ImpulseHomeCallout(
    activeItems: List<ImpulseItem>,
    nowMillis: Long,
    totalImpulseSaved: Double,
    onOpenShield: () -> Unit
) {
    val extended = LocalKindBudgetColors.current
    val hasActive = activeItems.isNotEmpty()
    val containerBg = if (hasActive) extended.shieldLavenderContainer else MaterialTheme.colorScheme.surface
    val border = if (hasActive) {
        BorderStroke(1.dp, extended.shieldLavender.copy(alpha = 0.28f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
    val titleColor = if (hasActive) extended.onShieldLavenderContainer else MaterialTheme.colorScheme.onSurface
    val subColor = if (hasActive) extended.onShieldLavenderContainer.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerBg,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenShield)
            .testTag("home_impulse_shield_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(extended.shieldLavender.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HourglassTop,
                    contentDescription = null,
                    tint = extended.shieldLavender,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasActive) "${activeItems.size} Purchase Cooling Down" else "Impulse Shield",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                val sub = if (hasActive) {
                    val top = activeItems.first()
                    "${top.itemName} • ${formatCountdown(top.unlockAtMillis - nowMillis)}"
                } else if (totalImpulseSaved > 0.0) {
                    "${formatCurrency(totalImpulseSaved)} protected by pausing"
                } else {
                    "24h pause for unplanned buys"
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open Impulse Shield",
                tint = subColor
            )
        }
    }
}

@Composable
private fun RecentTransactionRow(
    tx: SpendTransaction,
    onClick: () -> Unit
) {
    val entryType = tx.parsedEntryType()
    val isCredit = entryType != TransactionEntryType.EXPENSE
    val subtitleSuffix = buildString {
        if (entryType != TransactionEntryType.EXPENSE) append(" • ${entryType.label}")
        if (tx.isTaxDeductible) append(" • Tax")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${tx.categoryName} • ${formatShortDate(tx.occurredAtMillis)}$subtitleSuffix",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = if (isCredit) "+${formatCurrency(tx.amount)}" else formatCurrency(tx.amount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isCredit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
