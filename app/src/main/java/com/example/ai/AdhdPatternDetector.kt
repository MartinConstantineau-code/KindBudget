package com.example.ai

import com.example.data.MoodTag
import com.example.data.SpendTransaction
import com.example.data.TransactionEntryType
import com.example.finance.BudgetMoney
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AdhdPatternKind {
    LATE_NIGHT,
    WEEKEND_DRIFT,
    DOPAMINE_DRIPS,
    RECURRING_DRAIN,
    TAX_READY
}

data class AdhdSpendingPattern(
    val id: String,
    val kind: AdhdPatternKind,
    val title: String,
    val headlineMetric: String,
    val gentleInsight: String,
    val tinyIdea: String
)

/**
 * 100% On-device deterministic ADHD spending pattern detector.
 * Surfaces shame-free, high-signal observations from recent logged transactions
 * (late-night impulses, weekend drift, small dopamine drips, frequent spots, tax wins).
 */
object AdhdPatternDetector {

    private const val DEFAULT_WINDOW_DAYS = 60

    fun analyze(
        transactions: List<SpendTransaction>,
        taxAwareEnabled: Boolean = false,
        nowMillis: Long? = null,
        windowDays: Int = DEFAULT_WINDOW_DAYS
    ): List<AdhdSpendingPattern> {
        val allExpenses = transactions.filter {
            it.parsedEntryType() == TransactionEntryType.EXPENSE && it.occurredAtMillis > 0L
        }
        if (allExpenses.isEmpty()) return emptyList()

        val referenceMillis = nowMillis ?: allExpenses.maxOf { it.occurredAtMillis }
        val cutoffMillis = referenceMillis - TimeUnit.DAYS.toMillis(windowDays.coerceAtLeast(1).toLong())
        val expenses = allExpenses.filter { it.occurredAtMillis in cutoffMillis..referenceMillis }
        if (expenses.isEmpty()) return emptyList()

        val patterns = mutableListOf<AdhdSpendingPattern>()
        val cal = Calendar.getInstance()

        // 1. Late-Night Treats & Impulses (9 PM .. 4:59 AM)
        // Avoid false alarms from a single late-night ESSENTIAL purchase (e.g. pharmacy or utility autopay).
        val lateNight = expenses.filter { tx ->
            cal.timeInMillis = tx.occurredAtMillis
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            hour >= 21 || hour < 5
        }
        val lateImpulseOrTreat = lateNight.count {
            it.parsedMoodTag() == MoodTag.IMPULSE || it.parsedMoodTag() == MoodTag.TREAT
        }
        if (lateNight.size >= 2 || lateImpulseOrTreat >= 1) {
            val lateTotal = BudgetMoney.dollars(BudgetMoney.sumSafe(lateNight.map { it.amount }))
            patterns.add(
                AdhdSpendingPattern(
                    id = "late_night",
                    kind = AdhdPatternKind.LATE_NIGHT,
                    title = "Late-Night Brain Fog Spends",
                    headlineMetric = "${lateNight.size}x after 9 PM • $${"%.0f".format(Locale.US, lateTotal)}",
                    gentleInsight = if (lateImpulseOrTreat > 0) {
                        "Tired ADHD brains crave easy dopamine late at night ($lateImpulseOrTreat were treats or impulses)."
                    } else {
                        "A cluster of your purchases happen after 9 PM when executive energy is lowest."
                    },
                    tinyIdea = "Try pausing cart checkouts past 9 PM in Impulse Shield for 12 hours."
                )
            )
        }

        // 2. Small Dopamine Drips (under $15)
        val smallDrips = expenses.filter {
            it.amount.isFinite() && it.amount >= 0.01 && BudgetMoney.cents(it.amount) < 1500L
        }
        if (smallDrips.size >= 3) {
            val dripTotal = BudgetMoney.dollars(BudgetMoney.sumSafe(smallDrips.map { it.amount }))
            patterns.add(
                AdhdSpendingPattern(
                    id = "dopamine_drips",
                    kind = AdhdPatternKind.DOPAMINE_DRIPS,
                    title = "Small Dopamine Drips",
                    headlineMetric = "${smallDrips.size} buys under $15 • $${"%.0f".format(Locale.US, dripTotal)}",
                    gentleInsight = "Little pick-me-ups feel invisible one by one, yet quietly add up to $${"%.0f".format(Locale.US, dripTotal)}.",
                    tinyIdea = "Give yourself a guilt-free weekly Fun & Dopamine allowance so treats stay joyful."
                )
            )
        }

        // 3. Weekend vs Weekday Drift (averaged over actual elapsed calendar weekend vs weekday days in span)
        var weekendCents = 0L
        var weekdayCents = 0L
        val zone = ZoneId.systemDefault()
        val earliestDate = Instant.ofEpochMilli(expenses.minOf { it.occurredAtMillis }).atZone(zone).toLocalDate()
        val latestDate = Instant.ofEpochMilli(expenses.maxOf { it.occurredAtMillis }).atZone(zone).toLocalDate()
        var hasWeekendSpend = false
        var hasWeekdaySpend = false

        expenses.forEach { tx ->
            if (!tx.amount.isFinite() || tx.amount <= 0.0) return@forEach
            val dow = Instant.ofEpochMilli(tx.occurredAtMillis).atZone(zone).toLocalDate().dayOfWeek
            val cents = BudgetMoney.cents(tx.amount)
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
                weekendCents += cents
                hasWeekendSpend = true
            } else {
                weekdayCents += cents
                hasWeekdaySpend = true
            }
        }
        if (hasWeekendSpend && hasWeekdaySpend) {
            var elapsedWeekendDays = 0
            var elapsedWeekdayDays = 0
            var cursor = earliestDate
            while (!cursor.isAfter(latestDate)) {
                if (cursor.dayOfWeek == DayOfWeek.SATURDAY || cursor.dayOfWeek == DayOfWeek.SUNDAY) {
                    elapsedWeekendDays++
                } else {
                    elapsedWeekdayDays++
                }
                cursor = cursor.plusDays(1)
            }
            val avgWeekend = BudgetMoney.dollars(weekendCents) / elapsedWeekendDays.coerceAtLeast(1)
            val avgWeekday = BudgetMoney.dollars(weekdayCents) / elapsedWeekdayDays.coerceAtLeast(1)
            if (avgWeekend > avgWeekday * 1.25 && avgWeekend >= 20.0) {
                val ratio = (avgWeekend / avgWeekday.coerceAtLeast(1.0))
                patterns.add(
                    AdhdSpendingPattern(
                        id = "weekend_drift",
                        kind = AdhdPatternKind.WEEKEND_DRIFT,
                        title = "Weekend Tempo Shift",
                        headlineMetric = "${"%.1f".format(Locale.US, ratio)}x higher on Sat/Sun",
                        gentleInsight = "Your weekend days average $${"%.0f".format(Locale.US, avgWeekend)} vs. $${"%.0f".format(Locale.US, avgWeekday)} on weekdays.",
                        tinyIdea = "Do a 60-second Check-In on Friday afternoon to pick a calm weekend cushion."
                    )
                )
            }
        }

