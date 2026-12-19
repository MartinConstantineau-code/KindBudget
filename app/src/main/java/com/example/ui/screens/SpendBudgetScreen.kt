package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BudgetCategory
import com.example.data.CsvExportUtils
import com.example.data.MoodTag
import com.example.data.SavingsGoal
import com.example.data.SpendTransaction
import com.example.data.TaxCategoryOptions
import com.example.data.TransactionEntryType
import com.example.ui.KindBudgetUiState
import com.example.ui.UndoRecord
import com.example.ui.components.BucketCushionCueStrip
import com.example.ui.components.BudgetLimitTier
import com.example.ui.components.CalmBudgetCushionBar
import com.example.ui.components.EmptyCalmCard
import com.example.ui.components.MoveBucketMoneyDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubtleBreathingCueDot
import com.example.ui.components.UndoRedoQuickStrip
import com.example.ui.components.evaluateAmountExpression
import com.example.ui.components.evaluateBudgetLimitCue
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatExpressionPreview
import com.example.ui.components.formatShortDate
import com.example.ui.components.iconForKey
import com.example.ui.components.isMathExpression
import com.example.ui.components.shameFreeBudgetStatus
import com.example.ui.components.utcPickerMillisToLocalNoon
import com.example.ui.theme.LocalKindBudgetColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class LogSortMode(val label: String) {
    NEWEST("Newest"),
    HIGHEST("Highest $"),
    LOWEST("Lowest $")
}

private enum class LogTypeFilter(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    REFUNDS("Refunds"),
    INCOME("Income"),
    TAX_ONLY("Tax Write-Offs")
}

