package com.example.ai

import com.example.data.MoodTag
import com.example.data.SpendTransaction
import com.example.data.TransactionEntryType
import java.util.Calendar
import java.util.Locale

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
 * Surfaces shame-free, high-signal observations from real logged transactions
 * (late-night impulses, weekend drift, small dopamine drips, frequent spots, tax wins).
 */
object AdhdPatternDetector {

    fun analyze(
        transactions: List<SpendTransaction>,
        taxAwareEnabled: Boolean = false
    ): List<AdhdSpendingPattern> {
        val expenses = transactions.filter { it.parsedEntryType() == TransactionEntryType.EXPENSE }
        if (expenses.isEmpty()) return emptyList()

        val patterns = mutableListOf<AdhdSpendingPattern>()
        val cal = Calendar.getInstance()

        // 1. Late-Night Treats & Impulses (9 PM .. 4:59 AM)
        val lateNight = expenses.filter { tx ->
            if (tx.occurredAtMillis <= 0L) return@filter false
            cal.timeInMillis = tx.occurredAtMillis
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            hour >= 21 || hour < 5
        }
        if (lateNight.isNotEmpty()) {
            val lateTotal = lateNight.sumOf { it.amount }
            val lateImpulseOrTreat = lateNight.count {
                it.parsedMoodTag() == MoodTag.IMPULSE || it.parsedMoodTag() == MoodTag.TREAT
            }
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
        val smallDrips = expenses.filter { it.amount >= 0.01 && it.amount < 15.0 }
        if (smallDrips.size >= 3) {
            val dripTotal = smallDrips.sumOf { it.amount }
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

        // 3. Weekend vs Weekday Drift
        var weekendTotal = 0.0
        var weekdayTotal = 0.0
        val weekendDays = mutableSetOf<String>()
        val weekdayDays = mutableSetOf<String>()
        expenses.forEach { tx ->
            if (tx.occurredAtMillis <= 0L) return@forEach
            cal.timeInMillis = tx.occurredAtMillis
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
            if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
                weekendTotal += tx.amount
                weekendDays.add(dayKey)
            } else {
                weekdayTotal += tx.amount
                weekdayDays.add(dayKey)
            }
        }
        if (weekendDays.isNotEmpty() && weekdayDays.isNotEmpty()) {
            val avgWeekend = weekendTotal / weekendDays.size
            val avgWeekday = weekdayTotal / weekdayDays.size
            if (avgWeekend > avgWeekday * 1.25 && avgWeekend >= 20.0) {
                val ratio = (avgWeekend / avgWeekday.coerceAtLeast(1.0))
                patterns.add(
                    AdhdSpendingPattern(
                        id = "weekend_drift",
                        kind = AdhdPatternKind.WEEKEND_DRIFT,
                        title = "Weekend Tempo Shift",
                        headlineMetric = "${"%.1f".format(Locale.US, ratio)}x higher on Sat/Sun",
                        gentleInsight = "Your active weekend days average $${"%.0f".format(Locale.US, avgWeekend)} vs. $${"%.0f".format(Locale.US, avgWeekday)} on weekdays.",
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
            .maxByOrNull { list -> list.sumOf { it.amount } }
        if (topSpot != null) {
            val spotTotal = topSpot.sumOf { it.amount }
            val displayName = topSpot.first().title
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

        // 5. Tax-review receipt tracking
        if (taxAwareEnabled) {
            val deductibles = expenses.filter { it.isTaxDeductible }
            if (deductibles.isNotEmpty()) {
                val dedTotal = deductibles.sumOf { it.amount }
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
