package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DopamineCelebration
import com.example.data.RewardAnimation
import com.example.ui.theme.HoneyAmber
import com.example.ui.theme.LavenderCalm
import com.example.ui.theme.LocalKindBudgetColors
import com.example.ui.theme.SageDeep
import com.example.ui.theme.SageMedium
import com.example.ui.theme.TerracottaWarm
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class ParticleSpec(
    val angleRad: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val colorIndex: Int,
    val spinDeg: Float,
    val phaseOffset: Float
)

/**
 * Full-screen non-blocking visual celebration overlay tailored for ADHD positive reinforcement.
 * Respects Low-Stim Mode by disabling particle bursts and showing only a gentle calm pill.
 */
@Composable
fun DopamineRewardOverlay(
    celebration: DopamineCelebration?,
    lowStimMode: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalKindBudgetColors.current
    val haptic = LocalHapticFeedback.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(celebration?.id) {
        if (celebration != null) {
            if (extended.hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            progress.snapTo(0f)
            val hasAffirmation = !celebration.affirmation.isNullOrBlank()
            if (!lowStimMode) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = if (celebration.milestoneHighlight) 2400 else 1700,
                        easing = LinearOutSlowInEasing
                    )
                )
            } else {
                delay(if (hasAffirmation) 2800L else 1800L)
            }
            delay(if (hasAffirmation) 2600L else 450L)
            onDismiss()
        }
    }

    val particles = remember(celebration?.id) {
        List(34) { idx ->
            val goldenAngle = idx * 2.39996f
            ParticleSpec(
                angleRad = goldenAngle,
                speedFactor = 0.45f + ((idx * 17) % 10) / 14f,
                sizeDp = 7f + ((idx * 13) % 10),
                colorIndex = idx % 5,
                spinDeg = ((idx * 47) % 360).toFloat(),
                phaseOffset = ((idx * 29) % 100) / 100f
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (celebration != null && !lowStimMode && progress.value < 0.99f) {
            val palette = listOf(
                HoneyAmber,
                SageMedium,
                TerracottaWarm,
                LavenderCalm,
                SageDeep
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = progress.value
                val alpha = (1f - ((p - 0.65f).coerceAtLeast(0f) / 0.35f)).coerceIn(0f, 1f)
                when (celebration.animation) {
                    RewardAnimation.STARBURST -> drawStarburst(p, alpha, particles, palette)
                    RewardAnimation.LEAF_SHOWER -> drawLeafShower(p, alpha, particles, palette)
                    RewardAnimation.FIREFLY_GLOW -> drawFireflyGlow(p, alpha, particles, palette)
                    RewardAnimation.AURORA_RIPPLE -> drawAuroraRipple(p, alpha, palette)
                    RewardAnimation.CONFETTI_BLOOM -> drawConfettiBloom(p, alpha, particles, palette)
                }
            }
        }

        AnimatedVisibility(
            visible = celebration != null,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.9f,
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp, start = 20.dp, end = 20.dp)
        ) {
            celebration?.let { item ->
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (item.milestoneHighlight) {
                        extended.sparkGoldContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("dopamine_reward_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        color = extended.sparkGold.copy(alpha = 0.18f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (item.milestoneHighlight) {
                                        Icons.Rounded.EmojiEvents
                                    } else {
                                        Icons.Rounded.AutoAwesome
                                    },
                                    contentDescription = null,
                                    tint = extended.sparkGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.milestoneHighlight) extended.onSparkGoldContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.milestoneHighlight) {
                                        extended.onSparkGoldContainer.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (item.tokensEarned > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = extended.sparkGold
                                ) {
                                    Text(
                                        text = "+${item.tokensEarned}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (!item.affirmation.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (item.milestoneHighlight) {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Spa,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "\"${item.affirmation}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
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

private fun DrawScope.drawStarburst(
    p: Float,
    alpha: Float,
    particles: List<ParticleSpec>,
    palette: List<Color>
) {
    val cx = size.width / 2f
    val cy = size.height * 0.38f
    val maxRadius = size.minDimension * 0.55f
    particles.forEach { spec ->
        val dist = maxRadius * spec.speedFactor * p
        val x = cx + cos(spec.angleRad) * dist
        val y = cy + sin(spec.angleRad) * dist
        val r = spec.sizeDp.dp.toPx() * (0.6f + 0.5f * (1f - p))
        val color = palette[spec.colorIndex].copy(alpha = alpha)
        val starPath = Path().apply {
            moveTo(x, y - r)
            quadraticTo(x, y, x + r, y)
            quadraticTo(x, y, x, y + r)
            quadraticTo(x, y, x - r, y)
            quadraticTo(x, y, x, y - r)
            close()
        }
        rotate(degrees = spec.spinDeg + p * 90f, pivot = Offset(x, y)) {
            drawPath(starPath, color = color)
        }
    }
}

private fun DrawScope.drawLeafShower(
    p: Float,
    alpha: Float,
    particles: List<ParticleSpec>,
    palette: List<Color>
) {
    particles.forEachIndexed { i, spec ->
        val xBase = size.width * ((i + 0.5f) / particles.size.toFloat())
        val sway = sin((p * 4f + spec.phaseOffset * 6f).toDouble()).toFloat() * 44.dp.toPx()
        val y = -40.dp.toPx() + (size.height + 120.dp.toPx()) * ((p * (0.75f + spec.speedFactor * 0.45f)) % 1.15f)
        val x = xBase + sway
        val leafW = spec.sizeDp.dp.toPx() * 1.1f
        val leafH = spec.sizeDp.dp.toPx() * 1.9f
        val color = if (i % 3 == 0) palette[0] else palette[1]
        rotate(degrees = spec.spinDeg + p * 140f, pivot = Offset(x, y)) {
            drawOval(
                color = color.copy(alpha = alpha * 0.9f),
                topLeft = Offset(x - leafW / 2f, y - leafH / 2f),
                size = Size(leafW, leafH)
            )
        }
    }
}

private fun DrawScope.drawFireflyGlow(
    p: Float,
    alpha: Float,
    particles: List<ParticleSpec>,
    palette: List<Color>
) {
    particles.forEachIndexed { i, spec ->
        val xBase = size.width * ((i * 37 % 92 + 4) / 100f)
        val drift = cos(p * 5f + spec.phaseOffset * PI * 2).toFloat() * 28.dp.toPx()
        val y = size.height * 0.85f - size.height * 0.75f * p * spec.speedFactor
        val center = Offset(xBase + drift, y)
        val radius = spec.sizeDp.dp.toPx() * 0.85f
        val glowColor = if (i % 2 == 0) palette[0] else palette[3]
        drawCircle(
            color = glowColor.copy(alpha = alpha * 0.22f),
            radius = radius * 2.4f,
            center = center
        )
        drawCircle(
            color = glowColor.copy(alpha = alpha * 0.9f),
            radius = radius * 0.7f,
            center = center
        )
    }
}

private fun DrawScope.drawAuroraRipple(
    p: Float,
    alpha: Float,
    palette: List<Color>
) {
    val center = Offset(size.width / 2f, size.height * 0.42f)
    val maxR = size.maxDimension * 0.65f
    for (ring in 0 until 5) {
        val localP = ((p * 1.3f) - ring * 0.14f).coerceIn(0f, 1f)
        if (localP > 0f) {
            val ringAlpha = (1f - localP) * alpha * 0.65f
            drawCircle(
                color = palette[ring % palette.size].copy(alpha = ringAlpha),
                radius = maxR * localP,
                center = center,
                style = Stroke(width = (10.dp.toPx() * (1f - localP * 0.6f)).coerceAtLeast(2f))
            )
        }
    }
}

private fun DrawScope.drawConfettiBloom(
    p: Float,
    alpha: Float,
    particles: List<ParticleSpec>,
    palette: List<Color>
) {
    val origin = Offset(size.width / 2f, size.height * 0.42f)
    val spread = size.minDimension * 0.65f
    particles.forEach { spec ->
        val dx = cos(spec.angleRad) * spread * spec.speedFactor * p
        val gravity = size.height * 0.34f * p * p
        val dy = sin(spec.angleRad) * spread * spec.speedFactor * p + gravity - size.height * 0.12f * p
        val pos = Offset(origin.x + dx, origin.y + dy)
        val w = spec.sizeDp.dp.toPx() * 1.25f
        val h = spec.sizeDp.dp.toPx() * 0.65f
        rotate(degrees = spec.spinDeg + p * 340f, pivot = pos) {
            drawRoundRect(
                color = palette[spec.colorIndex].copy(alpha = alpha),
                topLeft = Offset(pos.x - w / 2f, pos.y - h / 2f),
                size = Size(w, h),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
    }
}
