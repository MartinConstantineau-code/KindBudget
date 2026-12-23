package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.finance.CanadianLocale
import com.example.finance.parsePaydayCents

/** Advanced, explicit monthly-estimate reset. Payday planning no longer calls this. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreshStartPaydaySheet(
    currentMonthlyIncome: Double,
    hasCategoryBudget: Boolean,
    onFreshStart: (Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var baselineText by remember { mutableStateOf("") }
    var confirmed by remember { mutableStateOf(false) }
    val parsed = if (baselineText.isBlank() || hasCategoryBudget) null else parsePaydayCents(baselineText)?.div(100.0)
    val valid = baselineText.isBlank() || hasCategoryBudget || parsed != null

    AdaptiveWorkflowSheet(
        modifier = Modifier.widthIn(max = 560.dp),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.payday_reset_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.payday_reset_warning), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (hasCategoryBudget) Text(stringResource(R.string.payday_reset_categories))
            else {
                Text(stringResource(R.string.payday_reset_current, CanadianLocale.formatCurrency(currentMonthlyIncome)))
                OutlinedTextField(baselineText, { baselineText = it; confirmed = false }, singleLine = true,
                    label = { Text(stringResource(R.string.payday_reset_baseline)) },
                    isError = !valid,
                    supportingText = { Text(stringResource(if (valid) R.string.payday_reset_keep else R.string.payday_invalid_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth())
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = confirmed, role = Role.Checkbox, onValueChange = { confirmed = it }), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Checkbox(checked = confirmed, onCheckedChange = null)
                Text(stringResource(R.string.payday_reset_confirm), modifier = Modifier.weight(1f))
            }
            Button(onClick = { onFreshStart(parsed); onDismiss() }, enabled = confirmed && valid,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("confirm_fresh_start_button")) {
                Text(stringResource(R.string.payday_reset_action))
            }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.reg_cancel))
            }
        }
    }
}
