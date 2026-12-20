package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FinancialSyncStatus
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import com.example.data.SavingsGoal
import com.example.data.SpendTransaction
import com.example.data.TransactionEntryType
import com.example.finance.CanadianLocale
import com.example.ui.FavoriteSpendTemplate
import com.example.ui.HomeFocusPolicy
import com.example.ui.HomeNextAction
import com.example.ui.KindBudgetUiState
import com.example.ui.UndoRecord
import com.example.ui.components.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Personal-first home. Focus shows one financial status and exactly one primary action.
 * All other workflows remain reachable; expanding them is a deliberate choice.
 */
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
    onOpenBudgetSetup: () -> Unit = onOpenRewardsVault,
    onNavigateToTransactions: () -> Unit = onNavigateToSpend,
    modifier: Modifier = Modifier,
    paydayReviewDue: Boolean = false,
    onRetrySync: () -> Unit = {},
    forecastReviewDue: Boolean = false,
    onOpenForecast: () -> Unit = {},
    onReviewForecast: () -> Unit = onOpenForecast
) {
    val focus = HomeFocusPolicy.isFocusHome(state.profile.personalHomeMode)
    val hasPlan = HomeFocusPolicy.hasPlan(state.totalMonthlyBudget)
    val urgentCount = state.radarSummary.urgentCount
    val next = HomeFocusPolicy.nextAction(hasPlan, urgentCount, state.remainingThisMonth, paydayReviewDue, forecastReviewDue)
    var toolsExpanded by rememberSaveable(state.profile.userId) { mutableStateOf(false) }
    var planDetails by rememberSaveable(state.profile.userId) { mutableStateOf(false) }
    var repeatFavorite by remember { mutableStateOf<FavoriteSpendTemplate?>(null) }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(stringResource(R.string.personal_today), style = MaterialTheme.typography.headlineLarge,
                            modifier = Modifier.semantics { heading() })
                        Text(LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(CanadianLocale.current())),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onOpenRewardsVault, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("open_calm_settings_button")) {
                        Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.personal_settings))
                    }
                }
            }

            item(key = "budget") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.syncStatus != FinancialSyncStatus.CONFIRMED) {
                            Text(stringResource(if (state.syncStatus == FinancialSyncStatus.PENDING) R.string.reliability_pending else R.string.reliability_cached),
                                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            TextButton(onClick = onRetrySync) { Text(stringResource(R.string.reliability_retry)) }
                        }
                        if (state.hasValidEstimate) {
                            Text(stringResource(R.string.personal_daily_budget), style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.semantics { heading() })
                            // Keep the full amount visible; no ellipsis or forced shrink-to-fit.
                            Text(formatCurrency(state.safeToSpendToday), style = MaterialTheme.typography.displayLarge,
                                modifier = Modifier.testTag("home_daily_budget_amount"))
                            Text(stringResource(R.string.personal_budget_estimate), style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text(stringResource(if (hasPlan || !state.totalMonthlyBudget.isFinite()) R.string.reliability_unavailable else R.string.personal_no_plan), style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.semantics { heading() })
                            Text(stringResource(if (hasPlan || !state.totalMonthlyBudget.isFinite()) R.string.reliability_review_amounts else R.string.personal_no_plan_explanation), style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = { planDetails = !planDetails },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("home_plan_details")) {
                            Text(stringResource(if (planDetails) R.string.personal_hide_plan else R.string.personal_show_plan))
                        }
                        if (planDetails) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f))
                            BudgetDetailLine(R.string.personal_month_plan, formatCurrency(state.totalMonthlyBudget))
                            BudgetDetailLine(R.string.personal_spent_recorded, formatCurrency(state.totalSpentThisMonth))
                            if (state.thisMonthIncome > 0) {
                                BudgetDetailLine(R.string.personal_extra_income, formatCurrency(state.thisMonthIncome))
                                Text(stringResource(R.string.reliability_income_separate), style = MaterialTheme.typography.bodySmall)
                            }
                            if (state.thisMonthRefunds > 0) BudgetDetailLine(R.string.personal_refunds, formatCurrency(state.thisMonthRefunds))
                            BudgetDetailLine(R.string.personal_reserved_bills, formatCurrency(state.reservedUpcomingBills))
                            if (!state.profile.reserveBillsInSafeToSpend) Text(stringResource(R.string.personal_not_reserving_bills))
                            if (state.taxSetAsideThisMonth > 0) BudgetDetailLine(R.string.personal_tax_reserve, formatCurrency(state.taxSetAsideThisMonth))
                            BudgetDetailLine(R.string.personal_remaining_plan, formatCurrency(state.remainingThisMonth))
                            Text(stringResource(R.string.personal_days_inclusive, state.daysLeftInMonth), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.personal_plan_scope), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item(key = "next_action") {
                val title = when (next) {
                    HomeNextAction.REVIEW_BILLS -> R.string.personal_review_bills
                    HomeNextAction.SET_PLAN -> R.string.personal_set_plan
                    HomeNextAction.REVIEW_SPENDING -> R.string.personal_review_spending
                    HomeNextAction.REVIEW_PAYDAY_PLAN -> R.string.payday_review_due
                    HomeNextAction.REVIEW_FORECAST -> R.string.forecast_review_due
                    HomeNextAction.LOG_ACTIVITY -> R.string.personal_log_activity
                }
                val detail = when (next) {
                    HomeNextAction.REVIEW_BILLS -> stringResource(R.string.personal_bills_due, urgentCount)
                    HomeNextAction.SET_PLAN -> stringResource(R.string.personal_set_plan_hint)
                    HomeNextAction.REVIEW_SPENDING -> stringResource(R.string.personal_review_spending_hint)
                    HomeNextAction.REVIEW_PAYDAY_PLAN -> stringResource(R.string.payday_review_due_hint)
                    HomeNextAction.REVIEW_FORECAST -> stringResource(R.string.forecast_review_hint)
                    HomeNextAction.LOG_ACTIVITY -> stringResource(R.string.personal_log_hint)
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.personal_next_action), style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() })
                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = {
                            when (next) {
                                HomeNextAction.REVIEW_BILLS -> onOpenTaxRadar()
                                HomeNextAction.SET_PLAN -> onOpenBudgetSetup()
                                HomeNextAction.REVIEW_SPENDING -> onNavigateToTransactions()
                                HomeNextAction.REVIEW_PAYDAY_PLAN -> onOpenFreshStart()
                                HomeNextAction.REVIEW_FORECAST -> onReviewForecast()
                                HomeNextAction.LOG_ACTIVITY -> onOpenQuickLog(null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                            .testTag(if (next == HomeNextAction.LOG_ACTIVITY) "home_quick_log_button" else "home_next_action")
                    ) { Text(stringResource(title)) }
                }
            }
            if (undoStack.isNotEmpty() || redoStack.isNotEmpty()) {
                item(key = "undo") {
                    if (focus) {
                        // A single recoverable action without a persistent row of competing buttons.
                        OutlinedButton(onClick = if (undoStack.isNotEmpty()) onUndo else onRedo,
                            enabled = !isApplyingUndoRedo, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(stringResource(if (undoStack.isNotEmpty()) R.string.personal_undo else R.string.personal_redo))
                        }
                    } else UndoRedoQuickStrip(undoStack, redoStack, isApplyingUndoRedo, onUndo, onRedo, onOpenActionHistory)
                }
            }

            item(key = "tools") {
                OutlinedButton(onClick = { toolsExpanded = !toolsExpanded },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("home_other_tools")) {
                    Text(stringResource(if (toolsExpanded) R.string.personal_hide_tools else R.string.personal_other_tools))
                }
            }
            if (toolsExpanded) {
                item(key = "tools_expanded") {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!hasPlan && next != HomeNextAction.SET_PLAN) HomeTool(R.string.personal_set_plan, onOpenBudgetSetup, "home_set_plan")
                            if (next != HomeNextAction.LOG_ACTIVITY) HomeTool(R.string.personal_log_activity, { onOpenQuickLog(null) }, "home_quick_log_button")
                            if (next != HomeNextAction.REVIEW_BILLS) HomeTool(R.string.personal_review_bills, onOpenTaxRadar, "home_tax_radar_tile")
                            HomeTool(R.string.personal_voice, { onOpenVoiceDump(true) }, "home_voice_dump_tile")
                            HomeTool(R.string.personal_smart_drop, onOpenSmartDrop, "home_smart_drop_tile")
                            HomeTool(R.string.personal_purchase_preview, onOpenAffordabilityCheck, "home_affordability_chip")
                            HomeTool(R.string.personal_pause_purchase, onOpenImpulsePause, "home_impulse_pause_button")
                            HomeTool(R.string.personal_paused_purchases, onNavigateToShield, "home_impulse_shield")
                            HomeTool(if (state.checkedInToday) R.string.personal_check_in_done else R.string.personal_check_in, onOpenDailyCheckIn, "home_daily_checkin_chip")
                            if (next != HomeNextAction.REVIEW_PAYDAY_PLAN) HomeTool(R.string.payday_title, onOpenFreshStart, "home_fresh_start")
                            HomeTool(R.string.forecast_title, onOpenForecast, "home_forecast")
                            HomeTool(R.string.personal_action_history, onOpenActionHistory, "home_action_history")
                            if (state.profile.showLoggingStrip) {
                                if (state.favoriteSpends.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text(stringResource(R.string.personal_frequent), style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(8.dp).semantics { heading() })
                                    state.favoriteSpends.forEachIndexed { i, favorite ->
                                        OutlinedButton(onClick = { repeatFavorite = favorite },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("favorite_spend_chip_$i")) {
                                            Text(stringResource(R.string.personal_favorite_label, favorite.title, formatCurrency(favorite.amount)))
                                        }
                                    }
                                }
                                listOf(5.0, 12.0, 20.0, 35.0).forEach { amount ->
                                    HomeToolText(stringResource(R.string.personal_prefill, formatCurrency(amount, false)),
                                        { onOpenQuickLog(amount) }, "quick_amount_${amount.toInt()}")
                                }
                            }
                        }
                    }
                }
            }
            item(key = "layout") {
                TextButton(onClick = { onToggleFocusMode(!focus) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("toggle_focus_mode_chip")) {
                    Text(stringResource(if (focus) R.string.personal_full_overview else R.string.personal_return_focus))
                }
            }

            if (!focus) {
                if (state.profile.showImpulseCard && state.activeCoolingItems.isNotEmpty()) {
                    item(key = "paused") {
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.personal_paused_count, state.activeCoolingItems.size), style = MaterialTheme.typography.titleMedium)
                                HomeTool(R.string.personal_paused_purchases, onNavigateToShield, "home_detail_impulse")
                            }
                        }
                    }
                }
                if (state.budgetLimitCues.isNotEmpty()) item(key = "bucket_cues") {
                    OverviewBudgetCuesCard(cues = state.budgetLimitCues, lowStimMode = state.profile.lowStimMode,
                        gentleRemindersEnabled = state.profile.gentleRemindersEnabled, onOpenBuckets = onNavigateToSpend, onOpenCalmSettings = onOpenRewardsVault)
                }
                if (state.profile.showSavingsReminderCard) item(key = "goals") {
                    OverviewSavingsVisualReminderCard(goals = state.savingsGoals, lowStimMode = state.profile.lowStimMode,
                        onQuickBoost = onQuickBoostSavings, onNavigateToGoals = onNavigateToGoals)
                }
                if (state.profile.showStreakCalendar && state.profile.showRewardFeedback) item(key = "check_in_calendar") {
                    GentleStreakCalendarCard(activeDayKeys = state.activeCheckInDayKeys, checkedInToday = state.checkedInToday,
                        onStartCheckIn = onOpenDailyCheckIn, onLogNoSpendWin = onLogNoSpendWin)
                }
                if (state.profile.showSnapshotTrio) item(key = "snapshot") {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.personal_overview), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                            BudgetDetailLine(R.string.personal_spent_recorded, formatCurrency(state.totalSpentThisMonth))
                            BudgetDetailLine(R.string.personal_saved, formatCurrency(state.totalSavedAcrossJars))
                            BudgetDetailLine(R.string.personal_debt, formatCurrency(state.totalDebtRemaining))
                            HomeTool(R.string.personal_review_spending, onNavigateToTransactions, "home_review_transactions")
                            HomeTool(R.string.personal_savings, onNavigateToGoals, "home_review_savings")
                        }
                    }
                }
                if (state.profile.showRecentMoments) item(key = "recent") {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.personal_recent), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                            val recent = state.transactions.sortedByDescending { it.occurredAtMillis }.take(4)
                            if (recent.isEmpty()) Text(stringResource(R.string.personal_no_recent))
                            recent.forEach { tx ->
                                RecentActivity(tx)
                                HorizontalDivider()
                            }
                            HomeTool(R.string.personal_view_activity, onNavigateToTransactions, "home_view_all_activity")
                        }
                    }
                }
            }
        }
    }

    repeatFavorite?.let { favorite ->
        AlertDialog(onDismissRequest = { repeatFavorite = null },
            title = { Text(stringResource(R.string.personal_repeat_title)) },
            text = { Text(stringResource(R.string.personal_repeat_message, favorite.title, formatCurrency(favorite.amount))) },
            confirmButton = {
                Button(onClick = { repeatFavorite = null; onLogFavoriteSpend(favorite) }) {
                    Text(stringResource(R.string.personal_confirm_log))
                }
            },
            dismissButton = { TextButton(onClick = { repeatFavorite = null }) { Text(stringResource(R.string.reg_cancel)) } })
    }
}

@Composable
private fun BudgetDetailLine(label: Int, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun HomeTool(label: Int, onClick: () -> Unit, tag: String) {
    HomeToolText(stringResource(label), onClick, tag)
}

@Composable
private fun HomeToolText(label: String, onClick: () -> Unit, tag: String) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Text(label, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun RecentActivity(tx: SpendTransaction) {
    val sign = if (tx.parsedEntryType() == TransactionEntryType.EXPENSE) "−" else "+"
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
        Text(tx.title, style = MaterialTheme.typography.titleSmall)
        Text("$sign${formatCurrency(tx.amount)}", style = MaterialTheme.typography.titleMedium)
        Text("${tx.categoryName} · ${formatShortDate(tx.occurredAtMillis)}", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
