package com.example

import com.example.data.KindBudgetCoreRepository
import com.example.data.MoodTag
import com.example.finance.BudgetMoney
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Shared user-visible behavior expected from every core repository backend. Backend-specific
 * subclasses supply a signed-in/isolated owner; these tests avoid backend metadata and compare
 * domain outcomes only.
 */
abstract class KindBudgetCoreRepositoryBehaviorTest {
  protected data class RepositorySubject(
    val repository: KindBudgetCoreRepository,
    val ownerId: String,
  )

  protected abstract suspend fun newSubject(): RepositorySubject

  protected fun behaviorTest(block: suspend () -> Unit): Unit = runBlocking { block() }

  protected fun <T> Result<T>.requireSuccess(): T {
    assertTrue(exceptionOrNull()?.stackTraceToString() ?: "operation failed", isSuccess)
    return getOrThrow()
  }

  @Test
  fun `profile creation and exact preference update survive observation`() = behaviorTest {
    val (repository, ownerId) = newSubject()

    repository.ensureUserProfile(ownerId, " Shared Tester ").requireSuccess()
    repository.updatePreferences(
      ownerId,
      monthlyIncome = 4321.55,
      onboardingCompleted = true,
    ).requireSuccess()

    val snapshot = withTimeout(10_000) {
      repository.observeUserProfile(ownerId).first { it.value != null }
    }
    val profile = snapshot.value
    assertNotNull(profile)
    assertEquals("Shared Tester", profile!!.displayName)
    assertEquals(4321.55, profile.monthlyIncome, 0.000001)
    assertTrue(profile.onboardingCompleted)
  }

  @Test
  fun `budget transfer preserves exact cents and failed transfer is atomic`() = behaviorTest {
    val (repository, ownerId) = newSubject()
    val foodId = repository.addBudgetCategory(ownerId, "Food", "groceries", "sage", 100.0).requireSuccess()
    val funId = repository.addBudgetCategory(ownerId, "Fun", "sparkles", "honey", 50.0).requireSuccess()

    val initial = withTimeout(10_000) {
      repository.observeBudgets(ownerId).first { snapshot ->
        snapshot.value.count { it.id == foodId || it.id == funId } == 2
      }
    }.value
    val food = initial.single { it.id == foodId }
    val funBudget = initial.single { it.id == funId }

    repository.transferBudgetBetweenBuckets(ownerId, food, funBudget, 25.37).requireSuccess()
    val afterSuccess = withTimeout(10_000) {
      repository.observeBudgets(ownerId).first { snapshot ->
        snapshot.value.single { it.id == foodId }.monthlyLimitCents() == 7463L &&
          snapshot.value.single { it.id == funId }.monthlyLimitCents() == 7537L
      }
    }.value
    val updatedFood = afterSuccess.single { it.id == foodId }
    val updatedFun = afterSuccess.single { it.id == funId }

    assertTrue(repository.transferBudgetBetweenBuckets(ownerId, updatedFood, updatedFun, 74.64).isFailure)
    val afterFailure = withTimeout(10_000) {
      repository.observeBudgets(ownerId).first { it.value.isNotEmpty() }
    }.value
    assertEquals(7463L, afterFailure.single { it.id == foodId }.monthlyLimitCents())
    assertEquals(7537L, afterFailure.single { it.id == funId }.monthlyLimitCents())
  }

  @Test
  fun `transaction lifecycle rejects fractional cents and preserves exact amounts`() = behaviorTest {
    val (repository, ownerId) = newSubject()

    assertTrue(
      repository.addTransaction(
        userId = ownerId,
        title = "Fractional cent",
        amount = 12.345,
        categoryId = "general",
        categoryName = "General",
        moodTag = MoodTag.PLANNED,
        note = null,
      ).isFailure
    )

    val transactionId = repository.addTransaction(
      userId = ownerId,
      title = "Groceries",
      amount = 4321.55,
      categoryId = "food",
      categoryName = "Food",
      moodTag = MoodTag.ESSENTIAL,
      note = null,
    ).requireSuccess()

    val added = withTimeout(10_000) {
      repository.observeTransactions(ownerId).first { snapshot -> snapshot.value.any { it.id == transactionId } }
    }.value.single { it.id == transactionId }
    assertEquals(4321.55, added.amount, 0.000001)

    repository.updateTransaction(
      userId = ownerId,
      transactionId = transactionId,
      title = "Groceries corrected",
      amount = 10.57,
      categoryId = "food",
      categoryName = "Food",
      moodTag = MoodTag.ESSENTIAL,
      note = "corrected",
    ).requireSuccess()
    val updated = withTimeout(10_000) {
      repository.observeTransactions(ownerId).first { snapshot ->
        snapshot.value.singleOrNull { it.id == transactionId }?.amountCents() == 1057L
      }
    }.value.single { it.id == transactionId }
    assertEquals("Groceries corrected", updated.title)

    repository.deleteTransaction(ownerId, transactionId).requireSuccess()
    withTimeout(10_000) {
      repository.observeTransactions(ownerId).first { snapshot -> snapshot.value.none { it.id == transactionId } }
    }
  }

