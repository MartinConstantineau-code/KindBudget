package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject

object LocalSyncStates {
    const val LOCAL_ONLY = "LOCAL_ONLY"
    const val PENDING_SYNC = "PENDING_SYNC"
    const val SYNCED = "SYNCED"
    const val CONFLICT = "CONFLICT"
}

object LocalMutationOperations {
    const val UPSERT = "UPSERT"
    const val DELETE = "DELETE"
}

object LocalFinanceCollections {
    const val PROFILE = "profile"
    const val BUDGETS = "budgets"
    const val TRANSACTIONS = "transactions"
    const val SAVINGS_GOALS = "savingsGoals"
    const val DEBTS = "debts"
    const val IMPULSE_ITEMS = "impulseItems"
    const val REMINDERS = "reminders"
    const val COACH_MESSAGES = "coachMessages"
    const val CASH_ACCOUNTS = "cashAccounts"
    const val RECURRING_RULES = "recurringRules"
}

@Entity(
    tableName = "local_documents",
    primaryKeys = ["ownerId", "collection", "documentId"],
    indices = [Index(value = ["ownerId", "collection", "updatedAtMillis"])]
)
data class LocalDocumentEntity(
    val ownerId: String,
    val collection: String,
    val documentId: String,
    val payloadJson: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val revision: Long,
    val syncState: String,
    val deleted: Boolean,
)

@Entity(tableName = "local_mutations", indices = [Index(value = ["ownerId", "createdAtMillis"])])
data class LocalMutationEntity(
    @PrimaryKey val mutationId: String,
    val ownerId: String,
    val collection: String,
    val documentId: String,
    val operation: String,
    val payloadJson: String?,
    val baseRevision: Long,
    val createdAtMillis: Long,
    val attemptCount: Long = 0L,
    val lastAttemptAtMillis: Long = 0L,
    val lastError: String? = null,
)

@Dao
interface LocalFinanceDao {
    @Query("SELECT * FROM local_documents WHERE ownerId = :ownerId AND collection = :collection AND deleted = 0")
    fun observeDocuments(ownerId: String, collection: String): Flow<List<LocalDocumentEntity>>

    @Query("SELECT * FROM local_documents WHERE ownerId = :ownerId AND collection = :collection AND deleted = 0")
    suspend fun listDocuments(ownerId: String, collection: String): List<LocalDocumentEntity>

    @Query("SELECT * FROM local_documents WHERE ownerId = :ownerId ORDER BY collection ASC, documentId ASC")
    suspend fun listAllDocuments(ownerId: String): List<LocalDocumentEntity>

