package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PaydayCadence
import com.example.data.SavingsGoal
import com.example.data.SavingsMicroMilestone
import com.example.data.SavingsMilestones
import com.example.ui.theme.LocalKindBudgetColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hero visual tracker for the Savings Jars screen showing overall savings growth
 * inside an animated botanical ring + liquid basin, micro-milestone tally, and a
 * gentle refreshable affirmation strip.
 */
@Composable
fun SavingsGardenHeroCard(
    totalSaved: Double,
    totalTarget: Double,
    goals: List<SavingsGoal>,
    lowStimMode: Boolean,
    modifier: Modifier = Modifier
) {
    val extended = LocalKindBudgetColors.current
    val overallFraction = if (totalTarget > 0.0) {
        (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = overallFraction,
        animationSpec = tween(durationMillis = if (lowStimMode) 150 else 850, easing = FastOutSlowInEasing),
        label = "overallSavingsFill"
    )

    val unlockedMilestones = remember(goals) {
        goals.sumOf { SavingsMilestones.reachedCount(it.progressFraction()) }
    }
    val totalPossibleMilestones = goals.size * SavingsMilestones.all.size

    var affirmationIndex by remember { mutableIntStateOf(0) }
    val currentAffirmation = SavingsMilestones.dailyGentleAffirmations[
        affirmationIndex % SavingsMilestones.dailyGentleAffirmations.size
    ]

    val infinite = rememberInfiniteTransition(label = "gardenWave")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val heroGradient = Brush.linearGradient(
        colors = listOf(extended.heroStart, extended.heroEnd)
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_garden_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroGradient)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Botanical Ring + Liquid Basin Canvas
                    Box(
                        modifier = Modifier.size(108.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val ringTrack = extended.onHero.copy(alpha = 0.16f)
                        val ringFill = extended.heroButtonBg
                        val sparkColor = extended.sparkGold
                        val liquidBottom = extended.heroButtonBg.copy(alpha = 0.28f)
                        val liquidTop = extended.sparkGold.copy(alpha = 0.32f)

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 9.dp.toPx()
                            val inset = strokeW / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val arcTopLeft = Offset(inset, inset)

                            // Inner circular basin with soft rising liquid
                            val innerRadius = (size.minDimension / 2f) - strokeW - 8.dp.toPx()
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val basinPath = Path().apply {
                                addOval(Rect(center = center, radius = innerRadius))
                            }
                            drawPath(basinPath, color = extended.onHero.copy(alpha = 0.08f))

                            if (animatedProgress > 0.01f) {
                                clipPath(basinPath) {
                                    val fillHeight = innerRadius * 2f * animatedProgress.coerceIn(0.08f, 1f)
                                    val liquidSurfaceY = (center.y + innerRadius) - fillHeight
                                    val waveAmp = if (lowStimMode) 0f else 3.dp.toPx()
                                    val liquidPath = Path().apply {
                                        moveTo(center.x - innerRadius, center.y + innerRadius)
                                        lineTo(center.x - innerRadius, liquidSurfaceY)
                                        val steps = 18
                                        for (i in 0..steps) {
                                            val t = i.toFloat() / steps
                                            val x = (center.x - innerRadius) + (innerRadius * 2f * t)
                                            val y = liquidSurfaceY + sin(wavePhase + t * PI * 2.0).toFloat() * waveAmp
                                            lineTo(x, y)
                                        }
                                        lineTo(center.x + innerRadius, center.y + innerRadius)
                                        close()
                                    }
                                    drawPath(
                                        path = liquidPath,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(liquidTop, liquidBottom),
                                            startY = liquidSurfaceY,
                                            endY = center.y + innerRadius
                                        )
                                    )
                                }
                            }

                            // Outer progress ring track
                            drawArc(
                                color = ringTrack,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )

                            // Outer progress arc
                            if (animatedProgress > 0f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(ringFill, sparkColor, ringFill)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }

                            // 8 Micro-milestone beads around the ring
                            val beadRadius = (arcSize.width / 2f)
                            SavingsMilestones.all.forEach { m ->
                                val angleRad = ((-90.0 + (m.percent / 100.0) * 360.0) * PI / 180.0).toFloat()
                                val bx = center.x + cos(angleRad) * beadRadius
                                val by = center.y + sin(angleRad) * beadRadius
                                val reached = (overallFraction * 100f).toInt() >= m.percent
                                drawCircle(
                                    color = if (reached) sparkColor else extended.onHero.copy(alpha = 0.35f),
                                    radius = if (m.isMajor) 3.4.dp.toPx() else 2.2.dp.toPx(),
                                    center = Offset(bx, by)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(overallFraction * 100f).toInt()}%",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = extended.onHero
                            )
                            Text(
                                text = stringResource(R.string.ui_grown),
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.onHero.copy(alpha = 0.78f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ui_savings_garden),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = extended.onHero.copy(alpha = 0.8f)
                        )
                        Text(
                            text = formatCurrency(totalSaved),
                            style = MaterialTheme.typography.displayMedium,
                            color = extended.onHero,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (totalTarget > 0.0) {
                                pluralStringResource(R.plurals.ui_savings_target_across_jars, goals.size, formatCurrency(totalTarget, false), goals.size)
                            } else {
                                stringResource(R.string.ui_plant_first_jar)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.onHero.copy(alpha = 0.86f)
                        )
                        if (totalPossibleMilestones > 0) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extended.onHero.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = extended.sparkGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.ui_micro_wins_format, unlockedMilestones, totalPossibleMilestones),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = extended.onHero
                                    )
                                }
                            }
                        }
                    }
                }

                // Gentle Daily Affirmation Strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = extended.onHero.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Spa,
                            contentDescription = null,
                            tint = extended.heroButtonBg,
                            modifier = Modifier.size(20.dp)
                        )
                        AnimatedContent(
                            targetState = currentAffirmation,
                            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                            modifier = Modifier.weight(1f),
                            label = "dailyAffirmationText"
                        ) { text ->
                            Text(
                                text = "\"$text\"",
                                style = MaterialTheme.typography.bodySmall,
                                fontStyle = FontStyle.Italic,
                                color = extended.onHero.copy(alpha = 0.94f)
                            )
                        }
                        IconButton(
                            onClick = { affirmationIndex++ },
                            modifier = Modifier.testTag("refresh_savings_affirmation_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.ui_show_another_affirmation),
                                tint = extended.onHero.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive visual savings jar card with an animated botanical fill jar,
 * proportional micro-milestone river, tappable stepping-stone badges,
 * celebratory gentle affirmation panel, and one-tap next-milestone boost.
 */
@Composable
fun VisualSavingsJarCard(
    goal: SavingsGoal,
    lowStimMode: Boolean,
    onQuickDeposit: (Double) -> Unit,
    onCustomDeposit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    paydayCadence: PaydayCadence = PaydayCadence.MONTHLY,
    onCelebrateMilestone: (SavingsMicroMilestone) -> Unit = {}
) {
    val extended = LocalKindBudgetColors.current
    val fraction = goal.progressFraction()
    val pct = (fraction * 100f).toInt()
    val highestReached = remember(pct) { SavingsMilestones.highestReached(fraction) }
    val nextMilestone = remember(pct) { SavingsMilestones.nextUpcoming(fraction) }
    val reachedCount = remember(pct) { SavingsMilestones.reachedCount(fraction) }
    val daysQuiet = remember(goal.updatedAt, goal.createdAt) { savingsGoalDaysSinceUpdate(goal) }

    // Default selected milestone for the affirmation panel: highest reached, or the first upcoming one
    var inspectedPercent by remember(goal.id, highestReached?.percent) {
        mutableIntStateOf(highestReached?.percent ?: SavingsMilestones.all.first().percent)
    }
    val inspectedMilestone = remember(inspectedPercent) {
        SavingsMilestones.all.firstOrNull { it.percent == inspectedPercent } ?: SavingsMilestones.all.first()
    }
    val inspectedIsReached = pct >= inspectedMilestone.percent

    val amountToNext = remember(goal.currentAmount, goal.targetAmount, nextMilestone) {
        nextMilestone?.let { SavingsMilestones.amountNeededFor(goal, it) } ?: 0.0
    }

    var showMilestones by remember(goal.id) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_savings_jar_${goal.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Row: Animated Visual Jar + Title/Amounts + Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedBotanicalJarCanvas(
                    progress = fraction,
                    lowStimMode = lowStimMode,
                    isComplete = pct >= 100,
                    modifier = Modifier.size(width = 64.dp, height = 76.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = goal.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (pct >= 100) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Goal Complete",
                                tint = extended.sparkGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "${formatCurrency(goal.currentAmount)} of ${formatCurrency(goal.targetAmount)} ($pct%)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (pct >= 100) extended.sparkGoldContainer else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            val stageLabel = highestReached?.let { "${it.title} • $reachedCount/${SavingsMilestones.all.size} wins" }
                                ?: "Ready to sprout • 0/${SavingsMilestones.all.size} wins"
                            Text(
                                text = stageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (pct >= 100) extended.onSparkGoldContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (pct < 100 && daysQuiet != null && daysQuiet >= 3) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = extended.shieldLavenderContainer
                            ) {
                                Text(
                                    text = "Wave • ${daysQuiet}d quiet",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extended.onShieldLavenderContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else if (daysQuiet == 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Tended today",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    val perPayday = remember(goal.targetDateMillis, goal.currentAmount, goal.targetAmount, paydayCadence) {
                        goal.suggestedPerPayday(paydayCadence)
                    }
                    val daysLeft = remember(goal.targetDateMillis) { goal.daysUntilTarget() }
                    if (pct < 100 && perPayday != null && perPayday > 0.0 && daysLeft != null) {
                        val cadenceUnit = when (paydayCadence) {
                            PaydayCadence.WEEKLY -> "wk"
                            PaydayCadence.BIWEEKLY -> "paycheck"
                            PaydayCadence.MONTHLY -> "mo"
                            PaydayCadence.VARIABLE -> "payday"
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Goal: ${formatCurrency(perPayday, false)}/$cadenceUnit • ${daysLeft}d left",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${goal.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Proportional Micro-Milestone River Canvas
            MicroMilestoneRiverCanvas(
                progress = fraction,
                nextMilestone = nextMilestone,
                lowStimMode = lowStimMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            )

            // Collapsible Milestones & Celebrations Drawer (keeps jar cards scannable!)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showMilestones = !showMilestones }
                    .testTag("toggle_jar_milestones_${goal.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (pct >= 100) extended.sparkGold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        val drawerSummary = if (nextMilestone != null) {
                            "Milestones ($reachedCount/${SavingsMilestones.all.size}) • Next: ${nextMilestone.percent}%"
                        } else {
                            "All ${SavingsMilestones.all.size} Milestones Unlocked • Replay"
                        }
                        Text(
                            text = drawerSummary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (showMilestones) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showMilestones) "Hide milestones" else "Show milestones",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = showMilestones) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Interactive Stepping-Stone Micro-Milestone Selector (48dp touch targets)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(SavingsMilestones.all, key = { it.percent }) { milestone ->
                            val reached = pct >= milestone.percent
                            val isNext = nextMilestone?.percent == milestone.percent
                            val isSelected = inspectedMilestone.percent == milestone.percent

                            val bgColor = when {
                                reached && milestone.isMajor -> extended.sparkGoldContainer
                                reached -> MaterialTheme.colorScheme.primaryContainer
                                isNext -> extended.shieldLavenderContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            }
                            val contentColor = when {
                                reached && milestone.isMajor -> extended.onSparkGoldContainer
                                reached -> MaterialTheme.colorScheme.onPrimaryContainer
                                isNext -> extended.onShieldLavenderContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val border = when {
                                isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                isNext -> BorderStroke(1.dp, extended.shieldLavender.copy(alpha = 0.65f))
                                else -> null
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bgColor,
                                border = border,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { inspectedPercent = milestone.percent }
                                    .testTag("milestone_chip_${goal.id}_${milestone.percent}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            reached -> Icons.Rounded.CheckCircle
                                            isNext -> Icons.Rounded.Flag
                                            else -> Icons.Rounded.AutoAwesome
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            reached && milestone.isMajor -> extended.sparkGold
                                            reached -> MaterialTheme.colorScheme.primary
                                            isNext -> extended.shieldLavender
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "${milestone.percent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (reached || isNext) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Celebratory Gentle Affirmation Panel (Interactive per selected micro-milestone)
                    AnimatedContent(
                        targetState = inspectedMilestone to inspectedIsReached,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        label = "milestoneAffirmationPanel"
                    ) { (milestone, reached) ->
                        val panelBg = if (reached) {
                            if (milestone.isMajor) extended.sparkGoldContainer.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        }
                        val panelTitleColor = if (reached) {
                            if (milestone.isMajor) extended.onSparkGoldContainer else MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        val milestoneDollarTarget = goal.targetAmount * (milestone.percent / 100.0)

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = panelBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (reached) Icons.Rounded.AutoAwesome else Icons.Rounded.Spa,
                                            contentDescription = null,
                                            tint = if (reached && milestone.isMajor) extended.sparkGold else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${milestone.title} (${milestone.percent}% • ${formatCurrency(milestoneDollarTarget, false)})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = panelTitleColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (reached) extended.sparkGold.copy(alpha = 0.18f)
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = if (reached) "Unlocked" else "+${milestone.bonusTokens} Sparks",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (reached) extended.sparkGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (reached) "\"${milestone.affirmation}\"" else milestone.previewPrompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = if (reached) FontStyle.Italic else FontStyle.Normal,
                                    color = panelTitleColor.copy(alpha = 0.9f)
                                )
                                if (reached) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    FilledTonalButton(
                                        onClick = { onCelebrateMilestone(milestone) },
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("replay_milestone_${goal.id}_${milestone.percent}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Celebrate This Win",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // One-Tap Next Micro-Milestone Nudge when expanded
                    if (nextMilestone != null && amountToNext > 50.0) {
                        FilledTonalButton(
                            onClick = { onQuickDeposit(amountToNext) },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("nudge_next_milestone_${goal.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Unlock ${nextMilestone.title} (${nextMilestone.percent}%) • +${formatCurrency(amountToNext, false)}",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Show immediate 1-tap milestone boost outside the drawer only when within $50 (quick dopamine win!)
            if (nextMilestone != null && amountToNext in 1.0..50.0) {
                FilledTonalButton(
                    onClick = { onQuickDeposit(amountToNext) },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("nudge_next_milestone_${goal.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hit ${nextMilestone.title} (${nextMilestone.percent}%) • +${formatCurrency(amountToNext, false)}",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Quick Micro-Deposit Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onQuickDeposit(5.0) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.ui_5), maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = { onQuickDeposit(20.0) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.ui_20), maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onCustomDeposit,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.ui_add_2), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

/**
 * Custom Compose Canvas apothecary-style glass jar with animated botanical liquid fill,
 * etched quarter ticks, specular shine, and golden bloom glow at 100%.
 */
@Composable
private fun AnimatedBotanicalJarCanvas(
    progress: Float,
    lowStimMode: Boolean,
    isComplete: Boolean,
    modifier: Modifier = Modifier
) {
    val extended = LocalKindBudgetColors.current
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val sparkGold = extended.sparkGold

    val animatedFill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (lowStimMode) 150 else 750, easing = FastOutSlowInEasing),
        label = "jarLiquidFill"
    )

    val infinite = rememberInfiniteTransition(label = "jarWave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarWavePhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Lid
        val lidW = w * 0.54f
        val lidH = h * 0.12f
        val lidLeft = (w - lidW) / 2f
        drawRoundRect(
            color = if (isComplete) sparkGold else primary.copy(alpha = 0.72f),
            topLeft = Offset(lidLeft, 2.dp.toPx()),
            size = Size(lidW, lidH),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Jar neck & body rounded rect
        val bodyTop = lidH + 3.dp.toPx()
        val bodyLeft = w * 0.1f
        val bodyWidth = w * 0.8f
        val bodyHeight = h - bodyTop - 3.dp.toPx()
        val cornerR = 14.dp.toPx()

        val jarPath = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = bodyLeft,
                    top = bodyTop,
                    right = bodyLeft + bodyWidth,
                    bottom = bodyTop + bodyHeight,
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )
            )
        }

        // Glass interior tint
        drawPath(
            path = jarPath,
            color = primaryContainer.copy(alpha = 0.35f)
        )

        // Rising liquid clipped inside jar
        if (animatedFill > 0.005f) {
            clipPath(jarPath) {
                val fillH = bodyHeight * animatedFill.coerceIn(0.06f, 1f)
                val surfaceY = (bodyTop + bodyHeight) - fillH
                val amp = if (lowStimMode || animatedFill >= 0.99f) 0f else 2.2.dp.toPx()

                val liquidPath = Path().apply {
                    moveTo(bodyLeft, bodyTop + bodyHeight)
                    lineTo(bodyLeft, surfaceY)
                    val steps = 14
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val x = bodyLeft + bodyWidth * t
                        val y = surfaceY + sin(phase + t * PI * 2.0).toFloat() * amp
                        lineTo(x, y)
                    }
                    lineTo(bodyLeft + bodyWidth, bodyTop + bodyHeight)
                    close()
                }
                drawPath(
                    path = liquidPath,
                    brush = Brush.verticalGradient(
                        colors = if (isComplete) {
                            listOf(sparkGold.copy(alpha = 0.92f), primary.copy(alpha = 0.85f))
                        } else {
                            listOf(primary.copy(alpha = 0.78f), primary)
                        },
                        startY = surfaceY,
                        endY = bodyTop + bodyHeight
                    )
                )

                // Soft shimmer bubbles inside liquid
                if (animatedFill > 0.15f) {
                    val bubbleY1 = bodyTop + bodyHeight - fillH * 0.38f
                    val bubbleY2 = bodyTop + bodyHeight - fillH * 0.65f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.28f),
                        radius = 2.6.dp.toPx(),
                        center = Offset(bodyLeft + bodyWidth * 0.34f, bubbleY1)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = 1.8.dp.toPx(),
                        center = Offset(bodyLeft + bodyWidth * 0.66f, bubbleY2)
                    )
                }
            }
        }

        // Etched micro-milestone measurement ticks on glass (25%, 50%, 75%)
        listOf(0.25f, 0.50f, 0.75f).forEach { level ->
            val tickY = (bodyTop + bodyHeight) - (bodyHeight * level)
            drawLine(
                color = outlineColor.copy(alpha = 0.55f),
                start = Offset(bodyLeft + bodyWidth * 0.72f, tickY),
                end = Offset(bodyLeft + bodyWidth * 0.9f, tickY),
                strokeWidth = 1.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Specular glass highlight streak
        drawLine(
            color = Color.White.copy(alpha = 0.36f),
            start = Offset(bodyLeft + 6.dp.toPx(), bodyTop + 10.dp.toPx()),
            end = Offset(bodyLeft + 6.dp.toPx(), bodyTop + bodyHeight - 14.dp.toPx()),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Jar outline
        drawPath(
            path = jarPath,
            color = if (isComplete) sparkGold else outlineColor,
            style = Stroke(width = 1.8.dp.toPx())
        )
    }
}

/**
 * Proportional progress river with glowing micro-milestone beads at exact percentages
 * (5%, 15%, 25%, 40%, 50%, 75%, 90%, 100%) and a gentle pulsing beacon on the next win.
 */
@Composable
private fun MicroMilestoneRiverCanvas(
    progress: Float,
    nextMilestone: SavingsMicroMilestone?,
    lowStimMode: Boolean,
    modifier: Modifier = Modifier
) {
    val extended = LocalKindBudgetColors.current
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sparkGold = extended.sparkGold
    val nextColor = extended.shieldLavender
    val surfaceBg = MaterialTheme.colorScheme.surface

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (lowStimMode) 150 else 650, easing = FastOutSlowInEasing),
        label = "riverProgress"
    )

    val infinite = rememberInfiniteTransition(label = "nextPulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Canvas(modifier = modifier) {
        val padX = 8.dp.toPx()
        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
        val cy = size.height / 2f
        val barH = 8.dp.toPx()

        // Background track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(padX, cy - barH / 2f),
            size = Size(usableW, barH),
            cornerRadius = CornerRadius(barH / 2f, barH / 2f)
        )

        // Filled progress river
        if (animatedProgress > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(primary, sparkGold)),
                topLeft = Offset(padX, cy - barH / 2f),
                size = Size((usableW * animatedProgress).coerceAtLeast(barH), barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
        }

        // Micro-milestone pearls
        val pct = (progress * 100f).toInt()
        SavingsMilestones.all.forEach { m ->
            val x = padX + usableW * (m.percent / 100f)
            val reached = pct >= m.percent
            val isNext = nextMilestone?.percent == m.percent
            val baseR = if (m.isMajor) 6.dp.toPx() else 4.2.dp.toPx()

            if (isNext) {
                val haloR = if (lowStimMode) baseR * 1.45f else baseR * pulseScale
                drawCircle(
                    color = nextColor.copy(alpha = 0.25f),
                    radius = haloR,
                    center = Offset(x, cy)
                )
            }

            // Crisp ring separation
            drawCircle(
                color = surfaceBg,
                radius = baseR + 1.5.dp.toPx(),
                center = Offset(x, cy)
            )

            drawCircle(
                color = when {
                    reached && m.isMajor -> sparkGold
                    reached -> primary
                    isNext -> nextColor
                    else -> trackColor
                },
                radius = baseR,
                center = Offset(x, cy)
            )
        }
    }
}
