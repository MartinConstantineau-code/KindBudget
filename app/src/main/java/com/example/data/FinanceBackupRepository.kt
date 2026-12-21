package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.Date

internal data class BackupPreview(val backup: FinanceBackup, val missing: Int, val existing: Int)

internal class BackupPartialRestoreException(
    val createdCount: Int,
    val rolledBackCount: Int,
    val remainingCount: Int,
    cause: Throwable
) : Exception(cause)

internal fun backupRestorePayload(record: BackupRecord, uid: String): Map<String, Any?> {
    val decoded = record.fields.mapValues { (key, value) ->
        when (key) {
            "createdAt", "updatedAt" -> Timestamp(Date((value as Number).toLong()))
            "occurredAtMillis", "targetDateMillis", "dueDayOfMonth", "trialEndMillis", "highestMilestonePct", "amountCents", "dateDay", "revision", "lastReconciledAtMillis", "nextDueAtMillis", "accountBalanceDeltaCents" ->
                (value as Number).toLong()
            else -> value
        }
    }
    // Firestore forecast create rules start recreated documents at revision 1; the original
    // edit token is harmless because a missing document has no concurrent version to protect.
    val normalized = if (record.collection == BackupCollection.FORECAST_EVENTS) decoded + ("revision" to 1L) else decoded
    return if (record.collection.registered) normalized else normalized + ("userId" to uid)
}

/** All restored documents must still pass the ordinary owner-only Firestore create rules. */
internal class FinanceBackupRepository(context: Context, private val uid: String) {
    private val db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    private fun checkOwner() { check(FirebaseAuth.getInstance().currentUser?.uid == uid) }
    private fun collection(path: String) = db.collection("users").document(uid).collection(path)

    private suspend fun confirmed(path: String): List<DocumentSnapshot> {
        checkOwner()
        val result = withTimeout(20_000) { collection(path).get(Source.SERVER).await() }
        check(!result.metadata.isFromCache && !result.metadata.hasPendingWrites()) { "Sync data before making a backup." }
        checkOwner()
        return result.documents
    }

    suspend fun collect(): FinanceBackup {
        val rows = mutableListOf<BackupRecord>()
        for ((path, types) in BackupCollection.entries.groupBy { it.path }) {
            for (doc in confirmed(path)) {
                val type = if (types.size == 1) types.first() else when (doc.getString("recordType")) {
                    "account" -> BackupCollection.REGISTERED_ACCOUNTS
                    "entry" -> BackupCollection.REGISTERED_ENTRIES
                    "room" -> continue // contribution-room statements deliberately never restored
                    else -> error("Unknown registered record")
                }
                val source = requireNotNull(doc.data)
                val fields = source.filterKeys { it in type.allowedFields }.mapValues { (_, v) ->
                    if (v is Timestamp) v.toDate().time else v
                }.toMutableMap()
                // Canonicalize older field spellings used by earlier versions.
                if (type == BackupCollection.TRANSACTIONS) {
                    if ("isPreTaxIncome" !in fields) source["preTaxIncome"]?.let { fields["isPreTaxIncome"] = it }
                    if ("isTaxDeductible" !in fields) source["taxDeductible"]?.let { fields["isTaxDeductible"] = it }
                }
                if (type == BackupCollection.REMINDERS && "isFreeTrial" !in fields)
                    source["freeTrial"]?.let { fields["isFreeTrial"] = it }
                rows += BackupRecord(type, doc.id, fields).also { it.validate() }
                require(rows.size <= FinanceBackupCodec.MAX_RECORDS)
            }
        }
        checkOwner()
        return FinanceBackup(uid, System.currentTimeMillis(), rows).also { it.validate() }
    }

    suspend fun preview(backup: FinanceBackup): BackupPreview {
        checkOwner()
        backup.validate()
        require(backup.owner == uid) { "This backup belongs to a different account." }
        var existing = 0
        for ((path, records) in backup.records.groupBy { it.collection.path }) {
            val ids = confirmed(path).map { it.id }.toHashSet()
            existing += records.count { it.id in ids }
        }
        return BackupPreview(backup, backup.records.size - existing, existing)
    }

    /** Create missing IDs only; existing data wins, including changes made after preview.
     * Registered accounts are committed before entries (rules require pre-existing accounts).
     * Clear the matching room check in the same transaction as each restored entry.
     * Earlier confirmed batches remain if a later one fails. Re-preview to resume safely.
     */
    suspend fun restore(backup: FinanceBackup): Int {
        checkOwner()
        backup.validate()
        require(backup.owner == uid)
        val createdRefs = mutableListOf<DocumentReference>()
        try {
            for ((type, rows) in backup.records.groupBy { it.collection }.toSortedMap()) {
                val records = collection(type.path)
                for (chunk in rows.chunked(if (type == BackupCollection.REGISTERED_ENTRIES) 1 else 50)) {
                    checkOwner()
                    val addedRefs = withTimeout(30_000) {
                        db.runTransaction { tx ->
                            checkOwner()
                            val missing = chunk.filter { !tx.get(records.document(it.id)).exists() }
                            if (type == BackupCollection.REGISTERED_ENTRIES && missing.isNotEmpty()) {
                                val row = missing.single()
                                val account = tx.get(records.document(row.fields.getValue("accountId") as String))
                                require(account.getString("recordType") == "account" && account.getString("type") == row.fields["type"])
                                val room = records.document("room_" + row.fields["type"])
                                tx.get(room)
                                tx.delete(room)
                            }
                            missing.map { row ->
                                val ref = records.document(row.id)
                                tx.set(ref, backupRestorePayload(row, uid))
                                ref
                            }
                        }.await()
                    }
                    createdRefs.addAll(addedRefs)
                }
            }
            checkOwner()
            return createdRefs.size
        } catch (e: Exception) {
            if (e is CancellationException && e !is TimeoutCancellationException) throw e
            if (createdRefs.isNotEmpty()) {
                var rolledBack = 0
                try {
                    checkOwner()
                    createdRefs.asReversed().chunked(400).forEach { batchRefs ->
                        val batch = db.batch()
                        batchRefs.forEach { batch.delete(it) }
                        withTimeout(20_000) { batch.commit().await() }
                        rolledBack += batchRefs.size
                    }
                } catch (rollbackError: Exception) {
                    if (rollbackError is CancellationException && rollbackError !is TimeoutCancellationException) {
                        throw rollbackError
                    }
                }
                throw BackupPartialRestoreException(
                    createdCount = createdRefs.size,
                    rolledBackCount = rolledBack,
                    remainingCount = (createdRefs.size - rolledBack).coerceAtLeast(0),
                    cause = e
                )
            }
            throw e
        }
    }
}
