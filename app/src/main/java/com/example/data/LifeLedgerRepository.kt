package com.example.data

import android.content.Context
import com.example.R
import com.example.data.local.LifeLedgerDao
import com.example.data.local.LifeLedgerDatabase
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.data.model.FitnessRecord
import com.example.data.model.GeneratedReport
import com.example.data.model.Goal
import com.example.data.model.GoalMilestone
import com.example.data.model.GoalProgressLog
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TrashItem
import com.example.data.model.TutoringSession
import com.example.data.prefs.AccentPalette
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.CornerStyle
import com.example.data.prefs.NavbarPosition
import com.example.data.prefs.StartTab
import com.example.data.prefs.UiDensity
import com.example.data.prefs.UserSettings
import com.example.data.prefs.UserSettingsRepository
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.RemoteSnapshot
import com.example.data.sync.BackupAndSyncManager
import com.example.data.sync.SyncBatchResult
import com.example.data.sync.SyncHealthSummary
import com.example.data.sync.SyncQueueManager
import com.example.data.sync.SyncStatusState
import com.example.data.sync.TrashCodec
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach

class LifeLedgerRepository(
    context: Context,
    db: FirebaseFirestore,
    private val currentUserId: String
) {
    constructor(context: Context) : this(
        context = context.applicationContext,
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        currentUserId = ""
    )

    private val localDb = LifeLedgerDatabase.getInstance(context)
    val dao: LifeLedgerDao = localDb.dao()
    val settingsRepo = UserSettingsRepository(context)
    val syncManager = BackupAndSyncManager(context, dao)
    val syncQueue = SyncQueueManager(context)
    val firestoreRepo = FirestoreSyncRepository(db)

    val syncHealth: StateFlow<SyncHealthSummary> = syncQueue.health

    val todos = dao.observeTodos()
    val plannerBlocks = dao.observePlannerBlocks()
    val japanExpenses = dao.observeJapanExpenses()
    val cashflowEntries = dao.observeCashflowEntries()
    val budgetRules = dao.observeBudgetRules()
    val fitnessRecords = dao.observeFitnessRecords()
    val tutoringSessions = dao.observeTutoringSessions()
    val revisionBlocks = dao.observeRevisionBlocks()
    val habitLogs = dao.observeHabitLogs()
    val mediaItems = dao.observeMediaItems()
    val generatedReports = dao.observeGeneratedReports()
    val customTrackerTables = dao.observeCustomTrackerTables()
    val customTrackerRows = dao.observeCustomTrackerRows()
    val goals = dao.observeGoals()
    val goalMilestones = dao.observeGoalMilestones()
    val goalProgressLogs = dao.observeGoalProgressLogs()
    val trashItems = dao.observeTrashItems()

    private val isCloudActive: Boolean get() = currentUserId.isNotBlank()

    suspend fun clearAllLocalTables() {
        dao.clearTodos()
        dao.clearPlannerBlocks()
        dao.clearJapanExpenses()
        dao.clearCashflowEntries()
        dao.clearBudgetRules()
        dao.clearFitnessRecords()
        dao.clearTutoringSessions()
        dao.clearRevisionBlocks()
        dao.clearHabitLogs()
        dao.clearMediaItems()
        dao.clearGeneratedReports()
        dao.clearCustomTrackerTables()
        dao.clearCustomTrackerRows()
        dao.clearGoals()
        dao.clearGoalMilestones()
        dao.clearGoalProgressLogs()
        dao.clearTrashItems()
        syncQueue.clearAll()
    }

    suspend fun prepareSessionForUser(email: String, displayName: String) {
        if (!isCloudActive) {
            syncQueue.setStatus(SyncStatusState.OFFLINE)
            return
        }
        val currentSettings = settingsRepo.settings.first()
        val switchingAccounts = currentSettings.activeUserUid.isNotBlank() &&
            currentSettings.activeUserUid != currentUserId
        if (switchingAccounts) {
            clearAllLocalTables()
        }
        settingsRepo.setActiveUserProfile(currentUserId, email, displayName)
        val refreshed = settingsRepo.settings.first()
        firestoreRepo.upsertUserProfile(
            userId = currentUserId,
            displayName = refreshed.userName.ifBlank { displayName },
            email = email,
            settings = refreshed
        )
        // If user previously created local entries in offline mode, push them to their newly connected account
        if (currentSettings.activeUserUid.isBlank()) {
            pushAllLocalToCloud(refreshed)
        } else if (syncQueue.getPendingOps().isNotEmpty()) {
            flushPendingSyncQueue(forceResetTimers = false)
        }
    }

    fun observeRemoteProfileAndApply(): Flow<Result<com.example.data.remote.UserProfileDoc?>> =
        firestoreRepo.observeUserProfile(currentUserId).onEach { result ->
            result.getOrNull()?.let { doc ->
                if (doc.displayName.isNotBlank()) settingsRepo.setUserName(doc.displayName)
                AppLanguage.entries.firstOrNull { it.name == doc.language }?.let { settingsRepo.setLanguage(it) }
                AppThemeMode.entries.firstOrNull { it.name == doc.themeMode }?.let { settingsRepo.setThemeMode(it) }
                settingsRepo.setYenToEgpRate(doc.yenToEgpRate)
                settingsRepo.setTargetWeightKg(doc.targetWeightKg)
                if (doc.defaultCurrency.isNotBlank()) settingsRepo.setDefaultCurrency(doc.defaultCurrency)
                val types = UserSettings.parseJsonStringList(doc.customHabitTypesJson)
                if (types.isNotEmpty()) settingsRepo.setCustomHabitTypes(types)
                settingsRepo.setHiddenBuiltinTrackers(UserSettings.parseJsonStringList(doc.hiddenBuiltinTrackersJson))
                NavbarPosition.entries.firstOrNull { it.name == doc.navbarPosition }?.let { settingsRepo.setNavbarPosition(it) }
                AccentPalette.entries.firstOrNull { it.name == doc.accentPalette }?.let { settingsRepo.setAccentPalette(it) }
                UiDensity.entries.firstOrNull { it.name == doc.uiDensity }?.let { settingsRepo.setUiDensity(it) }
                CornerStyle.entries.firstOrNull { it.name == doc.cornerStyle }?.let { settingsRepo.setCornerStyle(it) }
                StartTab.entries.firstOrNull { it.name == doc.startTab }?.let { settingsRepo.setStartTab(it) }
                settingsRepo.setShowTopBarLangToggle(doc.showTopBarLangToggle)
                settingsRepo.setShowTopBarThemeToggle(doc.showTopBarThemeToggle)
                settingsRepo.setShowDashboardQuickActions(doc.showDashboardQuickActions)
                settingsRepo.setShowDashboardKpis(doc.showDashboardKpis)
                settingsRepo.setShowDashboardCashflowChart(doc.showDashboardCashflowChart)
                settingsRepo.setConfirmBeforeDelete(doc.confirmBeforeDelete)
                settingsRepo.setWeekStartDay(doc.weekStartDay)
                settingsRepo.setDefaultRevisionMinutes(doc.defaultRevisionMinutes)
                settingsRepo.setDefaultReportPeriod(doc.defaultReportPeriod)
                settingsRepo.setDefaultReportMode(doc.defaultReportMode)
            }
        }

    /**
     * Reconciles a remote snapshot into Room using last-write-wins (`updatedAt`).
     * CRITICAL SAFETY: Local IDs with pending queued upserts are NEVER deleted even when
     * missing from the remote snapshot (prevents silent offline/failed-write data loss).
     */
    private fun <T> observeAndMergeCollection(
        collection: String,
        remoteFlow: Flow<Result<RemoteSnapshot<T>>>,
        loadLocal: suspend () -> List<T>,
        idOf: (T) -> String,
        updatedAtOf: (T) -> Long,
        upsertMany: suspend (List<T>) -> Unit,
        deleteOne: suspend (String) -> Unit
    ): Flow<Result<RemoteSnapshot<T>>> = remoteFlow.onEach { res ->
        res.getOrNull()?.let { snap ->
            val localMap = loadLocal().associateBy(idOf)
            val pendingDeleteIds = syncQueue.pendingDeleteIds(collection)
            val toUpsert = snap.items.filter { remote ->
                val rid = idOf(remote)
                if (rid in pendingDeleteIds) return@filter false
                val local = localMap[rid]
                local == null || updatedAtOf(remote) >= updatedAtOf(local)
            }
            if (toUpsert.isNotEmpty()) upsertMany(toUpsert)
            if (!snap.hasPendingWrites) {
                val remoteIds = snap.items.map(idOf).toSet()
                val protectedLocalIds = syncQueue.pendingUpsertIds(collection)
                localMap.keys
                    .filter { it !in remoteIds && it !in protectedLocalIds }
                    .forEach { deleteOne(it) }
            }
            syncQueue.recordSuccessfulSync()
        }
    }

    fun observeAndMergeTodos() = observeAndMergeCollection(
        COL_TODOS, firestoreRepo.observeTodos(currentUserId),
        { dao.getAllTodosOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertTodos(it) }, { dao.deleteTodo(it) }
    )

    fun observeAndMergePlannerBlocks() = observeAndMergeCollection(
        COL_PLANNER, firestoreRepo.observePlannerBlocks(currentUserId),
        { dao.getAllPlannerBlocksOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertPlannerBlocks(it) }, { dao.deletePlannerBlock(it) }
    )

    fun observeAndMergeJapanExpenses() = observeAndMergeCollection(
        COL_JAPAN, firestoreRepo.observeJapanExpenses(currentUserId),
        { dao.getAllJapanExpensesOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertJapanExpenses(it) }, { dao.deleteJapanExpense(it) }
    )

    fun observeAndMergeCashflow() = observeAndMergeCollection(
        COL_CASHFLOW, firestoreRepo.observeCashflowEntries(currentUserId),
        { dao.getAllCashflowOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertCashflowEntries(it) }, { dao.deleteCashflowEntry(it) }
    )

    fun observeAndMergeBudgetRules() = observeAndMergeCollection(
        COL_BUDGET_RULES, firestoreRepo.observeBudgetRules(currentUserId),
        { dao.getAllBudgetRulesOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertBudgetRules(it) }, { dao.deleteBudgetRule(it) }
    )

    fun observeAndMergeFitness() = observeAndMergeCollection(
        COL_FITNESS, firestoreRepo.observeFitnessRecords(currentUserId),
        { dao.getAllFitnessRecordsOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertFitnessRecords(it) }, { dao.deleteFitnessRecord(it) }
    )

    fun observeAndMergeTutoring() = observeAndMergeCollection(
        COL_TUTORING, firestoreRepo.observeTutoringSessions(currentUserId),
        { dao.getAllTutoringSessionsOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertTutoringSessions(it) }, { dao.deleteTutoringSession(it) }
    )

    fun observeAndMergeRevision() = observeAndMergeCollection(
        COL_REVISION, firestoreRepo.observeRevisionBlocks(currentUserId),
        { dao.getAllRevisionBlocksOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertRevisionBlocks(it) }, { dao.deleteRevisionBlock(it) }
    )

    fun observeAndMergeHabits() = observeAndMergeCollection(
        COL_HABITS, firestoreRepo.observeHabitLogs(currentUserId),
        { dao.getAllHabitLogsOnce() }, { it.date }, { it.updatedAt },
        { dao.upsertHabitLogs(it) }, { dao.deleteHabitLog(it) }
    )

    fun observeAndMergeMedia() = observeAndMergeCollection(
        COL_MEDIA, firestoreRepo.observeMediaItems(currentUserId),
        { dao.getAllMediaItemsOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertMediaItems(it) }, { dao.deleteMediaItem(it) }
    )

    fun observeAndMergeCustomTrackerTables() = observeAndMergeCollection(
        COL_CUSTOM_TABLES, firestoreRepo.observeCustomTrackerTables(currentUserId),
        { dao.getAllCustomTrackerTablesOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertCustomTrackerTables(it) },
        { tableId ->
            dao.deleteCustomTrackerTable(tableId)
            dao.deleteRowsForTable(tableId)
        }
    )

    fun observeAndMergeCustomTrackerRows() = observeAndMergeCollection(
        COL_CUSTOM_ROWS, firestoreRepo.observeCustomTrackerRows(currentUserId),
        { dao.getAllCustomTrackerRowsOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertCustomTrackerRows(it) }, { dao.deleteCustomTrackerRow(it) }
    )

    fun observeAndMergeGoals() = observeAndMergeCollection(
        COL_GOALS, firestoreRepo.observeGoals(currentUserId),
        { dao.getAllGoalsOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertGoals(it) }, { dao.deleteGoal(it) }
    )

    fun observeAndMergeGoalMilestones() = observeAndMergeCollection(
        COL_GOAL_MILESTONES, firestoreRepo.observeGoalMilestones(currentUserId),
        { dao.getAllGoalMilestonesOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertGoalMilestones(it) }, { dao.deleteGoalMilestone(it) }
    )

    fun observeAndMergeGoalProgressLogs() = observeAndMergeCollection(
        COL_GOAL_PROGRESS_LOGS, firestoreRepo.observeGoalProgressLogs(currentUserId),
        { dao.getAllGoalProgressLogsOnce() }, { it.id }, { it.updatedAt },
        { dao.upsertGoalProgressLogs(it) }, { dao.deleteGoalProgressLog(it) }
    )

    private suspend fun syncOpWithQueue(
        collection: String,
        docId: String,
        opType: String,
        remoteCall: suspend () -> Result<Unit>
    ): Result<Unit> {
        if (!isCloudActive) return Result.success(Unit)
        val result = remoteCall()
        result.onSuccess {
            syncQueue.remove(collection, docId)
        }.onFailure { err ->
            syncQueue.enqueue(
                collection = collection,
                docId = docId,
                opType = opType,
                error = err.localizedMessage ?: err::class.java.simpleName
            )
        }
        return result
    }

    suspend fun flushPendingSyncQueue(forceResetTimers: Boolean = false): SyncBatchResult {
        if (!isCloudActive) return SyncBatchResult(0, 0, "Offline mode")
        if (forceResetTimers) syncQueue.resetRetryTimersForImmediateFlush()
        val dueOps = syncQueue.getDueOps()
        if (dueOps.isEmpty()) {
            syncQueue.recordSuccessfulSync()
            return SyncBatchResult(0, 0, null)
        }
        syncQueue.setStatus(SyncStatusState.SYNCING)
        var succeeded = 0
        var failed = 0
        var firstError: String? = null
        for (op in dueOps) {
            val res = executeQueuedOp(op.collection, op.docId, op.opType)
            if (res.isSuccess) {
                syncQueue.remove(op.collection, op.docId)
                succeeded++
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "Sync retry failed"
                syncQueue.markFailure(op.collection, op.docId, msg)
                if (firstError == null) firstError = msg
                failed++
            }
        }
        if (failed == 0) {
            syncQueue.recordSuccessfulSync()
        }
        return SyncBatchResult(succeeded, failed, firstError)
    }

    private suspend fun executeQueuedOp(collection: String, docId: String, opType: String): Result<Unit> {
        return when (collection) {
            COL_TODOS -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteTodo(currentUserId, docId)
            } else {
                dao.getAllTodosOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertTodo(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_PLANNER -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deletePlannerBlock(currentUserId, docId)
            } else {
                dao.getAllPlannerBlocksOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertPlannerBlock(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_JAPAN -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteJapanExpense(currentUserId, docId)
            } else {
                dao.getAllJapanExpensesOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertJapanExpense(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_CASHFLOW -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteCashflowEntry(currentUserId, docId)
            } else {
                dao.getAllCashflowOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertCashflowEntry(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_BUDGET_RULES -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteBudgetRule(currentUserId, docId)
            } else {
                dao.getAllBudgetRulesOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertBudgetRule(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_FITNESS -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteFitnessRecord(currentUserId, docId)
            } else {
                dao.getAllFitnessRecordsOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertFitnessRecord(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_TUTORING -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteTutoringSession(currentUserId, docId)
            } else {
                dao.getAllTutoringSessionsOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertTutoringSession(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_REVISION -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteRevisionBlock(currentUserId, docId)
            } else {
                dao.getAllRevisionBlocksOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertRevisionBlock(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_HABITS -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteHabitLog(currentUserId, docId)
            } else {
                dao.getAllHabitLogsOnce().firstOrNull { it.date == docId }
                    ?.let { firestoreRepo.upsertHabitLog(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_MEDIA -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteMediaItem(currentUserId, docId)
            } else {
                dao.getAllMediaItemsOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertMediaItem(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_CUSTOM_TABLES -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteCustomTrackerTable(currentUserId, docId)
            } else {
                dao.getAllCustomTrackerTablesOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertCustomTrackerTable(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_CUSTOM_ROWS -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteCustomTrackerRow(currentUserId, docId)
            } else {
                dao.getAllCustomTrackerRowsOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertCustomTrackerRow(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_GOALS -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteGoal(currentUserId, docId)
            } else {
                dao.getAllGoalsOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertGoal(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_GOAL_MILESTONES -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteGoalMilestone(currentUserId, docId)
            } else {
                dao.getAllGoalMilestonesOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertGoalMilestone(currentUserId, it) } ?: Result.success(Unit)
            }
            COL_GOAL_PROGRESS_LOGS -> if (opType == SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteGoalProgressLog(currentUserId, docId)
            } else {
                dao.getAllGoalProgressLogsOnce().firstOrNull { it.id == docId }
                    ?.let { firestoreRepo.upsertGoalProgressLog(currentUserId, it) } ?: Result.success(Unit)
            }
            else -> Result.success(Unit)
        }
    }

    suspend fun pushProfileSettings(settings: UserSettings): Result<Unit> {
        if (!isCloudActive) return Result.success(Unit)
        return firestoreRepo.upsertUserProfile(
            userId = currentUserId,
            displayName = settings.userName,
            email = settings.googleAccountEmail,
            settings = settings
        )
    }

    suspend fun pushAllLocalToCloud(settings: UserSettings): SyncBatchResult {
        if (!isCloudActive) {
            return SyncBatchResult(0, 0, "Offline mode")
        }
        syncQueue.setStatus(SyncStatusState.SYNCING)
        var succeeded = 0
        var failed = 0
        var firstError: String? = null

        suspend fun track(collection: String?, docId: String?, r: Result<Unit>) {
            if (r.isSuccess) {
                succeeded++
                if (collection != null && docId != null) syncQueue.remove(collection, docId)
            } else {
                failed++
                val msg = r.exceptionOrNull()?.localizedMessage ?: r.exceptionOrNull()?.message
                if (firstError == null) firstError = msg
                if (collection != null && docId != null) {
                    syncQueue.enqueue(collection, docId, SyncQueueManager.OP_UPSERT, msg)
                }
            }
        }

        // First retry any queued deletes before pushing local rows
        syncQueue.getPendingOps()
            .filter { it.opType == SyncQueueManager.OP_DELETE }
            .forEach { delOp ->
                val r = executeQueuedOp(delOp.collection, delOp.docId, SyncQueueManager.OP_DELETE)
                if (r.isSuccess) {
                    syncQueue.remove(delOp.collection, delOp.docId)
                    succeeded++
                } else {
                    val msg = r.exceptionOrNull()?.localizedMessage
                    syncQueue.markFailure(delOp.collection, delOp.docId, msg)
                    if (firstError == null) firstError = msg
                    failed++
                }
            }

        track(null, null, pushProfileSettings(settings))
        dao.getAllTodosOnce().forEach { track(COL_TODOS, it.id, firestoreRepo.upsertTodo(currentUserId, it)) }
        dao.getAllPlannerBlocksOnce().forEach { track(COL_PLANNER, it.id, firestoreRepo.upsertPlannerBlock(currentUserId, it)) }
        dao.getAllJapanExpensesOnce().forEach { track(COL_JAPAN, it.id, firestoreRepo.upsertJapanExpense(currentUserId, it)) }
        dao.getAllCashflowOnce().forEach { track(COL_CASHFLOW, it.id, firestoreRepo.upsertCashflowEntry(currentUserId, it)) }
        dao.getAllBudgetRulesOnce().forEach { track(COL_BUDGET_RULES, it.id, firestoreRepo.upsertBudgetRule(currentUserId, it)) }
        dao.getAllFitnessRecordsOnce().forEach { track(COL_FITNESS, it.id, firestoreRepo.upsertFitnessRecord(currentUserId, it)) }
        dao.getAllTutoringSessionsOnce().forEach { track(COL_TUTORING, it.id, firestoreRepo.upsertTutoringSession(currentUserId, it)) }
        dao.getAllRevisionBlocksOnce().forEach { track(COL_REVISION, it.id, firestoreRepo.upsertRevisionBlock(currentUserId, it)) }
        dao.getAllHabitLogsOnce().forEach { track(COL_HABITS, it.date, firestoreRepo.upsertHabitLog(currentUserId, it)) }
        dao.getAllMediaItemsOnce().forEach { track(COL_MEDIA, it.id, firestoreRepo.upsertMediaItem(currentUserId, it)) }
        dao.getAllCustomTrackerTablesOnce().forEach { track(COL_CUSTOM_TABLES, it.id, firestoreRepo.upsertCustomTrackerTable(currentUserId, it)) }
        dao.getAllCustomTrackerRowsOnce().forEach { track(COL_CUSTOM_ROWS, it.id, firestoreRepo.upsertCustomTrackerRow(currentUserId, it)) }
        dao.getAllGoalsOnce().forEach { track(COL_GOALS, it.id, firestoreRepo.upsertGoal(currentUserId, it)) }
        dao.getAllGoalMilestonesOnce().forEach { track(COL_GOAL_MILESTONES, it.id, firestoreRepo.upsertGoalMilestone(currentUserId, it)) }
        dao.getAllGoalProgressLogsOnce().forEach { track(COL_GOAL_PROGRESS_LOGS, it.id, firestoreRepo.upsertGoalProgressLog(currentUserId, it)) }

        val now = System.currentTimeMillis()
        if (failed == 0) {
            syncQueue.recordSuccessfulSync(now)
        } else {
            syncQueue.setStatus(
                status = if (succeeded > 0) SyncStatusState.PARTIAL_FAILURE else SyncStatusState.ERROR,
                lastError = firstError
            )
        }
        return SyncBatchResult(succeeded, failed, firstError, now)
    }

    suspend fun upsertTodo(item: TodoItem): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertTodo(stamped)
        return syncOpWithQueue(COL_TODOS, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertTodo(currentUserId, stamped)
        }
    }

    suspend fun deleteTodo(id: String): Result<Unit> {
        dao.getAllTodosOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapTodo(it)) }
        dao.deleteTodo(id)
        return syncOpWithQueue(COL_TODOS, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteTodo(currentUserId, id)
        }
    }

    suspend fun upsertPlannerBlock(item: PlannerBlock): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertPlannerBlock(stamped)
        return syncOpWithQueue(COL_PLANNER, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertPlannerBlock(currentUserId, stamped)
        }
    }

    suspend fun deletePlannerBlock(id: String): Result<Unit> {
        dao.getAllPlannerBlocksOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapPlanner(it)) }
        dao.deletePlannerBlock(id)
        return syncOpWithQueue(COL_PLANNER, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deletePlannerBlock(currentUserId, id)
        }
    }

    suspend fun upsertJapanExpense(item: JapanExpense): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertJapanExpense(stamped)
        return syncOpWithQueue(COL_JAPAN, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertJapanExpense(currentUserId, stamped)
        }
    }

    suspend fun deleteJapanExpense(id: String): Result<Unit> {
        dao.getAllJapanExpensesOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapJapan(it)) }
        dao.deleteJapanExpense(id)
        return syncOpWithQueue(COL_JAPAN, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteJapanExpense(currentUserId, id)
        }
    }

    suspend fun upsertCashflowEntry(item: CashflowEntry): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertCashflowEntry(stamped)
        return syncOpWithQueue(COL_CASHFLOW, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertCashflowEntry(currentUserId, stamped)
        }
    }

    suspend fun deleteCashflowEntry(id: String): Result<Unit> {
        dao.getAllCashflowOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapCashflow(it)) }
        dao.deleteCashflowEntry(id)
        return syncOpWithQueue(COL_CASHFLOW, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteCashflowEntry(currentUserId, id)
        }
    }

    suspend fun upsertBudgetRule(item: BudgetRule): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertBudgetRule(stamped)
        return syncOpWithQueue(COL_BUDGET_RULES, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertBudgetRule(currentUserId, stamped)
        }
    }

    suspend fun deleteBudgetRule(id: String): Result<Unit> {
        dao.getAllBudgetRulesOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapBudgetRule(it)) }
        dao.deleteBudgetRule(id)
        return syncOpWithQueue(COL_BUDGET_RULES, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteBudgetRule(currentUserId, id)
        }
    }

    suspend fun upsertFitnessRecord(item: FitnessRecord): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertFitnessRecord(stamped)
        return syncOpWithQueue(COL_FITNESS, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertFitnessRecord(currentUserId, stamped)
        }
    }

    suspend fun deleteFitnessRecord(id: String): Result<Unit> {
        dao.getAllFitnessRecordsOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapFitness(it)) }
        dao.deleteFitnessRecord(id)
        return syncOpWithQueue(COL_FITNESS, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteFitnessRecord(currentUserId, id)
        }
    }

    suspend fun upsertTutoringSession(item: TutoringSession): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertTutoringSession(stamped)
        return syncOpWithQueue(COL_TUTORING, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertTutoringSession(currentUserId, stamped)
        }
    }

    suspend fun deleteTutoringSession(id: String): Result<Unit> {
        dao.getAllTutoringSessionsOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapTutoring(it)) }
        dao.deleteTutoringSession(id)
        return syncOpWithQueue(COL_TUTORING, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteTutoringSession(currentUserId, id)
        }
    }

    suspend fun upsertRevisionBlock(item: RevisionBlock): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertRevisionBlock(stamped)
        return syncOpWithQueue(COL_REVISION, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertRevisionBlock(currentUserId, stamped)
        }
    }

    suspend fun deleteRevisionBlock(id: String): Result<Unit> {
        dao.getAllRevisionBlocksOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapRevision(it)) }
        dao.deleteRevisionBlock(id)
        return syncOpWithQueue(COL_REVISION, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteRevisionBlock(currentUserId, id)
        }
    }

    suspend fun upsertHabitLog(item: HabitLog): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertHabitLog(stamped)
        return syncOpWithQueue(COL_HABITS, stamped.date, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertHabitLog(currentUserId, stamped)
        }
    }

    suspend fun deleteHabitLog(date: String): Result<Unit> {
        dao.getAllHabitLogsOnce().firstOrNull { it.date == date }?.let { dao.upsertTrashItem(TrashCodec.wrapHabit(it)) }
        dao.deleteHabitLog(date)
        return syncOpWithQueue(COL_HABITS, date, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteHabitLog(currentUserId, date)
        }
    }

    suspend fun upsertMediaItem(item: MediaItem): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertMediaItem(stamped)
        return syncOpWithQueue(COL_MEDIA, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertMediaItem(currentUserId, stamped)
        }
    }

    suspend fun deleteMediaItem(id: String): Result<Unit> {
        dao.getAllMediaItemsOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapMedia(it)) }
        dao.deleteMediaItem(id)
        return syncOpWithQueue(COL_MEDIA, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteMediaItem(currentUserId, id)
        }
    }

    suspend fun upsertCustomTrackerTable(item: CustomTrackerTable): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertCustomTrackerTable(stamped)
        return syncOpWithQueue(COL_CUSTOM_TABLES, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertCustomTrackerTable(currentUserId, stamped)
        }
    }

    suspend fun deleteCustomTrackerTableAndRows(tableId: String): Result<Unit> {
        val table = dao.getAllCustomTrackerTablesOnce().firstOrNull { it.id == tableId }
        val rows = dao.getCustomTrackerRowsForTableOnce(tableId)
        if (table != null) {
            dao.upsertTrashItem(TrashCodec.wrapCustomTable(table, rows))
        }
        dao.deleteRowsForTable(tableId)
        dao.deleteCustomTrackerTable(tableId)
        if (!isCloudActive) return Result.success(Unit)
        var firstError: Throwable? = null
        rows.forEach { row ->
            val res = syncOpWithQueue(COL_CUSTOM_ROWS, row.id, SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteCustomTrackerRow(currentUserId, row.id)
            }
            if (firstError == null) firstError = res.exceptionOrNull()
        }
        val tblRes = syncOpWithQueue(COL_CUSTOM_TABLES, tableId, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteCustomTrackerTable(currentUserId, tableId)
        }
        if (firstError == null) firstError = tblRes.exceptionOrNull()
        return firstError?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    suspend fun upsertCustomTrackerRow(item: CustomTrackerRow): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertCustomTrackerRow(stamped)
        return syncOpWithQueue(COL_CUSTOM_ROWS, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertCustomTrackerRow(currentUserId, stamped)
        }
    }

    suspend fun deleteCustomTrackerRow(id: String): Result<Unit> {
        dao.getAllCustomTrackerRowsOnce().firstOrNull { it.id == id }?.let {
            dao.upsertTrashItem(TrashCodec.wrapCustomRow(it))
        }
        dao.deleteCustomTrackerRow(id)
        return syncOpWithQueue(COL_CUSTOM_ROWS, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteCustomTrackerRow(currentUserId, id)
        }
    }

    // --- Goals, Milestones & Progress Logs (Now synced + queued) ---
    suspend fun upsertGoal(goal: Goal): Result<Unit> {
        val stamped = goal.copy(updatedAt = System.currentTimeMillis())
        dao.upsertGoal(stamped)
        return syncOpWithQueue(COL_GOALS, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertGoal(currentUserId, stamped)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        val goal = dao.getAllGoalsOnce().firstOrNull { it.id == goalId }
        val ms = dao.getAllGoalMilestonesOnce().filter { it.goalId == goalId }
        val logs = dao.getAllGoalProgressLogsOnce().filter { it.goalId == goalId }
        if (goal != null) {
            dao.upsertTrashItem(TrashCodec.wrapGoal(goal, ms, logs))
        }
        dao.deleteMilestonesForGoal(goalId)
        dao.deleteProgressLogsForGoal(goalId)
        dao.deleteGoal(goalId)
        if (!isCloudActive) return Result.success(Unit)
        var firstError: Throwable? = null
        ms.forEach { m ->
            val r = syncOpWithQueue(COL_GOAL_MILESTONES, m.id, SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteGoalMilestone(currentUserId, m.id)
            }
            if (firstError == null) firstError = r.exceptionOrNull()
        }
        logs.forEach { l ->
            val r = syncOpWithQueue(COL_GOAL_PROGRESS_LOGS, l.id, SyncQueueManager.OP_DELETE) {
                firestoreRepo.deleteGoalProgressLog(currentUserId, l.id)
            }
            if (firstError == null) firstError = r.exceptionOrNull()
        }
        val gRes = syncOpWithQueue(COL_GOALS, goalId, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteGoal(currentUserId, goalId)
        }
        if (firstError == null) firstError = gRes.exceptionOrNull()
        return firstError?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    suspend fun upsertGoalMilestone(milestone: GoalMilestone): Result<Unit> {
        val stamped = milestone.copy(updatedAt = System.currentTimeMillis())
        dao.upsertGoalMilestone(stamped)
        return syncOpWithQueue(COL_GOAL_MILESTONES, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertGoalMilestone(currentUserId, stamped)
        }
    }

    suspend fun deleteGoalMilestone(id: String): Result<Unit> {
        dao.deleteGoalMilestone(id)
        return syncOpWithQueue(COL_GOAL_MILESTONES, id, SyncQueueManager.OP_DELETE) {
            firestoreRepo.deleteGoalMilestone(currentUserId, id)
        }
    }

    suspend fun upsertGoalProgressLog(log: GoalProgressLog): Result<Unit> {
        val stamped = log.copy(updatedAt = System.currentTimeMillis())
        dao.upsertGoalProgressLog(stamped)
        return syncOpWithQueue(COL_GOAL_PROGRESS_LOGS, stamped.id, SyncQueueManager.OP_UPSERT) {
            firestoreRepo.upsertGoalProgressLog(currentUserId, stamped)
        }
    }

    suspend fun restoreTrashItem(trash: TrashItem): Boolean = TrashCodec.restoreTrashItem(trash, dao)

    suspend fun permanentlyDeleteTrashItem(id: String) = dao.deleteTrashItem(id)

    suspend fun emptyTrash() = dao.clearTrashItems()

    suspend fun upsertReport(item: GeneratedReport) = dao.upsertReport(item)
    suspend fun deleteReport(id: String) = dao.deleteReport(id)

    companion object {
        const val COL_TODOS = "todos"
        const val COL_PLANNER = "plannerBlocks"
        const val COL_JAPAN = "japanExpenses"
        const val COL_CASHFLOW = "cashflowEntries"
        const val COL_BUDGET_RULES = "budgetRules"
        const val COL_FITNESS = "fitnessRecords"
        const val COL_TUTORING = "tutoringSessions"
        const val COL_REVISION = "revisionBlocks"
        const val COL_HABITS = "habitLogs"
        const val COL_MEDIA = "mediaItems"
        const val COL_CUSTOM_TABLES = "customTrackerTables"
        const val COL_CUSTOM_ROWS = "customTrackerRows"
        const val COL_GOALS = "goals"
        const val COL_GOAL_MILESTONES = "goalMilestones"
        const val COL_GOAL_PROGRESS_LOGS = "goalProgressLogs"
    }
}
