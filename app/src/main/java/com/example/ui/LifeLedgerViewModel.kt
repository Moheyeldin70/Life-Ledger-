package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LifeLedgerRepository
import com.example.data.local.SeedDataProvider
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.FitnessRecord
import com.example.data.model.GeneratedReport
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TutoringSession
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.UserSettings
import com.example.i18n.stringsFor
import com.example.pdf.PdfReportGenerator
import com.example.pdf.ReportInputSnapshot
import com.example.pdf.ReportMode
import com.example.pdf.ReportPeriod
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class UndoableDelete(
    val message: String,
    val restore: suspend () -> Unit
)

data class LifeLedgerUiState(
    val settings: UserSettings = UserSettings(),
    val todos: List<TodoItem> = emptyList(),
    val plannerBlocks: List<PlannerBlock> = emptyList(),
    val japanExpenses: List<JapanExpense> = emptyList(),
    val cashflowEntries: List<CashflowEntry> = emptyList(),
    val budgetRules: List<BudgetRule> = emptyList(),
    val fitnessRecords: List<FitnessRecord> = emptyList(),
    val tutoringSessions: List<TutoringSession> = emptyList(),
    val revisionBlocks: List<RevisionBlock> = emptyList(),
    val habitLogs: List<HabitLog> = emptyList(),
    val mediaItems: List<MediaItem> = emptyList(),
    val generatedReports: List<GeneratedReport> = emptyList(),
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val conflictingSessionIds: Set<String> = emptySet(),
    val isSyncing: Boolean = false,
    val isGeneratingPdf: Boolean = false,
    val syncErrorMessage: String? = null
)