    @Query("SELECT * FROM local_documents WHERE ownerId = :ownerId AND collection = :collection AND documentId = :documentId LIMIT 1")
    suspend fun getDocument(ownerId: String, collection: String, documentId: String): LocalDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDocument(document: LocalDocumentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMutation(mutation: LocalMutationEntity)

    @Query("SELECT * FROM local_mutations WHERE ownerId = :ownerId ORDER BY createdAtMillis ASC, rowid ASC LIMIT :limit")
    suspend fun pendingMutations(ownerId: String, limit: Int): List<LocalMutationEntity>

    @Query("SELECT COUNT(*) FROM local_mutations WHERE ownerId = :ownerId")
    fun observePendingMutationCount(ownerId: String): Flow<Long>

    @Query("DELETE FROM local_mutations WHERE mutationId = :mutationId")
    suspend fun acknowledgeMutation(mutationId: String)

    @Query("UPDATE local_mutations SET attemptCount = attemptCount + 1, lastAttemptAtMillis = :attemptedAtMillis, lastError = :error WHERE mutationId = :mutationId")
    suspend fun recordMutationFailure(mutationId: String, attemptedAtMillis: Long, error: String?)
}

@Database(
    entities = [LocalDocumentEntity::class, LocalMutationEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class LocalFinanceDatabase : RoomDatabase() {
    abstract fun dao(): LocalFinanceDao

    companion object {
        @Volatile private var instance: LocalFinanceDatabase? = null

        fun get(context: Context): LocalFinanceDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                LocalFinanceDatabase::class.java,
                "kindbudget-local.db",
            )
                .openHelperFactory(LocalDatabaseEncryption.prepareAndCreateFactory(context.applicationContext))
                .build().also { instance = it }
        }
    }
}

data class LocalDocumentWrite(
    val collection: String,
    val documentId: String,
    val payload: JSONObject,
)

data class LocalDocumentDelete(
    val collection: String,
    val documentId: String,
)

/**
 * Read/write handle bound to one owner inside one Room transaction. Repository code uses this
 * for multi-document financial invariants; callers must not retain it after the transaction ends.
 */
class LocalFinanceTransaction internal constructor(
    private val dao: LocalFinanceDao,
    private val ownerId: String,
    private val nowMillis: Long,
) {
    suspend fun listDocuments(collection: String): List<LocalDocumentEntity> {
        requireValidCollection(collection)
        return dao.listDocuments(ownerId, collection)
    }

    suspend fun getDocument(collection: String, documentId: String): LocalDocumentEntity? {
        requireValidCollection(collection)
        requireValidDocumentId(documentId)
        return dao.getDocument(ownerId, collection, documentId)?.takeUnless { it.deleted }
    }

    suspend fun getAnyDocument(collection: String, documentId: String): LocalDocumentEntity? {
        requireValidCollection(collection)
        requireValidDocumentId(documentId)
        return dao.getDocument(ownerId, collection, documentId)
    }

    suspend fun restoreDocument(
        collection: String,
        documentId: String,
        payload: JSONObject,
        createdAtMillis: Long,
        updatedAtMillis: Long,
        revision: Long,
        deleted: Boolean,
    ) {
        requireValidCollection(collection)
        requireValidDocumentId(documentId)
        requireValidPayload(payload)
        require(createdAtMillis >= 1L && createdAtMillis <= updatedAtMillis && revision in 1..1_000_000_000L) { "Invalid restored document metadata" }
        val document = LocalDocumentEntity(
            ownerId = ownerId,
            collection = collection,
            documentId = documentId,
            payloadJson = payload.toString(),
            createdAtMillis = createdAtMillis,
            updatedAtMillis = updatedAtMillis,
            revision = revision,
            syncState = LocalSyncStates.PENDING_SYNC,
            deleted = deleted,
        )
        dao.upsertDocument(document)
        dao.insertMutation(
            LocalMutationEntity(
                mutationId = randomMutationId(),
                ownerId = ownerId,
                collection = collection,
                documentId = documentId,
                operation = if (deleted) LocalMutationOperations.DELETE else LocalMutationOperations.UPSERT,
                payloadJson = if (deleted) null else document.payloadJson,
                baseRevision = 0L,
                createdAtMillis = nowMillis,
            )
        )
    }

    suspend fun upsertDocument(collection: String, documentId: String, payload: JSONObject): LocalDocumentEntity {
        requireValidCollection(collection)
        requireValidDocumentId(documentId)
        requireValidPayload(payload)
        val existing = dao.getDocument(ownerId, collection, documentId)
        val revision = (existing?.revision ?: 0L) + 1L
        val document = LocalDocumentEntity(
            ownerId = ownerId,
            collection = collection,
            documentId = documentId,
            payloadJson = payload.toString(),
            createdAtMillis = existing?.createdAtMillis ?: nowMillis,
            updatedAtMillis = nowMillis,
            revision = revision,
            syncState = LocalSyncStates.PENDING_SYNC,
            deleted = false,
        )
        dao.upsertDocument(document)
        dao.insertMutation(
            LocalMutationEntity(
                mutationId = randomMutationId(),
                ownerId = ownerId,
                collection = collection,
                documentId = documentId,
                operation = LocalMutationOperations.UPSERT,
                payloadJson = document.payloadJson,
                baseRevision = existing?.revision ?: 0L,
                createdAtMillis = nowMillis,
            )
        )
        return document
    }

    suspend fun deleteDocument(collection: String, documentId: String): Boolean {
        requireValidCollection(collection)
        requireValidDocumentId(documentId)
        val existing = dao.getDocument(ownerId, collection, documentId) ?: return false
        if (existing.deleted) return false
        val tombstone = existing.copy(
            payloadJson = "{}",
            updatedAtMillis = nowMillis,
            revision = existing.revision + 1L,
            syncState = LocalSyncStates.PENDING_SYNC,
            deleted = true,
        )
        dao.upsertDocument(tombstone)
        dao.insertMutation(
            LocalMutationEntity(
                mutationId = randomMutationId(),
                ownerId = ownerId,
                collection = collection,
                documentId = documentId,
                operation = LocalMutationOperations.DELETE,
                payloadJson = null,
                baseRevision = existing.revision,
                createdAtMillis = nowMillis,
            )
        )
        return true
    }
}

private fun requireValidCollection(collection: String) {
    require(collection.matches(Regex("[a-zA-Z][a-zA-Z0-9_]{1,63}"))) { "Invalid local collection" }
}

private fun requireValidDocumentId(id: String) {
    require(id.matches(Regex("[a-zA-Z0-9_-]{1,128}"))) { "Invalid local document id" }
}

private fun requireValidPayload(payload: JSONObject) {
    require(payload.toString().toByteArray(Charsets.UTF_8).size <= LocalFinanceStore.MAX_DOCUMENT_BYTES) {
        "Local document is too large"
    }
}

private fun randomMutationId(): String = UUID.randomUUID().toString()

/**
 * Room-backed local system of record for owner-scoped financial documents.
 *
 * Documents are stored as bounded JSON payloads so the local schema can evolve without
 * destructive migrations while each collection is migrated off Firestore. Every mutation is
 * committed with its outbox row in one Room transaction: a crash cannot produce a local write
 * that sync later cannot discover.
 */
class LocalFinanceStore internal constructor(private val database: LocalFinanceDatabase) {
    private val dao = database.dao()