        // 4. Most Frequent Spot
        val topSpot = expenses
            .groupBy { it.title.trim().lowercase(Locale.US) }
            .values
            .filter { it.size >= 2 }
            .maxByOrNull { list -> BudgetMoney.sumSafe(list.map { it.amount }) }
        if (topSpot != null) {
            val spotTotal = BudgetMoney.dollars(BudgetMoney.sumSafe(topSpot.map { it.amount }))
            val displayName = topSpot.maxByOrNull { it.occurredAtMillis }?.title ?: topSpot.first().title
            patterns.add(
                AdhdSpendingPattern(
                    id = "top_spot",
                    kind = AdhdPatternKind.RECURRING_DRAIN,
                    title = "Familiar Go-To Spot",
                    headlineMetric = "$displayName • ${topSpot.size}x ($${"%.0f".format(Locale.US, spotTotal)})",
                    gentleInsight = "Routines are soothing for ADHD brains — $displayName is your most repeated stop.",
                    tinyIdea = "Keep it in your Favorites or set a mini-cushion so it never feels like a surprise."
                )
            )
        }

        // 5. Tax-review receipt tracking (current year / active window)
        if (taxAwareEnabled) {
            val deductibles = expenses.filter { it.isTaxDeductible }
            if (deductibles.isNotEmpty()) {
                val dedTotal = BudgetMoney.dollars(BudgetMoney.sumSafe(deductibles.map { it.amount }))
                patterns.add(
                    AdhdSpendingPattern(
                        id = "tax_wins",
                        kind = AdhdPatternKind.TAX_READY,
                        title = "Tax-Time Peace of Mind",
                        headlineMetric = "${deductibles.size} flagged receipts • $${"%.0f".format(Locale.US, dedTotal)}",
                        gentleInsight = "Every tagged deduction now saves hours of receipt-hunting stress next spring.",
                        tinyIdea = "Export your Tax-Ready CSV anytime from Insights or Settings."
                    )
                )
            }
        }

        return patterns.take(4)
    }
}