  @Test
  fun `savings contribution and reversal preserve exact cents`() = behaviorTest {
    val (repository, ownerId) = newSubject()
    val goalId = repository.addSavingsGoal(ownerId, "Emergency", "savings", 100.0, 10.25).requireSuccess()
    val initial = withTimeout(10_000) {
      repository.observeSavingsGoals(ownerId).first { snapshot -> snapshot.value.any { it.id == goalId } }
    }.value.single { it.id == goalId }

    repository.contributeToSavingsGoal(ownerId, initial, 0.57).requireSuccess()
    val afterDeposit = withTimeout(10_000) {
      repository.observeSavingsGoals(ownerId).first { snapshot ->
        snapshot.value.singleOrNull { it.id == goalId }?.currentAmountCents() == 1082L
      }
    }.value.single { it.id == goalId }
    assertEquals(10.82, afterDeposit.currentAmount, 0.000001)

    repository.revertSavingsContribution(ownerId, goalId, 0.57).requireSuccess()
    val afterRevert = withTimeout(10_000) {
      repository.observeSavingsGoals(ownerId).first { snapshot ->
        snapshot.value.singleOrNull { it.id == goalId }?.currentAmountCents() == 1025L
      }
    }.value.single { it.id == goalId }
    assertEquals(10.25, afterRevert.currentAmount, 0.000001)
  }

  @Test
  fun `debt payment writes linked transaction and reversal restores both records`() = behaviorTest {
    val (repository, ownerId) = newSubject()
    val debtId = repository.addDebt(
      userId = ownerId,
      name = "Card",
      originalBalance = 100.0,
      currentBalance = 100.0,
      aprPercent = 19.99,
      minimumPayment = 10.0,
      dueDayOfMonth = 15,
    ).requireSuccess()
    val debt = withTimeout(10_000) {
      repository.observeDebts(ownerId).first { snapshot -> snapshot.value.any { it.id == debtId } }
    }.value.single { it.id == debtId }

    val outcome = repository.logDebtPayment(
      userId = ownerId,
      debt = debt,
      paymentAmount = 25.37,
      balanceReductionAmount = 25.37,
    ).requireSuccess()
    assertNotNull(outcome.createdTransactionId)
    assertEquals(25.37, outcome.balanceReductionAmount, 0.000001)

    val updatedDebt = withTimeout(10_000) {
      repository.observeDebts(ownerId).first { snapshot ->
        snapshot.value.singleOrNull { it.id == debtId }?.let { BudgetMoney.cents(it.currentBalance) } == 7463L
      }
    }.value.single { it.id == debtId }
    assertEquals(74.63, updatedDebt.currentBalance, 0.000001)
    withTimeout(10_000) {
      repository.observeTransactions(ownerId).first { snapshot ->
        snapshot.value.any { it.id == outcome.createdTransactionId && it.linkedDebtId == debtId && it.amountCents() == 2537L }
      }
    }

    repository.revertDebtPayment(
      userId = ownerId,
      debtId = debtId,
      amountToAddBack = outcome.balanceReductionAmount,
      linkedTransactionId = outcome.createdTransactionId,
      previousLastPaidMonthKey = outcome.previousLastPaidMonthKey,
    ).requireSuccess()
    withTimeout(10_000) {
      repository.observeDebts(ownerId).first { snapshot ->
        snapshot.value.singleOrNull { it.id == debtId }?.let { BudgetMoney.cents(it.currentBalance) } == 10_000L
      }
    }
    withTimeout(10_000) {
      repository.observeTransactions(ownerId).first { snapshot ->
        snapshot.value.none { it.id == outcome.createdTransactionId }
      }
    }
  }

  @Test
  fun `handling a bill logs at most one expense for the current month`() = behaviorTest {
    val (repository, ownerId) = newSubject()
    val reminderId = repository.addSubscriptionReminder(
      userId = ownerId,
      name = "Internet",
      amount = 65.49,
      dueDayOfMonth = 20,
      isFreeTrial = false,
      trialEndMillis = 0L,
    ).requireSuccess()
    val reminder = withTimeout(10_000) {
      repository.observeReminders(ownerId).first { snapshot -> snapshot.value.any { it.id == reminderId } }
    }.value.single { it.id == reminderId }

    val first = repository.handleBill(ownerId, reminder, logExpense = true, categoryId = "bills", categoryName = "Bills").requireSuccess()
    assertTrue(first.changed)
    assertNotNull(first.expense)

    val second = repository.handleBill(ownerId, reminder, logExpense = true, categoryId = "bills", categoryName = "Bills").requireSuccess()
    assertFalse(second.changed)
    val transactions = withTimeout(10_000) {
      repository.observeTransactions(ownerId).first { snapshot -> snapshot.value.isNotEmpty() }
    }.value.filter { it.title == "Internet" }
    assertEquals(1, transactions.size)
    assertEquals(65.49, transactions.single().amount, 0.000001)
  }

}
