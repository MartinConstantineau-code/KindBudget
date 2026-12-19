package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BudgetCategory
import com.example.data.MoodTag
import com.example.data.SavingsGoal
import com.example.data.TaxCategoryOptions
import com.example.ui.KindBudgetUiState
import com.example.ui.theme.LocalKindBudgetColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AffordabilityPreviewSheet(
    state: KindBudgetUiState.Ready,
    onDismiss: () -> Unit,
    onLogPurchase: (
        title: String,
        amount: Double,
        categoryId: String,
        categoryName: String,
        isTaxDeductible: Boolean,
        taxCategory: String?
    ) -> Unit,
    onPauseInShield: (
        itemName: String,
        price: Double,
        categoryName: String
    ) -> Unit,
    onSkipAndSave: (goal: SavingsGoal, amount: Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = LocalKindBudgetColors.current

    var itemName by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedBucket by remember(state.budgets) {
        mutableStateOf(
            state.budgets.firstOrNull { it.name.contains("Fun", true) } ?: state.budgets.firstOrNull()
        )
    }
    var isTaxDeductible by remember { mutableStateOf(false) }
    var selectedTaxCategory by remember { mutableStateOf(TaxCategoryOptions.presets.first()) }

    val parsedPrice = evaluateAmountExpression(priceText)
    val showMathPreview = isMathExpression(priceText) && parsedPrice != null && parsedPrice > 0.0
    val price = parsedPrice?.takeIf { it > 0.0 } ?: 0.0
    val hasValidAmount = price > 0.0
    val cleanTitle = itemName.trim().ifEmpty { "Planned Purchase" }

    val currentSafeToday = state.safeToSpendToday
    val projectedRemainingMonth = state.remainingThisMonth - price
    val projectedSafeToday = (projectedRemainingMonth / state.daysLeftInMonth).coerceAtLeast(0.0)

    val activeBucket = selectedBucket
    val bucketSpentNow = activeBucket?.let { state.spentForCategory(it) } ?: 0.0
    val bucketSpentAfter = bucketSpentNow + price
    val bucketLimit = activeBucket?.monthlyLimit ?: 0.0
    val bucketFracAfter = if (bucketLimit > 0.0) (bucketSpentAfter / bucketLimit).toFloat().coerceIn(0f, 1f) else 0f

    val topGoal = state.savingsGoals.firstOrNull { it.progressFraction() < 1f } ?: state.savingsGoals.firstOrNull()
    val estTaxSavings = if (state.profile.taxAwareEnabled && isTaxDeductible && price > 0.0) {
        price * (state.profile.taxSetAsidePercent / 100.0)
    } else 0.0

    val verdictText = when {
        !hasValidAmount -> "Type any price to preview its calm impact on today's cushion."
        projectedRemainingMonth >= 0.0 && (bucketLimit <= 0.0 || bucketSpentAfter <= bucketLimit) ->
            "Fits comfortably! You'll still have ${formatCurrency(projectedSafeToday)}/day left this month."
        projectedRemainingMonth >= 0.0 ->
            "Fits your monthly plan, though it nudges ${activeBucket?.name ?: "this bucket"} over — you can always rebalance."
        else ->
            "This stretches past your remaining monthly cushion by ${formatCurrency(-projectedRemainingMonth)}. A 24h pause might feel good."
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Balance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(
                        text = "Can I Afford This?",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Zero-shame impact preview before you tap buy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 35, 75, 150, 300).forEach { preset ->
                    FilterChip(
                        selected = priceText == preset.toString(),
                        onClick = { priceText = preset.toString() },
                        label = { Text("$$preset") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price ($)") },
                    placeholder = { Text("49.00 or 90/2") },
                    supportingText = if (showMathPreview && parsedPrice != null) {
                        {
                            Text(
                                text = formatExpressionPreview(parsedPrice),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("affordability_price_input")
                )
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it.take(80) },
                    label = { Text("Item (optional)") },
                    placeholder = { Text("Headphones") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("affordability_item_input")
                )
            }

            if (state.budgets.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.budgets.forEach { bucket ->
                        FilterChip(
                            selected = selectedBucket?.id == bucket.id,
                            onClick = { selectedBucket = bucket },
                            label = { Text(bucket.name) }
                        )
                    }
                }
            }

            if (state.profile.taxAwareEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tax-Deductible Expense?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (estTaxSavings > 0.0) {
                                        "Est. ~${formatCurrency(estTaxSavings)} tax reduction (${state.profile.taxSetAsidePercent.toInt()}% rate)"
                                    } else {
                                        "Preview estimated write-off benefit"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Switch(
                                checked = isTaxDeductible,
                                onCheckedChange = { isTaxDeductible = it }
                            )
                        }
                        if (isTaxDeductible) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TaxCategoryOptions.presets.take(5).forEach { cat ->
                                    FilterChip(
                                        selected = selectedTaxCategory == cat,
                                        onClick = { selectedTaxCategory = cat },
                                        label = { Text(cat, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Impact Preview Card
            val verdictBg = when {
                !hasValidAmount -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                projectedRemainingMonth >= 0.0 -> MaterialTheme.colorScheme.primaryContainer
                else -> extended.gentleAlertContainer
            }
            val verdictFg = when {
                !hasValidAmount -> MaterialTheme.colorScheme.onSurface
                projectedRemainingMonth >= 0.0 -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> extended.onGentleAlertContainer
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = verdictBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = verdictText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = verdictFg
                    )

                    if (hasValidAmount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "SAFE TODAY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${formatCurrency(currentSafeToday, false)} → ${formatCurrency(projectedSafeToday, false)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "MONTH LEFT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatCurrency(projectedRemainingMonth, false),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (projectedRemainingMonth >= 0.0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            extended.gentleAlert
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (activeBucket != null && bucketLimit > 0.0) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = activeBucket.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = verdictFg
                                    )
                                    Text(
                                        text = "${formatCurrency(bucketSpentAfter, false)} / ${formatCurrency(bucketLimit, false)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = verdictFg
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { bucketFracAfter },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (bucketSpentAfter > bucketLimit) extended.gentleAlert else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                )
                            }
                        }

                        if (topGoal != null && topGoal.targetAmount > 0.0) {
                            val boostPct = ((price / topGoal.targetAmount) * 100.0).toInt().coerceAtLeast(1)
                            Text(
                                text = "Or skip it to boost \"${topGoal.name}\" by +$boostPct% right now.",
                                style = MaterialTheme.typography.labelMedium,
                                color = verdictFg
                            )
                        }
                    }
                }
            }

            // 3 Calm 1-Tap Actions
            Button(
                onClick = {
                    if (!hasValidAmount) return@Button
                    onLogPurchase(
                        cleanTitle,
                        price,
                        activeBucket?.id ?: "general",
                        activeBucket?.name ?: "General",
                        isTaxDeductible,
                        if (isTaxDeductible) selectedTaxCategory else null
                    )
                },
                enabled = hasValidAmount,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("affordability_log_button")
            ) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buy & Log It (+15 Sparks)", maxLines = 1, softWrap = false)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        if (!hasValidAmount) return@FilledTonalButton
                        onPauseInShield(
                            cleanTitle,
                            price,
                            activeBucket?.name ?: "Fun & Dopamine"
                        )
                    },
                    enabled = hasValidAmount,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("affordability_pause_button")
                ) {
                    Icon(Icons.Rounded.HourglassTop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pause 24h", maxLines = 1, softWrap = false)
                }

                if (topGoal != null) {
                    OutlinedButton(
                        onClick = {
                            if (!hasValidAmount) return@OutlinedButton
                            onSkipAndSave(topGoal, price)
                        },
                        enabled = hasValidAmount,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("affordability_skip_save_button")
                    ) {
                        Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Skip & Save", maxLines = 1, softWrap = false)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