@Composable
fun SpendBudgetScreen(
    state: KindBudgetUiState.Ready,
    onLoadStarterBuckets: () -> Unit,
    onAddBucket: (name: String, iconKey: String, colorKey: String, limit: Double) -> Unit,
    onUpdateBucketLimit: (budgetId: String, newLimit: Double) -> Unit,
    onTransferBetweenBuckets: (fromBucket: BudgetCategory, toBucket: BudgetCategory, amount: Double) -> Unit,
    onDeleteBucket: (budgetId: String) -> Unit,
    onOpenLogSpend: () -> Unit,
    onOpenVoiceDump: (autoStartMic: Boolean) -> Unit,
    onOpenSmartDrop: () -> Unit,
    onOpenCalmSettings: () -> Unit,
    onUpdateTransaction: (
        txId: String,
        title: String,
        amount: Double,
        categoryId: String,
        categoryName: String,
        moodTag: MoodTag,
        note: String?,
        entryType: TransactionEntryType,
        isPreTaxIncome: Boolean,
        isTaxDeductible: Boolean,
        taxCategory: String?,
        occurredAtMillis: Long
    ) -> Unit,
    onDeleteTransaction: (transactionId: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSweepToSavings: (SavingsGoal, Double) -> Unit = { _, _ -> },
    onRolloverToBucket: (BudgetCategory, Double) -> Unit = { _, _ -> },
    undoStack: List<UndoRecord> = emptyList(),
    redoStack: List<UndoRecord> = emptyList(),
    isApplyingUndoRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onOpenActionHistory: () -> Unit = {},
    onDuplicateTransaction: (SpendTransaction) -> Unit = {},
    onLogRefundForTransaction: (SpendTransaction) -> Unit = {},
    onBulkDeleteTransactions: (List<SpendTransaction>) -> Unit = {},
    onBulkMoveTransactions: (List<SpendTransaction>, BudgetCategory) -> Unit = { _, _ -> },
    onBulkToggleTaxDeductible: (List<SpendTransaction>, Boolean, String?) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var selectedSegment by remember { mutableIntStateOf(0) } // 0 = Buckets, 1 = Log
    var selectedMonthOffset by remember { mutableIntStateOf(0) } // 0 = current month, -1 = last month, etc.
    var searchQuery by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    var selectedBucketFilter by remember { mutableStateOf<String?>(null) }
    var selectedMoodFilter by remember { mutableStateOf<MoodTag?>(null) }
    var selectedTypeFilter by remember { mutableStateOf(LogTypeFilter.ALL) }
    var sortMode by remember { mutableStateOf(LogSortMode.NEWEST) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedTxIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBulkMoveDialog by remember { mutableStateOf(false) }
    var showAddBucketDialog by remember { mutableStateOf(false) }
    var editingBucket by remember { mutableStateOf<BudgetCategory?>(null) }
    var editingTransaction by remember { mutableStateOf<SpendTransaction?>(null) }
    var moveMoneyTarget by remember { mutableStateOf<Pair<BudgetCategory?, Double?>?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showSweepDialog by remember { mutableStateOf(false) }
    var showRolloverDialog by remember { mutableStateOf(false) }

    // Month window range for browsing current or previous months
    val (selectedMonthLabel, monthStartMs, monthEndMs) = remember(selectedMonthOffset) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, selectedMonthOffset)
        }
        val label = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis
        Triple(label, start, end)
    }

    val monthTransactions = remember(state.transactions, monthStartMs, monthEndMs) {
        state.transactions.filter { it.occurredAtMillis in monthStartMs until monthEndMs }
    }
    val monthTotalSpent = remember(monthTransactions) {
        val expenses = monthTransactions
            .filter { it.parsedEntryType() == TransactionEntryType.EXPENSE }
            .sumOf { it.amount }
        val refunds = monthTransactions
            .filter { it.parsedEntryType() == TransactionEntryType.REFUND }
            .sumOf { it.amount }
        (expenses - refunds).coerceAtLeast(0.0)
    }

    val spentByBucketIdForMonth = remember(state.budgets, monthTransactions, selectedMonthOffset, state.thisMonthTransactions) {
        state.budgets.associate { bucket ->
            val spent = if (selectedMonthOffset == 0) {
                state.spentForCategory(bucket)
            } else {
                val matching = monthTransactions.filter {
                    it.categoryId == bucket.id || it.categoryName.equals(bucket.name, ignoreCase = true)
                }
                val exp = matching.filter { it.parsedEntryType() == TransactionEntryType.EXPENSE }.sumOf { it.amount }
                val ref = matching.filter { it.parsedEntryType() == TransactionEntryType.REFUND }.sumOf { it.amount }
                (exp - ref).coerceAtLeast(0.0)
            }
            bucket.id to spent
        }
    }

    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingCsvContent
        pendingCsvContent = null
        if (uri != null && content != null) {
            val ok = CsvExportUtils.writeCsvToUri(context, uri, content)
            onShowMessage(
                if (ok) "Saved KindBudget CSV export!" else "Couldn't write the CSV file."
            )
        }
    }

    val bucketFilterNames = remember(state.budgets, state.transactions) {
        val names = linkedSetOf<String>()
        state.budgets.forEach { names.add(it.name) }
        state.transactions.forEach { tx ->
            if (tx.categoryName.isNotBlank() && names.none { it.equals(tx.categoryName, ignoreCase = true) }) {
                names.add(tx.categoryName)
            }
        }
        names.toList()
    }

    val filteredTransactions = remember(
        monthTransactions,
        searchQuery,
        selectedBucketFilter,
        selectedMoodFilter,
        selectedTypeFilter,
        sortMode
    ) {
        val q = searchQuery.trim().lowercase()
        val matched = monthTransactions.filter { tx ->
            val matchesMood = selectedMoodFilter == null || tx.parsedMoodTag() == selectedMoodFilter
            val matchesBucket = selectedBucketFilter == null ||
                tx.categoryName.equals(selectedBucketFilter, ignoreCase = true)
            val matchesType = when (selectedTypeFilter) {
                LogTypeFilter.ALL -> true
                LogTypeFilter.EXPENSES -> tx.parsedEntryType() == TransactionEntryType.EXPENSE
                LogTypeFilter.REFUNDS -> tx.parsedEntryType() == TransactionEntryType.REFUND
                LogTypeFilter.INCOME -> tx.parsedEntryType() == TransactionEntryType.INCOME
                LogTypeFilter.TAX_ONLY -> tx.isTaxDeductible
            }
            val matchesQuery = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.categoryName.lowercase().contains(q) ||
                (tx.taxCategory?.lowercase()?.contains(q) == true) ||
                (tx.note?.lowercase()?.contains(q) == true)
            matchesMood && matchesBucket && matchesType && matchesQuery
        }
        when (sortMode) {
            LogSortMode.NEWEST -> matched.sortedByDescending { it.occurredAtMillis }
            LogSortMode.HIGHEST -> matched.sortedByDescending { it.amount }
            LogSortMode.LOWEST -> matched.sortedBy { it.amount }
        }
    }
    val selectedTransactions = remember(filteredTransactions, selectedTxIds) {
        filteredTransactions.filter { it.id in selectedTxIds }
    }
    val activeFilterCount = (if (selectedBucketFilter != null) 1 else 0) +
        (if (selectedMoodFilter != null) 1 else 0) +
        (if (selectedTypeFilter != LogTypeFilter.ALL) 1 else 0) +
        (if (sortMode != LogSortMode.NEWEST) 1 else 0)
    val hasActiveFilters = searchQuery.isNotBlank() || activeFilterCount > 0

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Month Switcher Bar to browse current or past months cleanly
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("month_switcher_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { selectedMonthOffset -= 1 },
                            modifier = Modifier.testTag("month_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month"
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = selectedMonthLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatCurrency(monthTotalSpent)} across ${monthTransactions.size} entries",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selectedMonthOffset < 0) {
                            TextButton(
                                onClick = { selectedMonthOffset = 0 },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Today", maxLines = 1, softWrap = false)
                            }
                        }
                        IconButton(
                            onClick = { if (selectedMonthOffset < 0) selectedMonthOffset += 1 },
                            enabled = selectedMonthOffset < 0,
                            modifier = Modifier.testTag("month_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month"
                            )
                        }
                    }
                }
            }

            // Practical Undo / Redo strip (appears automatically whenever reversible actions exist)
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

            // Clean 2-Segment Toggle: Buckets vs Spending Log (no 2.5-screen scroll!)
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedSegment == 0,
                        onClick = { selectedSegment = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("segment_spend_buckets")
                    ) {
                        Text(
                            text = "Buckets (${state.budgets.size})",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = selectedSegment == 1,
                        onClick = { selectedSegment = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("segment_spend_log")
                    ) {
                        Text(
                            text = "Log (${monthTransactions.size})",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (selectedSegment == 0) {
                // Gentle visual cushion banner when any bucket is >= 75% this month
                if (selectedMonthOffset == 0 && state.budgetLimitCues.isNotEmpty()) {
                    item {
                        BucketCushionCueStrip(
                            cues = state.budgetLimitCues,
                            lowStimMode = state.profile.lowStimMode,
                            gentleRemindersEnabled = state.profile.gentleRemindersEnabled,
                            canMoveRoom = state.budgets.size >= 2,
                            onMoveRoom = {
                                val top = state.budgetLimitCues.first()
                                val needed = (top.spent - top.limit).takeIf { it > 0.0 }
                                moveMoneyTarget = top.bucket to needed
                            },
                            onOpenCalmSettings = onOpenCalmSettings
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "Flexible Buckets",
                        subtitle = if (selectedMonthOffset == 0) {
                            "Zero-guilt envelopes"
                        } else {
                            "$selectedMonthLabel activity"
                        },
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (state.budgets.size >= 2) {
                                    OutlinedButton(
                                        onClick = { moveMoneyTarget = null to null },
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("move_bucket_money_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SwapHoriz,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Move", maxLines = 1, softWrap = false)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { showAddBucketDialog = true },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("add_budget_bucket_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Bucket", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    )
                }

                if (state.budgets.isEmpty()) {
                    item {
                        EmptyCalmCard(
                            icon = Icons.Rounded.Wallet,
                            title = "Keep Budgeting Super Simple",
                            message = "ADHD brains do best with 4–5 big flexible buckets instead of 30 tiny categories.",
                            action = {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = onLoadStarterBuckets,
                                        shape = RoundedCornerShape(18.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("load_starter_buckets_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoFixHigh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Load 5 Calm Starter Buckets", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { showAddBucketDialog = true },
                                        shape = RoundedCornerShape(18.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("Create My Own Bucket", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        )
                    }
                } else {
                    items(state.budgets, key = { it.id }) { bucket ->
                        val spent = spentByBucketIdForMonth[bucket.id] ?: 0.0
                        val overage = (spent - bucket.monthlyLimit).coerceAtLeast(0.0)
                        BudgetBucketCard(
                            bucket = bucket,
                            spent = spent,
                            lowStimMode = state.profile.lowStimMode,
                            canMoveMoney = state.budgets.size >= 2 && selectedMonthOffset == 0 && overage > 0.0,
                            onCoverOverage = { moveMoneyTarget = bucket to overage },
                            onEdit = { editingBucket = bucket },
                            onDelete = { onDeleteBucket(bucket.id) }
                        )
                    }
                    if (selectedMonthOffset == 0 && state.unspentBucketRoom >= 5.0) {
                        item {
                            EndOfMonthRolloverCard(
                                unspentRoom = state.unspentBucketRoom,
                                hasSavingsJars = state.savingsGoals.isNotEmpty(),
                                onSweepToSavings = {
                                    if (state.savingsGoals.size == 1) {
                                        onSweepToSavings(state.savingsGoals.first(), state.unspentBucketRoom)
                                    } else {
                                        showSweepDialog = true
                                    }
                                },
                                onRolloverToBucket = { showRolloverDialog = true }
                            )
                        }
                    }
                }
            } else {
                // Spending Log Segment: immediately visible above the fold!
                item {
                    SectionHeader(
                        title = "Spending Log",
                        subtitle = "Tap any entry to edit",
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { showExportDialog = true },
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("spend_export_csv_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("CSV", maxLines = 1, softWrap = false)
                                }
                                Button(
                                    onClick = onOpenLogSpend,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("spend_tab_log_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Log", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    )
                }

                // Native Smart Drop Auto-Import Banner (recordings, screenshots, PDFs, CSVs)
                item {
                    val extended = LocalKindBudgetColors.current
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = extended.sparkGoldContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, extended.sparkGold.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenSmartDrop)
                            .testTag("spend_smart_drop_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = extended.sparkGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Smart Drop Auto-Import",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = extended.onSparkGoldContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Screen recordings, screenshots, PDFs & CSVs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.onSparkGoldContainer.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open Smart Drop",
                                tint = extended.onSparkGoldContainer
                            )
                        }
                    }
                }

                // Search Bar + Compact Filter Toggle (keeps 2 chip rows tucked away until needed)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "Search expenses...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear search"
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("spend_search_input")
                            )
                            FilterChip(
                                selected = showFilters || activeFilterCount > 0,
                                onClick = { showFilters = !showFilters },
                                label = {
                                    Text(
                                        text = if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter",
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("toggle_spend_filters_chip")
                            )
                            if (filteredTransactions.isNotEmpty()) {
                                FilterChip(
                                    selected = selectionMode,
                                    onClick = {
                                        selectionMode = !selectionMode
                                        if (!selectionMode) selectedTxIds = emptySet()
                                    },
                                    label = {
                                        Text(
                                            text = if (selectionMode) "Done" else "Select",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Checklist,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .testTag("toggle_bulk_select_chip")
                                )
                            }
                        }

                        // Bulk multi-select action toolbar (all actions backed by 1-tap Undo!)
                        AnimatedVisibility(visible = selectionMode) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulk_action_toolbar")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${selectedTransactions.size} of ${filteredTransactions.size} selected",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        TextButton(
                                            onClick = {
                                                selectedTxIds = if (selectedTxIds.size == filteredTransactions.size) {
                                                    emptySet()
                                                } else {
                                                    filteredTransactions.map { it.id }.toSet()
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = if (selectedTxIds.size == filteredTransactions.size) "Clear All" else "Select All",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (state.budgets.isNotEmpty()) {
                                            OutlinedButton(
                                                onClick = { showBulkMoveDialog = true },
                                                enabled = selectedTransactions.isNotEmpty(),
                                                shape = RoundedCornerShape(12.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("bulk_move_button")
                                            ) {
                                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Move", maxLines = 1, softWrap = false)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val allAlreadyTax = selectedTransactions
                                                    .filter { it.parsedEntryType() == TransactionEntryType.EXPENSE }
                                                    .all { it.isTaxDeductible }
                                                onBulkToggleTaxDeductible(
                                                    selectedTransactions,
                                                    !allAlreadyTax,
                                                    TaxCategoryOptions.presets.first()
                                                )
                                                selectionMode = false
                                                selectedTxIds = emptySet()
                                            },
                                            enabled = selectedTransactions.any { it.parsedEntryType() == TransactionEntryType.EXPENSE },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("bulk_tax_button")
                                        ) {
                                            Icon(Icons.Rounded.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Tax", maxLines = 1, softWrap = false)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                onBulkDeleteTransactions(selectedTransactions)
                                                selectionMode = false
                                                selectedTxIds = emptySet()
                                            },
                                            enabled = selectedTransactions.isNotEmpty(),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("bulk_delete_button")
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Delete", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = showFilters) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Entry Type & Tax Filter row
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(LogTypeFilter.entries) { filter ->
                                        FilterChip(
                                            selected = selectedTypeFilter == filter,
                                            onClick = { selectedTypeFilter = filter },
                                            label = { Text(filter.label, maxLines = 1, softWrap = false) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                // Sort order row
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(LogSortMode.entries) { mode ->
                                        FilterChip(
                                            selected = sortMode == mode,
                                            onClick = { sortMode = mode },
                                            label = { Text("Sort: ${mode.label}", maxLines = 1, softWrap = false) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                if (bucketFilterNames.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        item {
                                            FilterChip(
                                                selected = selectedBucketFilter == null,
                                                onClick = { selectedBucketFilter = null },
                                                label = { Text("All Buckets", maxLines = 1, softWrap = false) },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("bucket_filter_all")
                                            )
                                        }
                                        items(bucketFilterNames) { bucketName ->
                                            val isSelected = selectedBucketFilter.equals(bucketName, ignoreCase = true)
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedBucketFilter = if (isSelected) null else bucketName
                                                },
                                                label = {
                                                    Text(
                                                        text = bucketName,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = selectedMoodFilter == null,
                                            onClick = { selectedMoodFilter = null },
                                            label = { Text("All Moods", maxLines = 1, softWrap = false) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                    items(MoodTag.entries) { mood ->
                                        FilterChip(
                                            selected = selectedMoodFilter == mood,
                                            onClick = {
                                                selectedMoodFilter = if (selectedMoodFilter == mood) null else mood
                                            },
                                            label = { Text(mood.label, maxLines = 1, softWrap = false) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredTransactions.isEmpty()) {
                    item {
                        if (hasActiveFilters) {
                            EmptyCalmCard(
                                icon = Icons.Rounded.Search,
                                title = "No matching expenses",
                                message = "Nothing matched that search or filter yet — clear filters to view your full log.",
                                action = {
                                    OutlinedButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedBucketFilter = null
                                            selectedMoodFilter = null
                                            selectedTypeFilter = LogTypeFilter.ALL
                                            sortMode = LogSortMode.NEWEST
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Clear Filters", maxLines = 1, softWrap = false)
                                    }
                                }
                            )
                        } else {
                            EmptyCalmCard(
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                title = "No spending logged here yet",
                                message = "Every transaction you log earns +15 Spark Tokens — even tiny snacks!",
                                action = {
                                    FilledTonalButton(
                                        onClick = onOpenLogSpend,
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("empty_log_voice_dump_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Log an Expense", maxLines = 1, softWrap = false)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    items(filteredTransactions, key = { it.id }) { tx ->
                        val isSelected = tx.id in selectedTxIds
                        SpendTransactionCard(
                            tx = tx,
                            selectionMode = selectionMode,
                            isSelected = isSelected,
                            onToggleSelect = {
                                selectedTxIds = if (isSelected) selectedTxIds - tx.id else selectedTxIds + tx.id
                            },
                            onEdit = { editingTransaction = tx },
                            onDuplicate = { onDuplicateTransaction(tx) },
                            onDelete = { onDeleteTransaction(tx.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddBucketDialog) {
        AddBudgetBucketDialog(
            onDismiss = { showAddBucketDialog = false },
            onSave = { name, iconKey, limit ->
                onAddBucket(name, iconKey, "sage", limit)
                showAddBucketDialog = false
            }
        )
    }

    editingBucket?.let { bucket ->
        EditBucketLimitDialog(
            bucket = bucket,
            onDismiss = { editingBucket = null },
            onSave = { newLimit ->
                onUpdateBucketLimit(bucket.id, newLimit)
                editingBucket = null
            }
        )
    }

    editingTransaction?.let { tx ->
        EditTransactionDialog(
            tx = tx,
            budgets = state.budgets,
            taxAwareEnabled = state.profile.taxAwareEnabled,
            onDismiss = { editingTransaction = null },
            onDuplicate = {
                onDuplicateTransaction(tx)
                editingTransaction = null
            },
            onLogRefund = {
                onLogRefundForTransaction(tx)
                editingTransaction = null
            },
            onSave = { title, amount, catId, catName, mood, note, entryType, isPreTax, isTaxDed, taxCat, occurredAt ->
                onUpdateTransaction(tx.id, title, amount, catId, catName, mood, note, entryType, isPreTax, isTaxDed, taxCat, occurredAt)
                editingTransaction = null
            }
        )
    }

    if (showBulkMoveDialog && state.budgets.isNotEmpty() && selectedTransactions.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBulkMoveDialog = false },
            title = { Text("Move ${selectedTransactions.size} Entries to Bucket") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.budgets.forEach { bucket ->
                        FilledTonalButton(
                            onClick = {
                                onBulkMoveTransactions(selectedTransactions, bucket)
                                showBulkMoveDialog = false
                                selectionMode = false
                                selectedTxIds = emptySet()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text(bucket.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBulkMoveDialog = false }) { Text("Cancel") }
            }
        )
    }

    moveMoneyTarget?.let { (targetBucket, suggestedAmt) ->
        MoveBucketMoneyDialog(
            budgets = state.budgets,
            spentByBucketId = spentByBucketIdForMonth,
            initialTargetBucket = targetBucket,
            initialAmount = suggestedAmt,
            onDismiss = { moveMoneyTarget = null },
            onConfirmTransfer = { from, to, amt ->
                onTransferBetweenBuckets(from, to, amt)
                moveMoneyTarget = null
            }
        )
    }

    if (showSweepDialog && state.savingsGoals.isNotEmpty()) {
        SweepUnspentToSavingsDialog(
            unspentRoom = state.unspentBucketRoom,
            savingsGoals = state.savingsGoals,
            onDismiss = { showSweepDialog = false },
            onConfirm = { goal, amount ->
                onSweepToSavings(goal, amount)
                showSweepDialog = false
            }
        )
    }

    if (showRolloverDialog && state.budgets.isNotEmpty()) {
        RolloverSurplusToBucketDialog(
            unspentRoom = state.unspentBucketRoom,
            budgets = state.budgets,
            onDismiss = { showRolloverDialog = false },
            onConfirm = { bucket, amount ->
                onRolloverToBucket(bucket, amount)
                showRolloverDialog = false
            }
        )
    }

    if (showExportDialog) {
        val monthCsv = remember(monthTransactions, state.savingsGoals, selectedMonthLabel, state.profile.taxSetAsidePercent) {
            CsvExportUtils.buildExpensesAndSavingsCsv(
                transactions = monthTransactions,
                savingsGoals = state.savingsGoals,
                periodLabel = selectedMonthLabel,
                taxSetAsidePercent = state.profile.taxSetAsidePercent
            )
        }
        val allCsv = remember(state.transactions, state.savingsGoals, state.profile.taxSetAsidePercent) {
            CsvExportUtils.buildExpensesAndSavingsCsv(
                transactions = state.transactions,
                savingsGoals = state.savingsGoals,
                periodLabel = "All History",
                taxSetAsidePercent = state.profile.taxSetAsidePercent
            )
        }
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export Expenses & Savings CSV") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Save a spreadsheet-ready .csv file to your device or share it directly — zero extra permissions needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = {
                            showExportDialog = false
                            pendingCsvContent = monthCsv
                            createCsvLauncher.launch(CsvExportUtils.suggestedFileName(selectedMonthLabel))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save $selectedMonthLabel (.csv)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            pendingCsvContent = allCsv
                            createCsvLauncher.launch(CsvExportUtils.suggestedFileName("all_history"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save All History (.csv)", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            CsvExportUtils.shareCsvText(
                                context = context,
                                title = "KindBudget — $selectedMonthLabel",
                                csvContent = monthCsv
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share $selectedMonthLabel CSV", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            showExportDialog = false
                            val monthIncome = monthTransactions
                                .filter { it.parsedEntryType() == TransactionEntryType.INCOME }
                                .sumOf { it.amount }
                            val monthRefunds = monthTransactions
                                .filter { it.parsedEntryType() == TransactionEntryType.REFUND }
                                .sumOf { it.amount }
                            val monthTaxDed = monthTransactions
                                .filter { it.isTaxDeductible }
                                .sumOf { it.amount }
                            val snapshotText = buildString {
                                appendLine("KindBudget Snapshot — $selectedMonthLabel")
                                appendLine("Net Spending: ${formatCurrency(monthTotalSpent)} (${monthTransactions.size} entries)")
                                if (monthIncome > 0.0) appendLine("Extra Income: +${formatCurrency(monthIncome)}")
                                if (monthRefunds > 0.0) appendLine("Refunds Credited: +${formatCurrency(monthRefunds)}")
                                if (monthTaxDed > 0.0) appendLine("Tax-Deductible Expenses: ${formatCurrency(monthTaxDed)}")
                                appendLine("Safe-to-Spend Today: ${formatCurrency(state.safeToSpendToday)}")
                            }.trim()
                            clipboardManager.setText(AnnotatedString(snapshotText))
                            onShowMessage("Copied $selectedMonthLabel snapshot to clipboard!")
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("copy_monthly_snapshot_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy Monthly Snapshot", maxLines = 1, softWrap = false)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun BudgetBucketCard(
    bucket: BudgetCategory,
    spent: Double,
    lowStimMode: Boolean,
    canMoveMoney: Boolean,
    onCoverOverage: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = LocalKindBudgetColors.current
    val ratio = if (bucket.monthlyLimit > 0.0) (spent / bucket.monthlyLimit).toFloat() else 0f
    val remaining = bucket.monthlyLimit - spent
    val cue = remember(bucket, spent) { evaluateBudgetLimitCue(bucket, spent) }
    val barColor = when (cue?.tier) {
        BudgetLimitTier.SHIFTED -> extended.gentleAlert
        BudgetLimitTier.NEAR_CAP -> extended.shieldLavender
        BudgetLimitTier.APPROACHING -> extended.sparkGold
        null -> MaterialTheme.colorScheme.primary
    }
    val cueChipBg = when (cue?.tier) {
        BudgetLimitTier.SHIFTED -> extended.gentleAlertContainer
        BudgetLimitTier.NEAR_CAP -> extended.shieldLavenderContainer
        BudgetLimitTier.APPROACHING -> extended.sparkGoldContainer
        null -> MaterialTheme.colorScheme.primaryContainer
    }
    val cueChipFg = when (cue?.tier) {
        BudgetLimitTier.SHIFTED -> extended.onGentleAlertContainer
        BudgetLimitTier.NEAR_CAP -> extended.onShieldLavenderContainer
        BudgetLimitTier.APPROACHING -> extended.onSparkGoldContainer
        null -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val cardBorder = cue?.let { BorderStroke(1.dp, barColor.copy(alpha = 0.35f)) }
        ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = cardBorder,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("budget_bucket_card_${bucket.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (cue != null) cueChipBg else MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconForKey(bucket.iconKey),
                        contentDescription = null,
                        tint = if (cue != null) barColor else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = bucket.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (cue != null) {
                            SubtleBreathingCueDot(
                                color = barColor,
                                lowStimMode = lowStimMode,
                                dotSize = 7.dp
                            )
                        }
                    }
                    Text(
                        text = cue?.shortChipLabel ?: shameFreeBudgetStatus(remaining, bucket.monthlyLimit),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (cue != null) cueChipFg else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${bucket.name} limit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${bucket.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            CalmBudgetCushionBar(
                progress = ratio.coerceIn(0f, 1f),
                fillColor = barColor,
                lowStimMode = lowStimMode,
                height = 9.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatCurrency(spent)} spent",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "of ${formatCurrency(bucket.monthlyLimit, false)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canMoveMoney && remaining < 0.0) {
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onCoverOverage,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cover_overage_${bucket.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Cover ${formatCurrency(-remaining, false)} from another bucket",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SpendTransactionCard(
    tx: SpendTransaction,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onEdit: () -> Unit,
    onDuplicate: () -> Unit = {},
    onDelete: () -> Unit
) {
    val extended = LocalKindBudgetColors.current
    val entryType = tx.parsedEntryType()
    val isCredit = entryType != TransactionEntryType.EXPENSE
    val mood = tx.parsedMoodTag()
    val pillBg = when {
        isCredit -> MaterialTheme.colorScheme.primaryContainer
        mood == MoodTag.PLANNED -> MaterialTheme.colorScheme.primaryContainer
        mood == MoodTag.ESSENTIAL -> MaterialTheme.colorScheme.surfaceVariant
        mood == MoodTag.TREAT -> extended.sparkGoldContainer
        else -> extended.shieldLavenderContainer
    }
    val pillFg = when {
        isCredit -> MaterialTheme.colorScheme.onPrimaryContainer
        mood == MoodTag.PLANNED -> MaterialTheme.colorScheme.onPrimaryContainer
        mood == MoodTag.ESSENTIAL -> MaterialTheme.colorScheme.onSurfaceVariant
        mood == MoodTag.TREAT -> extended.onSparkGoldContainer
        else -> extended.onShieldLavenderContainer
    }
    val badgeText = when (entryType) {
        TransactionEntryType.REFUND -> "Refund"
        TransactionEntryType.INCOME -> if (tx.isPreTaxIncome) "Pre-Tax Income" else "Income"
        TransactionEntryType.EXPENSE -> mood.label
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = if (selectionMode) onToggleSelect else onEdit)
            .testTag("spend_tx_card_${tx.id}")
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (selectionMode) 6.dp else 16.dp,
                top = 12.dp,
                bottom = 12.dp,
                end = 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(shape = RoundedCornerShape(10.dp), color = pillBg) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = pillFg,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (tx.isTaxDeductible) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = extended.sparkGoldContainer
                        ) {
                            Text(
                                text = "Tax",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = extended.onSparkGoldContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                val taxHint = tx.taxCategory?.takeIf { tx.isTaxDeductible && it.isNotBlank() }?.let { " • $it" }.orEmpty()
                Text(
                    text = "${tx.categoryName}$taxHint • ${formatShortDate(tx.occurredAtMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!tx.note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tx.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isCredit) "+${formatCurrency(tx.amount)}" else formatCurrency(tx.amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isCredit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (!selectionMode) {
                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("duplicate_tx_${tx.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Duplicate ${tx.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_tx_${tx.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${tx.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }
        }
    }
}

@Composable
private fun AddBudgetBucketDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, limit: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var limitText by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("groceries") }
    val iconChoices = listOf("groceries", "home", "sparkles", "coffee", "heart", "car", "umbrella")

    val parsedLimit = limitText.toDoubleOrNull()
    val valid = name.trim().isNotEmpty() && parsedLimit != null && parsedLimit > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Flexible Bucket") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Bucket name") },
                    placeholder = { Text("e.g., Cozy Treats & Hobbies") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Monthly target ($)") },
                    placeholder = { Text("250") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Pick an icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(iconChoices) { key ->
                        val active = key == selectedIcon
                        Surface(
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedIcon = key }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = iconForKey(key),
                                    contentDescription = key,
                                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedLimit?.let { onSave(name.trim(), selectedIcon, it) } },
                enabled = valid
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditBucketLimitDialog(
    bucket: BudgetCategory,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var limitText by remember(bucket.id) { mutableStateOf(bucket.monthlyLimit.toInt().toString()) }
    val parsed = limitText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust ${bucket.name}") },
        text = {
            OutlinedTextField(
                value = limitText,
                onValueChange = { limitText = it },
                label = { Text("New monthly target ($)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let(onSave) },
                enabled = parsed != null && parsed > 0.0
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EditTransactionDialog(
    tx: SpendTransaction,
    budgets: List<BudgetCategory>,
    taxAwareEnabled: Boolean,
    onDismiss: () -> Unit,
    onDuplicate: () -> Unit,
    onLogRefund: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        categoryId: String,
        categoryName: String,
        moodTag: MoodTag,
        note: String?,
        entryType: TransactionEntryType,
        isPreTaxIncome: Boolean,
        isTaxDeductible: Boolean,
        taxCategory: String?,
        occurredAtMillis: Long
    ) -> Unit
) {
    var title by remember(tx.id) { mutableStateOf(tx.title) }
    var amountText by remember(tx.id) { mutableStateOf("%.2f".format(tx.amount)) }
    var selectedCategoryName by remember(tx.id) { mutableStateOf(tx.categoryName) }
    var selectedMood by remember(tx.id) { mutableStateOf(tx.parsedMoodTag()) }
    var selectedEntryType by remember(tx.id) { mutableStateOf(tx.parsedEntryType()) }
    var isPreTaxIncome by remember(tx.id) { mutableStateOf(tx.isPreTaxIncome) }
    var isTaxDeductible by remember(tx.id) { mutableStateOf(tx.isTaxDeductible) }
    var selectedTaxCategory by remember(tx.id) { mutableStateOf(tx.taxCategory ?: TaxCategoryOptions.presets.first()) }
    var note by remember(tx.id) { mutableStateOf(tx.note.orEmpty()) }
    var occurredAtMillis by remember(tx.id) { mutableLongStateOf(tx.occurredAtMillis) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedAmount = evaluateAmountExpression(amountText)
    val showMathPreview = isMathExpression(amountText) && parsedAmount != null && parsedAmount > 0.0
    val valid = title.trim().isNotEmpty() && parsedAmount != null && parsedAmount > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Practical 1-tap shortcuts: Duplicate Today & Log Refund
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDuplicate,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("edit_dialog_duplicate_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Log Again", maxLines = 1, softWrap = false)
                    }
                    if (tx.parsedEntryType() == TransactionEntryType.EXPENSE) {
                        OutlinedButton(
                            onClick = onLogRefund,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("edit_dialog_refund_button")
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Log Refund", maxLines = 1, softWrap = false)
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionEntryType.entries.forEachIndexed { idx, type ->
                        SegmentedButton(
                            selected = selectedEntryType == type,
                            onClick = { selectedEntryType = type },
                            shape = SegmentedButtonDefaults.itemShape(idx, TransactionEntryType.entries.size)
                        ) {
                            Text(type.label, maxLines = 1, softWrap = false)
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Item, store, or source") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($)") },
                    supportingText = if (showMathPreview && parsedAmount != null) {
                        {
                            Text(
                                text = formatExpressionPreview(parsedAmount),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                // Date editor row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Date: ${formatShortDate(occurredAtMillis)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Change Date", maxLines = 1, softWrap = false)
                    }
                }
                if (selectedEntryType != TransactionEntryType.INCOME && budgets.isNotEmpty()) {
                    Text(
                        text = if (selectedEntryType == TransactionEntryType.REFUND) "Credit Back To Bucket" else "Budget Bucket",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        budgets.forEach { bucket ->
                            FilterChip(
                                selected = selectedCategoryName.equals(bucket.name, ignoreCase = true),
                                onClick = { selectedCategoryName = bucket.name },
                                label = { Text(bucket.name, maxLines = 1, softWrap = false) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        FilterChip(
                            selected = selectedCategoryName.equals("General", ignoreCase = true),
                            onClick = { selectedCategoryName = "General" },
                            label = { Text("General", maxLines = 1, softWrap = false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                if (selectedEntryType == TransactionEntryType.EXPENSE) {
                    Text(
                        text = "Mood Tag",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MoodTag.entries.forEach { tag ->
                            FilterChip(
                                selected = selectedMood == tag,
                                onClick = { selectedMood = tag },
                                label = { Text(tag.label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    if (taxAwareEnabled || isTaxDeductible) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tax-deductible write-off",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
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
                                TaxCategoryOptions.presets.forEach { preset ->
                                    FilterChip(
                                        selected = selectedTaxCategory == preset,
                                        onClick = { selectedTaxCategory = preset },
                                        label = { Text(preset, maxLines = 1, softWrap = false) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (selectedEntryType == TransactionEntryType.INCOME) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pre-tax / 1099 income",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Auto-reserves your tax set-aside %",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isPreTaxIncome,
                            onCheckedChange = { isPreTaxIncome = it }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(180) },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = parsedAmount ?: return@Button
                    val matched = budgets.firstOrNull {
                        it.name.equals(selectedCategoryName, ignoreCase = true)
                    }
                    val catId = if (selectedEntryType == TransactionEntryType.INCOME) "income" else (matched?.id ?: "general")
                    val catName = if (selectedEntryType == TransactionEntryType.INCOME) "Income" else (matched?.name ?: selectedCategoryName.ifBlank { "General" })
                    onSave(
                        title.trim(),
                        amt,
                        catId,
                        catName,
                        selectedMood,
                        note.trim().takeIf { it.isNotEmpty() },
                        selectedEntryType,
                        selectedEntryType == TransactionEntryType.INCOME && isPreTaxIncome,
                        selectedEntryType == TransactionEntryType.EXPENSE && isTaxDeductible,
                        if (selectedEntryType == TransactionEntryType.EXPENSE && isTaxDeductible) selectedTaxCategory else null,
                        occurredAtMillis
                    )
                },
                enabled = valid,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_transaction_save_button")
            ) {
                Text("Save Changes", maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = occurredAtMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            occurredAtMillis = utcPickerMillisToLocalNoon(utcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun EndOfMonthRolloverCard(
    unspentRoom: Double,
    hasSavingsJars: Boolean,
    onSweepToSavings: () -> Unit,
    onRolloverToBucket: () -> Unit
) {
    val extended = LocalKindBudgetColors.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = extended.sparkGoldContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, extended.sparkGold.copy(alpha = 0.30f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("eom_rollover_sweep_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(extended.sparkGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = extended.sparkGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatCurrency(unspentRoom, false)} Unspent Bucket Room",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = extended.onSparkGoldContainer
                    )
                    Text(
                        text = "Sweep extra cushion into a Savings Jar or roll it over into a bucket.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.onSparkGoldContainer.copy(alpha = 0.85f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasSavingsJars) {
                    Button(
                        onClick = onSweepToSavings,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("sweep_to_savings_button")
                    ) {
                        Text("Sweep to Jar", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = onRolloverToBucket,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("rollover_to_bucket_button")
                ) {
                    Text("Roll Over Room", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SweepUnspentToSavingsDialog(
    unspentRoom: Double,
    savingsGoals: List<SavingsGoal>,
    onDismiss: () -> Unit,
    onConfirm: (SavingsGoal, Double) -> Unit
) {
    var selectedGoalId by remember { mutableStateOf(savingsGoals.first().id) }
    var amountText by remember { mutableStateOf("%.0f".format(unspentRoom.coerceAtMost(500.0))) }
    val amount = amountText.toDoubleOrNull()
    val selectedGoal = savingsGoals.firstOrNull { it.id == selectedGoalId } ?: savingsGoals.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("1-Tap Savings Sweep") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Move unspent bucket cushion (${formatCurrency(unspentRoom, false)} available) into a Savings Jar for +35 Sparks!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    savingsGoals.forEach { goal ->
                        FilterChip(
                            selected = goal.id == selectedGoal.id,
                            onClick = { selectedGoalId = goal.id },
                            label = { Text(goal.name, maxLines = 1, softWrap = false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount to sweep ($)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { amount?.let { onConfirm(selectedGoal, it) } },
                enabled = amount != null && amount > 0.0,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Sweep Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RolloverSurplusToBucketDialog(
    unspentRoom: Double,
    budgets: List<BudgetCategory>,
    onDismiss: () -> Unit,
    onConfirm: (BudgetCategory, Double) -> Unit
) {
    var selectedBucketId by remember { mutableStateOf(budgets.first().id) }
    var amountText by remember { mutableStateOf("%.0f".format((unspentRoom * 0.5).coerceAtLeast(10.0))) }
    val amount = amountText.toDoubleOrNull()
    val selectedBucket = budgets.firstOrNull { it.id == selectedBucketId } ?: budgets.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Roll Over Bucket Cushion") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Add unspent room to a bucket's monthly target so your leftover cushion carries forward.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    budgets.forEach { bucket ->
                        FilterChip(
                            selected = bucket.id == selectedBucket.id,
                            onClick = { selectedBucketId = bucket.id },
                            label = { Text(bucket.name, maxLines = 1, softWrap = false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Cushion to roll over ($)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { amount?.let { onConfirm(selectedBucket, it) } },
                enabled = amount != null && amount > 0.0,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Roll Over")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        }
    )
}
