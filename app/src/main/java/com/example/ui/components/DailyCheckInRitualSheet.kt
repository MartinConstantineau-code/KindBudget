package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SavingsGoal
import com.example.data.SavingsMilestones
import com.example.data.SubscriptionReminder
import com.example.ui.FavoriteSpendTemplate
import com.example.ui.KindBudgetUiState
import com.example.ui.theme.LocalKindBudgetColors

/**
 * Guided 60-second ADHD Daily Money Check-In Ritual.
 * Breaks money check-ins into 4 ultra-calm, low-friction micro-steps so users
 * never feel overwhelmed by a wall of numbers.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyCheckInRitualSheet(
    state: KindBudgetUiState.Ready,
    onDismiss: () -> Unit,
    onLogFavoriteSpend: (FavoriteSpendTemplate) -> Unit,
    onOpenVoiceDump: () -> Unit,
    onMarkBillHandled: (SubscriptionReminder, Boolean) -> Unit,
    onOpenBucketsTab: () -> Unit,
    onOpenPaydayRitual: () -> Unit,
    onBoostSavings: (SavingsGoal, Double) -> Unit,
    onCompleteCheckIn: (noSpendDay: Boolean) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val extended = LocalKindBudgetColors.current

    var step by remember { mutableIntStateOf(0) } // 0..3
    var selectedEnergy by remember { mutableStateOf("Steady") }
    var loggedAnyInRitual by remember { mutableStateOf(false) }
    var billToReview by remember { mutableStateOf<SubscriptionReminder?>(null) }

    val totalSteps = 4
    val overBudgetBuckets = remember(state.budgets, state.thisMonthTransactions) {
        state.budgets.filter { state.spentForCategory(it) > it.monthlyLimit }
    }
    val soonBills = remember(state.upcomingBillsThisMonth) {
        state.upcomingBillsThisMonth.take(3)
    }
    val savingsSpotlight = remember(state.savingsGoals) {
        findClosestMilestoneSpotlight(state.savingsGoals)
    }

    AdaptiveWorkflowSheet(
        modifier = Modifier.widthIn(max = 560.dp),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .testTag("daily_checkin_ritual_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Step indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "60-Second Calm Check-In",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Step ${step + 1} of $totalSteps • zero judgment",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extended.sparkGoldContainer
                ) {
                    Text(
                        text = "+25 Sparks",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = extended.onSparkGoldContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            CalmProgressBar(
                progress = (step + 1).toFloat() / totalSteps.toFloat(),
                fillColor = MaterialTheme.colorScheme.primary,
                height = 7.dp
            )

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "checkInStepTransition"
            ) { currentStep ->
                when (currentStep) {
                    0 -> {
                        // Step 1: Breathe & Safe-to-Spend Pulse
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = androidx.compose.ui.res.stringResource(com.example.R.string.personal_daily_budget),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = if (state.confirmedEstimate) formatCurrency(state.safeToSpendToday) else "—",
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (!state.confirmedEstimate) {
                                            androidx.compose.ui.res.stringResource(com.example.R.string.reliability_unavailable)
                                        } else if (state.reservedUpcomingBills > 0.0) {
                                            "${state.daysLeftInMonth} days left • ${formatCurrency(state.reservedUpcomingBills, false)} safely set aside for upcoming bills."
                                        } else {
                                            "${state.daysLeftInMonth} days left in this cycle — take one easy breath."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            Text(
                                text = "How's your brain battery right now?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Calm", "Steady", "Busy", "Low Battery").forEach { mood ->
                                    FilterChip(
                                        selected = selectedEnergy == mood,
                                        onClick = { selectedEnergy = mood },
                                        label = { Text(mood, maxLines = 1, softWrap = false) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            val gentleTip = when (selectedEnergy) {
                                "Low Battery" -> "Low-energy days deserve tiny steps. Just tapping through this check-in is already a full win."
                                "Busy" -> "Keep it snappy — use 1-tap favorites or skip straight to the finish."
                                "Calm" -> "Lovely headspace! Great moment to glance at upcoming bills or toss $5 into a savings jar."
                                else -> "Steady rhythm wins. One quick glance keeps money stress quiet all day."
                            }
                            Text(
                                text = gentleTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenPaydayRitual()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("checkin_open_payday_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.payday_title))
                            }
                        }
                    }

                    1 -> {
                        // Step 2: Quick Spend Sweep (1-Tap Favorites + VoiceDump)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Anything to drop in quickly?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tap a frequent purchase to log it in 1 second, speak a quick VoiceDump, or skip if today is a $0 day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (state.favoriteSpends.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    state.favoriteSpends.forEach { fav ->
                                        FilledTonalButton(
                                            onClick = {
                                                loggedAnyInRitual = true
                                                onLogFavoriteSpend(fav)
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = "${fav.title} • ${formatCurrency(fav.amount, false)}",
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenVoiceDump()
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.ui_speak_quick_voicedump), maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    2 -> {
                        // Step 3: Upcoming Bills & Flexible Bucket Check
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Bills & Flexible Buckets",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (soonBills.isEmpty() && overBudgetBuckets.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "All clear! No unhandled bills remaining this month and every bucket has breathing room.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            } else {
                                if (soonBills.isNotEmpty()) {
                                    soonBills.forEach { bill ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Radar,
                                                    contentDescription = null,
                                                    tint = extended.sparkGold,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = bill.name,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${formatCurrency(bill.amount, false)} • due on the ${ordinalDay(bill.dueDayOfMonth)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = { billToReview = bill },
                                                    shape = RoundedCornerShape(14.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text(stringResource(R.string.payday_review_bill))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (overBudgetBuckets.isNotEmpty()) {
                                    val firstOver = overBudgetBuckets.first()
                                    val diff = state.spentForCategory(firstOver) - firstOver.monthlyLimit
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = extended.gentleAlertContainer,
                                        border = BorderStroke(1.dp, extended.gentleAlert.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapHoriz,
                                                contentDescription = null,
                                                tint = extended.gentleAlert
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${firstOver.name} shifted by ${formatCurrency(diff, false)}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = extended.onGentleAlertContainer
                                                )
                                                Text(
                                                    text = "Zero guilt — you can move spare room from another bucket in 1 tap.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = extended.onGentleAlertContainer.copy(alpha = 0.85f)
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    onDismiss()
                                                    onOpenBucketsTab()
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(stringResource(R.string.ui_move), maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Step 4: Tiny Savings Spark & Celebrate
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Optional Tiny Spark for Future You",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (savingsSpotlight != null) {
                                val (goal, next) = savingsSpotlight
                                val needed = SavingsMilestones.amountNeededFor(goal, next)
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = extended.sparkGoldContainer.copy(alpha = 0.8f),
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
                                            Icon(
                                                imageVector = Icons.Rounded.Savings,
                                                contentDescription = null,
                                                tint = extended.sparkGold
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = goal.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = extended.onSparkGoldContainer
                                                )
                                                Text(
                                                    text = "${formatCurrency(needed, false)} away from ${next.title} (${next.percent}%)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = extended.onSparkGoldContainer.copy(alpha = 0.88f)
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilledTonalButton(
                                                onClick = { onBoostSavings(goal, 5.0) },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text(stringResource(R.string.ui_5_boost), maxLines = 1, softWrap = false)
                                            }
                                            if (needed in 1.0..25.0) {
                                                Button(
                                                    onClick = { onBoostSavings(goal, needed) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier
                                                        .weight(1.3f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Text(
                                                        text = "Hit ${next.percent}% (+${formatCurrency(needed, false)})",
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "You're already completely in sync — tap below to lock in today's check-in streak and claim your Spark Tokens!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Navigation row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.ui_back), maxLines = 1, softWrap = false)
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                    ) {
                        Text(stringResource(R.string.ui_later), maxLines = 1, softWrap = false)
                    }
                }

                if (step < totalSteps - 1) {
                    Button(
                        onClick = { step += 1 },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 50.dp)
                            .testTag("checkin_next_step_button")
                    ) {
                        Text(stringResource(R.string.ui_next), maxLines = 1, softWrap = false)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = {
                            onCompleteCheckIn(!loggedAnyInRitual)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.6f)
                            .heightIn(min = 50.dp)
                            .testTag("checkin_finish_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.ui_complete_25_sparks), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
    billToReview?.let { bill ->
        BillReviewDialog(bill, onDismiss = { billToReview = null }, onConfirm = { log ->
            billToReview = null
            if (log) loggedAnyInRitual = true
            onMarkBillHandled(bill, log)
        })
    }

}
