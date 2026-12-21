package com.example.ai

import com.example.data.DebtItem
import com.example.data.SpendTransaction
import com.example.data.SubscriptionReminder
import com.example.data.TransactionEntryType
import com.example.data.currentCalendarMonthKey
import com.example.data.localDayDifference
import com.example.data.startOfLocalDayMillis
import com.example.finance.BudgetMoney
import com.example.finance.PaydayObligations
import java.time.Instant
import java.time.ZoneId
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

enum class RadarKind {
    FREE_TRIAL,
    TRACKED_BILL,
    DEBT_DUE,
    DETECTED_RECURRING
}

data class RadarAlert(
    val id: String,
    val title: String,
    val amount: Double,
    val daysUntil: Int?,
    val subtitle: String,
    val kind: RadarKind,
    val needsAttentionSoon: Boolean,
    val sourceReminder: SubscriptionReminder? = null,
    val sourceDebt: DebtItem? = null
)

data class AdhdTaxRadarSummary(
    val alerts: List<RadarAlert>,
    val urgentCount: Int,
    val monthlyRecurringTotal: Double,
    val detectedRecurringCount: Int,
    val monthlyBillsOnlyTotal: Double = monthlyRecurringTotal
)

/**
 * 100% On-Device local pattern detection for the ADHD Tax & Subscription Radar.
 * Combines user-tracked trials/bills, upcoming unpaid debt due dates, and locally detected
 * recurring transactions so nothing sneaks up as an accidental late fee or forgotten trial.
 */
object AdhdTaxRadarEngine {

    // Narrow, high-precision recurring service keywords (avoiding broad retail words like "apple", "amazon", "water", "phone").
    private val subscriptionKeywords = listOf(
        "netflix", "spotify", "hulu", "disney", "icloud", "youtube premium", "apple one",
        "apple music", "amazon prime", "prime video", "gym", "fitness", "membership",
        "subscription", "free trial", "adobe", "chatgpt", "openai", "claude",
        "internet", "mobile plan", "cell plan", "insurance", "rent", "loyer",
        "utilities", "hydro", "electric", "patreon", "audible", "dropbox",
        "rogers", "bell", "telus", "fido", "koodo", "videotron"
    )

