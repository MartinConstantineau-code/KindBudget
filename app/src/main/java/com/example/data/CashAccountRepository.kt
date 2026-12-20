package com.example.data

import android.util.Log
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
import kotlin.math.abs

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
        val safeBalance = if (type.isLiability) balance.coerceIn(0.0, 10_000_000.0)
        else balance.coerceIn(-10_000_000.0, 10_000_000.0)
        val safeLimit = creditLimit.coerceIn(0.0, 10_000_000.0)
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
                val previous = snap.getDouble("balance") ?: 0.0
                val clamped = if (type.isLiability) actualBalance.coerceIn(0.0, 10_000_000.0)
                else actualBalance.coerceIn(-10_000_000.0, 10_000_000.0)
                tx.update(
                    ref,
                    mapOf(
                        "balance" to clamped,
                        "lastReconciledAtMillis" to nowMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                clamped - previous
            }.await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "reconcileBalance")
        }
    }

    suspend fun adjustBalanceForTransaction(
        accountId: String,
        amount: Double,
        entryType: TransactionEntryType
    ) {
        if (accountId.isBlank() || amount <= 0.0) return
        val uid = requireUserId()
        val ref = accountsCollection(uid).document(accountId)
        try {
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val acct = snap.toObject(CashAccount::class.java) ?: return@runTransaction null
                val nextBalance = applyTransactionToAccountBalance(acct, amount, entryType)
                tx.update(
                    ref,
                    mapOf(
                        "balance" to nextBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "adjustBalanceForTransaction")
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
        val safeAmount = amount.coerceIn(0.01, 10_000_000.0)
        val fromRef = accountsCollection(uid).document(fromLiquidAccountId)
        val toRef = accountsCollection(uid).document(toCreditCardId)
        try {
            db.runTransaction { tx ->
                val fromSnap = tx.get(fromRef)
                val toSnap = tx.get(toRef)
                if (!fromSnap.exists() || !toSnap.exists()) {
                    throw IllegalStateException("Select both a chequing account and a credit card.")
                }
                val fromBal = fromSnap.getDouble("balance") ?: 0.0
                val cardBal = (toSnap.getDouble("balance") ?: 0.0).coerceAtLeast(0.0)
                val actualPay = safeAmount.coerceAtMost(cardBal.coerceAtLeast(safeAmount))
                val nextFrom = fromBal - actualPay
                val nextCard = (cardBal - actualPay).coerceAtLeast(0.0)
                tx.update(
                    fromRef,
                    mapOf(
                        "balance" to (if (abs(nextFrom) < 0.005) 0.0 else nextFrom),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    toRef,
                    mapOf(
                        "balance" to (if (abs(nextCard) < 0.005) 0.0 else nextCard),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "recordCreditCardPayment")
        }
    }

    suspend fun deleteAccount(accountId: String) {
        val uid = requireUserId()
        try {
            accountsCollection(uid).document(accountId).delete().await()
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
