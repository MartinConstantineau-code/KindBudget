package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

enum class CashAccountType(val label: String, val shortLabel: String) {
    CHEQUING("Chequing", "Chequing"),
    CREDIT_CARD("Credit Card", "Card"),
    SAVINGS("Savings", "Savings"),
    CASH("Cash", "Cash");

    val isLiability: Boolean
        get() = this == CREDIT_CARD

    val isLiquidSpendingCash: Boolean
        get() = this == CHEQUING || this == CASH

    companion object {
        fun fromRaw(raw: String?): CashAccountType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CHEQUING
    }
}

@Keep
@IgnoreExtraProperties
data class CashAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val accountType: String = CashAccountType.CHEQUING.name,
    /**
     * For CHEQUING, SAVINGS, CASH: current positive cash balance on hand (may be negative for overdraft).
     * For CREDIT_CARD: current amount owed (>= 0.0).
     */
    val balance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val defaultAccount: Boolean = false,
    val lastReconciledAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): CashAccountType = CashAccountType.fromRaw(accountType)
}

data class AccountSummary(
    val totalLiquidCash: Double,
    val totalSavingsCash: Double,
    val totalCreditCardOwed: Double,
    val creditCardPayoffReserve: Double,
    val creditCardShortfall: Double,
    val netSpendableCash: Double
) {
    val hasCreditCardBalance: Boolean get() = totalCreditCardOwed > 0.005
    val isCreditCardCovered: Boolean get() = creditCardShortfall <= 0.005
    val coverageFraction: Float
        get() = if (totalCreditCardOwed <= 0.005) 1f
        else (creditCardPayoffReserve / totalCreditCardOwed).toFloat().coerceIn(0f, 1f)
}

fun computeAccountSummary(accounts: List<CashAccount>): AccountSummary {
    var liquid = 0.0
    var savings = 0.0
    var ccOwed = 0.0
    for (account in accounts) {
        if (!account.balance.isFinite()) continue
        when (account.parsedType()) {
            CashAccountType.CHEQUING, CashAccountType.CASH -> liquid += account.balance
            CashAccountType.SAVINGS -> savings += account.balance
            CashAccountType.CREDIT_CARD -> ccOwed += account.balance.coerceAtLeast(0.0)
        }
    }
    val positiveLiquid = liquid.coerceAtLeast(0.0)
    val reserve = min(positiveLiquid, ccOwed)
    val shortfall = (ccOwed - positiveLiquid).coerceAtLeast(0.0)
    val netSpendable = liquid - ccOwed
    return AccountSummary(
        totalLiquidCash = roundCents(liquid),
        totalSavingsCash = roundCents(savings),
        totalCreditCardOwed = roundCents(ccOwed),
        creditCardPayoffReserve = roundCents(reserve),
        creditCardShortfall = roundCents(shortfall),
        netSpendableCash = roundCents(netSpendable)
    )
}

/**
 * Returns the updated balance for [account] after logging a transaction of [amount] with [entryType].
 * - Liquid/Savings accounts: EXPENSE decreases balance; INCOME / REFUND increases balance.
 * - Credit Card accounts: EXPENSE increases balance owed; REFUND / INCOME decreases balance owed (floored at 0).
 */
fun applyTransactionToAccountBalance(
    account: CashAccount,
    amount: Double,
    entryType: TransactionEntryType
): Double {
    val safeAmount = amount.coerceAtLeast(0.0)
    val updated = if (account.parsedType().isLiability) {
        when (entryType) {
            TransactionEntryType.EXPENSE -> account.balance.coerceAtLeast(0.0) + safeAmount
            TransactionEntryType.REFUND, TransactionEntryType.INCOME ->
                (account.balance.coerceAtLeast(0.0) - safeAmount).coerceAtLeast(0.0)
        }
    } else {
        when (entryType) {
            TransactionEntryType.EXPENSE -> account.balance - safeAmount
            TransactionEntryType.REFUND, TransactionEntryType.INCOME -> account.balance + safeAmount
        }
    }
    return roundCents(updated)
}

enum class RecurringCadence(val label: String, val shortLabel: String) {
    WEEKLY("Weekly", "Weekly"),
    BIWEEKLY("Every 2 weeks", "Biweekly"),
    SEMIMONTHLY("Twice a month (1st & 15th)", "Semi-mo"),
    MONTHLY("Monthly", "Monthly");