    fun analyze(
        reminders: List<SubscriptionReminder>,
        debts: List<DebtItem>,
        transactions: List<SpendTransaction>,
        nowMillis: Long = System.currentTimeMillis()
    ): AdhdTaxRadarSummary {
        val alerts = mutableListOf<RadarAlert>()
        val monthKey = currentCalendarMonthKey(nowMillis)
        val today = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate()

        // 1. User-tracked Free Trials & Recurring Bills (monthly bills auto-reset each new month)
        val unhandledReminders = reminders.filter { !it.isHandledForMonth(monthKey) }
        unhandledReminders.forEach { rem ->
            val billDue = PaydayObligations.dueDate(YearMonth.from(today), rem.dueDayOfMonth.coerceIn(1L, 31L).toInt())
            val daysLeft = if (rem.isFreeTrial && rem.trialEndMillis > 0L) {
                val diff = rem.trialEndMillis - nowMillis
                if (diff <= 0L) 0 else TimeUnit.MILLISECONDS.toDays(diff).toInt() + 1
            } else {
                ChronoUnit.DAYS.between(today, billDue).toInt().coerceAtLeast(0)
            }
            val soon = daysLeft <= 5
            val label = when {
                rem.isFreeTrial && daysLeft == 0 -> "Free trial ends today — cancel or keep mindfully"
                rem.isFreeTrial -> "Free trial ends in ${daysLeft}d — decide before auto-charge"
                billDue < today -> "Earlier due date this month — verify whether still unpaid"
                daysLeft == 0 -> "Renews today — gentle heads-up"
                else -> "Renews in ${daysLeft}d (day ${rem.dueDayOfMonth})"
            }
            alerts.add(
                RadarAlert(
                    id = "rem_${rem.id}",
                    title = rem.name,
                    amount = rem.amount,
                    daysUntil = daysLeft,
                    subtitle = label,
                    kind = if (rem.isFreeTrial) RadarKind.FREE_TRIAL else RadarKind.TRACKED_BILL,
                    needsAttentionSoon = soon,
                    sourceReminder = rem
                )
            )
        }

        // 2. Upcoming Debt Due Dates (within 10 days, excluding debts already paid this month or paid off)
        debts.filter { !it.isPaidForMonth(monthKey) }.forEach { debt ->
            val daysLeft = PaydayObligations.daysUntilNextDue(today, debt.dueDayOfMonth.coerceIn(1L, 31L).toInt())
            if (daysLeft <= 10) {
                alerts.add(
                    RadarAlert(
                        id = "debt_${debt.id}",
                        title = "${debt.name} (Min Pay)",
                        amount = if (debt.minimumPayment > 0.0) debt.minimumPayment else debt.currentBalance,
                        daysUntil = daysLeft,
                        subtitle = if (daysLeft == 0) {
                            "Due today — log payment to avoid late fee"
                        } else {
                            "Due in ${daysLeft}d — calm reminder before due date"
                        },
                        kind = RadarKind.DEBT_DUE,
                        needsAttentionSoon = daysLeft <= 4,
                        sourceDebt = debt
                    )
                )
            }
        }

        // 3. Local On-Device Pattern Detection from Transaction History (past/present expenses only)
        val trackedNames = reminders.map { normalizeName(it.name) }.toSet()
        val grouped = transactions
            .filter {
                it.parsedEntryType() == TransactionEntryType.EXPENSE &&
                    it.occurredAtMillis in 1L..nowMillis
            }
            .groupBy { normalizeName(it.title) }
        var detectedCount = 0

        grouped.forEach { (normKey, list) ->
            if (normKey.isBlank() || trackedNames.contains(normKey)) return@forEach
            val avgCents = BudgetMoney.sumSafe(list.map { it.amount }) / list.size.coerceAtLeast(1)
            val avgAmount = BudgetMoney.dollars(avgCents)
            val matchesKeyword = subscriptionKeywords.any { kw -> normKey.contains(kw) }
            val hasRecurringCadence = hasRecurringSpacing(list)
            val similarAmounts = list.size >= 2 &&
                hasRecurringCadence &&
                list.all { abs(it.amount - avgAmount) <= maxOf(3.0, avgAmount * 0.15) }

            if (similarAmounts || matchesKeyword) {
                detectedCount++
                val sample = list.maxByOrNull { it.occurredAtMillis } ?: list.first()
                val subtitle = if (similarAmounts) {
                    "Spotted ${list.size}x locally (~$${"%.0f".format(Locale.US, avgAmount)}) — track on radar?"
                } else {
                    "Looks like a recurring subscription — tap to track due day"
                }
                alerts.add(
                    RadarAlert(
                        id = "det_$normKey",
                        title = sample.title,
                        amount = avgAmount,
                        daysUntil = null,
                        subtitle = subtitle,
                        kind = RadarKind.DETECTED_RECURRING,
                        needsAttentionSoon = false
                    )
                )
            }
        }

        val sorted = alerts.sortedWith(
            compareByDescending<RadarAlert> { it.needsAttentionSoon }
                .thenBy { it.daysUntil ?: 999 }
                .thenByDescending { it.amount }
        )

        val monthlyTotal = BudgetMoney.dollars(BudgetMoney.sumSafe(unhandledReminders.map { it.amount }))
        val monthlyBillsOnly = BudgetMoney.dollars(
            BudgetMoney.sumSafe(unhandledReminders.filter { !it.isFreeTrial }.map { it.amount })
        )
        val urgentCount = sorted.count { it.needsAttentionSoon }

        return AdhdTaxRadarSummary(
            alerts = sorted,
            urgentCount = urgentCount,
            monthlyRecurringTotal = monthlyTotal,
            detectedRecurringCount = detectedCount,
            monthlyBillsOnlyTotal = monthlyBillsOnly
        )
    }

    /**
     * Requires at least two occurrences separated by a plausible recurring cadence (5..45 days)
     * so two coffees bought on the same day or back-to-back days are not flagged as a subscription.
     */
    private fun hasRecurringSpacing(list: List<SpendTransaction>): Boolean {
        val sortedDays = list
            .map { startOfLocalDayMillis(it.occurredAtMillis) }
            .distinct()
            .sorted()
        if (sortedDays.size < 2) return false
        for (i in 1 until sortedDays.size) {
            val gapDays = localDayDifference(sortedDays[i - 1], sortedDays[i])
            if (gapDays in 5..45) return true
        }
        return false
    }

    private fun normalizeName(raw: String): String =
        raw.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9 ]"), "").trim()
}
