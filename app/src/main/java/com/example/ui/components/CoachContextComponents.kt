package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.coach.ScreenGlanceSnapshot
import com.example.ui.KindBudgetUiState
import com.example.ui.theme.LocalKindBudgetColors

private val SCREEN_GLANCE_QUICK_PROMPTS = listOf(
    "Can I afford what's on my screen?",
    "Should I pause this in Impulse Shield?",
    "Log this purchase for me"
)

/**
 * Compact, expandable awareness strip showing what Calm Coach currently remembers
 * (live budget, debts, bills, patterns, remembered turns, and Live Screen Glance status).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachContextMemoryBanner(
    state: KindBudgetUiState.Ready,
    rememberedTurnCount: Int,
    screenGlanceActive: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onStartScreenGlance: () -> Unit,
    onCaptureScreenNow: () -> Unit,
    onStopScreenGlance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalKindBudgetColors.current
    val summaryText = buildString {
        if (rememberedTurnCount > 0) {
            append("Memory: $rememberedTurnCount msgs")
        } else {
            append("Continuous memory ready")
        }
        append(" • Live budget")
        if (screenGlanceActive) {
            append(" • Screen Glance ON")
        }
    }

    Surface(
        color = if (screenGlanceActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("coach_context_memory_toggle")
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (screenGlanceActive) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide coach context" else "Show coach context",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContextPill("${state.budgets.size} buckets")
                        ContextPill("${state.transactions.size} entries")
                        if (state.savingsGoals.isNotEmpty()) {
                            ContextPill("${state.savingsGoals.size} savings jars")
                        }
                        val activeDebts = state.debts.count { !it.paidOff && it.currentBalance > 0.0 }
                        if (activeDebts > 0) {
                            ContextPill("$activeDebts debts (${state.debtStrategy.label})")
                        }
                        if (state.radarSummary.alerts.isNotEmpty()) {
                            ContextPill("${state.radarSummary.alerts.size} radar alerts")
                        }
                        if (state.adhdPatterns.isNotEmpty()) {
                            ContextPill("${state.adhdPatterns.size} ADHD patterns")
                        }
                        ContextPill(
                            if (rememberedTurnCount > 0) "$rememberedTurnCount remembered turns"
                            else "Cloud memory synced"
                        )
                    }

                    Text(
                        text = if (screenGlanceActive) {
                            "Screen Glance is active. Use other apps as usual, then pull down your notification shade and tap \"Glance & Ask Coach\" anytime."
                        } else {
                            "Want Coach to see a shopping cart, checkout, or bill on your phone? Turn on Live Screen Glance, or tap Share -> Ask Calm Coach from any app."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (screenGlanceActive) {
                            FilledTonalButton(
                                onClick = onCaptureScreenNow,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_capture_screen_now_button")
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Snap Now", maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = onStopScreenGlance,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_stop_screen_glance_button")
                            ) {
                                Icon(Icons.Rounded.StopScreenShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Stop Sharing", maxLines = 1, softWrap = false)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onStartScreenGlance,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_start_screen_glance_button")
                            ) {
                                Icon(Icons.Rounded.ScreenShare, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("See My Screen (Live Glance)", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextPill(label: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

/**
 * Live preview strip docked above the composer whenever the user captures or shares
 * a screen snapshot for Calm Coach to inspect.
 */
@Composable
fun ScreenGlanceAttachedCard(
    snapshot: ScreenGlanceSnapshot?,
    isCapturing: Boolean,
    isResponding: Boolean,
    onAskQuickPrompt: (String) -> Unit,
    onClearSnapshot: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isCapturing && snapshot == null) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("coach_screen_glance_preview_card")
    ) {
        if (isCapturing && snapshot == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Reading your screen privately on-device...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        } else if (snapshot != null) {
            Column(
                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp)
                ) {
                    val imageBitmap = remember(snapshot.id) {
                        snapshot.bitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
                    }
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Captured screen preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 44.dp, height = 62.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${snapshot.sourceLabel} ready",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val previewSnippet = snapshot.ocrText
                            .replace(Regex("\\s+"), " ")
                            .trim()
                            .ifBlank { "Image attached — ask anything about what's on screen." }
                        Text(
                            text = previewSnippet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onClearSnapshot,
                        modifier = Modifier.testTag("coach_clear_screen_snapshot_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove screen snapshot",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!isResponding) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(SCREEN_GLANCE_QUICK_PROMPTS) { prompt ->
                            SuggestionChip(
                                onClick = { onAskQuickPrompt(prompt) },
                                label = {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_screen_quick_prompt")
                            )
                        }
                    }
                }
            }
        }
    }
}
