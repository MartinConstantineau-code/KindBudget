package com.example.data

import android.util.Log
import com.example.finance.BudgetMoney
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Standalone Firestore repository for real user accounts (Chequing, Credit Card, Savings, Cash)
 * under `/users/{userId}/cashAccounts/{accountId}`.
 */
class CashAccountRepository(private val db: FirebaseFirestore) {

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to manage your accounts.")

    private fun accountsCollection(userId: String) =
        db.collection("users").document(userId).collection("cashAccounts")

    fun observeAccounts(userId: String): Flow<List<CashAccount>> =
        accountsCollection(userId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CashAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                Log.w(TAG, "Cash accounts stream paused", error)
                emit(emptyList())
            }

    suspend fun addAccount(
        name: String,
        type: CashAccountType,
        balance: Double,
        creditLimit: Double = 0.0,
        defaultAccount: Boolean = false
    ): String {
        val uid = requireUserId()
        val cleanName = name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Account name cannot be empty." }
        val balanceCents = BudgetMoney.exactSignedCents(balance)
        require(kotlin.math.abs(balanceCents) <= 1_000_000_000L) { "Account balance is too large." }
        if (type.isLiability) require(balanceCents >= 0L) { "Credit card balance cannot be negative." }
        val limitCents = BudgetMoney.nonNegativeCents(creditLimit)
        require(limitCents <= 1_000_000_000L) { "Credit limit is too large." }
        val safeBalance = BudgetMoney.dollars(balanceCents)
        val safeLimit = BudgetMoney.dollars(limitCents)
        val docRef = accountsCollection(uid).document()
        val nowMillis = System.currentTimeMillis()
        try {
            docRef.set(
                hashMapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "accountType" to type.name,
                    "balance" to safeBalance,
                    "creditLimit" to safeLimit,
                    "defaultAccount" to defaultAccount,
                    "lastReconciledAtMillis" to nowMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            return docRef.id
        } catch (e: Exception) {
            throw handleFirestoreError(e, "addAccount")
        }
    }

    /**
     * Reconciles an account to [actualBalance] inside a transaction and returns the delta
     * (`actualBalance - previousBalance`) so the caller can optionally record an adjustment entry.
     */
    suspend fun reconcileBalance(accountId: String, actualBalance: Double): Double {
        val uid = requireUserId()
        val ref = accountsCollection(uid).document(accountId)
        val nowMillis = System.currentTimeMillis()
        try {
            return db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Account no longer exists.")
                val type = CashAccountType.fromRaw(snap.getString("accountType"))
                val previousCents = BudgetMoney.signedCents(snap.getDouble("balance") ?: 0.0)
                val actualCents = BudgetMoney.exactSignedCents(actualBalance)
                require(kotlin.math.abs(actualCents) <= 1_000_000_000L) { "Account balance is too large." }
                if (type.isLiability) require(actualCents >= 0L) { "Credit card balance cannot be negative." }
                val clamped = BudgetMoney.dollars(actualCents)
                tx.update(
                    ref,
                    mapOf(
                        "balance" to clamped,
                        "lastReconciledAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                BudgetMoney.dollars(actualCents - previousCents)
            }.await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "reconcileBalance")
        }
    }

    /**
     * Records a credit card payment from a liquid chequing/cash account to a credit card account
     * inside a single Firestore transaction so both balances stay in sync atomically.
     */
    suspend fun recordCreditCardPayment(
        fromLiquidAccountId: String,
        toCreditCardId: String,
        amount: Double
    ) {
        val uid = requireUserId()
        val paymentCents = BudgetMoney.positiveCents(amount)
        require(paymentCents <= 1_000_000_000L) { "Payment is too large." }
        val fromRef = accountsCollection(uid).document(fromLiquidAccountId)
        val toRef = accountsCollection(uid).document(toCreditCardId)
        try {
            db.runTransaction { tx ->
                val fromSnap = tx.get(fromRef)
                val toSnap = tx.get(toRef)
                if (!fromSnap.exists() || !toSnap.exists()) {
                    throw IllegalStateException("Select both a chequing account and a credit card.")
                }
                val fromType = CashAccountType.fromRaw(fromSnap.getString("accountType"))
                val toType = CashAccountType.fromRaw(toSnap.getString("accountType"))
                if (!fromType.isLiquidSpendingCash || toType != CashAccountType.CREDIT_CARD) {
                    throw IllegalStateException("Choose a chequing or cash account and a credit card.")
                }
                val fromCents = BudgetMoney.signedCents(fromSnap.getDouble("balance") ?: 0.0)
                val cardCents = BudgetMoney.signedCents((toSnap.getDouble("balance") ?: 0.0).coerceAtLeast(0.0))
                if (cardCents <= 0L) {
                    throw IllegalStateException("This credit card has no balance to pay.")
                }
                if (paymentCents > cardCents) {
                    throw IllegalStateException("Payment cannot be more than the credit card balance.")
                }
                val nextFromCents = fromCents - paymentCents
                val nextCardCents = cardCents - paymentCents
                val fromName = fromSnap.getString("name")?.trim().orEmpty().ifBlank { "Account" }
                val toName = toSnap.getString("name")?.trim().orEmpty().ifBlank { "Credit Card" }
                val txRef = db.collection("users").document(uid).collection("transactions").document()
                val nowMillis = System.currentTimeMillis()
                tx.update(
                    fromRef,
                    mapOf(
                        "balance" to BudgetMoney.dollars(nextFromCents),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    toRef,
                    mapOf(
                        "balance" to BudgetMoney.dollars(nextCardCents),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Card payment: $toName".take(80),
                        "amount" to BudgetMoney.dollars(paymentCents),
                        "categoryId" to "transfer",
                        "categoryName" to "Transfer",
                        "moodTag" to MoodTag.PLANNED.name,
                        "note" to "Paid $toName from $fromName".take(200),
                        "occurredAtMillis" to nowMillis,
                        "entryType" to TransactionEntryType.TRANSFER.name,
                        "isPreTaxIncome" to false,
                        "isTaxDeductible" to false,
                        "accountId" to fromLiquidAccountId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "recordCreditCardPayment")
        }
    }

    /**
     * Deletes an account and its recurring schedules in one batch. Historical transactions are kept:
     * once the account document is gone they remain activity records rather than balance mutations.
     */
    suspend fun deleteAccount(accountId: String, linkedRecurringRuleIds: List<String> = emptyList()) {
        val uid = requireUserId()
        require(linkedRecurringRuleIds.size <= 450) { "Too many schedules are linked to this account." }
        try {
            val batch = db.batch()
            batch.delete(accountsCollection(uid).document(accountId))
            linkedRecurringRuleIds.distinct().forEach { ruleId ->
                batch.delete(db.collection("users").document(uid).collection("recurringRules").document(ruleId))
            }
            batch.commit().await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "deleteAccount")
        }
    }

    private fun handleFirestoreError(e: Exception, op: String): Exception {
        if (e is FirebaseFirestoreException) {
            Log.e(TAG, "Firestore error in $op: ${e.code}", e)
            return when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    IllegalStateException("Account sync permissions are updating. Please retry in a moment.")
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    IllegalStateException("Connection paused. Your account update will retry when online.")
                else -> IllegalStateException(e.message ?: "Could not update account right now.")
            }
        }
        return e
    }

    companion object {
        private const val TAG = "CashAccountRepository"
    }
}
