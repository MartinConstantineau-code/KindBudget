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

/**
 * Standalone Firestore repository for scheduled auto-logging recurring bills and paychecks
 * under `/users/{userId}/recurringRules/{ruleId}`.
 */
class RecurringRuleRepository(private val db: FirebaseFirestore) {

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to manage recurring schedules.")

    private fun rulesCollection(userId: String) =
        db.collection("users").document(userId).collection("recurringRules")

    fun observeRules(userId: String): Flow<List<RecurringRule>> =
        rulesCollection(userId)
            .orderBy("nextDueAtMillis", Query.Direction.ASCENDING)
            .snapshots(MetadataChanges.INCLUDE)
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(RecurringRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            }
            .catch { error ->
                Log.w(TAG, "Recurring rules stream paused", error)
                emit(emptyList())
            }

    suspend fun addRule(
        title: String,
        amount: Double,
        entryType: TransactionEntryType,
        categoryId: String,
        categoryName: String,
        accountId: String,
        cadence: RecurringCadence,
        nextDueAtMillis: Long,
        autoLogEnabled: Boolean = true
    ): String {
        val uid = requireUserId()
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Schedule title cannot be empty." }
        require(amount > 0.0 && amount <= 1_000_000.0) { "Amount must be greater than zero." }
        val docRef = rulesCollection(uid).document()
        try {
            docRef.set(
                hashMapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "entryType" to entryType.name,
                    "categoryId" to categoryId.ifBlank { "general" }.take(128),
                    "categoryName" to categoryName.ifBlank { "General" }.take(40),
                    "accountId" to accountId.take(128),
                    "cadence" to cadence.name,
                    "nextDueAtMillis" to nextDueAtMillis.coerceAtLeast(1L),
                    "autoLogEnabled" to autoLogEnabled,
                    "active" to true,
                    "lastLoggedPeriodKey" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            return docRef.id
        } catch (e: Exception) {
            throw handleFirestoreError(e, "addRule")
        }
    }

    /**
     * Atomically marks [ruleId] as logged for [periodKey] and advances `nextDueAtMillis`.
     * Returns true ONLY if this call claimed the period (prevents double-logging across devices/restarts).
     */
    suspend fun claimAndAdvanceOccurrence(
        ruleId: String,
        expectedPeriodKey: String,
        nextDueAtMillis: Long
    ): Boolean {
        val uid = requireUserId()
        val ref = rulesCollection(uid).document(ruleId)
        try {
            return db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction false
                val active = snap.getBoolean("active") ?: true
                if (!active) return@runTransaction false
                val lastKey = snap.getString("lastLoggedPeriodKey").orEmpty()
                if (lastKey == expectedPeriodKey) return@runTransaction false
                tx.update(
                    ref,
                    mapOf(
                        "lastLoggedPeriodKey" to expectedPeriodKey,
                        "nextDueAtMillis" to nextDueAtMillis.coerceAtLeast(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }.await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "claimAndAdvanceOccurrence")
        }
    }

    suspend fun skipNextOccurrence(ruleId: String, nextDueAtMillis: Long) {
        val uid = requireUserId()
        try {
            rulesCollection(uid).document(ruleId).update(
                mapOf(
                    "nextDueAtMillis" to nextDueAtMillis.coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "skipNextOccurrence")
        }
    }

    suspend fun setAutoLogEnabled(ruleId: String, enabled: Boolean) {
        val uid = requireUserId()
        try {
            rulesCollection(uid).document(ruleId).update(
                mapOf(
                    "autoLogEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "setAutoLogEnabled")
        }
    }

    suspend fun deleteRule(ruleId: String) {
        val uid = requireUserId()
        try {
            rulesCollection(uid).document(ruleId).delete().await()
        } catch (e: Exception) {
            throw handleFirestoreError(e, "deleteRule")
        }
    }

    private fun handleFirestoreError(e: Exception, op: String): Exception {
        if (e is FirebaseFirestoreException) {
            Log.e(TAG, "Firestore error in $op: ${e.code}", e)
            return when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    IllegalStateException("Schedule sync permissions are updating. Please retry in a moment.")
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    IllegalStateException("Connection paused. Your recurring schedule will sync when online.")
                else -> IllegalStateException(e.message ?: "Could not update schedule right now.")
            }
        }
        return e
    }

    companion object {
        private const val TAG = "RecurringRuleRepository"
    }
}
