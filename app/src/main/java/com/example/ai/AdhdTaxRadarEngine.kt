package com.example.ai

import com.example.data.DebtItem
import com.example.data.SpendTransaction
import com.example.data.SubscriptionReminder
import com.example.data.TransactionEntryType
import com.example.data.currentCalendarMonthKey
import com.example.finance.PaydayObligations
import java.time.Instant
import java.time.ZoneId
import java.time.YearMonth
import java.time.temporal.ChronoUnit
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
    val detectedRecurringCount: Int
)

/**
 * 100% On-Device local pattern detection for the ADHD Tax & Subscription Radar.
 * Combines user-tracked trials/bills, upcoming debt due dates, and locally detected
 * recurring transactions so nothing sneaks up as an accidental late fee or forgotten trial.
 */
object AdhdTaxRadarEngine {

    private val subscriptionKeywords = listOf(
        "netflix", "spotify", "hulu", "disney", "apple", "icloud", "youtube", "prime",
        "amazon", "gym", "fitness", "membership", "subscription", "trial", "adobe",
        "chatgpt", "openai", "claude", "internet", "phone", "mobile", "insurance",
        "rent", "utilities", "electric", "water", "patreon", "audible", "dropbox"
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
        reminders.filter { !it.isHandledForMonth(monthKey) }.forEach { rem ->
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

        // 2. Upcoming Debt Due Dates (within 10 days)
        debts.filter { !it.paidOff }.forEach { debt ->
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

        // 3. Local On-Device Pattern Detection from Transaction History (expenses only)
        val trackedNames = reminders.map { normalizeName(it.name) }.toSet()
        val grouped = transactions
            .filter { it.parsedEntryType() == TransactionEntryType.EXPENSE }
            .groupBy { normalizeName(it.title) }
        var detectedCount = 0

        grouped.forEach { (normKey, list) ->
            if (normKey.isBlank() || trackedNames.contains(normKey)) return@forEach
            val avgAmount = list.map { it.amount }.average()
            val similarAmounts = list.size >= 2 && list.all { abs(it.amount - avgAmount) <= maxOf(3.0, avgAmount * 0.15) }
            val matchesKeyword = subscriptionKeywords.any { kw -> normKey.contains(kw) }

            if (similarAmounts || matchesKeyword) {
                detectedCount++
                val sample = list.first()
                val subtitle = if (similarAmounts) {
                    "Spotted ${list.size}x locally (~$${"%.0f".format(avgAmount)}) — track on radar?"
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

        val monthlyTotal = reminders.filter { !it.isHandledForMonth(monthKey) }.sumOf { it.amount }
        val urgentCount = sorted.count { it.needsAttentionSoon }

        return AdhdTaxRadarSummary(
            alerts = sorted,
            urgentCount = urgentCount,
            monthlyRecurringTotal = monthlyTotal,
            detectedRecurringCount = detectedCount
        )
    }

    private fun normalizeName(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9 ]"), "").trim()
}