class LifeLedgerViewModel(
    application: Application,
    db: FirebaseFirestore,
    private val currentUserId: String,
    private val userEmail: String,
    private val userDisplayName: String
) : ViewModel() {

    private val repo = LifeLedgerRepository(application, db, currentUserId)
    private val pdfGenerator = PdfReportGenerator(application)

    private val isSyncing = MutableStateFlow(false)
    private val isGeneratingPdf = MutableStateFlow(false)
    private val syncErrorMessage = MutableStateFlow<String?>(null)

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvent = _toastEvent.asSharedFlow()

    private val _undoEvent = MutableSharedFlow<UndoableDelete>(extraBufferCapacity = 4)
    val undoEvent = _undoEvent.asSharedFlow()

    private var realtimeSyncJob: Job? = null

    init {
        realtimeSyncJob = viewModelScope.launch {
            repo.prepareSessionForUser(userEmail, userDisplayName)
            val streams = listOf(
                launchStream("profile") { repo.observeRemoteProfileAndApply() },
                launchStream("todos") { repo.observeAndMergeTodos() },
                launchStream("plannerBlocks") { repo.observeAndMergePlannerBlocks() },
                launchStream("japanExpenses") { repo.observeAndMergeJapanExpenses() },
                launchStream("cashflowEntries") { repo.observeAndMergeCashflow() },
                launchStream("budgetRules") { repo.observeAndMergeBudgetRules() },
                launchStream("fitnessRecords") { repo.observeAndMergeFitness() },
                launchStream("tutoringSessions") { repo.observeAndMergeTutoring() },
                launchStream("revisionBlocks") { repo.observeAndMergeRevision() },
                launchStream("habitLogs") { repo.observeAndMergeHabits() },
                launchStream("mediaItems") { repo.observeAndMergeMedia() }
            )
            streams.forEach { it.join() }
        }
    }

    private fun <T> kotlinx.coroutines.CoroutineScope.launchStream(
        tag: String,
        flowProvider: () -> kotlinx.coroutines.flow.Flow<Result<T>>
    ): Job = launch {
        flowProvider()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("LifeLedgerVM", "Stream error [$tag]: ${rootError.message}", rootError)
                syncErrorMessage.value = rootError.localizedMessage
            }
            .collect { result ->
                result.onSuccess {
                    syncErrorMessage.value = null
                    repo.settingsRepo.updateSyncState(System.currentTimeMillis(), "SYNCED")
                }.onFailure { err ->
                    syncErrorMessage.value = err.localizedMessage
                    repo.settingsRepo.updateSyncState(uiState.value.settings.lastSyncTimestamp, "ERROR")
                }
            }
    }

    suspend fun prepareSignOutTeardown() {
        realtimeSyncJob?.cancel()
        realtimeSyncJob = null
        repo.clearAllLocalTables()
        repo.settingsRepo.clearSessionOnSignOut()
    }

    private val coreA = combine(
        repo.settingsRepo.settings,
        repo.todos,
        repo.plannerBlocks,
        repo.japanExpenses,
        repo.cashflowEntries
    ) { settings, todos, planner, japan, cashflow ->
        CoreGroupA(settings, todos, planner, japan, cashflow)
    }

    private val coreB = combine(
        repo.budgetRules,
        repo.fitnessRecords,
        repo.tutoringSessions,
        repo.revisionBlocks,
        repo.habitLogs
    ) { rules, fitness, tutoring, revision, habits ->
        CoreGroupB(rules, fitness, tutoring, revision, habits)
    }

    private val coreC = combine(
        repo.mediaItems,
        repo.generatedReports,
        isSyncing,
        isGeneratingPdf,
        syncErrorMessage
    ) { media, reports, syncing, pdfBusy, syncErr ->
        CoreGroupC(media, reports, syncing, pdfBusy, syncErr)
    }

    val uiState: StateFlow<LifeLedgerUiState> = combine(coreA, coreB, coreC) { a, b, c ->
        val (curStreak, bestStreak) = calculateStreaks(b.habits)
        val conflicts = detectTutoringConflicts(b.tutoring)
        LifeLedgerUiState(
            settings = a.settings,
            todos = a.todos,
            plannerBlocks = a.planner,
            japanExpenses = a.japan,
            cashflowEntries = a.cashflow,
            budgetRules = b.rules,
            fitnessRecords = b.fitness,
            tutoringSessions = b.tutoring,
            revisionBlocks = b.revision,
            habitLogs = b.habits,
            mediaItems = c.media,
            generatedReports = c.reports,
            currentStreak = curStreak,
            bestStreak = bestStreak,
            conflictingSessionIds = conflicts,
            isSyncing = c.syncing,
            isGeneratingPdf = c.pdfBusy,
            syncErrorMessage = c.syncError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LifeLedgerUiState()
    )

    private data class CoreGroupA(
        val settings: UserSettings,
        val todos: List<TodoItem>,
        val planner: List<PlannerBlock>,
        val japan: List<JapanExpense>,
        val cashflow: List<CashflowEntry>
    )

    private data class CoreGroupB(
        val rules: List<BudgetRule>,
        val fitness: List<FitnessRecord>,
        val tutoring: List<TutoringSession>,
        val revision: List<RevisionBlock>,
        val habits: List<HabitLog>
    )

    private data class CoreGroupC(
        val media: List<MediaItem>,
        val reports: List<GeneratedReport>,
        val syncing: Boolean,
        val pdfBusy: Boolean,
        val syncError: String?
    )

    fun todayDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private suspend fun syncCurrentProfile() {
        repo.pushProfileSettings(repo.settingsRepo.settings.first())
    }

    // --- Settings ---
    fun setUserName(name: String) = viewModelScope.launch {
        repo.settingsRepo.setUserName(name)
        syncCurrentProfile()
    }

    fun setLanguage(lang: AppLanguage) = viewModelScope.launch {
        repo.settingsRepo.setLanguage(lang)
        syncCurrentProfile()
    }

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        repo.settingsRepo.setThemeMode(mode)
        syncCurrentProfile()
    }

    fun setHabitDiscreteMode(enabled: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setHabitDiscreteMode(enabled)
    }

    fun setHabitPinCode(pin: String) = viewModelScope.launch {
        repo.settingsRepo.setHabitPinCode(pin)
    }

    fun setYenToEgpRate(rate: Double) = viewModelScope.launch {
        repo.settingsRepo.setYenToEgpRate(rate)
        syncCurrentProfile()
    }

    fun setTargetWeightKg(weight: Double) = viewModelScope.launch {
        repo.settingsRepo.setTargetWeightKg(weight)
        syncCurrentProfile()
    }

    // --- Todos ---
    fun upsertTodo(item: TodoItem) = viewModelScope.launch {
        repo.upsertTodo(item).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun toggleTodo(item: TodoItem) = viewModelScope.launch {
        val nextDone = !item.isCompleted
        repo.upsertTodo(item.copy(isCompleted = nextDone, completedAt = if (nextDone) System.currentTimeMillis() else null))
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deleteTodo(item: TodoItem) = viewModelScope.launch {
        repo.deleteTodo(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.title) { repo.upsertTodo(item) })
    }

    // --- Planner ---
    fun upsertPlannerBlock(item: PlannerBlock) = viewModelScope.launch {
        repo.upsertPlannerBlock(item).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun togglePlannerBlock(item: PlannerBlock) = viewModelScope.launch {
        repo.upsertPlannerBlock(item.copy(isCompleted = !item.isCompleted))
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deletePlannerBlock(item: PlannerBlock) = viewModelScope.launch {
        repo.deletePlannerBlock(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.title) { repo.upsertPlannerBlock(item) })
    }

    // --- Japan Expenses ---
    fun upsertJapanExpense(item: JapanExpense) = viewModelScope.launch {
        repo.upsertJapanExpense(item).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deleteJapanExpense(item: JapanExpense) = viewModelScope.launch {
        repo.deleteJapanExpense(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.productName) { repo.upsertJapanExpense(item) })
    }

    // --- Budget & Cashflow ---
    fun upsertCashflowEntry(item: CashflowEntry) = viewModelScope.launch {
        repo.upsertCashflowEntry(item).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deleteCashflowEntry(item: CashflowEntry) = viewModelScope.launch {
        repo.deleteCashflowEntry(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.partyOrItem) { repo.upsertCashflowEntry(item) })
    }

    fun upsertBudgetRule(rule: BudgetRule) = viewModelScope.launch {
        repo.upsertBudgetRule(rule).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deleteBudgetRule(rule: BudgetRule) = viewModelScope.launch {
        repo.deleteBudgetRule(rule.id)
        _undoEvent.tryEmit(UndoableDelete(rule.name) { repo.upsertBudgetRule(rule) })
    }

    fun applyStarterBudgetSplit() = viewModelScope.launch {
        SeedDataProvider.createStarterBudgetSplitRules().forEach { rule ->
            repo.upsertBudgetRule(rule)
        }
    }

    // --- Fitness ---
    fun upsertFitnessRecord(item: FitnessRecord) = viewModelScope.launch {
        repo.upsertFitnessRecord(item).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deleteFitnessRecord(item: FitnessRecord) = viewModelScope.launch {
        repo.deleteFitnessRecord(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.date) { repo.upsertFitnessRecord(item) })
    }

    // --- Tutoring ---
    fun upsertTutoringSession(item: TutoringSession) = viewModelScope.launch {
        repo.upsertTutoringSession(item).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deleteTutoringSession(item: TutoringSession) = viewModelScope.launch {
        repo.deleteTutoringSession(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.studentName) { repo.upsertTutoringSession(item) })
    }

    // --- Revision ---
    fun upsertRevisionBlock(item: RevisionBlock) = viewModelScope.launch {
        repo.upsertRevisionBlock(item).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun toggleRevisionBlock(item: RevisionBlock) = viewModelScope.launch {
        repo.upsertRevisionBlock(item.copy(isCompleted = !item.isCompleted))
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deleteRevisionBlock(item: RevisionBlock) = viewModelScope.launch {
        repo.deleteRevisionBlock(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.topic) { repo.upsertRevisionBlock(item) })
    }

    // --- Habit Logs ---
    fun markCleanToday(note: String = "") = viewModelScope.launch {
        repo.upsertHabitLog(HabitLog(date = todayDate(), status = "CLEAN", reflectionNote = note))
            .onSuccess { _toastEvent.tryEmit("Marked clean for ${todayDate()}") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun logHabitEntry(date: String, status: String, note: String) = viewModelScope.launch {
        repo.upsertHabitLog(HabitLog(date = date, status = status, reflectionNote = note))
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun deleteHabitLog(log: HabitLog) = viewModelScope.launch {
        repo.deleteHabitLog(log.date)
        _undoEvent.tryEmit(UndoableDelete(log.date) { repo.upsertHabitLog(log) })
    }

    // --- Media ---
    fun upsertMediaItem(item: MediaItem) = viewModelScope.launch {
        repo.upsertMediaItem(item).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun incrementMediaEpisode(item: MediaItem, delta: Int) = viewModelScope.launch {
        val next = (item.completedEpisodes + delta).coerceIn(0, item.totalEpisodes.coerceAtLeast(1))
        val nextStatus = if (next >= item.totalEpisodes && item.totalEpisodes > 0) "COMPLETED" else if (next > 0) "WATCHING" else item.status
        repo.upsertMediaItem(item.copy(completedEpisodes = next, status = nextStatus))
    }

    fun deleteMediaItem(item: MediaItem) = viewModelScope.launch {
        repo.deleteMediaItem(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.title) { repo.upsertMediaItem(item) })
    }

    // --- PDF Report Generation ---
    fun generatePdfReport(period: ReportPeriod, mode: ReportMode, refDate: String) {
        if (isGeneratingPdf.value) return
        viewModelScope.launch {
            isGeneratingPdf.value = true
            try {
                val s = uiState.value
                val resolvedName = s.settings.userName.ifBlank {
                    s.settings.googleAccountName.ifBlank { s.settings.googleAccountEmail }
                }
                val report = pdfGenerator.generate(
                    ReportInputSnapshot(
                        userName = resolvedName,
                        language = s.settings.language,
                        strings = stringsFor(s.settings.language),
                        period = period,
                        mode = mode,
                        referenceDate = refDate.ifBlank { todayDate() },
                        todos = s.todos,
                        plannerBlocks = s.plannerBlocks,
                        japanExpenses = s.japanExpenses,
                        cashflowEntries = s.cashflowEntries,
                        budgetRules = s.budgetRules,
                        fitnessRecords = s.fitnessRecords,
                        tutoringSessions = s.tutoringSessions,
                        revisionBlocks = s.revisionBlocks,
                        habitLogs = s.habitLogs,
                        mediaItems = s.mediaItems,
                        currentStreak = s.currentStreak,
                        bestStreak = s.bestStreak
                    )
                )
                repo.upsertReport(report)
                _toastEvent.tryEmit("PDF generated: ${report.reportCode}")
            } catch (e: Exception) {
                _toastEvent.tryEmit("PDF error: ${e.message ?: "Unknown"}")
            } finally {
                isGeneratingPdf.value = false
            }
        }
    }

    fun deleteGeneratedReport(report: GeneratedReport) = viewModelScope.launch {
        runCatching { File(report.filePath).delete() }
        repo.deleteReport(report.id)
        _toastEvent.tryEmit("Deleted ${report.reportCode}")
    }

    // --- Cloud Sync & JSON/CSV Backup ---
    fun syncNow() = viewModelScope.launch {
        isSyncing.value = true
        try {
            repo.settingsRepo.updateSyncState(uiState.value.settings.lastSyncTimestamp, "SYNCING")
            val res = repo.pushAllLocalToCloud(uiState.value.settings)
            res.onSuccess { stats ->
                repo.settingsRepo.updateSyncState(stats.syncedAtMillis, "SYNCED")
                _toastEvent.tryEmit("Cloud synced (${stats.insertedOrUpdated} items)")
            }.onFailure { err ->
                repo.settingsRepo.updateSyncState(uiState.value.settings.lastSyncTimestamp, "ERROR")
                _toastEvent.tryEmit("Sync error: ${err.message}")
            }
        } finally {
            isSyncing.value = false
        }
    }

    suspend fun buildJsonExport(): String = repo.syncManager.exportAllToJson(uiState.value.settings)
    suspend fun buildCsvExport(): String = repo.syncManager.exportAllToCsvBundle()

    fun importJsonBackup(jsonText: String) = viewModelScope.launch {
        val res = repo.syncManager.importAndMergeJson(jsonText)
        res.onSuccess { stats ->
            _toastEvent.tryEmit("Merged ${stats.insertedOrUpdated} records (${stats.keptNewerLocal} newer local kept)")
            syncNow()
        }.onFailure { err ->
            _toastEvent.tryEmit("Invalid JSON backup: ${err.message}")
        }
    }

    fun executeUndo(undo: UndoableDelete) = viewModelScope.launch {
        undo.restore()
    }

    private fun calculateStreaks(logs: List<HabitLog>): Pair<Int, Int> {
        if (logs.isEmpty()) return 0 to 0
        val byDate = logs.associateBy { it.date }
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        var current = 0
        val cal = Calendar.getInstance()
        val todayStr = fmt.format(cal.time)
        if (byDate[todayStr]?.status == "RELAPSE") {
            current = 0
        } else {
            if (byDate[todayStr] == null) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            while (true) {
                val d = fmt.format(cal.time)
                val entry = byDate[d]
                if (entry != null && entry.status == "CLEAN") {
                    current++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else {
                    break
                }
            }
        }

        val sortedDates = byDate.keys.sorted()
        var best = 0
        var run = 0
        var prevMillis: Long? = null
        for (d in sortedDates) {
            val entry = byDate[d] ?: continue
            val t = runCatching { fmt.parse(d)?.time }.getOrNull() ?: continue
            if (entry.status == "CLEAN") {
                val isConsecutive = prevMillis != null && ((t - prevMillis) in 72_000_000L..100_800_000L)
                run = if (isConsecutive) run + 1 else 1
                if (run > best) best = run
            } else {
                run = 0
            }
            prevMillis = t
        }
        return current to maxOf(best, current)
    }

    private fun detectTutoringConflicts(sessions: List<TutoringSession>): Set<String> {
        fun toMinutes(hhmm: String): Int {
            val parts = hhmm.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            return h * 60 + m
        }
        val conflicts = mutableSetOf<String>()
        val byDay = sessions.groupBy { it.dayOfWeek }
        for ((_, list) in byDay) {
            for (i in list.indices) {
                for (j in i + 1 until list.size) {
                    val a = list[i]
                    val b = list[j]
                    val aStart = toMinutes(a.startTime)
                    val aEnd = toMinutes(a.endTime)
                    val bStart = toMinutes(b.startTime)
                    val bEnd = toMinutes(b.endTime)
                    if (aStart < bEnd && bStart < aEnd) {
                        conflicts.add(a.id)
                        conflicts.add(b.id)
                    }
                }
            }
        }
        return conflicts
    }

    companion object {
        fun provideFactory(
            databaseId: String,
            currentUserId: String,
            userEmail: String,
            userDisplayName: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseFirestore.getInstance(databaseId)
                LifeLedgerViewModel(
                    application = app,
                    db = db,
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userDisplayName = userDisplayName
                )
            }
        }
    }
}
