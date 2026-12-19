package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.data.model.FitnessRecord
import com.example.data.model.Goal
import com.example.data.model.GoalMilestone
import com.example.data.model.GoalProgressLog
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TutoringSession
import com.example.data.prefs.UserSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

data class RemoteSnapshot<T>(
    val items: List<T>,
    val hasPendingWrites: Boolean
)

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", if (provider.email.isNullOrBlank()) null else "[REDACTED]")
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", if (currentUser?.email.isNullOrBlank()) null else "[REDACTED]")
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireActiveUid(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUid) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    private fun sanitizeDocId(rawId: String): String {
        val cleaned = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        require(cleaned.isNotEmpty()) { "Document ID must not be blank." }
        return cleaned
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<Result<UserProfileDoc?>> = flow {
        val uid = requireActiveUid(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    val profile = if (snap.exists()) {
                        snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                    Result.success(profile)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception) ?: Exception(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(Result.failure(exceptionToLog))
                }
        )
    }

    private suspend fun docExists(docRef: DocumentReference): Boolean {
        val snap = try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            try {
                docRef.get(Source.CACHE).await()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                null
            }
        }
        return snap?.exists() == true
    }

    suspend fun upsertUserProfile(
        userId: String,
        displayName: String,
        email: String,
        settings: UserSettings
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireActiveUid(userId)
            val docRef = userDoc(uid)
            val updateMap = mapOf(
                "displayName" to displayName.trim().take(100),
                "email" to email.trim().take(200),
                "language" to settings.language.name,
                "themeMode" to settings.themeMode.name,
                "yenToEgpRate" to settings.yenToEgpRate.coerceIn(0.0001, 10000.0),
                "targetWeightKg" to settings.targetWeightKg.coerceIn(20.0, 400.0),
                "defaultCurrency" to settings.defaultCurrency.trim().ifBlank { "EGP" }.take(24),
                "customHabitTypesJson" to settings.customHabitTypesJson.take(4000),
                "hiddenBuiltinTrackersJson" to settings.hiddenBuiltinTrackersJson.take(2000),
                "navbarPosition" to settings.navbarPosition.name,
                "accentPalette" to settings.accentPalette.name,
                "uiDensity" to settings.uiDensity.name,
                "cornerStyle" to settings.cornerStyle.name,
                "startTab" to settings.startTab.name,
                "showTopBarLangToggle" to settings.showTopBarLangToggle,
                "showTopBarThemeToggle" to settings.showTopBarThemeToggle,
                "showDashboardQuickActions" to settings.showDashboardQuickActions,
                "showDashboardKpis" to settings.showDashboardKpis,
                "showDashboardCashflowChart" to settings.showDashboardCashflowChart,
                "confirmBeforeDelete" to settings.confirmBeforeDelete,
                "weekStartDay" to settings.weekStartDay.coerceIn(0, 6),
                "defaultRevisionMinutes" to settings.defaultRevisionMinutes.coerceIn(5, 720),
                "defaultReportPeriod" to settings.defaultReportPeriod,
                "defaultReportMode" to settings.defaultReportMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createMap = updateMap + mapOf(
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (docExists(docRef)) {
                try {
                    docRef.update(updateMap).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(createMap).await()
                    } else {
                        throw e
                    }
                }
            } else {
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun <D : Any, E> observeCollection(
        userId: String,
        collectionName: String,
        docClass: Class<D>,
        mapper: (D) -> E
    ): Flow<Result<RemoteSnapshot<E>>> = flow {
        val uid = requireActiveUid(userId)
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName).snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        docClass,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map(mapper)
                    Result.success(RemoteSnapshot(items, snapshot.metadata.hasPendingWrites()))
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception) ?: Exception(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(Result.failure(exceptionToLog))
                }
        )
    }

    fun observeTodos(userId: String) = observeCollection(userId, "todos", TodoItemDoc::class.java) { it.toEntity() }
    fun observePlannerBlocks(userId: String) = observeCollection(userId, "plannerBlocks", PlannerBlockDoc::class.java) { it.toEntity() }
    fun observeJapanExpenses(userId: String) = observeCollection(userId, "japanExpenses", JapanExpenseDoc::class.java) { it.toEntity() }
    fun observeCashflowEntries(userId: String) = observeCollection(userId, "cashflowEntries", CashflowEntryDoc::class.java) { it.toEntity() }
    fun observeBudgetRules(userId: String) = observeCollection(userId, "budgetRules", BudgetRuleDoc::class.java) { it.toEntity() }
    fun observeFitnessRecords(userId: String) = observeCollection(userId, "fitnessRecords", FitnessRecordDoc::class.java) { it.toEntity() }
    fun observeTutoringSessions(userId: String) = observeCollection(userId, "tutoringSessions", TutoringSessionDoc::class.java) { it.toEntity() }
    fun observeRevisionBlocks(userId: String) = observeCollection(userId, "revisionBlocks", RevisionBlockDoc::class.java) { it.toEntity() }
    fun observeHabitLogs(userId: String) = observeCollection(userId, "habitLogs", HabitLogDoc::class.java) { it.toEntity() }
    fun observeMediaItems(userId: String) = observeCollection(userId, "mediaItems", MediaItemDoc::class.java) { it.toEntity() }
    fun observeCustomTrackerTables(userId: String) = observeCollection(userId, "customTrackerTables", CustomTrackerTableDoc::class.java) { it.toEntity() }
    fun observeCustomTrackerRows(userId: String) = observeCollection(userId, "customTrackerRows", CustomTrackerRowDoc::class.java) { it.toEntity() }
    fun observeGoals(userId: String) = observeCollection(userId, "goals", GoalDoc::class.java) { it.toEntity() }
    fun observeGoalMilestones(userId: String) = observeCollection(userId, "goalMilestones", GoalMilestoneDoc::class.java) { it.toEntity() }
    fun observeGoalProgressLogs(userId: String) = observeCollection(userId, "goalProgressLogs", GoalProgressLogDoc::class.java) { it.toEntity() }

    private suspend fun upsertDoc(
        userId: String,
        collectionName: String,
        rawId: String,
        updateMap: Map<String, Any>,
        createMap: Map<String, Any>
    ): Result<Unit> {
        val docId = sanitizeDocId(rawId)
        val path = "users/$userId/$collectionName/$docId"
        return try {
            val uid = requireActiveUid(userId)
            val docRef = userDoc(uid).collection(collectionName).document(docId)
            if (docExists(docRef)) {
                try {
                    docRef.update(updateMap).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(createMap).await()
                    } else {
                        throw e
                    }
                }
            } else {
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(
        userId: String,
        collectionName: String,
        rawId: String
    ): Result<Unit> {
        val docId = sanitizeDocId(rawId)
        val path = "users/$userId/$collectionName/$docId"
        return try {
            val uid = requireActiveUid(userId)
            userDoc(uid).collection(collectionName).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertTodo(userId: String, item: TodoItem): Result<Unit> {
        if (item.title.isBlank()) return Result.failure(IllegalArgumentException("Title cannot be blank"))
        return upsertDoc(userId, "todos", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteTodo(userId: String, id: String) = deleteDoc(userId, "todos", id)

    suspend fun upsertPlannerBlock(userId: String, item: PlannerBlock): Result<Unit> {
        if (item.title.isBlank()) return Result.failure(IllegalArgumentException("Title cannot be blank"))
        return upsertDoc(userId, "plannerBlocks", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deletePlannerBlock(userId: String, id: String) = deleteDoc(userId, "plannerBlocks", id)

    suspend fun upsertJapanExpense(userId: String, item: JapanExpense): Result<Unit> {
        if (item.productName.isBlank()) return Result.failure(IllegalArgumentException("Product name cannot be blank"))
        return upsertDoc(userId, "japanExpenses", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteJapanExpense(userId: String, id: String) = deleteDoc(userId, "japanExpenses", id)

    suspend fun upsertCashflowEntry(userId: String, item: CashflowEntry): Result<Unit> {
        if (item.partyOrItem.isBlank() || item.amount < 0.0) {
            return Result.failure(IllegalArgumentException("Item and non-negative amount required"))
        }
        return upsertDoc(userId, "cashflowEntries", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteCashflowEntry(userId: String, id: String) = deleteDoc(userId, "cashflowEntries", id)

    suspend fun upsertBudgetRule(userId: String, item: BudgetRule): Result<Unit> {
        if (item.name.isBlank()) return Result.failure(IllegalArgumentException("Rule name cannot be blank"))
        return upsertDoc(userId, "budgetRules", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteBudgetRule(userId: String, id: String) = deleteDoc(userId, "budgetRules", id)

    suspend fun upsertFitnessRecord(userId: String, item: FitnessRecord): Result<Unit> =
        upsertDoc(userId, "fitnessRecords", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    suspend fun deleteFitnessRecord(userId: String, id: String) = deleteDoc(userId, "fitnessRecords", id)

    suspend fun upsertTutoringSession(userId: String, item: TutoringSession): Result<Unit> {
        if (!item.isFreeBlock && item.studentName.isBlank() && item.subject.isBlank()) {
            return Result.failure(IllegalArgumentException("Session label cannot be blank"))
        }
        return upsertDoc(userId, "tutoringSessions", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteTutoringSession(userId: String, id: String) = deleteDoc(userId, "tutoringSessions", id)

    suspend fun upsertRevisionBlock(userId: String, item: RevisionBlock): Result<Unit> {
        if (item.subject.isBlank() && item.topic.isBlank()) {
            return Result.failure(IllegalArgumentException("Subject or topic required"))
        }
        return upsertDoc(userId, "revisionBlocks", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteRevisionBlock(userId: String, id: String) = deleteDoc(userId, "revisionBlocks", id)

    suspend fun upsertHabitLog(userId: String, item: HabitLog): Result<Unit> {
        if (item.date.isBlank()) return Result.failure(IllegalArgumentException("Date required"))
        val normalizedDate = sanitizeDocId(item.date.trim())
        val normalizedItem = item.copy(date = normalizedDate)
        return upsertDoc(
            userId,
            "habitLogs",
            normalizedDate,
            normalizedItem.toFirestoreUpdateMap(),
            normalizedItem.toFirestoreCreateMap(userId)
        )
    }
    suspend fun deleteHabitLog(userId: String, date: String) = deleteDoc(userId, "habitLogs", date)

    suspend fun upsertMediaItem(userId: String, item: MediaItem): Result<Unit> {
        if (item.title.isBlank()) return Result.failure(IllegalArgumentException("Title required"))
        return upsertDoc(userId, "mediaItems", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteMediaItem(userId: String, id: String) = deleteDoc(userId, "mediaItems", id)

    suspend fun upsertCustomTrackerTable(userId: String, item: CustomTrackerTable): Result<Unit> {
        if (item.title.isBlank()) return Result.failure(IllegalArgumentException("Table title required"))
        return upsertDoc(userId, "customTrackerTables", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteCustomTrackerTable(userId: String, id: String) = deleteDoc(userId, "customTrackerTables", id)

    suspend fun upsertCustomTrackerRow(userId: String, item: CustomTrackerRow): Result<Unit> {
        if (item.tableId.isBlank()) return Result.failure(IllegalArgumentException("Table ID required"))
        return upsertDoc(userId, "customTrackerRows", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteCustomTrackerRow(userId: String, id: String) = deleteDoc(userId, "customTrackerRows", id)

    suspend fun upsertGoal(userId: String, item: Goal): Result<Unit> {
        if (item.title.isBlank()) return Result.failure(IllegalArgumentException("Goal title required"))
        return upsertDoc(userId, "goals", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteGoal(userId: String, id: String) = deleteDoc(userId, "goals", id)

    suspend fun upsertGoalMilestone(userId: String, item: GoalMilestone): Result<Unit> {
        if (item.goalId.isBlank() || item.title.isBlank()) {
            return Result.failure(IllegalArgumentException("Goal ID and milestone title required"))
        }
        return upsertDoc(userId, "goalMilestones", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteGoalMilestone(userId: String, id: String) = deleteDoc(userId, "goalMilestones", id)

    suspend fun upsertGoalProgressLog(userId: String, item: GoalProgressLog): Result<Unit> {
        if (item.goalId.isBlank() || item.date.isBlank()) {
            return Result.failure(IllegalArgumentException("Goal ID and date required"))
        }
        return upsertDoc(userId, "goalProgressLogs", item.id, item.toFirestoreUpdateMap(), item.toFirestoreCreateMap(userId))
    }
    suspend fun deleteGoalProgressLog(userId: String, id: String) = deleteDoc(userId, "goalProgressLogs", id)
}
