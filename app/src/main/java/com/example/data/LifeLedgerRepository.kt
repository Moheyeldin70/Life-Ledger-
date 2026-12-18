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
import com.example.data.sync.MergeStats
import com.example.data.sync.TrashCodec
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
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
    val firestoreRepo = FirestoreSyncRepository(db)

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
    }

    suspend fun prepareSessionForUser(email: String, displayName: String) {
        if (!isCloudActive) return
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

    fun observeAndMergeTodos(): Flow<Result<RemoteSnapshot<TodoItem>>> =
        firestoreRepo.observeTodos(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllTodosOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { remote ->
                    val local = localMap[remote.id]
                    local == null || remote.updatedAt >= local.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertTodos(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteTodo(it) }
                }
            }
        }

    fun observeAndMergePlannerBlocks(): Flow<Result<RemoteSnapshot<PlannerBlock>>> =
        firestoreRepo.observePlannerBlocks(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllPlannerBlocksOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertPlannerBlocks(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deletePlannerBlock(it) }
                }
            }
        }

    fun observeAndMergeJapanExpenses(): Flow<Result<RemoteSnapshot<JapanExpense>>> =
        firestoreRepo.observeJapanExpenses(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllJapanExpensesOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertJapanExpenses(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteJapanExpense(it) }
                }
            }
        }

    fun observeAndMergeCashflow(): Flow<Result<RemoteSnapshot<CashflowEntry>>> =
        firestoreRepo.observeCashflowEntries(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllCashflowOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertCashflowEntries(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteCashflowEntry(it) }
                }
            }
        }

    fun observeAndMergeBudgetRules(): Flow<Result<RemoteSnapshot<BudgetRule>>> =
        firestoreRepo.observeBudgetRules(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllBudgetRulesOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertBudgetRules(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteBudgetRule(it) }
                }
            }
        }

    fun observeAndMergeFitness(): Flow<Result<RemoteSnapshot<FitnessRecord>>> =
        firestoreRepo.observeFitnessRecords(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllFitnessRecordsOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertFitnessRecords(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteFitnessRecord(it) }
                }
            }
        }

    fun observeAndMergeTutoring(): Flow<Result<RemoteSnapshot<TutoringSession>>> =
        firestoreRepo.observeTutoringSessions(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllTutoringSessionsOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertTutoringSessions(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteTutoringSession(it) }
                }
            }
        }

    fun observeAndMergeRevision(): Flow<Result<RemoteSnapshot<RevisionBlock>>> =
        firestoreRepo.observeRevisionBlocks(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllRevisionBlocksOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertRevisionBlocks(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteRevisionBlock(it) }
                }
            }
        }

    fun observeAndMergeHabits(): Flow<Result<RemoteSnapshot<HabitLog>>> =
        firestoreRepo.observeHabitLogs(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllHabitLogsOnce().associateBy { it.date }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.date]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertHabitLogs(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.date }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteHabitLog(it) }
                }
            }
        }

    fun observeAndMergeMedia(): Flow<Result<RemoteSnapshot<MediaItem>>> =
        firestoreRepo.observeMediaItems(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllMediaItemsOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertMediaItems(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteMediaItem(it) }
                }
            }
        }

    fun observeAndMergeCustomTrackerTables(): Flow<Result<RemoteSnapshot<CustomTrackerTable>>> =
        firestoreRepo.observeCustomTrackerTables(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllCustomTrackerTablesOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertCustomTrackerTables(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach {
                        dao.deleteCustomTrackerTable(it)
                        dao.deleteRowsForTable(it)
                    }
                }
            }
        }

    fun observeAndMergeCustomTrackerRows(): Flow<Result<RemoteSnapshot<CustomTrackerRow>>> =
        firestoreRepo.observeCustomTrackerRows(currentUserId).onEach { res ->
            res.getOrNull()?.let { snap ->
                val localMap = dao.getAllCustomTrackerRowsOnce().associateBy { it.id }
                val toUpsert = snap.items.filter { r ->
                    val l = localMap[r.id]; l == null || r.updatedAt >= l.updatedAt
                }
                if (toUpsert.isNotEmpty()) dao.upsertCustomTrackerRows(toUpsert)
                if (!snap.hasPendingWrites) {
                    val remoteIds = snap.items.map { it.id }.toSet()
                    localMap.keys.filter { it !in remoteIds }.forEach { dao.deleteCustomTrackerRow(it) }
                }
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

    suspend fun pushAllLocalToCloud(settings: UserSettings): Result<MergeStats> {
        if (!isCloudActive) {
            return Result.success(MergeStats(0, 0, System.currentTimeMillis()))
        }
        var count = 0
        var firstError: Throwable? = null
        fun track(r: Result<Unit>) {
            if (r.isSuccess) count++ else if (firstError == null) firstError = r.exceptionOrNull()
        }
        track(pushProfileSettings(settings))
        dao.getAllTodosOnce().forEach { track(firestoreRepo.upsertTodo(currentUserId, it)) }
        dao.getAllPlannerBlocksOnce().forEach { track(firestoreRepo.upsertPlannerBlock(currentUserId, it)) }
        dao.getAllJapanExpensesOnce().forEach { track(firestoreRepo.upsertJapanExpense(currentUserId, it)) }
        dao.getAllCashflowOnce().forEach { track(firestoreRepo.upsertCashflowEntry(currentUserId, it)) }
        dao.getAllBudgetRulesOnce().forEach { track(firestoreRepo.upsertBudgetRule(currentUserId, it)) }
        dao.getAllFitnessRecordsOnce().forEach { track(firestoreRepo.upsertFitnessRecord(currentUserId, it)) }
        dao.getAllTutoringSessionsOnce().forEach { track(firestoreRepo.upsertTutoringSession(currentUserId, it)) }
        dao.getAllRevisionBlocksOnce().forEach { track(firestoreRepo.upsertRevisionBlock(currentUserId, it)) }
        dao.getAllHabitLogsOnce().forEach { track(firestoreRepo.upsertHabitLog(currentUserId, it)) }
        dao.getAllMediaItemsOnce().forEach { track(firestoreRepo.upsertMediaItem(currentUserId, it)) }
        dao.getAllCustomTrackerTablesOnce().forEach { track(firestoreRepo.upsertCustomTrackerTable(currentUserId, it)) }
        dao.getAllCustomTrackerRowsOnce().forEach { track(firestoreRepo.upsertCustomTrackerRow(currentUserId, it)) }
        return if (firstError != null && count == 0) {
            Result.failure(firstError!!)
        } else {
            Result.success(MergeStats(insertedOrUpdated = count, keptNewerLocal = 0, syncedAtMillis = System.currentTimeMillis()))
        }
    }

    suspend fun upsertTodo(item: TodoItem): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertTodo(stamped)
        return if (isCloudActive) firestoreRepo.upsertTodo(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteTodo(id: String): Result<Unit> {
        dao.getAllTodosOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapTodo(it)) }
        dao.deleteTodo(id)
        return if (isCloudActive) firestoreRepo.deleteTodo(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertPlannerBlock(item: PlannerBlock): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertPlannerBlock(stamped)
        return if (isCloudActive) firestoreRepo.upsertPlannerBlock(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deletePlannerBlock(id: String): Result<Unit> {
        dao.getAllPlannerBlocksOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapPlanner(it)) }
        dao.deletePlannerBlock(id)
        return if (isCloudActive) firestoreRepo.deletePlannerBlock(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertJapanExpense(item: JapanExpense): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertJapanExpense(stamped)
        return if (isCloudActive) firestoreRepo.upsertJapanExpense(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteJapanExpense(id: String): Result<Unit> {
        dao.getAllJapanExpensesOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapJapan(it)) }
        dao.deleteJapanExpense(id)
        return if (isCloudActive) firestoreRepo.deleteJapanExpense(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertCashflowEntry(item: CashflowEntry): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertCashflowEntry(stamped)
        return if (isCloudActive) firestoreRepo.upsertCashflowEntry(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteCashflowEntry(id: String): Result<Unit> {
        dao.getAllCashflowOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapCashflow(it)) }
        dao.deleteCashflowEntry(id)
        return if (isCloudActive) firestoreRepo.deleteCashflowEntry(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertBudgetRule(item: BudgetRule): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertBudgetRule(stamped)
        return if (isCloudActive) firestoreRepo.upsertBudgetRule(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteBudgetRule(id: String): Result<Unit> {
        dao.getAllBudgetRulesOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapBudgetRule(it)) }
        dao.deleteBudgetRule(id)
        return if (isCloudActive) firestoreRepo.deleteBudgetRule(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertFitnessRecord(item: FitnessRecord): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertFitnessRecord(stamped)
        return if (isCloudActive) firestoreRepo.upsertFitnessRecord(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteFitnessRecord(id: String): Result<Unit> {
        dao.getAllFitnessRecordsOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapFitness(it)) }
        dao.deleteFitnessRecord(id)
        return if (isCloudActive) firestoreRepo.deleteFitnessRecord(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertTutoringSession(item: TutoringSession): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertTutoringSession(stamped)
        return if (isCloudActive) firestoreRepo.upsertTutoringSession(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteTutoringSession(id: String): Result<Unit> {
        dao.getAllTutoringSessionsOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapTutoring(it)) }
        dao.deleteTutoringSession(id)
        return if (isCloudActive) firestoreRepo.deleteTutoringSession(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertRevisionBlock(item: RevisionBlock): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertRevisionBlock(stamped)
        return if (isCloudActive) firestoreRepo.upsertRevisionBlock(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteRevisionBlock(id: String): Result<Unit> {
        dao.getAllRevisionBlocksOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapRevision(it)) }
        dao.deleteRevisionBlock(id)
        return if (isCloudActive) firestoreRepo.deleteRevisionBlock(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertHabitLog(item: HabitLog): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertHabitLog(stamped)
        return if (isCloudActive) firestoreRepo.upsertHabitLog(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteHabitLog(date: String): Result<Unit> {
        dao.getAllHabitLogsOnce().firstOrNull { it.date == date }?.let { dao.upsertTrashItem(TrashCodec.wrapHabit(it)) }
        dao.deleteHabitLog(date)
        return if (isCloudActive) firestoreRepo.deleteHabitLog(currentUserId, date) else Result.success(Unit)
    }

    suspend fun upsertMediaItem(item: MediaItem): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertMediaItem(stamped)
        return if (isCloudActive) firestoreRepo.upsertMediaItem(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteMediaItem(id: String): Result<Unit> {
        dao.getAllMediaItemsOnce().firstOrNull { it.id == id }?.let { dao.upsertTrashItem(TrashCodec.wrapMedia(it)) }
        dao.deleteMediaItem(id)
        return if (isCloudActive) firestoreRepo.deleteMediaItem(currentUserId, id) else Result.success(Unit)
    }

    suspend fun upsertCustomTrackerTable(item: CustomTrackerTable): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertCustomTrackerTable(stamped)
        return if (isCloudActive) firestoreRepo.upsertCustomTrackerTable(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteCustomTrackerTableAndRows(tableId: String): Result<Unit> {
        val table = dao.getAllCustomTrackerTablesOnce().firstOrNull { it.id == tableId }
        val rows = dao.getCustomTrackerRowsForTableOnce(tableId)
        if (table != null) {
            dao.upsertTrashItem(TrashCodec.wrapCustomTable(table, rows))
        }
        dao.deleteRowsForTable(tableId)
        dao.deleteCustomTrackerTable(tableId)
        if (isCloudActive) {
            rows.forEach { firestoreRepo.deleteCustomTrackerRow(currentUserId, it.id) }
            return firestoreRepo.deleteCustomTrackerTable(currentUserId, tableId)
        }
        return Result.success(Unit)
    }

    suspend fun upsertCustomTrackerRow(item: CustomTrackerRow): Result<Unit> {
        val stamped = item.copy(updatedAt = System.currentTimeMillis())
        dao.upsertCustomTrackerRow(stamped)
        return if (isCloudActive) firestoreRepo.upsertCustomTrackerRow(currentUserId, stamped) else Result.success(Unit)
    }

    suspend fun deleteCustomTrackerRow(id: String): Result<Unit> {
        dao.getAllCustomTrackerRowsOnce().firstOrNull { it.id == id }?.let {
            dao.upsertTrashItem(TrashCodec.wrapCustomRow(it))
        }
        dao.deleteCustomTrackerRow(id)
        return if (isCloudActive) firestoreRepo.deleteCustomTrackerRow(currentUserId, id) else Result.success(Unit)
    }

    // --- Goals, Milestones & Trash ---
    suspend fun upsertGoal(goal: Goal) {
        dao.upsertGoal(goal.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteGoal(goalId: String) {
        val goal = dao.getAllGoalsOnce().firstOrNull { it.id == goalId }
        val ms = dao.getAllGoalMilestonesOnce().filter { it.goalId == goalId }
        val logs = dao.getAllGoalProgressLogsOnce().filter { it.goalId == goalId }
        if (goal != null) {
            dao.upsertTrashItem(TrashCodec.wrapGoal(goal, ms, logs))
        }
        dao.deleteMilestonesForGoal(goalId)
        dao.deleteProgressLogsForGoal(goalId)
        dao.deleteGoal(goalId)
    }

    suspend fun upsertGoalMilestone(milestone: GoalMilestone) {
        dao.upsertGoalMilestone(milestone.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteGoalMilestone(id: String) {
        dao.deleteGoalMilestone(id)
    }

    suspend fun upsertGoalProgressLog(log: GoalProgressLog) {
        dao.upsertGoalProgressLog(log.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun restoreTrashItem(trash: TrashItem): Boolean = TrashCodec.restoreTrashItem(trash, dao)

    suspend fun permanentlyDeleteTrashItem(id: String) = dao.deleteTrashItem(id)

    suspend fun emptyTrash() = dao.clearTrashItems()

    suspend fun upsertReport(item: GeneratedReport) = dao.upsertReport(item)
    suspend fun deleteReport(id: String) = dao.deleteReport(id)
}
