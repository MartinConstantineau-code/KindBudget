package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class KindBudgetRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    suspend fun reconnect() {
        try {
            withTimeout(5_000L) {
                db.enableNetwork().await()
            }
        } catch (_: Exception) {
            // Best-effort network nudge
        }
    }
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- REALTIME STREAMS (User-Scoped Subcollections) ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeBudgets(userId: String): Flow<List<BudgetCategory>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/budgets"
        emitAll(
            userDoc(uid).collection("budgets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BudgetCategory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeReminders(userId: String): Flow<List<SubscriptionReminder>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/reminders"
        emitAll(
            userDoc(uid).collection("reminders")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val parsed = doc.toObject(
                            SubscriptionReminder::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val freeTrial = doc.getBoolean("isFreeTrial")
                            ?: doc.getBoolean("freeTrial")
                            ?: parsed.isFreeTrial
                        parsed.copy(isFreeTrial = freeTrial)
                    }.sortedWith(compareBy<SubscriptionReminder> { it.handled }.thenBy { it.dueDayOfMonth })
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<SpendTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val parsed = doc.toObject(
                            SpendTransaction::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val preTax = doc.getBoolean("isPreTaxIncome")
                            ?: doc.getBoolean("preTaxIncome")
                            ?: parsed.isPreTaxIncome
                        val deductible = doc.getBoolean("isTaxDeductible")
                            ?: doc.getBoolean("taxDeductible")
                            ?: parsed.isTaxDeductible
                        parsed.copy(
                            isPreTaxIncome = preTax,
                            isTaxDeductible = deductible
                        )
                    }.sortedByDescending { it.occurredAtMillis }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSavingsGoals(userId: String): Flow<List<SavingsGoal>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/savingsGoals"
        emitAll(
            userDoc(uid).collection("savingsGoals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavingsGoal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.progressFraction() }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeDebts(userId: String): Flow<List<DebtItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/debts"
        emitAll(
            userDoc(uid).collection("debts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DebtItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeImpulseItems(userId: String): Flow<List<ImpulseItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/impulseItems"
        emitAll(
            userDoc(uid).collection("impulseItems")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ImpulseItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.startedAtMillis }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeCoachMessages(userId: String): Flow<List<CoachChatEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/coachMessages"
        emitAll(
            userDoc(uid).collection("coachMessages")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val parsed = doc.toObject(
                            CoachChatEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val fromUser = doc.getBoolean("isUser")
                            ?: doc.getBoolean("user")
                            ?: parsed.isUser
                        parsed.copy(isUser = fromUser)
                    }.sortedBy { it.sentAtMillis }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    // --- PROFILE & REWARDS MUTATIONS ---

    suspend fun ensureUserProfile(userId: String, displayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = withTimeout(FIRESTORE_TIMEOUT_MS) { docRef.get().await() }
            if (!snap.exists()) {
                val safeName = displayName.trim().take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "monthlyIncome" to 2400.0,
                    "sparkTokens" to 25L,
                    "totalTokensEarned" to 25L,
                    "totalImpulseSaved" to 0.0,
                    "activeAnimation" to RewardAnimation.STARBURST.name,
                    "unlockedAnimations" to listOf(RewardAnimation.STARBURST.name),
                    "lowStimMode" to false,
                    "focusMode" to false,
                    "defaultCoolingHours" to 24L,
                    "calmPalette" to CalmPalette.SAGE.name,
                    "themeMode" to ThemeMode.SYSTEM.name,
                    "dyslexiaSpacing" to false,
                    "textScaleLevel" to 0L,
                    "hapticsEnabled" to true,
                    "onboardingCompleted" to false,
                    "freshStartMillis" to 0L,
                    "paydayCadence" to PaydayCadence.MONTHLY.name,
                    "showLoggingStrip" to true,
                    "showImpulseCard" to true,
                    "showSnapshotTrio" to true,
                    "showRecentMoments" to true,
                    "showSavingsReminderCard" to true,
                    "showStreakCalendar" to true,
                    "reserveBillsInSafeToSpend" to true,
                    "recentCheckInDays" to emptyList<String>(),
                    "gentleRemindersEnabled" to false,
                    "taxAwareEnabled" to false,
                    "taxSetAsidePercent" to 25.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                withTimeout(FIRESTORE_TIMEOUT_MS) { docRef.set(payload).await() }
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Firebase sync timed out. Please check your connection and tap Retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        monthlyIncome: Double? = null,
        lowStimMode: Boolean? = null,
        focusMode: Boolean? = null,
        defaultCoolingHours: Long? = null,
        calmPalette: CalmPalette? = null,
        themeMode: ThemeMode? = null,
        dyslexiaSpacing: Boolean? = null,
        textScaleLevel: Long? = null,
        hapticsEnabled: Boolean? = null,
        onboardingCompleted: Boolean? = null,
        freshStartMillis: Long? = null,
        paydayCadence: PaydayCadence? = null,
        showLoggingStrip: Boolean? = null,
        showImpulseCard: Boolean? = null,
        showSnapshotTrio: Boolean? = null,
        showRecentMoments: Boolean? = null,
        showSavingsReminderCard: Boolean? = null,
        showStreakCalendar: Boolean? = null,
        reserveBillsInSafeToSpend: Boolean? = null,
        recentCheckInDays: List<String>? = null,
        gentleRemindersEnabled: Boolean? = null,
        taxAwareEnabled: Boolean? = null,
        taxSetAsidePercent: Double? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (monthlyIncome != null) {
                require(monthlyIncome in 0.0..10_000_000.0) { "Monthly budget must be between 0 and 10,000,000" }
                updates["monthlyIncome"] = monthlyIncome
            }
            if (lowStimMode != null) updates["lowStimMode"] = lowStimMode
            if (focusMode != null) updates["focusMode"] = focusMode
            if (defaultCoolingHours != null) {
                require(defaultCoolingHours in 1L..168L) { "Cooling hours must be between 1 and 168" }
                updates["defaultCoolingHours"] = defaultCoolingHours
            }
            if (calmPalette != null) updates["calmPalette"] = calmPalette.name
            if (themeMode != null) updates["themeMode"] = themeMode.name
            if (dyslexiaSpacing != null) updates["dyslexiaSpacing"] = dyslexiaSpacing
            if (textScaleLevel != null) {
                require(textScaleLevel in 0L..2L) { "Text scale level must be 0..2" }
                updates["textScaleLevel"] = textScaleLevel
            }
            if (hapticsEnabled != null) updates["hapticsEnabled"] = hapticsEnabled
            if (onboardingCompleted != null) updates["onboardingCompleted"] = onboardingCompleted
            if (freshStartMillis != null) {
                require(freshStartMillis >= 0L) { "Fresh start millis must be non-negative" }
                updates["freshStartMillis"] = freshStartMillis
            }
            if (paydayCadence != null) updates["paydayCadence"] = paydayCadence.name
            if (showLoggingStrip != null) updates["showLoggingStrip"] = showLoggingStrip
            if (showImpulseCard != null) updates["showImpulseCard"] = showImpulseCard
            if (showSnapshotTrio != null) updates["showSnapshotTrio"] = showSnapshotTrio
            if (showRecentMoments != null) updates["showRecentMoments"] = showRecentMoments
            if (showSavingsReminderCard != null) updates["showSavingsReminderCard"] = showSavingsReminderCard
            if (showStreakCalendar != null) updates["showStreakCalendar"] = showStreakCalendar
            if (reserveBillsInSafeToSpend != null) updates["reserveBillsInSafeToSpend"] = reserveBillsInSafeToSpend
            if (recentCheckInDays != null) {
                updates["recentCheckInDays"] = recentCheckInDays
                    .map { it.trim().take(12) }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .takeLast(35)
            }
            if (gentleRemindersEnabled != null) updates["gentleRemindersEnabled"] = gentleRemindersEnabled
            if (taxAwareEnabled != null) updates["taxAwareEnabled"] = taxAwareEnabled
            if (taxSetAsidePercent != null) {
                updates["taxSetAsidePercent"] = taxSetAsidePercent.coerceIn(0.0, 60.0)
            }
            try {
                withTimeout(FIRESTORE_TIMEOUT_MS) { userDoc(uid).update(updates).await() }
            } catch (notFound: FirebaseFirestoreException) {
                if (notFound.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    ensureUserProfile(uid, auth.currentUser?.displayName ?: "Friend").getOrThrow()
                    withTimeout(FIRESTORE_TIMEOUT_MS) { userDoc(uid).update(updates).await() }
                } else {
                    throw notFound
                }
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Saving preference timed out — check your connection."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun awardTokens(
        userId: String,
        deltaTokens: Long,
        extraImpulseSaved: Double = 0.0
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            require(deltaTokens >= 0L) { "Delta tokens must be non-negative" }
            require(extraImpulseSaved >= 0.0) { "Impulse saved must be non-negative" }
            val updates = mutableMapOf<String, Any>(
                "sparkTokens" to FieldValue.increment(deltaTokens),
                "totalTokensEarned" to FieldValue.increment(deltaTokens),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (extraImpulseSaved > 0.0) {
                updates["totalImpulseSaved"] = FieldValue.increment(extraImpulseSaved)
            }
            try {
                withTimeout(FIRESTORE_TIMEOUT_MS) { userDoc(uid).update(updates).await() }
            } catch (notFound: FirebaseFirestoreException) {
                if (notFound.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    ensureUserProfile(uid, auth.currentUser?.displayName ?: "Friend").getOrThrow()
                    withTimeout(FIRESTORE_TIMEOUT_MS) { userDoc(uid).update(updates).await() }
                } else {
                    throw notFound
                }
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Syncing Spark Tokens timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockAndEquipAnimation(
        userId: String,
        animation: RewardAnimation,
        currentProfile: UserProfile
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val alreadyUnlocked = currentProfile.unlockedAnimations.contains(animation.name)
            val newBalance = if (alreadyUnlocked) {
                currentProfile.sparkTokens
            } else {
                require(currentProfile.sparkTokens >= animation.costTokens) {
                    "Need ${animation.costTokens} Spark Tokens to unlock ${animation.title}"
                }
                currentProfile.sparkTokens - animation.costTokens
            }
            val newUnlocked = if (alreadyUnlocked) {
                currentProfile.unlockedAnimations
            } else {
                (currentProfile.unlockedAnimations + animation.name).distinct().take(10)
            }
            userDoc(uid).update(
                mapOf(
                    "sparkTokens" to newBalance,
                    "activeAnimation" to animation.name,
                    "unlockedAnimations" to newUnlocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- BUDGET BUCKET MUTATIONS ---

    suspend fun addBudgetCategory(
        userId: String,
        name: String,
        iconKey: String,
        colorKey: String,
        monthlyLimit: Double
    ): Result<String> {
        val cleanName = name.trim().take(40)
        var path = "users/$userId/budgets"
        return try {
            val uid = requireUserId(userId)
            require(cleanName.isNotEmpty()) { "Bucket name cannot be empty" }
            require(monthlyLimit > 0.0 && monthlyLimit <= 1_000_000.0) { "Limit must be positive" }
            val docRef = userDoc(uid).collection("budgets").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "iconKey" to iconKey.trim().ifEmpty { "groceries" }.take(30),
                    "colorKey" to colorKey.trim().ifEmpty { "sage" }.take(20),
                    "monthlyLimit" to monthlyLimit,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedCalmStarterBuckets(userId: String): Result<Unit> {
        val starters = listOf(
            Triple("Essentials & Bills", "home", 1100.0) to "sage",
            Triple("Groceries & Food", "groceries", 450.0) to "honey",
            Triple("Fun & Dopamine", "sparkles", 200.0) to "lavender",
            Triple("Health & Care", "heart", 150.0) to "terracotta",
            Triple("Flexible Buffer", "umbrella", 200.0) to "sage"
        )
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            starters.forEach { (triple, color) ->
                val docRef = userDoc(uid).collection("budgets").document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "name" to triple.first,
                        "iconKey" to triple.second,
                        "colorKey" to color,
                        "monthlyLimit" to triple.third,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$userId/budgets")
            Result.failure(e)
        }
    }

    suspend fun updateBudgetLimit(userId: String, budgetId: String, monthlyLimit: Double): Result<Unit> {
        val path = "users/$userId/budgets/$budgetId"
        return try {
            val uid = requireUserId(userId)
            require(budgetId.isNotBlank()) { "Budget ID is required" }
            require(monthlyLimit > 0.0 && monthlyLimit <= 1_000_000.0) { "Limit must be positive" }
            userDoc(uid).collection("budgets").document(budgetId).update(
                mapOf(
                    "monthlyLimit" to monthlyLimit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun transferBudgetBetweenBuckets(
        userId: String,
        fromBucket: BudgetCategory,
        toBucket: BudgetCategory,
        amount: Double
    ): Result<Unit> {
        val path = "users/$userId/budgets"
        return try {
            val uid = requireUserId(userId)
            require(fromBucket.id.isNotBlank() && toBucket.id.isNotBlank()) { "Both buckets must be valid." }
            require(fromBucket.id != toBucket.id) { "Pick two different buckets to transfer between." }
            require(amount > 0.0) { "Transfer amount must be positive." }
            val newFromLimit = (fromBucket.monthlyLimit - amount).coerceAtLeast(1.0)
            val actualMoved = (fromBucket.monthlyLimit - newFromLimit).coerceAtLeast(0.0)
            require(actualMoved > 0.0) { "Source bucket needs at least $2 limit to move money." }
            val newToLimit = (toBucket.monthlyLimit + actualMoved).coerceAtMost(1_000_000.0)

            val batch = db.batch()
            val fromRef = userDoc(uid).collection("budgets").document(fromBucket.id)
            val toRef = userDoc(uid).collection("budgets").document(toBucket.id)
            batch.update(
                fromRef,
                mapOf(
                    "monthlyLimit" to newFromLimit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                toRef,
                mapOf(
                    "monthlyLimit" to newToLimit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            withTimeout(FIRESTORE_TIMEOUT_MS) { batch.commit().await() }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Bucket transfer timed out — check your connection."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBudgetCategory(userId: String, budgetId: String): Result<Unit> {
        val path = "users/$userId/budgets/$budgetId"
        return try {
            val uid = requireUserId(userId)
            require(budgetId.isNotBlank()) { "Budget ID is required" }
            userDoc(uid).collection("budgets").document(budgetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SPENDING TRANSACTION MUTATIONS ---

    suspend fun addTransaction(
        userId: String,
        title: String,
        amount: Double,
        categoryId: String,
        categoryName: String,
        moodTag: MoodTag,
        note: String?,
        occurredAtMillis: Long = System.currentTimeMillis(),
        entryType: TransactionEntryType = TransactionEntryType.EXPENSE,
        isPreTaxIncome: Boolean = false,
        isTaxDeductible: Boolean = false,
        taxCategory: String? = null
    ): Result<String> {
        val cleanTitle = title.trim().take(80)
        var path = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
            require(amount > 0.0 && amount <= 1_000_000.0) { "Amount must be positive" }
            val safeOccurredAt = occurredAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
            val docRef = userDoc(uid).collection("transactions").document()
            path = docRef.path
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val cleanTaxCat = if (isTaxDeductible) taxCategory?.trim()?.take(40)?.takeIf { it.isNotEmpty() } else null
            val rawMap = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "amount" to amount,
                "categoryId" to categoryId.ifBlank { "general" }.take(128),
                "categoryName" to categoryName.trim().ifEmpty { "General" }.take(40),
                "moodTag" to moodTag.name,
                "note" to cleanNote,
                "occurredAtMillis" to safeOccurredAt,
                "entryType" to entryType.name,
                "isPreTaxIncome" to (entryType == TransactionEntryType.INCOME && isPreTaxIncome),
                "isTaxDeductible" to (entryType == TransactionEntryType.EXPENSE && isTaxDeductible),
                "taxCategory" to cleanTaxCat,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawMap.filterValues { it != null } as Map<String, Any>
            withTimeout(FIRESTORE_TIMEOUT_MS) { docRef.set(payload).await() }
            Result.success(docRef.id)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Logging entry timed out — check your connection."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        userId: String,
        transactionId: String,
        title: String,
        amount: Double,
        categoryId: String,
        categoryName: String,
        moodTag: MoodTag,
        note: String?,
        entryType: TransactionEntryType = TransactionEntryType.EXPENSE,
        isPreTaxIncome: Boolean = false,
        isTaxDeductible: Boolean = false,
        taxCategory: String? = null,
        occurredAtMillis: Long? = null
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        val path = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "Transaction ID is required" }
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty" }
            require(amount > 0.0 && amount <= 1_000_000.0) { "Amount must be positive" }
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val cleanTaxCat = if (isTaxDeductible && entryType == TransactionEntryType.EXPENSE) {
                taxCategory?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
            } else null
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "amount" to amount,
                "categoryId" to categoryId.ifBlank { "general" }.take(128),
                "categoryName" to categoryName.trim().ifEmpty { "General" }.take(40),
                "moodTag" to moodTag.name,
                "note" to (cleanNote ?: FieldValue.delete()),
                "entryType" to entryType.name,
                "isPreTaxIncome" to (entryType == TransactionEntryType.INCOME && isPreTaxIncome),
                "isTaxDeductible" to (entryType == TransactionEntryType.EXPENSE && isTaxDeductible),
                "taxCategory" to (cleanTaxCat ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (occurredAtMillis != null && occurredAtMillis > 0L) {
                updates["occurredAtMillis"] = occurredAtMillis
            }
            withTimeout(FIRESTORE_TIMEOUT_MS) {
                userDoc(uid).collection("transactions").document(transactionId).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Updating entry timed out — check your connection."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(userId: String, transactionId: String): Result<Unit> {
        val path = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "Transaction ID is required" }
            userDoc(uid).collection("transactions").document(transactionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SAVINGS GOAL MUTATIONS ---

    suspend fun addSavingsGoal(
        userId: String,
        name: String,
        iconKey: String,
        targetAmount: Double,
        initialAmount: Double,
        targetDateMillis: Long = 0L
    ): Result<String> {
        val cleanName = name.trim().take(60)
        var path = "users/$userId/savingsGoals"
        return try {
            val uid = requireUserId(userId)
            require(cleanName.isNotEmpty()) { "Goal name cannot be empty" }
            require(targetAmount > 0.0 && targetAmount <= 10_000_000.0) { "Target must be positive" }
            val safeInitial = initialAmount.coerceIn(0.0, 10_000_000.0)
            val safeTargetDate = targetDateMillis.coerceAtLeast(0L)
            val pct = ((safeInitial / targetAmount) * 100.0).toInt()
            val initialMilestone = when {
                pct >= 100 -> 100L
                pct >= 75 -> 75L
                pct >= 50 -> 50L
                pct >= 25 -> 25L
                else -> 0L
            }
            val docRef = userDoc(uid).collection("savingsGoals").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "iconKey" to iconKey.trim().ifEmpty { "savings" }.take(30),
                    "targetAmount" to targetAmount,
                    "currentAmount" to safeInitial,
                    "highestMilestonePct" to initialMilestone,
                    "targetDateMillis" to safeTargetDate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Adds funds to a savings jar and returns the newly reached milestone percentage (25/50/75/100) or 0L if none crossed.
     */
    suspend fun contributeToSavingsGoal(
        userId: String,
        goal: SavingsGoal,
        depositAmount: Double
    ): Result<Long> {
        val path = "users/$userId/savingsGoals/${goal.id}"
        return try {
            val uid = requireUserId(userId)
            require(goal.id.isNotBlank()) { "Goal ID is required" }
            require(depositAmount > 0.0 && depositAmount <= 1_000_000.0) { "Deposit must be positive" }
            val newAmount = (goal.currentAmount + depositAmount).coerceAtMost(10_000_000.0)
            val pct = if (goal.targetAmount > 0.0) ((newAmount / goal.targetAmount) * 100.0).toInt() else 0
            val reachedMilestone = when {
                pct >= 100 -> 100L
                pct >= 75 -> 75L
                pct >= 50 -> 50L
                pct >= 25 -> 25L
                else -> 0L
            }
            val newHighest = maxOf(goal.highestMilestonePct, reachedMilestone)
            val crossedMilestone = if (reachedMilestone > goal.highestMilestonePct) reachedMilestone else 0L

            userDoc(uid).collection("savingsGoals").document(goal.id).update(
                mapOf(
                    "currentAmount" to newAmount,
                    "highestMilestonePct" to newHighest,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(crossedMilestone)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revertSavingsContribution(
        userId: String,
        goalId: String,
        amountToSubtract: Double
    ): Result<Unit> {
        val path = "users/$userId/savingsGoals/$goalId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("savingsGoals").document(goalId)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val current = snap.getDouble("currentAmount") ?: 0.0
            val target = snap.getDouble("targetAmount") ?: 1.0
            val reverted = (current - amountToSubtract).coerceAtLeast(0.0)
            val pct = if (target > 0.0) ((reverted / target) * 100.0).toInt() else 0
            val milestone = when {
                pct >= 100 -> 100L
                pct >= 75 -> 75L
                pct >= 50 -> 50L
                pct >= 25 -> 25L
                else -> 0L
            }
            docRef.update(
                mapOf(
                    "currentAmount" to reverted,
                    "highestMilestonePct" to milestone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsGoal(userId: String, goalId: String): Result<Unit> {
        val path = "users/$userId/savingsGoals/$goalId"
        return try {
            val uid = requireUserId(userId)
            require(goalId.isNotBlank()) { "Goal ID is required" }
            userDoc(uid).collection("savingsGoals").document(goalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- DEBT MUTATIONS ---

    suspend fun addDebt(
        userId: String,
        name: String,
        originalBalance: Double,
        currentBalance: Double,
        aprPercent: Double,
        minimumPayment: Double,
        dueDayOfMonth: Long
    ): Result<String> {
        val cleanName = name.trim().take(60)
        var path = "users/$userId/debts"
        return try {
            val uid = requireUserId(userId)
            require(cleanName.isNotEmpty()) { "Debt name cannot be empty" }
            require(originalBalance > 0.0 && originalBalance <= 10_000_000.0) { "Balance must be positive" }
            val safeCurrent = currentBalance.coerceIn(0.0, 10_000_000.0)
            val safeApr = aprPercent.coerceIn(0.0, 100.0)
            val safeMin = minimumPayment.coerceIn(0.0, 1_000_000.0)
            val safeDue = dueDayOfMonth.coerceIn(1L, 31L)
            val docRef = userDoc(uid).collection("debts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "originalBalance" to originalBalance,
                    "currentBalance" to safeCurrent,
                    "aprPercent" to safeApr,
                    "minimumPayment" to safeMin,
                    "dueDayOfMonth" to safeDue,
                    "paidOff" to (safeCurrent <= 0.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Logs a debt payment and returns true if this payment completely paid off the debt!
     */
    suspend fun logDebtPayment(userId: String, debt: DebtItem, paymentAmount: Double): Result<Boolean> {
        val path = "users/$userId/debts/${debt.id}"
        return try {
            val uid = requireUserId(userId)
            require(debt.id.isNotBlank()) { "Debt ID is required" }
            require(paymentAmount > 0.0 && paymentAmount <= 1_000_000.0) { "Payment must be positive" }
            val newBalance = (debt.currentBalance - paymentAmount).coerceAtLeast(0.0)
            val newlyPaidOff = !debt.paidOff && newBalance <= 0.005
            val finalBalance = if (newBalance <= 0.005) 0.0 else newBalance
            userDoc(uid).collection("debts").document(debt.id).update(
                mapOf(
                    "currentBalance" to finalBalance,
                    "paidOff" to (finalBalance <= 0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(newlyPaidOff)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun revertDebtPayment(userId: String, debtId: String, amountToAddBack: Double): Result<Unit> {
        val path = "users/$userId/debts/$debtId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("debts").document(debtId)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(Unit)
            val current = snap.getDouble("currentBalance") ?: 0.0
            val restored = (current + amountToAddBack).coerceIn(0.0, 10_000_000.0)
            docRef.update(
                mapOf(
                    "currentBalance" to restored,
                    "paidOff" to (restored <= 0.005),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDebt(userId: String, debtId: String): Result<Unit> {
        val path = "users/$userId/debts/$debtId"
        return try {
            val uid = requireUserId(userId)
            require(debtId.isNotBlank()) { "Debt ID is required" }
            userDoc(uid).collection("debts").document(debtId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- IMPULSE SHIELD MUTATIONS ---

    suspend fun createImpulsePause(
        userId: String,
        itemName: String,
        estimatedPrice: Double,
        categoryName: String,
        reasonOne: String,
        reasonTwo: String,
        reasonThree: String,
        coolingHours: Long,
        startedAtMillis: Long? = null,
        unlockAtMillis: Long? = null,
        status: ImpulseStatus = ImpulseStatus.COOLING
    ): Result<String> {
        var path = "users/$userId/impulseItems"
        return try {
            val uid = requireUserId(userId)
            val cleanName = itemName.trim().take(80)
            val r1 = reasonOne.trim().take(160)
            val r2 = reasonTwo.trim().take(160)
            val r3 = reasonThree.trim().take(160)
            val safeHours = coolingHours.coerceIn(1L, 168L)
            require(cleanName.isNotEmpty()) { "Item name cannot be empty" }
            require(estimatedPrice > 0.0 && estimatedPrice <= 1_000_000.0) { "Estimated price must be positive" }
            require(r1.isNotEmpty() && r2.isNotEmpty() && r3.isNotEmpty()) {
                "Please enter all three reasons before starting the cooling timer"
            }
            val now = startedAtMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
            val unlockAt = unlockAtMillis?.takeIf { it > 0L } ?: (now + safeHours * 3_600_000L)
            val docRef = userDoc(uid).collection("impulseItems").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "itemName" to cleanName,
                    "estimatedPrice" to estimatedPrice,
                    "categoryName" to categoryName.trim().ifEmpty { "Fun & Dopamine" }.take(40),
                    "reasonOne" to r1,
                    "reasonTwo" to r2,
                    "reasonThree" to r3,
                    "coolingHours" to safeHours,
                    "startedAtMillis" to now,
                    "unlockAtMillis" to unlockAt,
                    "status" to status.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveImpulseItem(
        userId: String,
        impulseId: String,
        newStatus: ImpulseStatus
    ): Result<Unit> {
        val path = "users/$userId/impulseItems/$impulseId"
        return try {
            val uid = requireUserId(userId)
            require(impulseId.isNotBlank()) { "Impulse ID is required" }
            require(newStatus == ImpulseStatus.RESISTED || newStatus == ImpulseStatus.PURCHASED) {
                "Terminal status must be RESISTED or PURCHASED"
            }
            userDoc(uid).collection("impulseItems").document(impulseId).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun extendImpulseCooling(
        userId: String,
        item: ImpulseItem,
        additionalHours: Long
    ): Result<Unit> {
        val path = "users/$userId/impulseItems/${item.id}"
        return try {
            val uid = requireUserId(userId)
            require(item.id.isNotBlank()) { "Impulse ID is required" }
            val newHours = (item.coolingHours + additionalHours).coerceIn(1L, 168L)
            val newUnlock = maxOf(item.unlockAtMillis, System.currentTimeMillis()) + additionalHours * 3_600_000L
            userDoc(uid).collection("impulseItems").document(item.id).update(
                mapOf(
                    "coolingHours" to newHours,
                    "unlockAtMillis" to newUnlock,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteImpulseItem(userId: String, impulseId: String): Result<Unit> {
        val path = "users/$userId/impulseItems/$impulseId"
        return try {
            val uid = requireUserId(userId)
            require(impulseId.isNotBlank()) { "Impulse ID is required" }
            userDoc(uid).collection("impulseItems").document(impulseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SUBSCRIPTION & FREE TRIAL REMINDER MUTATIONS (ADHD TAX RADAR) ---

    suspend fun addSubscriptionReminder(
        userId: String,
        name: String,
        amount: Double,
        dueDayOfMonth: Long,
        isFreeTrial: Boolean,
        trialEndMillis: Long,
        handled: Boolean = false,
        lastHandledMonthKey: String = ""
    ): Result<String> {
        val cleanName = name.trim().take(60)
        var path = "users/$userId/reminders"
        return try {
            val uid = requireUserId(userId)
            require(cleanName.isNotEmpty()) { "Reminder name cannot be empty" }
            require(amount in 0.0..1_000_000.0) { "Amount must be non-negative" }
            val safeDay = dueDayOfMonth.coerceIn(1L, 31L)
            val safeTrialEnd = trialEndMillis.coerceAtLeast(0L)
            val docRef = userDoc(uid).collection("reminders").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "amount" to amount,
                    "dueDayOfMonth" to safeDay,
                    "isFreeTrial" to isFreeTrial,
                    "trialEndMillis" to safeTrialEnd,
                    "handled" to handled,
                    "lastHandledMonthKey" to lastHandledMonthKey.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setReminderHandled(
        userId: String,
        reminderId: String,
        handled: Boolean
    ): Result<Unit> {
        val path = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId(userId)
            require(reminderId.isNotBlank()) { "Reminder ID is required" }
            val monthKey = if (handled) currentCalendarMonthKey() else ""
            userDoc(uid).collection("reminders").document(reminderId).update(
                mapOf(
                    "handled" to handled,
                    "lastHandledMonthKey" to monthKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubscriptionReminder(userId: String, reminderId: String): Result<Unit> {
        val path = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUserId(userId)
            require(reminderId.isNotBlank()) { "Reminder ID is required" }
            userDoc(uid).collection("reminders").document(reminderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CALM MONEY COACH CHAT PERSISTENCE ---

    suspend fun addCoachMessage(
        userId: String,
        isUser: Boolean,
        text: String,
        actionType: CoachActionType? = null,
        actionTitle: String? = null,
        actionAmount: Double? = null,
        actionCategory: String? = null,
        sentAtMillis: Long = System.currentTimeMillis()
    ): Result<String> {
        val cleanText = text.trim().take(4000)
        var path = "users/$userId/coachMessages"
        return try {
            val uid = requireUserId(userId)
            require(cleanText.isNotEmpty()) { "Chat message cannot be empty" }
            val docRef = userDoc(uid).collection("coachMessages").document()
            path = docRef.path
            val rawMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "isUser" to isUser,
                "text" to cleanText,
                "actionExecuted" to false,
                "sentAtMillis" to sentAtMillis.coerceAtLeast(1L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (actionType != null && actionAmount != null && actionAmount > 0.0 && !actionTitle.isNullOrBlank()) {
                rawMap["actionType"] = actionType.name
                rawMap["actionTitle"] = actionTitle.trim().take(80)
                rawMap["actionAmount"] = actionAmount.coerceIn(0.01, 1_000_000.0)
                rawMap["actionCategory"] = actionCategory?.trim()?.take(40)?.ifEmpty { "General" } ?: "General"
            }
            @Suppress("UNCHECKED_CAST")
            val payload = rawMap.filterValues { it != null } as Map<String, Any>
            withTimeout(FIRESTORE_TIMEOUT_MS) { docRef.set(payload).await() }
            Result.success(docRef.id)
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Saving chat message timed out."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markCoachActionExecuted(userId: String, messageId: String): Result<Unit> {
        val path = "users/$userId/coachMessages/$messageId"
        return try {
            val uid = requireUserId(userId)
            require(messageId.isNotBlank()) { "Message ID is required" }
            withTimeout(FIRESTORE_TIMEOUT_MS) {
                userDoc(uid).collection("coachMessages").document(messageId).update(
                    mapOf(
                        "actionExecuted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCoachMessages(userId: String): Result<Unit> {
        val path = "users/$userId/coachMessages"
        return try {
            val uid = requireUserId(userId)
            val snap = withTimeout(FIRESTORE_TIMEOUT_MS) {
                userDoc(uid).collection("coachMessages").get().await()
            }
            if (!snap.isEmpty) {
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    withTimeout(FIRESTORE_TIMEOUT_MS) { batch.commit().await() }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private const val FIRESTORE_TIMEOUT_MS = 12_000L
    }
}
