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
import com.example.data.local.CustomColumnSpec
import com.example.data.local.SavedTrackerTemplate
import com.example.data.local.SeedDataProvider
import com.example.data.local.TrackerTemplateSpec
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
import com.example.data.model.OrganizationCodec
import com.example.data.model.PinnedItem
import com.example.data.model.PlannerBlock
import com.example.data.model.PlannerViewStyle
import com.example.data.model.RevisionBlock
import com.example.data.model.SavedAiPrompt
import com.example.data.model.TodoGroupMode
import com.example.data.model.TodoItem
import com.example.data.model.TodoSortMode
import com.example.data.model.TodoSubtask
import com.example.data.model.TodoViewStyle
import com.example.data.model.TrashItem
import com.example.data.model.TutoringSession
import com.example.data.sync.AutoBackupMeta
import com.example.data.sync.BackupPreview
import com.example.data.sync.DataIntegrityReport
import com.example.data.sync.SyncHealthSummary
import com.example.data.sync.SyncStatusState
import com.example.ai.AiActionProposal
import com.example.ai.AiBriefUiState
import com.example.ai.AiChatMessage
import com.example.ai.AiProposalValidator
import com.example.ai.LifeLedgerAiService
import com.example.ai.ProposalValidationResult
import com.example.data.prefs.AccentPalette
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.CornerStyle
import com.example.data.prefs.HomeLayoutPreset
import com.example.data.prefs.NavbarPosition
import com.example.data.prefs.StartTab
import com.example.data.prefs.UiDensity
import com.example.data.prefs.UserSettings
import com.example.domain.AnalyticsRangeFilter
import com.example.domain.DashboardIntelligenceSnapshot
import com.example.domain.LifeIntelligenceEngine
import com.example.domain.TimelineEvent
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
import java.util.UUID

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
    val customTrackerTables: List<CustomTrackerTable> = emptyList(),
    val customTrackerRows: List<CustomTrackerRow> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val goalMilestones: List<GoalMilestone> = emptyList(),
    val goalProgressLogs: List<GoalProgressLog> = emptyList(),
    val trashItems: List<TrashItem> = emptyList(),
    val rangeFilter: AnalyticsRangeFilter = AnalyticsRangeFilter(),
    val intelligenceSnapshot: DashboardIntelligenceSnapshot = LifeIntelligenceEngine.buildSnapshot(
        todos = emptyList(), plannerBlocks = emptyList(), cashflow = emptyList(), japanExpenses = emptyList(),
        fitnessRecords = emptyList(), tutoringSessions = emptyList(), revisionBlocks = emptyList(),
        habitLogs = emptyList(), mediaItems = emptyList(), goals = emptyList(), goalMilestones = emptyList(),
        goalProgressLogs = emptyList(), customTables = emptyList(), customRows = emptyList(),
        settings = UserSettings(), currentStreak = 0, bestStreak = 0,
        filter = AnalyticsRangeFilter(), todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    ),
    val universalTimeline: List<TimelineEvent> = emptyList(),
    val autoBackups: List<AutoBackupMeta> = emptyList(),
    val integrityReport: DataIntegrityReport? = null,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val conflictingSessionIds: Set<String> = emptySet(),
    val isSyncing: Boolean = false,
    val isGeneratingPdf: Boolean = false,
    val syncErrorMessage: String? = null,
    val syncHealth: SyncHealthSummary = SyncHealthSummary()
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
    private val aiService = LifeLedgerAiService()

    private val isSyncing = MutableStateFlow(false)
    private val isGeneratingPdf = MutableStateFlow(false)
    private val syncErrorMessage = MutableStateFlow<String?>(null)
    private val rangeFilterState = MutableStateFlow(AnalyticsRangeFilter())
    private val autoBackupsState = MutableStateFlow<List<AutoBackupMeta>>(emptyList())
    private val integrityReportState = MutableStateFlow<DataIntegrityReport?>(null)

    private val _aiBriefState = MutableStateFlow<AiBriefUiState>(AiBriefUiState.Idle)
    val aiBriefState: StateFlow<AiBriefUiState> = _aiBriefState

    data class AiChatUiState(
        val messages: List<AiChatMessage> = emptyList(),
        val isStreaming: Boolean = false,
        val includeWorkspaceContext: Boolean = true,
        val errorMessage: String? = null,
        val lastFailedPrompt: String? = null,
        val pendingProposals: List<AiActionProposal> = emptyList()
    )

    private val _aiChatState = MutableStateFlow(AiChatUiState())
    val aiChatState: StateFlow<AiChatUiState> = _aiChatState

    private val _toastEvent = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvent = _toastEvent.asSharedFlow()

    private val _undoEvent = MutableSharedFlow<UndoableDelete>(extraBufferCapacity = 4)
    val undoEvent = _undoEvent.asSharedFlow()

    private var realtimeSyncJob: Job? = null
    private var aiBriefJob: Job? = null
    private var aiChatJob: Job? = null
    private var hasAutoGeneratedBrief = false
    private val approvedProposalFingerprints = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            autoBackupsState.value = repo.syncManager.listAutoBackups()
            val curSettings = repo.settingsRepo.settings.first()
            if (curSettings.autoBackupEnabled) {
                val now = System.currentTimeMillis()
                val elapsed = now - curSettings.lastAutoBackupTimestamp
                if (elapsed > 24L * 3600L * 1000L && autoBackupsState.value.isEmpty()) {
                    repo.syncManager.createAutoBackup(curSettings, "daily").onSuccess {
                        repo.settingsRepo.setLastAutoBackupTimestamp(now)
                        autoBackupsState.value = repo.syncManager.listAutoBackups()
                    }
                }
            }
        }
        realtimeSyncJob = viewModelScope.launch {
            if (currentUserId.isNotBlank()) {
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
                    launchStream("mediaItems") { repo.observeAndMergeMedia() },
                    launchStream("customTrackerTables") { repo.observeAndMergeCustomTrackerTables() },
                    launchStream("customTrackerRows") { repo.observeAndMergeCustomTrackerRows() },
                    launchStream("goals") { repo.observeAndMergeGoals() },
                    launchStream("goalMilestones") { repo.observeAndMergeGoalMilestones() },
                    launchStream("goalProgressLogs") { repo.observeAndMergeGoalProgressLogs() }
                )
                streams.forEach { it.join() }
            } else {
                repo.syncQueue.setStatus(SyncStatusState.OFFLINE)
                repo.settingsRepo.updateSyncState(0L, "OFFLINE")
            }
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

    private val coreD = combine(
        repo.customTrackerTables,
        repo.customTrackerRows,
        repo.goals,
        repo.goalMilestones,
        repo.goalProgressLogs
    ) { tables, rows, goals, milestones, goalLogs ->
        CoreGroupD(tables, rows, goals, milestones, goalLogs)
    }

    private val coreE = combine(
        repo.trashItems,
        rangeFilterState,
        autoBackupsState,
        integrityReportState,
        repo.syncHealth
    ) { trash, range, backups, report, syncHealth ->
        CoreGroupE(trash, range, backups, report, syncHealth)
    }

    val uiState: StateFlow<LifeLedgerUiState> = combine(coreA, coreB, coreC, coreD, coreE) { a, b, c, d, e ->
        val (curStreak, bestStreak) = calculateStreaks(b.habits)
        val conflicts = detectTutoringConflicts(b.tutoring)
        val today = todayDate()
        val intelligence = LifeIntelligenceEngine.buildSnapshot(
            todos = a.todos,
            plannerBlocks = a.planner,
            cashflow = a.cashflow,
            japanExpenses = a.japan,
            fitnessRecords = b.fitness,
            tutoringSessions = b.tutoring,
            revisionBlocks = b.revision,
            habitLogs = b.habits,
            mediaItems = c.media,
            goals = d.goals,
            goalMilestones = d.goalMilestones,
            goalProgressLogs = d.goalProgressLogs,
            customTables = d.tables,
            customRows = d.rows,
            settings = a.settings,
            currentStreak = curStreak,
            bestStreak = bestStreak,
            filter = e.rangeFilter,
            todayIso = today
        )
        val timeline = LifeIntelligenceEngine.buildUniversalTimeline(
            todos = a.todos,
            plannerBlocks = a.planner,
            cashflow = a.cashflow,
            japanExpenses = a.japan,
            fitnessRecords = b.fitness,
            revisionBlocks = b.revision,
            habitLogs = b.habits,
            mediaItems = c.media,
            goals = d.goals,
            goalMilestones = d.goalMilestones,
            goalProgressLogs = d.goalProgressLogs,
            customTables = d.tables,
            customRows = d.rows,
            defaultCurrency = a.settings.defaultCurrency,
            habitDiscreteMode = a.settings.habitDiscreteMode
        )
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
            customTrackerTables = d.tables,
            customTrackerRows = d.rows,
            goals = d.goals,
            goalMilestones = d.goalMilestones,
            goalProgressLogs = d.goalProgressLogs,
            trashItems = e.trash,
            rangeFilter = e.rangeFilter,
            intelligenceSnapshot = intelligence,
            universalTimeline = timeline,
            autoBackups = e.autoBackups,
            integrityReport = e.integrityReport,
            currentStreak = curStreak,
            bestStreak = bestStreak,
            conflictingSessionIds = conflicts,
            isSyncing = c.syncing,
            isGeneratingPdf = c.pdfBusy,
            syncErrorMessage = c.syncError,
            syncHealth = e.syncHealth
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

    private data class CoreGroupD(
        val tables: List<CustomTrackerTable>,
        val rows: List<CustomTrackerRow>,
        val goals: List<Goal>,
        val goalMilestones: List<GoalMilestone>,
        val goalProgressLogs: List<GoalProgressLog>
    )

    private data class CoreGroupE(
        val trash: List<TrashItem>,
        val rangeFilter: AnalyticsRangeFilter,
        val autoBackups: List<AutoBackupMeta>,
        val integrityReport: DataIntegrityReport?,
        val syncHealth: SyncHealthSummary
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

    fun setDefaultCurrency(currency: String) = viewModelScope.launch {
        repo.settingsRepo.setDefaultCurrency(currency)
        syncCurrentProfile()
    }

    fun addCustomHabitType(type: String) = viewModelScope.launch {
        val clean = type.trim()
        if (clean.isBlank()) return@launch
        val current = repo.settingsRepo.settings.first().customHabitTypes().toMutableList()
        if (current.none { it.equals(clean, ignoreCase = true) }) {
            current.add(clean)
            repo.settingsRepo.setCustomHabitTypes(current)
            syncCurrentProfile()
        }
    }

    fun renameCustomHabitType(oldType: String, newType: String) = viewModelScope.launch {
        val cleanNew = newType.trim()
        if (cleanNew.isBlank()) return@launch
        val updated = repo.settingsRepo.settings.first().customHabitTypes().map {
            if (it == oldType) cleanNew else it
        }
        repo.settingsRepo.setCustomHabitTypes(updated)
        syncCurrentProfile()
    }

    fun deleteCustomHabitType(type: String) = viewModelScope.launch {
        val current = repo.settingsRepo.settings.first().customHabitTypes().filterNot { it == type }
        repo.settingsRepo.setCustomHabitTypes(current)
        syncCurrentProfile()
    }

    fun hideBuiltinTracker(trackerId: String, label: String) = viewModelScope.launch {
        val current = repo.settingsRepo.settings.first().hiddenBuiltinTrackers().toMutableSet()
        val previous = current.toList()
        current.add(trackerId)
        repo.settingsRepo.setHiddenBuiltinTrackers(current.toList())
        syncCurrentProfile()
        _undoEvent.tryEmit(UndoableDelete(label) {
            repo.settingsRepo.setHiddenBuiltinTrackers(previous)
            syncCurrentProfile()
        })
    }

    fun restoreHiddenBuiltinTrackers() = viewModelScope.launch {
        repo.settingsRepo.setHiddenBuiltinTrackers(emptyList())
        syncCurrentProfile()
    }

    fun setNavbarPosition(pos: NavbarPosition) = viewModelScope.launch {
        repo.settingsRepo.setNavbarPosition(pos)
        syncCurrentProfile()
    }

    fun setAccentPalette(palette: AccentPalette) = viewModelScope.launch {
        repo.settingsRepo.setAccentPalette(palette)
        syncCurrentProfile()
    }

    fun setUiDensity(density: UiDensity) = viewModelScope.launch {
        repo.settingsRepo.setUiDensity(density)
        syncCurrentProfile()
    }

    fun setCornerStyle(style: CornerStyle) = viewModelScope.launch {
        repo.settingsRepo.setCornerStyle(style)
        syncCurrentProfile()
    }

    fun setStartTab(tab: StartTab) = viewModelScope.launch {
        repo.settingsRepo.setStartTab(tab)
        syncCurrentProfile()
    }

    fun setShowTopBarLangToggle(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowTopBarLangToggle(show)
        syncCurrentProfile()
    }

    fun setShowTopBarThemeToggle(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowTopBarThemeToggle(show)
        syncCurrentProfile()
    }

    fun setShowDashboardQuickActions(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardQuickActions(show)
        syncCurrentProfile()
    }

    fun setShowDashboardKpis(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardKpis(show)
        syncCurrentProfile()
    }

    fun setShowDashboardCashflowChart(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardCashflowChart(show)
        syncCurrentProfile()
    }

    fun setShowDashboardHero(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardHero(show)
        syncCurrentProfile()
    }

    fun setShowDashboardAiBrief(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardAiBrief(show)
        syncCurrentProfile()
    }

    fun setShowDashboardTodaysTasks(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardTodaysTasks(show)
        syncCurrentProfile()
    }

    fun setShowDashboardTodaysStudy(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardTodaysStudy(show)
        syncCurrentProfile()
    }

    fun setShowDashboardGoals(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardGoals(show)
    }

    fun setShowDashboardDeadlines(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardDeadlines(show)
    }

    fun setShowDashboardMilestones(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardMilestones(show)
    }

    fun setShowDashboardRecentActivity(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardRecentActivity(show)
    }

    fun setRangeFilter(filter: AnalyticsRangeFilter) {
        rangeFilterState.value = filter
    }

    fun setAiModulePermission(module: String, allowed: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setAiModulePermission(module, allowed)
    }

    fun setHomeLayoutPreset(preset: HomeLayoutPreset) = viewModelScope.launch {
        repo.settingsRepo.setHomeLayoutPreset(preset)
        syncCurrentProfile()
    }

    fun setDashboardKpiColumns(cols: Int) = viewModelScope.launch {
        repo.settingsRepo.setDashboardKpiColumns(cols)
        syncCurrentProfile()
    }

    fun setDashboardGreetingTagline(tagline: String) = viewModelScope.launch {
        repo.settingsRepo.setDashboardGreetingTagline(tagline)
        syncCurrentProfile()
    }

    fun resetHomeCustomization() = viewModelScope.launch {
        repo.settingsRepo.resetHomeCustomizationToDefaults()
        syncCurrentProfile()
        _toastEvent.tryEmit(stringsFor(uiState.value.settings.language).appearanceResetNotice)
    }

    fun setConfirmBeforeDelete(confirm: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setConfirmBeforeDelete(confirm)
        syncCurrentProfile()
    }

    fun setWeekStartDay(day: Int) = viewModelScope.launch {
        repo.settingsRepo.setWeekStartDay(day)
        syncCurrentProfile()
    }

    fun setDefaultRevisionMinutes(minutes: Int) = viewModelScope.launch {
        repo.settingsRepo.setDefaultRevisionMinutes(minutes)
        syncCurrentProfile()
    }

    fun setDefaultReportPeriod(period: String) = viewModelScope.launch {
        repo.settingsRepo.setDefaultReportPeriod(period)
        syncCurrentProfile()
    }

    fun setDefaultReportMode(mode: String) = viewModelScope.launch {
        repo.settingsRepo.setDefaultReportMode(mode)
        syncCurrentProfile()
    }

    fun resetCustomizationToDefaults() = viewModelScope.launch {
        repo.settingsRepo.resetCustomizationToDefaults()
        syncCurrentProfile()
        _toastEvent.tryEmit(stringsFor(uiState.value.settings.language).appearanceResetNotice)
    }

    // --- Universal Pinning & Workspace Organization ---
    fun setShowDashboardPinned(show: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setShowDashboardPinned(show)
    }

    fun togglePin(item: PinnedItem) = viewModelScope.launch {
        val currentJson = uiState.value.settings.pinnedItemsJson
        val (updatedJson, nowPinned) = OrganizationCodec.togglePinnedItem(currentJson, item)
        repo.settingsRepo.setPinnedItemsJson(updatedJson)
        val strings = stringsFor(uiState.value.settings.language)
        _toastEvent.tryEmit("${if (nowPinned) strings.pinLabel else strings.unpinLabel}: ${item.title}")
    }

    fun movePinnedItem(key: String, delta: Int) = viewModelScope.launch {
        val updated = OrganizationCodec.movePinnedItem(uiState.value.settings.pinnedItemsJson, key, delta)
        repo.settingsRepo.setPinnedItemsJson(updated)
    }

    fun renamePinnedItem(key: String, newTitle: String) = viewModelScope.launch {
        val updated = OrganizationCodec.renamePinnedItem(uiState.value.settings.pinnedItemsJson, key, newTitle)
        repo.settingsRepo.setPinnedItemsJson(updated)
    }

    fun moveNavTab(tabKey: String, delta: Int) = viewModelScope.launch {
        val current = uiState.value.settings.orderedNavTabs()
        repo.settingsRepo.setNavTabOrder(OrganizationCodec.moveKeyInOrder(current, tabKey, delta))
    }

    fun renameNavTab(tabKey: String, newName: String) = viewModelScope.launch {
        val map = uiState.value.settings.navTabNames().toMutableMap()
        if (newName.trim().isBlank()) map.remove(tabKey) else map[tabKey] = newName.trim()
        repo.settingsRepo.setNavTabNames(map)
    }

    fun moveHomeSection(sectionKey: String, delta: Int) = viewModelScope.launch {
        val current = uiState.value.settings.orderedHomeSections()
        repo.settingsRepo.setHomeSectionOrder(OrganizationCodec.moveKeyInOrder(current, sectionKey, delta))
    }

    fun renameHomeSection(sectionKey: String, newName: String) = viewModelScope.launch {
        val map = uiState.value.settings.homeSectionNames().toMutableMap()
        if (newName.trim().isBlank()) map.remove(sectionKey) else map[sectionKey] = newName.trim()
        repo.settingsRepo.setHomeSectionNames(map)
    }

    fun moveBuiltinTracker(routeKey: String, delta: Int) = viewModelScope.launch {
        val current = uiState.value.settings.orderedBuiltinTrackers()
        repo.settingsRepo.setBuiltinTrackersOrder(OrganizationCodec.moveKeyInOrder(current, routeKey, delta))
    }

    fun renameBuiltinTracker(routeKey: String, newName: String) = viewModelScope.launch {
        val map = uiState.value.settings.builtinTrackerNames().toMutableMap()
        if (newName.trim().isBlank()) map.remove(routeKey) else map[routeKey] = newName.trim()
        repo.settingsRepo.setBuiltinTrackersNames(map)
    }

    fun resetOrganizationCustomization() = viewModelScope.launch {
        repo.settingsRepo.resetOrganizationCustomization()
        _toastEvent.tryEmit(stringsFor(uiState.value.settings.language).appearanceResetNotice)
    }

    // --- Saved AI Prompts ---
    fun saveAiPrompt(title: String, prompt: String) = viewModelScope.launch {
        val trimmed = prompt.trim()
        if (trimmed.isBlank()) return@launch
        val current = uiState.value.settings.savedAiPrompts().toMutableList()
        val finalTitle = title.trim().ifBlank { trimmed.take(36) }
        current.add(0, SavedAiPrompt(title = finalTitle, prompt = trimmed))
        repo.settingsRepo.setSavedAiPromptsJson(OrganizationCodec.encodeSavedAiPrompts(current))
    }

    fun renameAiPrompt(id: String, newTitle: String) = viewModelScope.launch {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return@launch
        val updated = uiState.value.settings.savedAiPrompts().map {
            if (it.id == id) it.copy(title = trimmed) else it
        }
        repo.settingsRepo.setSavedAiPromptsJson(OrganizationCodec.encodeSavedAiPrompts(updated))
    }

    fun deleteAiPrompt(id: String) = viewModelScope.launch {
        val updated = uiState.value.settings.savedAiPrompts().filterNot { it.id == id }
        repo.settingsRepo.setSavedAiPromptsJson(OrganizationCodec.encodeSavedAiPrompts(updated))
    }

    // --- Productivity Customization ---
    fun setTodoSortMode(mode: TodoSortMode) = viewModelScope.launch { repo.settingsRepo.setTodoSortMode(mode) }
    fun setTodoGroupMode(mode: TodoGroupMode) = viewModelScope.launch { repo.settingsRepo.setTodoGroupMode(mode) }
    fun setTodoViewStyle(style: TodoViewStyle) = viewModelScope.launch { repo.settingsRepo.setTodoViewStyle(style) }
    fun setTodoShowCompleted(show: Boolean) = viewModelScope.launch { repo.settingsRepo.setTodoShowCompleted(show) }
    fun setPlannerSortMode(mode: TodoSortMode) = viewModelScope.launch { repo.settingsRepo.setPlannerSortMode(mode) }
    fun setPlannerViewStyle(style: PlannerViewStyle) = viewModelScope.launch { repo.settingsRepo.setPlannerViewStyle(style) }
    fun setPlannerShowCompleted(show: Boolean) = viewModelScope.launch { repo.settingsRepo.setPlannerShowCompleted(show) }

    fun addTodoCategory(cat: String) = viewModelScope.launch {
        val trimmed = cat.trim()
        if (trimmed.isBlank()) return@launch
        val current = uiState.value.settings.customTodoCategories()
        if (!current.contains(trimmed)) repo.settingsRepo.setTodoCategories(current + trimmed)
    }

    fun renameTodoCategory(oldCat: String, newCat: String) = viewModelScope.launch {
        val trimmed = newCat.trim()
        if (trimmed.isBlank()) return@launch
        val updated = uiState.value.settings.customTodoCategories().map { if (it == oldCat) trimmed else it }
        repo.settingsRepo.setTodoCategories(updated)
        uiState.value.todos.filter { it.category == oldCat }.forEach {
            repo.upsertTodo(it.copy(category = trimmed))
        }
    }

    fun deleteTodoCategory(cat: String) = viewModelScope.launch {
        val current = uiState.value.settings.customTodoCategories()
        if (current.size <= 1) return@launch
        repo.settingsRepo.setTodoCategories(current.filterNot { it == cat })
    }

    fun moveTodoCategory(cat: String, delta: Int) = viewModelScope.launch {
        val current = uiState.value.settings.customTodoCategories()
        repo.settingsRepo.setTodoCategories(OrganizationCodec.moveKeyInOrder(current, cat, delta))
    }

    fun addPlannerTag(tag: String) = viewModelScope.launch {
        val trimmed = tag.trim()
        if (trimmed.isBlank()) return@launch
        val current = uiState.value.settings.customPlannerTags()
        if (!current.contains(trimmed)) repo.settingsRepo.setPlannerTags(current + trimmed)
    }

    fun renamePlannerTag(oldTag: String, newTag: String) = viewModelScope.launch {
        val trimmed = newTag.trim()
        if (trimmed.isBlank()) return@launch
        val updated = uiState.value.settings.customPlannerTags().map { if (it == oldTag) trimmed else it }
        repo.settingsRepo.setPlannerTags(updated)
        uiState.value.plannerBlocks.filter { it.subjectOrTag == oldTag }.forEach {
            repo.upsertPlannerBlock(it.copy(subjectOrTag = trimmed))
        }
    }

    fun deletePlannerTag(tag: String) = viewModelScope.launch {
        val current = uiState.value.settings.customPlannerTags()
        if (current.size <= 1) return@launch
        repo.settingsRepo.setPlannerTags(current.filterNot { it == tag })
    }

    fun addPlannerViewType(viewName: String) = viewModelScope.launch {
        val trimmed = viewName.trim()
        if (trimmed.isBlank()) return@launch
        val current = uiState.value.settings.customPlannerViewTypes()
        if (!current.contains(trimmed)) repo.settingsRepo.setPlannerViewTypes(current + trimmed)
    }

    fun renamePlannerViewType(oldView: String, newView: String) = viewModelScope.launch {
        val trimmed = newView.trim()
        if (trimmed.isBlank()) return@launch
        val updated = uiState.value.settings.customPlannerViewTypes().map { if (it == oldView) trimmed else it }
        repo.settingsRepo.setPlannerViewTypes(updated)
        uiState.value.plannerBlocks.filter { it.viewType == oldView }.forEach {
            repo.upsertPlannerBlock(it.copy(viewType = trimmed))
        }
    }

    fun deletePlannerViewType(viewName: String) = viewModelScope.launch {
        val current = uiState.value.settings.customPlannerViewTypes()
        if (current.size <= 1) return@launch
        repo.settingsRepo.setPlannerViewTypes(current.filterNot { it == viewName })
    }

    fun resetProductivityCustomization() = viewModelScope.launch {
        repo.settingsRepo.resetProductivityCustomization()
    }

    // --- AI Brief & AI Assistant ---
    fun ensureInitialAiBrief() {
        if (hasAutoGeneratedBrief) return
        if (_aiBriefState.value is AiBriefUiState.Idle) {
            hasAutoGeneratedBrief = true
            generateAiBrief()
        }
    }

    fun generateAiBrief() {
        aiBriefJob?.cancel()
        aiBriefJob = viewModelScope.launch {
            _aiBriefState.value = AiBriefUiState.Loading
            var latestText = ""
            try {
                aiService.streamDailyBrief(uiState.value).collect { partial ->
                    latestText = partial
                    _aiBriefState.value = AiBriefUiState.Streaming(partial)
                }
                if (latestText.isBlank()) {
                    _aiBriefState.value = AiBriefUiState.Error("Empty AI brief response received.")
                } else {
                    _aiBriefState.value = AiBriefUiState.Success(latestText)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w("LifeLedgerVM", "AI brief error: ${t.message}", t)
                _aiBriefState.value = AiBriefUiState.Error(
                    t.localizedMessage?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
                )
            }
        }
    }

    fun setAiIncludeWorkspaceContext(include: Boolean) {
        _aiChatState.value = _aiChatState.value.copy(includeWorkspaceContext = include)
    }

    fun clearAiChat() {
        aiChatJob?.cancel()
        _aiChatState.value = _aiChatState.value.copy(
            messages = emptyList(),
            isStreaming = false,
            errorMessage = null,
            lastFailedPrompt = null
        )
    }

    fun retryLastAiChatPrompt() {
        val failed = _aiChatState.value.lastFailedPrompt ?: return
        val historyWithoutFailedUser = _aiChatState.value.messages.dropLastWhile { it.isUser && it.text == failed }
        _aiChatState.value = _aiChatState.value.copy(
            messages = historyWithoutFailedUser,
            errorMessage = null,
            lastFailedPrompt = null
        )
        sendAiChatMessage(failed)
    }

    fun sendAiChatMessage(rawPrompt: String) {
        val trimmed = rawPrompt.trim()
        if (trimmed.isBlank() || _aiChatState.value.isStreaming) return

        val historySnapshot = _aiChatState.value.messages
        val userMessage = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed
        )
        val assistantId = UUID.randomUUID().toString()
        val placeholderAssistant = AiChatMessage(
            id = assistantId,
            isUser = false,
            text = ""
        )

        _aiChatState.value = _aiChatState.value.copy(
            messages = historySnapshot + userMessage + placeholderAssistant,
            isStreaming = true,
            errorMessage = null,
            lastFailedPrompt = null
        )

        aiChatJob?.cancel()
        aiChatJob = viewModelScope.launch {
            var latestReply = ""
            try {
                aiService.streamChatReply(
                    history = historySnapshot,
                    userPrompt = trimmed,
                    state = uiState.value,
                    includeWorkspaceContext = _aiChatState.value.includeWorkspaceContext
                ).collect { partial ->
                    latestReply = partial
                    _aiChatState.value = _aiChatState.value.copy(
                        messages = _aiChatState.value.messages.map { msg ->
                            if (msg.id == assistantId) msg.copy(text = partial) else msg
                        }
                    )
                }
                if (latestReply.isBlank()) {
                    _aiChatState.value = _aiChatState.value.copy(
                        messages = _aiChatState.value.messages.filterNot { it.id == assistantId },
                        isStreaming = false,
                        errorMessage = "Empty AI response received.",
                        lastFailedPrompt = trimmed
                    )
                } else {
                    val (cleanReply, proposals) = LifeLedgerAiService.parseActionProposals(latestReply)
                    val existingFps = _aiChatState.value.pendingProposals.map { AiProposalValidator.fingerprint(it) }.toSet()
                    val freshProposals = proposals.filter { p ->
                        val fp = AiProposalValidator.fingerprint(p)
                        fp !in existingFps && fp !in approvedProposalFingerprints
                    }
                    _aiChatState.value = _aiChatState.value.copy(
                        messages = _aiChatState.value.messages.map { msg ->
                            if (msg.id == assistantId) msg.copy(text = cleanReply.ifBlank { latestReply }) else msg
                        },
                        isStreaming = false,
                        pendingProposals = if (freshProposals.isNotEmpty()) {
                            _aiChatState.value.pendingProposals + freshProposals
                        } else {
                            _aiChatState.value.pendingProposals
                        }
                    )
                }
            } catch (ce: CancellationException) {
                _aiChatState.value = _aiChatState.value.copy(isStreaming = false)
                throw ce
            } catch (t: Throwable) {
                Log.w("LifeLedgerVM", "AI chat error: ${t.message}", t)
                _aiChatState.value = _aiChatState.value.copy(
                    messages = _aiChatState.value.messages.filterNot { it.id == assistantId && it.text.isBlank() },
                    isStreaming = false,
                    errorMessage = t.localizedMessage?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName,
                    lastFailedPrompt = trimmed
                )
            }
        }
    }

    fun approveAiProposal(proposal: AiActionProposal) = viewModelScope.launch {
        val validated = when (val res = AiProposalValidator.validate(proposal)) {
            is ProposalValidationResult.Invalid -> {
                _toastEvent.tryEmit("Invalid proposal: ${res.reason}")
                return@launch
            }
            is ProposalValidationResult.Valid -> res.proposal
        }
        val fp = AiProposalValidator.fingerprint(validated)
        if (!approvedProposalFingerprints.add(fp)) {
            dismissAiProposal(proposal.id)
            _toastEvent.tryEmit("Already approved: ${validated.title}")
            return@launch
        }

        val fallbackDate = todayDate()
        val effectiveDate = validated.date.ifBlank { fallbackDate }
        val cur = uiState.value.settings.defaultCurrency.ifBlank { "EGP" }
        val saveResult: Result<Unit> = runCatching {
            when (validated.actionType) {
                "ADD_TODO" -> repo.upsertTodo(
                    TodoItem(
                        title = validated.title,
                        category = validated.category,
                        dueDate = validated.date,
                        notes = validated.summary
                    )
                ).getOrThrow()
                "ADD_CASHFLOW" -> repo.upsertCashflowEntry(
                    CashflowEntry(
                        date = effectiveDate,
                        type = validated.entryType,
                        partyOrItem = validated.title,
                        category = validated.category,
                        amount = validated.amount,
                        currency = cur,
                        notes = validated.summary
                    )
                ).getOrThrow()
                "ADD_GOAL" -> repo.upsertGoal(
                    Goal(
                        title = validated.title,
                        description = validated.summary,
                        category = validated.category,
                        targetValue = validated.targetValue,
                        unit = validated.unit,
                        deadline = validated.date
                    )
                ).getOrThrow()
                "ADD_FITNESS" -> repo.upsertFitnessRecord(
                    FitnessRecord(
                        date = effectiveDate,
                        weightKg = validated.weightKg,
                        notes = validated.summary
                    )
                ).getOrThrow()
                "ADD_REVISION" -> repo.upsertRevisionBlock(
                    RevisionBlock(
                        date = effectiveDate,
                        dayLabel = effectiveDate,
                        subject = validated.subject,
                        topic = validated.title,
                        durationMinutes = validated.durationMinutes,
                        notes = validated.summary
                    )
                ).getOrThrow()
            }
        }
        dismissAiProposal(proposal.id)
        if (saveResult.isSuccess) {
            val statusNote = if (currentUserId.isBlank()) " (saved locally)" else ""
            _toastEvent.tryEmit("${stringsFor(uiState.value.settings.language).os.aiApproveAction}: ${validated.title}$statusNote")
        } else {
            // Item is persisted locally and queued in SyncQueueManager for retry
            _toastEvent.tryEmit("Saved locally — queued for cloud sync: ${validated.title}")
        }
    }

    fun dismissAiProposal(id: String) {
        _aiChatState.value = _aiChatState.value.copy(
            pendingProposals = _aiChatState.value.pendingProposals.filterNot { it.id == id }
        )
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

    fun toggleTodoSubtask(item: TodoItem, subtaskId: String) = viewModelScope.launch {
        val updated = OrganizationCodec.parseSubtasksJson(item.subtasksJson).map { sub ->
            if (sub.id == subtaskId) sub.copy(done = !sub.done) else sub
        }
        repo.upsertTodo(item.copy(subtasksJson = OrganizationCodec.encodeSubtasksJson(updated)))
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun duplicateTodo(item: TodoItem) = viewModelScope.launch {
        repo.upsertTodo(
            item.copy(
                id = UUID.randomUUID().toString(),
                title = "${item.title} (Copy)",
                isCompleted = false,
                completedAt = null,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun moveTodoOrder(visibleIds: List<String>, todoId: String, delta: Int) = viewModelScope.launch {
        val updated = OrganizationCodec.moveStringIdWithSeed(
            currentOrder = uiState.value.settings.todoCustomOrder(),
            visibleIds = visibleIds,
            targetId = todoId,
            delta = delta
        )
        repo.settingsRepo.setTodoCustomOrder(updated)
    }

    fun clearCompletedTodos() = viewModelScope.launch {
        val completed = uiState.value.todos.filter { it.isCompleted }
        completed.forEach { repo.deleteTodo(it.id) }
        if (completed.isNotEmpty()) {
            _undoEvent.tryEmit(UndoableDelete("${completed.size} completed") {
                completed.forEach { repo.upsertTodo(it) }
            })
        }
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

    fun duplicatePlannerBlock(item: PlannerBlock) = viewModelScope.launch {
        repo.upsertPlannerBlock(
            item.copy(
                id = UUID.randomUUID().toString(),
                title = "${item.title} (Copy)",
                isCompleted = false,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun movePlannerOrder(visibleIds: List<String>, blockId: String, delta: Int) = viewModelScope.launch {
        val updated = OrganizationCodec.moveStringIdWithSeed(
            currentOrder = uiState.value.settings.plannerCustomOrder(),
            visibleIds = visibleIds,
            targetId = blockId,
            delta = delta
        )
        repo.settingsRepo.setPlannerCustomOrder(updated)
    }

    fun clearCompletedPlannerBlocks() = viewModelScope.launch {
        val completed = uiState.value.plannerBlocks.filter { it.isCompleted }
        completed.forEach { repo.deletePlannerBlock(it.id) }
        if (completed.isNotEmpty()) {
            _undoEvent.tryEmit(UndoableDelete("${completed.size} completed") {
                completed.forEach { repo.upsertPlannerBlock(it) }
            })
        }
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

    fun loadJapanChecklistTemplate() = viewModelScope.launch {
        val s = uiState.value.settings
        SeedDataProvider.createJapanPackingTemplateRows(
            secondaryCurrency = s.defaultCurrency,
            rate = s.yenToEgpRate
        ).forEach { repo.upsertJapanExpense(it) }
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

    fun moveBudgetRule(rule: BudgetRule, delta: Int) = viewModelScope.launch {
        val sorted = uiState.value.budgetRules.sortedBy { it.sortOrder }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == rule.id }
        if (idx < 0) return@launch
        val target = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (target == idx) return@launch
        val moved = sorted.removeAt(idx)
        sorted.add(target, moved)
        sorted.forEachIndexed { index, r ->
            if (r.sortOrder != index) repo.upsertBudgetRule(r.copy(sortOrder = index))
        }
    }

    fun applyStarterBudgetSplit() = viewModelScope.launch {
        val cur = uiState.value.settings.defaultCurrency
        SeedDataProvider.createStarterBudgetSplitRules(cur).forEach { rule ->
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
        _undoEvent.tryEmit(UndoableDelete(item.studentName.ifBlank { item.startTime }) { repo.upsertTutoringSession(item) })
    }

    fun loadWeeklyTutoringTemplate() = viewModelScope.launch {
        val cur = uiState.value.settings.defaultCurrency
        SeedDataProvider.createWeeklyTutoringTemplate(cur).forEach { repo.upsertTutoringSession(it) }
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

    fun loadRevisionCramTemplate() = viewModelScope.launch {
        SeedDataProvider.createRevisionCramTemplate(todayDate()).forEach { repo.upsertRevisionBlock(it) }
    }

    // --- Habit Logs ---
    fun markCleanToday(note: String = "") = viewModelScope.launch {
        repo.upsertHabitLog(HabitLog(date = todayDate(), status = "CLEAN", reflectionNote = note))
            .onSuccess { _toastEvent.tryEmit("Marked clean for ${todayDate()}") }
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun logHabitEntry(
        date: String,
        status: String,
        timeStr: String = "",
        habitType: String = "",
        sourceOrWebsite: String = "",
        note: String = ""
    ) = viewModelScope.launch {
        repo.upsertHabitLog(
            HabitLog(
                date = date.trim(),
                status = status,
                timeStr = timeStr.trim(),
                habitType = habitType.trim(),
                sourceOrWebsite = sourceOrWebsite.trim(),
                reflectionNote = note.trim()
            )
        ).onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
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
        val maxEp = maxOf(item.totalEpisodes, item.completedEpisodes + delta, 0)
        val next = (item.completedEpisodes + delta).coerceIn(0, maxEp.coerceAtLeast(0))
        val nextStatus = if (item.totalEpisodes > 0 && next >= item.totalEpisodes) "COMPLETED"
        else if (next > 0) "WATCHING" else item.status
        repo.upsertMediaItem(item.copy(completedEpisodes = next, status = nextStatus))
    }

    fun deleteMediaItem(item: MediaItem) = viewModelScope.launch {
        repo.deleteMediaItem(item.id)
        _undoEvent.tryEmit(UndoableDelete(item.title) { repo.upsertMediaItem(item) })
    }

    // --- Custom Trackers & Templates ---
    fun upsertCustomTrackerTable(table: CustomTrackerTable) = viewModelScope.launch {
        repo.upsertCustomTrackerTable(table)
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun createCustomTrackerTable(
        title: String,
        description: String,
        viewMode: String,
        columns: List<CustomColumnSpec>,
        accentColorHex: Long = 0xFF164E63L
    ) {
        val table = CustomTrackerTable(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            description = description.trim(),
            templateKey = "CUSTOM",
            viewMode = viewMode,
            columnsJson = SeedDataProvider.encodeColumnsJson(columns),
            accentColorHex = accentColorHex,
            sortOrder = uiState.value.customTrackerTables.size
        )
        upsertCustomTrackerTable(table)
    }

    fun instantiateCustomTemplate(spec: TrackerTemplateSpec, customTitle: String = "") {
        val lang = uiState.value.settings.language
        val (table, rows) = SeedDataProvider.instantiateTemplate(
            spec = spec,
            lang = lang,
            sortOrder = uiState.value.customTrackerTables.size
        )
        val finalTable = if (customTitle.isNotBlank()) table.copy(title = customTitle.trim()) else table
        viewModelScope.launch {
            repo.upsertCustomTrackerTable(finalTable)
            rows.forEach { repo.upsertCustomTrackerRow(it) }
        }
    }

    fun duplicateCustomTrackerTable(source: CustomTrackerTable) = viewModelScope.launch {
        val newTableId = UUID.randomUUID().toString()
        val copyTitle = "${source.title} (Copy)"
        val copyTable = source.copy(
            id = newTableId,
            title = copyTitle,
            sortOrder = uiState.value.customTrackerTables.size
        )
        repo.upsertCustomTrackerTable(copyTable)
        val sourceRows = uiState.value.customTrackerRows.filter { it.tableId == source.id }
        sourceRows.forEachIndexed { idx, row ->
            repo.upsertCustomTrackerRow(
                row.copy(id = UUID.randomUUID().toString(), tableId = newTableId, sortOrder = idx)
            )
        }
        _toastEvent.tryEmit(copyTitle)
    }

    fun duplicateBuiltinTrackerAsCustom(builtinId: String, displayTitle: String) = viewModelScope.launch {
        val s = uiState.value
        val newTableId = UUID.randomUUID().toString()
        val copyTitle = "$displayTitle (Copy)"
        val cols: List<CustomColumnSpec>
        val rowMaps: List<Map<String, String>>
        var defaultView = "TABLE"
        var accent = 0xFF164E63L

        when (builtinId) {
            "JAPAN" -> {
                accent = 0xFF2563EBL
                cols = listOf(
                    CustomColumnSpec("day", "Day", "TEXT"),
                    CustomColumnSpec("store", "Store", "TEXT"),
                    CustomColumnSpec("product", "Product", "TEXT"),
                    CustomColumnSpec("qty", "Qty", "NUMBER"),
                    CustomColumnSpec("price", "Unit Price", "NUMBER"),
                    CustomColumnSpec("scope", "Scope", "TEXT")
                )
                rowMaps = s.japanExpenses.map {
                    mapOf("day" to it.dayLabel, "store" to it.storeName, "product" to it.productName, "qty" to it.quantity.toString(), "price" to it.unitPriceYen.toString(), "scope" to it.locationScope)
                }
            }
            "BUDGET" -> {
                accent = 0xFF059669L
                cols = listOf(
                    CustomColumnSpec("date", "Date", "DATE"),
                    CustomColumnSpec("type", "Type", "TEXT"),
                    CustomColumnSpec("item", "Source / Item", "TEXT"),
                    CustomColumnSpec("category", "Category", "TEXT"),
                    CustomColumnSpec("amount", "Amount", "NUMBER"),
                    CustomColumnSpec("currency", "Currency", "TEXT")
                )
                rowMaps = s.cashflowEntries.map {
                    mapOf("date" to it.date, "type" to it.type, "item" to it.partyOrItem, "category" to it.category, "amount" to it.amount.toString(), "currency" to it.currency)
                }
            }
            "FITNESS" -> {
                accent = 0xFFE11D48L
                defaultView = "CHART"
                cols = listOf(
                    CustomColumnSpec("date", "Date", "DATE"),
                    CustomColumnSpec("weight", "Weight (kg)", "NUMBER"),
                    CustomColumnSpec("fat", "Fat (%)", "NUMBER"),
                    CustomColumnSpec("muscle", "Muscle (%)", "NUMBER"),
                    CustomColumnSpec("water", "Water (%)", "NUMBER"),
                    CustomColumnSpec("bmr", "BMR", "NUMBER")
                )
                rowMaps = s.fitnessRecords.map {
                    mapOf("date" to it.date, "weight" to it.weightKg.toString(), "fat" to it.bodyFatPercent.toString(), "muscle" to it.musclePercent.toString(), "water" to it.waterPercent.toString(), "bmr" to it.bmrKcal.toString())
                }
            }
            "TUTORING" -> {
                accent = 0xFF0284C7L
                defaultView = "SCHEDULE"
                cols = listOf(
                    CustomColumnSpec("day", "Day", "TEXT"),
                    CustomColumnSpec("time", "Time", "TEXT"),
                    CustomColumnSpec("student", "Student", "TEXT"),
                    CustomColumnSpec("subject", "Subject", "TEXT"),
                    CustomColumnSpec("fee", "Fee", "NUMBER")
                )
                rowMaps = s.tutoringSessions.map { session ->
                    val d = stringsFor(s.settings.language).dayNamesShort.getOrElse(session.dayOfWeek) { session.dayOfWeek.toString() }
                    mapOf("day" to d, "time" to "${session.startTime}-${session.endTime}", "student" to session.studentName, "subject" to session.subject, "fee" to session.feeAmount.toString())
                }
            }
            "REVISION" -> {
                accent = 0xFF7C3AEDL
                cols = listOf(
                    CustomColumnSpec("day", "Day", "TEXT"),
                    CustomColumnSpec("date", "Date", "DATE"),
                    CustomColumnSpec("subject", "Subject", "TEXT"),
                    CustomColumnSpec("topic", "Topic", "TEXT"),
                    CustomColumnSpec("minutes", "Minutes", "NUMBER")
                )
                rowMaps = s.revisionBlocks.map {
                    mapOf("day" to it.dayLabel, "date" to it.date, "subject" to it.subject, "topic" to it.topic, "minutes" to it.durationMinutes.toString())
                }
            }
            "HABIT" -> {
                accent = 0xFFD97706L
                cols = listOf(
                    CustomColumnSpec("date", "Date", "DATE"),
                    CustomColumnSpec("time", "Time", "TEXT"),
                    CustomColumnSpec("status", "Status", "TEXT"),
                    CustomColumnSpec("type", "Type", "TEXT"),
                    CustomColumnSpec("source", "Website / Source", "TEXT")
                )
                rowMaps = s.habitLogs.map {
                    mapOf("date" to it.date, "time" to it.timeStr, "status" to it.status, "type" to it.habitType, "source" to it.sourceOrWebsite)
                }
            }
            else -> {
                accent = 0xFF0D9488L
                defaultView = "GRID"
                cols = listOf(
                    CustomColumnSpec("title", "Title", "TEXT"),
                    CustomColumnSpec("type", "Type", "TEXT"),
                    CustomColumnSpec("status", "Status", "TEXT"),
                    CustomColumnSpec("start", "Start Date", "DATE"),
                    CustomColumnSpec("finish", "Finish Date", "DATE"),
                    CustomColumnSpec("rating", "Rating", "NUMBER")
                )
                rowMaps = s.mediaItems.map {
                    mapOf("title" to it.title, "type" to it.mediaType, "status" to it.status, "start" to it.startDate, "finish" to it.finishDate, "rating" to it.rating.toString())
                }
            }
        }

        val table = CustomTrackerTable(
            id = newTableId,
            title = copyTitle,
            description = displayTitle,
            templateKey = builtinId,
            viewMode = defaultView,
            columnsJson = SeedDataProvider.encodeColumnsJson(cols),
            accentColorHex = accent,
            sortOrder = s.customTrackerTables.size
        )
        repo.upsertCustomTrackerTable(table)
        rowMaps.forEachIndexed { idx, map ->
            val numeric = map.values.firstNotNullOfOrNull { it.toDoubleOrNull() } ?: 0.0
            repo.upsertCustomTrackerRow(
                CustomTrackerRow(
                    id = UUID.randomUUID().toString(),
                    tableId = newTableId,
                    sortOrder = idx,
                    dateOrGroup = map["date"] ?: map["day"] ?: "",
                    cellsJson = SeedDataProvider.encodeCellsJson(map),
                    numericValue = numeric
                )
            )
        }
        _toastEvent.tryEmit(copyTitle)
    }

    fun deleteCustomTrackerTable(table: CustomTrackerTable) = viewModelScope.launch {
        val backupRows = uiState.value.customTrackerRows.filter { it.tableId == table.id }
        repo.deleteCustomTrackerTableAndRows(table.id)
        _undoEvent.tryEmit(UndoableDelete(table.title) {
            repo.upsertCustomTrackerTable(table)
            backupRows.forEach { repo.upsertCustomTrackerRow(it) }
        })
    }

    fun moveCustomTrackerTable(table: CustomTrackerTable, delta: Int) = viewModelScope.launch {
        val sorted = uiState.value.customTrackerTables.sortedBy { it.sortOrder }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == table.id }
        if (idx < 0) return@launch
        val target = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (target == idx) return@launch
        val moved = sorted.removeAt(idx)
        sorted.add(target, moved)
        sorted.forEachIndexed { index, t ->
            if (t.sortOrder != index) repo.upsertCustomTrackerTable(t.copy(sortOrder = index))
        }
    }

    fun upsertCustomTrackerRow(row: CustomTrackerRow) = viewModelScope.launch {
        repo.upsertCustomTrackerRow(row)
            .onFailure { _toastEvent.tryEmit(it.localizedMessage ?: "Sync error") }
    }

    fun moveCustomTrackerRow(row: CustomTrackerRow, tableRows: List<CustomTrackerRow>, delta: Int) = viewModelScope.launch {
        val sorted = tableRows.sortedBy { it.sortOrder }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == row.id }
        if (idx < 0) return@launch
        val target = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (target == idx) return@launch
        val moved = sorted.removeAt(idx)
        sorted.add(target, moved)
        sorted.forEachIndexed { index, r ->
            if (r.sortOrder != index) repo.upsertCustomTrackerRow(r.copy(sortOrder = index))
        }
    }

    fun deleteCustomTrackerRow(row: CustomTrackerRow) = viewModelScope.launch {
        repo.deleteCustomTrackerRow(row.id)
        _undoEvent.tryEmit(UndoableDelete(row.dateOrGroup.ifBlank { "Row" }) {
            repo.upsertCustomTrackerRow(row)
        })
    }

    // --- PDF Report Generation ---
    fun generatePdfReport(period: ReportPeriod, mode: ReportMode, refDate: String) {
        if (isGeneratingPdf.value) return
        viewModelScope.launch {
            isGeneratingPdf.value = true
            try {
                val s = uiState.value
                val resolvedName = s.settings.userName.ifBlank {
                    s.settings.googleAccountName.ifBlank {
                        s.settings.googleAccountEmail.ifBlank { stringsFor(s.settings.language).appTitle }
                    }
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
                        bestStreak = s.bestStreak,
                        defaultCurrency = s.settings.defaultCurrency,
                        habitDiscreteMode = s.settings.habitDiscreteMode,
                        customTrackerTables = s.customTrackerTables,
                        customTrackerRows = s.customTrackerRows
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

    fun renameReport(reportId: String, newTitle: String) = viewModelScope.launch {
        val map = uiState.value.settings.reportCustomTitles().toMutableMap()
        if (newTitle.trim().isBlank()) map.remove(reportId) else map[reportId] = newTitle.trim()
        repo.settingsRepo.setReportCustomTitles(map)
    }

    // --- Cloud Sync & JSON/CSV Backup ---
    fun syncNow() = viewModelScope.launch {
        if (currentUserId.isBlank()) {
            repo.syncQueue.setStatus(SyncStatusState.OFFLINE)
            _toastEvent.tryEmit(stringsFor(uiState.value.settings.language).offlineModeLabel)
            return@launch
        }
        isSyncing.value = true
        try {
            repo.settingsRepo.updateSyncState(uiState.value.settings.lastSyncTimestamp, "SYNCING")
            val batch = repo.pushAllLocalToCloud(uiState.value.settings)
            if (batch.failed == 0) {
                syncErrorMessage.value = null
                repo.settingsRepo.updateSyncState(batch.syncedAtMillis, "SYNCED")
                _toastEvent.tryEmit("Cloud synced (${batch.succeeded} items)")
            } else {
                val errTxt = batch.firstError ?: "${batch.failed} operations failed"
                syncErrorMessage.value = errTxt
                repo.settingsRepo.updateSyncState(uiState.value.settings.lastSyncTimestamp, "ERROR")
                _toastEvent.tryEmit("Partial sync: ${batch.succeeded} synced, ${batch.failed} queued to retry")
            }
        } finally {
            isSyncing.value = false
        }
    }

    fun retrySyncQueue() = viewModelScope.launch {
        if (currentUserId.isBlank()) {
            _toastEvent.tryEmit(stringsFor(uiState.value.settings.language).offlineModeLabel)
            return@launch
        }
        isSyncing.value = true
        try {
            val batch = repo.flushPendingSyncQueue(forceResetTimers = true)
            if (batch.failed == 0) {
                syncErrorMessage.value = null
                repo.settingsRepo.updateSyncState(batch.syncedAtMillis, "SYNCED")
                _toastEvent.tryEmit("Sync queue cleared (${batch.succeeded} uploaded)")
            } else {
                syncErrorMessage.value = batch.firstError
                _toastEvent.tryEmit("Retried: ${batch.succeeded} ok, ${batch.failed} still queued")
            }
        } finally {
            isSyncing.value = false
        }
    }

    suspend fun buildJsonExport(): String = repo.syncManager.exportAllToJson(uiState.value.settings)
    suspend fun buildCsvExport(): String = repo.syncManager.exportAllToCsvBundle()
    suspend fun buildEncryptedBackup(password: String): Result<String> =
        repo.syncManager.exportEncryptedBackup(uiState.value.settings, password)

    suspend fun previewEncryptedBackup(encryptedText: String, password: String): Result<Pair<String, BackupPreview>> {
        val decrypted = repo.syncManager.decryptBackupEnvelope(encryptedText, password)
        val (plainJson, version) = decrypted.getOrElse { return Result.failure(it) }
        val preview = repo.syncManager.previewPlainBackup(
            plainJson = plainJson,
            isEncryptedOrigin = version > 0,
            backupFormatVersion = version.coerceAtLeast(1)
        ).getOrElse { return Result.failure(it) }
        return Result.success(plainJson to preview)
    }

    suspend fun previewAutoBackup(fileName: String): Result<Pair<String, BackupPreview>> {
        val plainJson = repo.syncManager.readAutoBackupJson(fileName).getOrElse { return Result.failure(it) }
        val preview = repo.syncManager.previewPlainBackup(
            plainJson = plainJson,
            isEncryptedOrigin = false,
            backupFormatVersion = 1
        ).getOrElse { return Result.failure(it) }
        return Result.success(plainJson to preview)
    }

    fun importJsonBackup(jsonText: String) = importJsonBackupSelective(jsonText, null)

    fun importJsonBackupSelective(jsonText: String, selectedSections: Set<String>?) = viewModelScope.launch {
        val res = repo.syncManager.importAndMergeJsonDetailed(jsonText, selectedSections) { uiJson ->
            repo.settingsRepo.applyImportedPreferences(uiJson)
        }
        res.onSuccess { detail ->
            val skipNote = if (detail.skippedInvalid > 0) ", ${detail.skippedInvalid} skipped" else ""
            _toastEvent.tryEmit("Restored ${detail.insertedOrUpdated} records (${detail.keptNewerLocal} newer kept$skipNote)")
            if (currentUserId.isNotBlank()) syncNow()
        }.onFailure { err ->
            _toastEvent.tryEmit("Invalid JSON backup: ${err.message}")
        }
    }

    fun importEncryptedBackup(encryptedText: String, password: String) = viewModelScope.launch {
        val res = repo.syncManager.importEncryptedBackupDetailed(encryptedText, password) { uiJson ->
            repo.settingsRepo.applyImportedPreferences(uiJson)
        }
        res.onSuccess { detail ->
            val skipNote = if (detail.skippedInvalid > 0) ", ${detail.skippedInvalid} skipped" else ""
            _toastEvent.tryEmit("Decrypted & merged ${detail.insertedOrUpdated} records (${detail.keptNewerLocal} newer kept$skipNote)")
            if (currentUserId.isNotBlank()) syncNow()
        }.onFailure { err ->
            _toastEvent.tryEmit(err.message ?: "Decryption failed")
        }
    }

    fun importCsvRecords(csvText: String) = viewModelScope.launch {
        val res = repo.syncManager.importCsvRecords(csvText)
        res.onSuccess { r ->
            _toastEvent.tryEmit("Imported ${r.importedCount} CSV rows (${r.skippedInvalidCount} skipped)")
        }.onFailure { err ->
            _toastEvent.tryEmit("CSV import error: ${err.message}")
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.settingsRepo.setAutoBackupEnabled(enabled)
    }

    fun refreshAutoBackups() = viewModelScope.launch {
        autoBackupsState.value = repo.syncManager.listAutoBackups()
    }

    fun createAutoBackupNow(reason: String = "manual") = viewModelScope.launch {
        repo.syncManager.createAutoBackup(uiState.value.settings, reason).onSuccess {
            repo.settingsRepo.setLastAutoBackupTimestamp(System.currentTimeMillis())
            autoBackupsState.value = repo.syncManager.listAutoBackups()
            _toastEvent.tryEmit("Backup created: ${it.fileName}")
        }.onFailure {
            _toastEvent.tryEmit("Backup failed: ${it.message}")
        }
    }

    fun restoreAutoBackup(fileName: String) = viewModelScope.launch {
        repo.syncManager.restoreAutoBackup(fileName) { uiJson ->
            repo.settingsRepo.applyImportedPreferences(uiJson)
        }.onSuccess { stats ->
            _toastEvent.tryEmit("Restored ${stats.insertedOrUpdated} records")
        }.onFailure {
            _toastEvent.tryEmit("Restore failed: ${it.message}")
        }
    }

    fun runIntegrityCheck() = viewModelScope.launch {
        val report = repo.syncManager.runDataIntegrityCheck()
        integrityReportState.value = report
    }

    fun repairIntegrityIssues() = viewModelScope.launch {
        val report = integrityReportState.value ?: repo.syncManager.runDataIntegrityCheck()
        val fixed = repo.syncManager.repairIntegrityIssues(report)
        integrityReportState.value = repo.syncManager.runDataIntegrityCheck()
        _toastEvent.tryEmit("Repaired $fixed duplicate/orphan records")
    }

    // --- Trash & Recovery ---
    fun restoreTrashItem(trash: TrashItem) = viewModelScope.launch {
        val ok = repo.restoreTrashItem(trash)
        if (ok) _toastEvent.tryEmit("Restored: ${trash.title}")
    }

    fun permanentlyDeleteTrashItem(id: String) = viewModelScope.launch {
        repo.permanentlyDeleteTrashItem(id)
    }

    fun emptyTrash() = viewModelScope.launch {
        repo.emptyTrash()
    }

    // --- Goals & Milestones ---
    fun upsertGoal(goal: Goal) = viewModelScope.launch {
        val autoComplete = goal.targetValue > 0.0 && goal.currentValue >= goal.targetValue
        repo.upsertGoal(goal.copy(isCompleted = goal.isCompleted || autoComplete))
    }

    fun deleteGoal(goalId: String) = viewModelScope.launch {
        repo.deleteGoal(goalId)
        _toastEvent.tryEmit(stringsFor(uiState.value.settings.language).os.moveToTrashNotice)
    }

    fun logGoalProgress(goal: Goal, delta: Double, note: String = "") = viewModelScope.launch {
        val nextValue = (goal.currentValue + delta).coerceAtLeast(0.0)
        val completed = goal.targetValue > 0.0 && nextValue >= goal.targetValue
        repo.upsertGoal(goal.copy(currentValue = nextValue, isCompleted = completed || goal.isCompleted))
        repo.upsertGoalProgressLog(
            GoalProgressLog(
                goalId = goal.id,
                date = todayDate(),
                valueDelta = delta,
                totalAfter = nextValue,
                note = note.trim()
            )
        )
        // Auto-complete any milestone whose targetThreshold is reached
        uiState.value.goalMilestones
            .filter { it.goalId == goal.id && !it.isCompleted && it.targetThreshold > 0.0 && nextValue >= it.targetThreshold }
            .forEach { ms ->
                repo.upsertGoalMilestone(ms.copy(isCompleted = true, completedAt = System.currentTimeMillis()))
            }
    }

    fun upsertGoalMilestone(ms: GoalMilestone) = viewModelScope.launch {
        repo.upsertGoalMilestone(ms)
    }

    fun toggleGoalMilestone(ms: GoalMilestone) = viewModelScope.launch {
        val next = !ms.isCompleted
        repo.upsertGoalMilestone(ms.copy(isCompleted = next, completedAt = if (next) System.currentTimeMillis() else null))
    }

    fun deleteGoalMilestone(id: String) = viewModelScope.launch {
        repo.deleteGoalMilestone(id)
    }

    // --- Saved Custom Tracker Templates ---
    fun saveCustomTrackerAsTemplate(table: CustomTrackerTable) = viewModelScope.launch {
        val current = SeedDataProvider.parseSavedTemplates(uiState.value.settings.customTrackerTemplatesJson).toMutableList()
        current.add(
            0,
            SavedTrackerTemplate(
                title = table.title,
                description = table.description,
                viewMode = table.viewMode,
                accentColorHex = table.accentColorHex,
                columns = SeedDataProvider.parseColumnsJson(table.columnsJson)
            )
        )
        repo.settingsRepo.setCustomTrackerTemplatesJson(SeedDataProvider.encodeSavedTemplates(current))
        _toastEvent.tryEmit("${stringsFor(uiState.value.settings.language).os.saveAsTemplateButton}: ${table.title}")
    }

    fun deleteSavedTrackerTemplate(templateId: String) = viewModelScope.launch {
        val updated = SeedDataProvider.parseSavedTemplates(uiState.value.settings.customTrackerTemplatesJson)
            .filterNot { it.id == templateId }
        repo.settingsRepo.setCustomTrackerTemplatesJson(SeedDataProvider.encodeSavedTemplates(updated))
    }

    fun instantiateSavedTrackerTemplate(tpl: SavedTrackerTemplate) = viewModelScope.launch {
        repo.upsertCustomTrackerTable(
            CustomTrackerTable(
                title = tpl.title,
                description = tpl.description,
                templateKey = "USER_TEMPLATE",
                viewMode = tpl.viewMode,
                columnsJson = SeedDataProvider.encodeColumnsJson(tpl.columns),
                accentColorHex = tpl.accentColorHex,
                sortOrder = uiState.value.customTrackerTables.size
            )
        )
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