    companion object {
        fun fromRaw(raw: String?): RecurringCadence =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

@Keep
@IgnoreExtraProperties
data class RecurringRule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val entryType: String = TransactionEntryType.EXPENSE.name,
    val categoryId: String = "",
    val categoryName: String = "General",
    val accountId: String = "",
    val cadence: String = RecurringCadence.MONTHLY.name,
    val nextDueAtMillis: Long = 0L,
    val autoLogEnabled: Boolean = true,
    val active: Boolean = true,
    val lastLoggedPeriodKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedEntryType(): TransactionEntryType = TransactionEntryType.fromRaw(entryType)
    fun parsedCadence(): RecurringCadence = RecurringCadence.fromRaw(cadence)
}

fun recurringPeriodKey(dueMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = dueMillis }
    return "%04d-%02d-%02d".format(
        Locale.US,
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun startOfLocalDayMillis(timeMillis: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = timeMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun noonOfLocalDayMillis(year: Int, monthOneBased: Int, dayOfMonth: Int): Long {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, (monthOneBased - 1).coerceIn(0, 11))
        val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
        set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

/**
 * Advances [currentDueMillis] by one [cadence] interval, preserving local noon to avoid DST drift.
 */
fun advanceNextDueMillis(currentDueMillis: Long, cadence: RecurringCadence): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = currentDueMillis
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    when (cadence) {
        RecurringCadence.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
        RecurringCadence.BIWEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 14)
        RecurringCadence.SEMIMONTHLY -> {
            val day = cal.get(Calendar.DAY_OF_MONTH)
            if (day < 15) {
                cal.set(Calendar.DAY_OF_MONTH, 15)
            } else {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, 1)
            }
        }
        RecurringCadence.MONTHLY -> {
            val desiredDay = cal.get(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, 1)
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, min(desiredDay, maxDay))
        }
    }
    return cal.timeInMillis
}

data class NextPaydayInfo(
    val title: String,
    val amount: Double,
    val daysUntil: Int,
    val dueAtMillis: Long
)

/**
 * Finds the nearest upcoming active INCOME recurring rule and returns inclusive days until payday
 * (0 = today, 1 = tomorrow, etc.), or null if the user has not scheduled a recurring paycheck.
 */
fun findNextPayday(
    rules: List<RecurringRule>,
    nowMillis: Long = System.currentTimeMillis()
): NextPaydayInfo? {
    val todayStart = startOfLocalDayMillis(nowMillis)
    val paychecks = rules.filter {
        it.active &&
            it.parsedEntryType() == TransactionEntryType.INCOME &&
            it.nextDueAtMillis > 0L
    }
    if (paychecks.isEmpty()) return null
    val nearest = paychecks.minByOrNull { it.nextDueAtMillis } ?: return null
    val dueDayStart = startOfLocalDayMillis(nearest.nextDueAtMillis)
    val rawDiffDays = ((dueDayStart - todayStart) / 86_400_000L).toInt()
    val daysUntil = max(0, rawDiffDays)
    return NextPaydayInfo(
        title = nearest.title,
        amount = nearest.amount,
        daysUntil = daysUntil,
        dueAtMillis = nearest.nextDueAtMillis
    )
}

/**
 * Computes a payday-aware daily Safe-to-Spend estimate when the user has scheduled a paycheck
 * sooner than month-end, while never inflating beyond the remaining budget.
 */
fun computePaydayAwareDailyPace(
    remainingThisMonth: Double,
    daysLeftInMonth: Int,
    daysUntilNextPayday: Int?
): Double {
    if (!remainingThisMonth.isFinite() || remainingThisMonth <= 0.0) return 0.0
    val safeMonthDays = daysLeftInMonth.coerceAtLeast(1)
    val windowDays = if (daysUntilNextPayday != null && daysUntilNextPayday in 0 until safeMonthDays) {
        (daysUntilNextPayday + 1).coerceAtLeast(1)
    } else {
        safeMonthDays
    }
    return roundCents(remainingThisMonth / windowDays.toDouble())
}

/**
 * Returns rules that are due on or before today (local end-of-day) and have not yet logged for their due date.
 */
fun findDueAutoLogRules(
    rules: List<RecurringRule>,
    nowMillis: Long = System.currentTimeMillis()
): List<RecurringRule> {
    val endOfToday = startOfLocalDayMillis(nowMillis) + 86_400_000L - 1L
    return rules.filter { rule ->
        rule.active &&
            rule.autoLogEnabled &&
            rule.amount > 0.0 &&
            rule.nextDueAtMillis in 1L..endOfToday &&
            rule.lastLoggedPeriodKey != recurringPeriodKey(rule.nextDueAtMillis)
    }
}

private fun roundCents(value: Double): Double {
    if (!value.isFinite()) return 0.0
    val rounded = (value * 100.0).roundToLong() / 100.0
    return if (abs(rounded) < 0.005) 0.0 else rounded
}