    fun observeDocuments(ownerId: String, collection: String): Flow<List<LocalDocumentEntity>> {
        validateOwner(ownerId)
        requireValidCollection(collection)
        return dao.observeDocuments(ownerId, collection)
    }

    fun observePendingMutationCount(ownerId: String): Flow<Long> {
        validateOwner(ownerId)
        return dao.observePendingMutationCount(ownerId)
    }

    suspend fun pendingMutations(ownerId: String, limit: Int = 100): List<LocalMutationEntity> {
        validateOwner(ownerId)
        require(limit in 1..500) { "Mutation batch must be 1..500" }
        return dao.pendingMutations(ownerId, limit)
    }

    suspend fun backupDocuments(ownerId: String): List<LocalDocumentEntity> {
        validateOwner(ownerId)
        return database.withTransaction { dao.listAllDocuments(ownerId) }
    }

    suspend fun upsert(
        ownerId: String,
        writes: List<LocalDocumentWrite>,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<LocalDocumentEntity> {
        require(writes.size <= MAX_TRANSACTION_WRITES) { "Too many documents in one local transaction" }
        return transact(ownerId, nowMillis) { tx ->
            writes.map { write -> tx.upsertDocument(write.collection, write.documentId, write.payload) }
        }
    }

    suspend fun <T> transact(
        ownerId: String,
        nowMillis: Long = System.currentTimeMillis(),
        block: suspend (LocalFinanceTransaction) -> T,
    ): T {
        validateOwner(ownerId)
        return database.withTransaction {
            block(LocalFinanceTransaction(dao, ownerId, nowMillis))
        }
    }

    suspend fun delete(
        ownerId: String,
        deletes: List<LocalDocumentDelete>,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        require(deletes.size <= MAX_TRANSACTION_WRITES) { "Too many documents in one local transaction" }
        transact(ownerId, nowMillis) { tx ->
            deletes.forEach { delete -> tx.deleteDocument(delete.collection, delete.documentId) }
        }
    }

    suspend fun acknowledgeMutation(mutationId: String) {
        validateDocumentId(mutationId)
        dao.acknowledgeMutation(mutationId)
    }

    suspend fun recordMutationFailure(mutationId: String, error: String?, nowMillis: Long = System.currentTimeMillis()) {
        validateDocumentId(mutationId)
        dao.recordMutationFailure(mutationId, nowMillis, error?.take(500))
    }

    companion object {
        const val MAX_TRANSACTION_WRITES = 100
        const val MAX_DOCUMENT_BYTES = 128 * 1024

        fun get(context: Context): LocalFinanceStore = LocalFinanceStore(LocalFinanceDatabase.get(context))

        fun newDocumentId(): String = UUID.randomUUID().toString().replace("-", "")

        private fun validateOwner(ownerId: String) {
            require(ownerId.matches(Regex("[a-zA-Z0-9_-]{3,128}"))) { "Invalid local owner id" }
        }

        private fun validateDocumentId(id: String) {
            require(id.matches(Regex("[a-zA-Z0-9_-]{1,128}"))) { "Invalid local document id" }
        }

    }
}
