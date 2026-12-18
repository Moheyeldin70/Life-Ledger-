package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.prefs.AppLanguage

data class AppCoreStrings(
    val appTitle: String,
    val navHome: String,
    val navTasks: String,
    val navTrackers: String,
    val navReports: String,
    val navSettings: String,
    val welcomeBack: String,
    val offlineFirstBadge: String,
    val quickActions: String,
    val addExpense: String,
    val addTask: String,
    val logMetric: String,
    val checkInHabit: String,
    val exportPdf: String,
    val todaysFocus: String,
    val todaysTasks: String,
    val todaysRevision: String,
    val todaysTutoring: String,
    val netBalance: String,
    val pendingTasks: String,
    val currentWeight: String,
    val habitStreak: String,
    val japanTotal: String,
    val revisionProgress: String,
    val mediaCompleted: String,
    val incomeLabel: String,
    val expenseLabel: String,
    val remainingLabel: String,
    val todoManager: String,
    val plannerView: String,
    val dailyView: String,
    val weeklyView: String,
    val examView: String,
    val searchPlaceholder: String,
    val allFilter: String,
    val priorityHigh: String,
    val priorityMedium: String,
    val priorityLow: String,
    val addButton: String,
    val saveButton: String,
    val cancelButton: String,
    val deleteButton: String,
    val editButton: String,
    val confirmDelete: String,
    val undoLabel: String,
    val deletedNotice: String,
    val trackersTitle: String,
    val trackerJapanTitle: String,
    val trackerJapanSub: String,
    val trackerBudgetTitle: String,
    val trackerBudgetSub: String,
    val trackerFitnessTitle: String,
    val trackerFitnessSub: String,
    val trackerTutoringTitle: String,
    val trackerTutoringSub: String,
    val trackerRevisionTitle: String,
    val trackerRevisionSub: String,
    val trackerHabitTitle: String,
    val trackerHabitSub: String,
    val trackerMediaTitle: String,
    val trackerMediaSub: String,
    val inJapan: String,
    val inEgypt: String,
    val grandTotal: String,
    val exchangeRateLabel: String,
    val dayLabel: String,
    val storeLabel: String,
    val productLabel: String,
    val qtyLabel: String,
    val unitPriceYen: String,
    val budgetSplitterTitle: String,
    val cashflowLedgerTitle: String,
    val allocationTotalLabel: String,
    val bmiLabel: String,
    val bodyFatLabel: String,
    val waterLabel: String,
    val muscleLabel: String,
    val boneLabel: String,
    val visceralFatLabel: String,
    val bmrLabel: String,
    val targetWeightLabel: String,
    val normalRangeLabel: String,
    val freeTimeSlot: String,
    val conflictDetected: String,
    val dayNamesShort: List<String>,
    val cleanDayAction: String,
    val relapseAction: String,
    val currentStreakLabel: String,
    val bestStreakLabel: String,
    val discreteModeLabel: String,
    val unlockWithPin: String,
    val enterPinPrompt: String,
    val listViewLabel: String,
    val gridViewLabel: String,
    val episodesLabel: String,
    val ratingLabel: String,
    val reportsHeader: String,
    val reportPeriodDay: String,
    val reportPeriodWeek: String,
    val reportPeriodMonth: String,
    val reportPeriodYear: String,
    val reportModeBrief: String,
    val reportModeDetailed: String,
    val generatePdfButton: String,
    val reportsArchiveTitle: String,
    val previewButton: String,
    val shareButton: String,
    val noReportsYet: String,
    val settingsTitle: String,
    val profileSection: String,
    val userNameLabel: String,
    val languageLabel: String,
    val themeLabel: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val syncSection: String,
    val signInGoogleButton: String,
    val signOutButton: String,
    val syncNowButton: String,
    val lastSyncedLabel: String,
    val exportJsonButton: String,
    val importJsonButton: String,
    val exportCsvButton: String,
    val privacyPinLabel: String,
    val backLabel: String,
    val notesLabel: String,
    val emptyStateMessage: String,
    val authTagline: String,
    val authSubtitle: String,
    val addBudgetRuleButton: String,
    val applyStarterSplitButton: String,
    val ruleNameLabel: String,
    val percentageLabel: String,
    val skipSignInButton: String,
    val optionalSyncHint: String,
    val offlineModeLabel: String,
    val signInForSyncButton: String,
    val currencyLabel: String,
    val habitTypeLabel: String,
    val habitTimeLabel: String,
    val habitSourceLabel: String,
    val addCustomTypeLabel: String,
    val manageCustomTypesLabel: String,
    val customSubjectHint: String
)

data class AppExtraStrings(
    val viewCards: String,
    val viewTable: String,
    val viewGrid: String,
    val viewSchedule: String,
    val viewChart: String,
    val addCustomTrackerButton: String,
    val fromTemplateButton: String,
    val duplicateLabel: String,
    val restoreHiddenTrackers: String,
    val loadTemplateButton: String,
    val customTrackersSection: String,
    val builtinTrackersSection: String,
    val addColumnButton: String,
    val addRowButton: String,
    val startDateLabel: String,
    val finishDateLabel: String,
    val customizationSection: String,
    val navbarPositionLabel: String,
    val navPosAuto: String,
    val navPosBottom: String,
    val navPosTop: String,
    val navPosLeft: String,
    val navPosRight: String,
    val accentPaletteLabel: String,
    val uiDensityLabel: String,
    val densityCompact: String,
    val densityStandard: String,
    val densitySpacious: String,
    val cornerStyleLabel: String,
    val cornerSharp: String,
    val cornerRounded: String,
    val cornerPill: String,
    val startTabLabel: String,
    val showTopBarLangLabel: String,
    val showTopBarThemeLabel: String,
    val showDashQuickActionsLabel: String,
    val showDashKpisLabel: String,
    val showDashCashflowLabel: String,
    val resetAppearanceButton: String,
    val workflowSettingsSection: String,
    val confirmBeforeDeleteLabel: String,
    val weekStartDayLabel: String,
    val defaultRevisionMinutesLabel: String,
    val defaultReportPeriodLabel: String,
    val defaultReportModeLabel: String,
    val appearanceResetNotice: String,
    val navAi: String,
    val aiBriefTitle: String,
    val aiBriefSubtitle: String,
    val aiBriefGenerateButton: String,
    val aiBriefRefreshButton: String,
    val aiBriefAskFollowUp: String,
    val aiBriefLoading: String,
    val aiBriefEmptyHint: String,
    val aiAssistantTitle: String,
    val aiAssistantSubtitle: String,
    val aiPromptHint: String,
    val aiSendButton: String,
    val aiClearChatButton: String,
    val aiIncludeContextLabel: String,
    val aiQuickPromptDayPlan: String,
    val aiQuickPromptBudget: String,
    val aiQuickPromptStudy: String,
    val aiQuickPromptHabit: String,
    val aiRetryButton: String,
    val customizeHomeButton: String,
    val customizeHomeTitle: String,
    val homeLayoutPresetLabel: String,
    val homePresetBalanced: String,
    val homePresetFocus: String,
    val homePresetFinance: String,
    val homePresetCompact: String,
    val homeKpiColumnsLabel: String,
    val homeTaglineLabel: String,
    val homeTaglinePlaceholder: String,
    val showDashHeroLabel: String,
    val showDashAiBriefLabel: String,
    val showDashTodaysTasksLabel: String,
    val showDashTodaysStudyLabel: String,
    val resetHomeLayoutButton: String,
    val customCurrencyOption: String,
    val enterCustomCurrencyTitle: String,
    val pinLabel: String,
    val unpinLabel: String,
    val pinnedItemsTitle: String,
    val pinnedOnlyFilter: String,
    val noPinnedItemsHint: String,
    val renameLabel: String,
    val moveUpLabel: String,
    val moveDownLabel: String,
    val sortByLabel: String,
    val sortCustomOrder: String,
    val sortPinnedFirst: String,
    val sortPriority: String,
    val sortDueDate: String,
    val sortTitle: String,
    val sortStatus: String,
    val groupByLabel: String,
    val groupNone: String,
    val groupCategory: String,
    val groupPriority: String,
    val groupDate: String,
    val groupStatus: String,
    val viewCompactLabel: String,
    val viewBoardLabel: String,
    val showCompletedLabel: String,
    val clearCompletedButton: String,
    val subtasksLabel: String,
    val addSubtaskHint: String,
    val customizeProductivityTitle: String,
    val manageCategoriesLabel: String,
    val managePlannerTagsLabel: String,
    val plannerViewTypesLabel: String,
    val showDashPinnedLabel: String,
    val customizeTabsSection: String,
    val resetOrderButton: String,
    val savePromptLabel: String,
    val savedPromptsTitle: String
)

data class AppStrings(
    val core: AppCoreStrings,
    val extra: AppExtraStrings,
    val os: AppOsStrings = EnglishOsStrings
) {
    val appTitle: String get() = core.appTitle
    val navHome: String get() = core.navHome
    val navTasks: String get() = core.navTasks
    val navTrackers: String get() = core.navTrackers
    val navReports: String get() = core.navReports
    val navSettings: String get() = core.navSettings
    val welcomeBack: String get() = core.welcomeBack
    val offlineFirstBadge: String get() = core.offlineFirstBadge
    val quickActions: String get() = core.quickActions
    val addExpense: String get() = core.addExpense
    val addTask: String get() = core.addTask
    val logMetric: String get() = core.logMetric
    val checkInHabit: String get() = core.checkInHabit
    val exportPdf: String get() = core.exportPdf
    val todaysFocus: String get() = core.todaysFocus
    val todaysTasks: String get() = core.todaysTasks
    val todaysRevision: String get() = core.todaysRevision
    val todaysTutoring: String get() = core.todaysTutoring
    val netBalance: String get() = core.netBalance
    val pendingTasks: String get() = core.pendingTasks
    val currentWeight: String get() = core.currentWeight
    val habitStreak: String get() = core.habitStreak
    val japanTotal: String get() = core.japanTotal
    val revisionProgress: String get() = core.revisionProgress
    val mediaCompleted: String get() = core.mediaCompleted
    val incomeLabel: String get() = core.incomeLabel
    val expenseLabel: String get() = core.expenseLabel
    val remainingLabel: String get() = core.remainingLabel
    val todoManager: String get() = core.todoManager
    val plannerView: String get() = core.plannerView
    val dailyView: String get() = core.dailyView
    val weeklyView: String get() = core.weeklyView
    val examView: String get() = core.examView
    val searchPlaceholder: String get() = core.searchPlaceholder
    val allFilter: String get() = core.allFilter
    val priorityHigh: String get() = core.priorityHigh
    val priorityMedium: String get() = core.priorityMedium
    val priorityLow: String get() = core.priorityLow
    val addButton: String get() = core.addButton
    val saveButton: String get() = core.saveButton
    val cancelButton: String get() = core.cancelButton
    val deleteButton: String get() = core.deleteButton
    val editButton: String get() = core.editButton
    val confirmDelete: String get() = core.confirmDelete
    val undoLabel: String get() = core.undoLabel
    val deletedNotice: String get() = core.deletedNotice
    val trackersTitle: String get() = core.trackersTitle
    val trackerJapanTitle: String get() = core.trackerJapanTitle
    val trackerJapanSub: String get() = core.trackerJapanSub
    val trackerBudgetTitle: String get() = core.trackerBudgetTitle
    val trackerBudgetSub: String get() = core.trackerBudgetSub
    val trackerFitnessTitle: String get() = core.trackerFitnessTitle
    val trackerFitnessSub: String get() = core.trackerFitnessSub
    val trackerTutoringTitle: String get() = core.trackerTutoringTitle
    val trackerTutoringSub: String get() = core.trackerTutoringSub
    val trackerRevisionTitle: String get() = core.trackerRevisionTitle
    val trackerRevisionSub: String get() = core.trackerRevisionSub
    val trackerHabitTitle: String get() = core.trackerHabitTitle
    val trackerHabitSub: String get() = core.trackerHabitSub
    val trackerMediaTitle: String get() = core.trackerMediaTitle
    val trackerMediaSub: String get() = core.trackerMediaSub
    val inJapan: String get() = core.inJapan
    val inEgypt: String get() = core.inEgypt
    val grandTotal: String get() = core.grandTotal
    val exchangeRateLabel: String get() = core.exchangeRateLabel
    val dayLabel: String get() = core.dayLabel
    val storeLabel: String get() = core.storeLabel
    val productLabel: String get() = core.productLabel
    val qtyLabel: String get() = core.qtyLabel
    val unitPriceYen: String get() = core.unitPriceYen
    val budgetSplitterTitle: String get() = core.budgetSplitterTitle
    val cashflowLedgerTitle: String get() = core.cashflowLedgerTitle
    val allocationTotalLabel: String get() = core.allocationTotalLabel
    val bmiLabel: String get() = core.bmiLabel
    val bodyFatLabel: String get() = core.bodyFatLabel
    val waterLabel: String get() = core.waterLabel
    val muscleLabel: String get() = core.muscleLabel
    val boneLabel: String get() = core.boneLabel
    val visceralFatLabel: String get() = core.visceralFatLabel
    val bmrLabel: String get() = core.bmrLabel
    val targetWeightLabel: String get() = core.targetWeightLabel
    val normalRangeLabel: String get() = core.normalRangeLabel
    val freeTimeSlot: String get() = core.freeTimeSlot
    val conflictDetected: String get() = core.conflictDetected
    val dayNamesShort: List<String> get() = core.dayNamesShort
    val cleanDayAction: String get() = core.cleanDayAction
    val relapseAction: String get() = core.relapseAction
    val currentStreakLabel: String get() = core.currentStreakLabel
    val bestStreakLabel: String get() = core.bestStreakLabel
    val discreteModeLabel: String get() = core.discreteModeLabel
    val unlockWithPin: String get() = core.unlockWithPin
    val enterPinPrompt: String get() = core.enterPinPrompt
    val listViewLabel: String get() = core.listViewLabel
    val gridViewLabel: String get() = core.gridViewLabel
    val episodesLabel: String get() = core.episodesLabel
    val ratingLabel: String get() = core.ratingLabel
    val reportsHeader: String get() = core.reportsHeader
    val reportPeriodDay: String get() = core.reportPeriodDay
    val reportPeriodWeek: String get() = core.reportPeriodWeek
    val reportPeriodMonth: String get() = core.reportPeriodMonth
    val reportPeriodYear: String get() = core.reportPeriodYear
    val reportModeBrief: String get() = core.reportModeBrief
    val reportModeDetailed: String get() = core.reportModeDetailed
    val generatePdfButton: String get() = core.generatePdfButton
    val reportsArchiveTitle: String get() = core.reportsArchiveTitle
    val previewButton: String get() = core.previewButton
    val shareButton: String get() = core.shareButton
    val noReportsYet: String get() = core.noReportsYet
    val settingsTitle: String get() = core.settingsTitle
    val profileSection: String get() = core.profileSection
    val userNameLabel: String get() = core.userNameLabel
    val languageLabel: String get() = core.languageLabel
    val themeLabel: String get() = core.themeLabel
    val themeSystem: String get() = core.themeSystem
    val themeLight: String get() = core.themeLight
    val themeDark: String get() = core.themeDark
    val syncSection: String get() = core.syncSection
    val signInGoogleButton: String get() = core.signInGoogleButton
    val signOutButton: String get() = core.signOutButton
    val syncNowButton: String get() = core.syncNowButton
    val lastSyncedLabel: String get() = core.lastSyncedLabel
    val exportJsonButton: String get() = core.exportJsonButton
    val importJsonButton: String get() = core.importJsonButton
    val exportCsvButton: String get() = core.exportCsvButton
    val privacyPinLabel: String get() = core.privacyPinLabel
    val backLabel: String get() = core.backLabel
    val notesLabel: String get() = core.notesLabel
    val emptyStateMessage: String get() = core.emptyStateMessage
    val authTagline: String get() = core.authTagline
    val authSubtitle: String get() = core.authSubtitle
    val addBudgetRuleButton: String get() = core.addBudgetRuleButton
    val applyStarterSplitButton: String get() = core.applyStarterSplitButton
    val ruleNameLabel: String get() = core.ruleNameLabel
    val percentageLabel: String get() = core.percentageLabel
    val skipSignInButton: String get() = core.skipSignInButton
    val optionalSyncHint: String get() = core.optionalSyncHint
    val offlineModeLabel: String get() = core.offlineModeLabel
    val signInForSyncButton: String get() = core.signInForSyncButton
    val currencyLabel: String get() = core.currencyLabel
    val habitTypeLabel: String get() = core.habitTypeLabel
    val habitTimeLabel: String get() = core.habitTimeLabel
    val habitSourceLabel: String get() = core.habitSourceLabel
    val addCustomTypeLabel: String get() = core.addCustomTypeLabel
    val manageCustomTypesLabel: String get() = core.manageCustomTypesLabel
    val customSubjectHint: String get() = core.customSubjectHint

    val viewCards: String get() = extra.viewCards
    val viewTable: String get() = extra.viewTable
    val viewGrid: String get() = extra.viewGrid
    val viewSchedule: String get() = extra.viewSchedule
    val viewChart: String get() = extra.viewChart
    val addCustomTrackerButton: String get() = extra.addCustomTrackerButton
    val fromTemplateButton: String get() = extra.fromTemplateButton
    val duplicateLabel: String get() = extra.duplicateLabel
    val restoreHiddenTrackers: String get() = extra.restoreHiddenTrackers
    val loadTemplateButton: String get() = extra.loadTemplateButton
    val customTrackersSection: String get() = extra.customTrackersSection
    val builtinTrackersSection: String get() = extra.builtinTrackersSection
    val addColumnButton: String get() = extra.addColumnButton
    val addRowButton: String get() = extra.addRowButton
    val startDateLabel: String get() = extra.startDateLabel
    val finishDateLabel: String get() = extra.finishDateLabel
    val customizationSection: String get() = extra.customizationSection
    val navbarPositionLabel: String get() = extra.navbarPositionLabel
    val navPosAuto: String get() = extra.navPosAuto
    val navPosBottom: String get() = extra.navPosBottom
    val navPosTop: String get() = extra.navPosTop
    val navPosLeft: String get() = extra.navPosLeft
    val navPosRight: String get() = extra.navPosRight
    val accentPaletteLabel: String get() = extra.accentPaletteLabel
    val uiDensityLabel: String get() = extra.uiDensityLabel
    val densityCompact: String get() = extra.densityCompact
    val densityStandard: String get() = extra.densityStandard
    val densitySpacious: String get() = extra.densitySpacious
    val cornerStyleLabel: String get() = extra.cornerStyleLabel
    val cornerSharp: String get() = extra.cornerSharp
    val cornerRounded: String get() = extra.cornerRounded
    val cornerPill: String get() = extra.cornerPill
    val startTabLabel: String get() = extra.startTabLabel
    val showTopBarLangLabel: String get() = extra.showTopBarLangLabel
    val showTopBarThemeLabel: String get() = extra.showTopBarThemeLabel
    val showDashQuickActionsLabel: String get() = extra.showDashQuickActionsLabel
    val showDashKpisLabel: String get() = extra.showDashKpisLabel
    val showDashCashflowLabel: String get() = extra.showDashCashflowLabel
    val resetAppearanceButton: String get() = extra.resetAppearanceButton
    val workflowSettingsSection: String get() = extra.workflowSettingsSection
    val confirmBeforeDeleteLabel: String get() = extra.confirmBeforeDeleteLabel
    val weekStartDayLabel: String get() = extra.weekStartDayLabel
    val defaultRevisionMinutesLabel: String get() = extra.defaultRevisionMinutesLabel
    val defaultReportPeriodLabel: String get() = extra.defaultReportPeriodLabel
    val defaultReportModeLabel: String get() = extra.defaultReportModeLabel
    val appearanceResetNotice: String get() = extra.appearanceResetNotice
    val navAi: String get() = extra.navAi
    val aiBriefTitle: String get() = extra.aiBriefTitle
    val aiBriefSubtitle: String get() = extra.aiBriefSubtitle
    val aiBriefGenerateButton: String get() = extra.aiBriefGenerateButton
    val aiBriefRefreshButton: String get() = extra.aiBriefRefreshButton
    val aiBriefAskFollowUp: String get() = extra.aiBriefAskFollowUp
    val aiBriefLoading: String get() = extra.aiBriefLoading
    val aiBriefEmptyHint: String get() = extra.aiBriefEmptyHint
    val aiAssistantTitle: String get() = extra.aiAssistantTitle
    val aiAssistantSubtitle: String get() = extra.aiAssistantSubtitle
    val aiPromptHint: String get() = extra.aiPromptHint
    val aiSendButton: String get() = extra.aiSendButton
    val aiClearChatButton: String get() = extra.aiClearChatButton
    val aiIncludeContextLabel: String get() = extra.aiIncludeContextLabel
    val aiQuickPromptDayPlan: String get() = extra.aiQuickPromptDayPlan
    val aiQuickPromptBudget: String get() = extra.aiQuickPromptBudget
    val aiQuickPromptStudy: String get() = extra.aiQuickPromptStudy
    val aiQuickPromptHabit: String get() = extra.aiQuickPromptHabit
    val aiRetryButton: String get() = extra.aiRetryButton
    val customizeHomeButton: String get() = extra.customizeHomeButton
    val customizeHomeTitle: String get() = extra.customizeHomeTitle
    val homeLayoutPresetLabel: String get() = extra.homeLayoutPresetLabel
    val homePresetBalanced: String get() = extra.homePresetBalanced
    val homePresetFocus: String get() = extra.homePresetFocus
    val homePresetFinance: String get() = extra.homePresetFinance
    val homePresetCompact: String get() = extra.homePresetCompact
    val homeKpiColumnsLabel: String get() = extra.homeKpiColumnsLabel
    val homeTaglineLabel: String get() = extra.homeTaglineLabel
    val homeTaglinePlaceholder: String get() = extra.homeTaglinePlaceholder
    val showDashHeroLabel: String get() = extra.showDashHeroLabel
    val showDashAiBriefLabel: String get() = extra.showDashAiBriefLabel
    val showDashTodaysTasksLabel: String get() = extra.showDashTodaysTasksLabel
    val showDashTodaysStudyLabel: String get() = extra.showDashTodaysStudyLabel
    val resetHomeLayoutButton: String get() = extra.resetHomeLayoutButton
    val customCurrencyOption: String get() = extra.customCurrencyOption
    val enterCustomCurrencyTitle: String get() = extra.enterCustomCurrencyTitle
    val pinLabel: String get() = extra.pinLabel
    val unpinLabel: String get() = extra.unpinLabel
    val pinnedItemsTitle: String get() = extra.pinnedItemsTitle
    val pinnedOnlyFilter: String get() = extra.pinnedOnlyFilter
    val noPinnedItemsHint: String get() = extra.noPinnedItemsHint
    val renameLabel: String get() = extra.renameLabel
    val moveUpLabel: String get() = extra.moveUpLabel
    val moveDownLabel: String get() = extra.moveDownLabel
    val sortByLabel: String get() = extra.sortByLabel
    val sortCustomOrder: String get() = extra.sortCustomOrder
    val sortPinnedFirst: String get() = extra.sortPinnedFirst
    val sortPriority: String get() = extra.sortPriority
    val sortDueDate: String get() = extra.sortDueDate
    val sortTitle: String get() = extra.sortTitle
    val sortStatus: String get() = extra.sortStatus
    val groupByLabel: String get() = extra.groupByLabel
    val groupNone: String get() = extra.groupNone
    val groupCategory: String get() = extra.groupCategory
    val groupPriority: String get() = extra.groupPriority
    val groupDate: String get() = extra.groupDate
    val groupStatus: String get() = extra.groupStatus
    val viewCompactLabel: String get() = extra.viewCompactLabel
    val viewBoardLabel: String get() = extra.viewBoardLabel
    val showCompletedLabel: String get() = extra.showCompletedLabel
    val clearCompletedButton: String get() = extra.clearCompletedButton
    val subtasksLabel: String get() = extra.subtasksLabel
    val addSubtaskHint: String get() = extra.addSubtaskHint
    val customizeProductivityTitle: String get() = extra.customizeProductivityTitle
    val manageCategoriesLabel: String get() = extra.manageCategoriesLabel
    val managePlannerTagsLabel: String get() = extra.managePlannerTagsLabel
    val plannerViewTypesLabel: String get() = extra.plannerViewTypesLabel
    val showDashPinnedLabel: String get() = extra.showDashPinnedLabel
    val customizeTabsSection: String get() = extra.customizeTabsSection
    val resetOrderButton: String get() = extra.resetOrderButton
    val savePromptLabel: String get() = extra.savePromptLabel
    val savedPromptsTitle: String get() = extra.savedPromptsTitle
}

val EnglishStrings = AppStrings(
    core = AppCoreStrings(
    appTitle = "LifeLedger",
    navHome = "Home",
    navTasks = "Tasks & Plan",
    navTrackers = "Trackers",
    navReports = "Reports",
    navSettings = "Settings",
    welcomeBack = "Welcome back,",
    offlineFirstBadge = "Offline-First Ready",
    quickActions = "Quick Actions",
    addExpense = "Log Expense",
    addTask = "Add Task",
    logMetric = "Body Metric",
    checkInHabit = "Daily Check-In",
    exportPdf = "Export PDF",
    todaysFocus = "Today's Focus",
    todaysTasks = "Today's Tasks",
    todaysRevision = "Today's Revision",
    todaysTutoring = "Today's Tutoring",
    netBalance = "Net Balance",
    pendingTasks = "Open Tasks",
    currentWeight = "Weight / BMI",
    habitStreak = "Streak",
    japanTotal = "Japan Trip",
    revisionProgress = "Revision",
    mediaCompleted = "Media Done",
    incomeLabel = "Income",
    expenseLabel = "Expenses",
    remainingLabel = "Remaining",
    todoManager = "To-Do Manager",
    plannerView = "Planner",
    dailyView = "Daily",
    weeklyView = "Weekly",
    examView = "Exam Countdown",
    searchPlaceholder = "Search items, tags, or notes...",
    allFilter = "All",
    priorityHigh = "High",
    priorityMedium = "Medium",
    priorityLow = "Low",
    addButton = "Add",
    saveButton = "Save",
    cancelButton = "Cancel",
    deleteButton = "Delete",
    editButton = "Edit",
    confirmDelete = "Are you sure you want to delete this item?",
    undoLabel = "Undo",
    deletedNotice = "Item deleted",
    trackersTitle = "Dedicated Trackers",
    trackerJapanTitle = "Japan Trip Expenses",
    trackerJapanSub = "Dual-currency ¥ / EGP & store tracker",
    trackerBudgetTitle = "Budget & Cashflow Ledger",
    trackerBudgetSub = "Custom budget splitter & cashflow ledger",
    trackerFitnessTitle = "Fitness & Body Composition",
    trackerFitnessSub = "Weight, BMI, fat %, muscle % & BMR",
    trackerTutoringTitle = "Tutoring Schedule",
    trackerTutoringSub = "Weekly classes, free blocks & conflicts",
    trackerRevisionTitle = "Intensive Revision Timetable",
    trackerRevisionSub = "Customizable subjects, dates & topics",
    trackerHabitTitle = "Habit & Focus Streak",
    trackerHabitSub = "Daily check-in, types, streaks & discrete lock",
    trackerMediaTitle = "Entertainment & Media",
    trackerMediaSub = "Anime, books, episodes & matrix grid",
    inJapan = "In Japan",
    inEgypt = "In Egypt",
    grandTotal = "Grand Total",
    exchangeRateLabel = "Rate",
    dayLabel = "Day / Date",
    storeLabel = "Store",
    productLabel = "Product / Item",
    qtyLabel = "Qty",
    unitPriceYen = "Unit Price",
    budgetSplitterTitle = "Custom Budget Splitter",
    cashflowLedgerTitle = "Income & Expense Ledger",
    allocationTotalLabel = "Allocation Total",
    bmiLabel = "BMI",
    bodyFatLabel = "Body Fat",
    waterLabel = "Water",
    muscleLabel = "Muscle",
    boneLabel = "Bone",
    visceralFatLabel = "Visceral Fat",
    bmrLabel = "BMR",
    targetWeightLabel = "Target Weight",
    normalRangeLabel = "Normal Range",
    freeTimeSlot = "Free Time Window",
    conflictDetected = "Schedule conflict detected!",
    dayNamesShort = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri"),
    cleanDayAction = "Mark Clean Today",
    relapseAction = "Log Entry / Reflection",
    currentStreakLabel = "Current Streak",
    bestStreakLabel = "Best Streak",
    discreteModeLabel = "Discrete Focus Mode",
    unlockWithPin = "Unlock Tracker",
    enterPinPrompt = "Enter 4-digit PIN",
    listViewLabel = "List",
    gridViewLabel = "Matrix Grid",
    episodesLabel = "Episodes",
    ratingLabel = "Rating",
    reportsHeader = "PDF Report Generator",
    reportPeriodDay = "My Day",
    reportPeriodWeek = "My Week",
    reportPeriodMonth = "My Month",
    reportPeriodYear = "My Year",
    reportModeBrief = "Brief",
    reportModeDetailed = "Detailed",
    generatePdfButton = "Generate & Export PDF",
    reportsArchiveTitle = "Generated Reports Archive",
    previewButton = "Preview",
    shareButton = "Share / Save",
    noReportsYet = "No PDF reports generated yet.",
    settingsTitle = "Settings, Sync & Backup",
    profileSection = "Profile & Preferences",
    userNameLabel = "Display Name (for PDF headers)",
    languageLabel = "Language",
    themeLabel = "Appearance",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    syncSection = "Google Account Cloud Sync & Backup",
    signInGoogleButton = "Sign in with Google",
    signOutButton = "Sign out",
    syncNowButton = "Sync Now",
    lastSyncedLabel = "Last Synced",
    exportJsonButton = "Export JSON Snapshot",
    importJsonButton = "Import & Merge JSON",
    exportCsvButton = "Export CSV Bundle",
    privacyPinLabel = "Habit Privacy PIN (optional 4 digits)",
    backLabel = "Back",
    notesLabel = "Notes",
    emptyStateMessage = "No records yet. Tap + to add your first entry.",
    authTagline = "Your Personal Life, Synced When You Want",
    authSubtitle = "Sign in with Google for optional cloud sync across devices, or skip to use everything locally offline.",
    addBudgetRuleButton = "Add Rule",
    applyStarterSplitButton = "Load 30/30/30/10 Starter Template",
    ruleNameLabel = "Category / Rule Name",
    percentageLabel = "Percentage (%)",
    skipSignInButton = "Skip & Use Offline",
    optionalSyncHint = "Google Sign-In is optional and only needed for cloud sync across devices.",
    offlineModeLabel = "Offline Local Mode",
    signInForSyncButton = "Connect Google Account for Sync",
    currencyLabel = "Currency",
    habitTypeLabel = "Type / Category",
    habitTimeLabel = "Time (optional)",
    habitSourceLabel = "Website / Source (optional)",
    addCustomTypeLabel = "Add Custom Type",
    manageCustomTypesLabel = "Manage Types",
    customSubjectHint = "Subject (type any)"
    ),
    extra = AppExtraStrings(
    viewCards = "Cards",
    viewTable = "Table",
    viewGrid = "Grid",
    viewSchedule = "Schedule",
    viewChart = "Chart",
    addCustomTrackerButton = "New Custom Table / Tracker",
    fromTemplateButton = "Templates",
    duplicateLabel = "Duplicate",
    restoreHiddenTrackers = "Restore Hidden Trackers",
    loadTemplateButton = "Load Starter Template",
    customTrackersSection = "Custom Trackers & Tables",
    builtinTrackersSection = "Built-in Modules",
    addColumnButton = "Add Column",
    addRowButton = "Add Row",
    startDateLabel = "Start Date",
    finishDateLabel = "Finish Date",
    customizationSection = "Layout & Appearance Customization",
    navbarPositionLabel = "Navigation Bar Position",
    navPosAuto = "Auto",
    navPosBottom = "Bottom",
    navPosTop = "Top",
    navPosLeft = "Left",
    navPosRight = "Right",
    accentPaletteLabel = "Accent Color Palette",
    uiDensityLabel = "Card & Layout Density",
    densityCompact = "Compact",
    densityStandard = "Standard",
    densitySpacious = "Spacious",
    cornerStyleLabel = "Corner Radius Style",
    cornerSharp = "Sharp",
    cornerRounded = "Rounded",
    cornerPill = "Pill",
    startTabLabel = "Default Start Tab",
    showTopBarLangLabel = "Show Language Button in Top Bar",
    showTopBarThemeLabel = "Show Theme Button in Top Bar",
    showDashQuickActionsLabel = "Show Quick Actions on Home",
    showDashKpisLabel = "Show KPI Summary Cards on Home",
    showDashCashflowLabel = "Show Cashflow Overview on Home",
    resetAppearanceButton = "Reset Layout & Theme to Defaults",
    workflowSettingsSection = "Trackers & Workflow Defaults",
    confirmBeforeDeleteLabel = "Confirm Before Deleting Items",
    weekStartDayLabel = "Week Starts On",
    defaultRevisionMinutesLabel = "Default Revision Duration (min)",
    defaultReportPeriodLabel = "Default Report Period",
    defaultReportModeLabel = "Default Report Mode",
    appearanceResetNotice = "Layout & appearance reset to defaults",
    navAi = "AI",
    aiBriefTitle = "AI Daily Brief",
    aiBriefSubtitle = "Live synthesis of your tasks, budget, revision & streak",
    aiBriefGenerateButton = "Generate Brief",
    aiBriefRefreshButton = "Refresh Brief",
    aiBriefAskFollowUp = "Ask in AI Tab",
    aiBriefLoading = "Analyzing your LifeLedger workspace...",
    aiBriefEmptyHint = "Tap Generate Brief for a live AI summary of your day.",
    aiAssistantTitle = "LifeLedger AI",
    aiAssistantSubtitle = "Personal coach & analyst powered by your live data",
    aiPromptHint = "Ask about your day, budget, study plan, or habits...",
    aiSendButton = "Send",
    aiClearChatButton = "Clear Chat",
    aiIncludeContextLabel = "Include live workspace metrics",
    aiQuickPromptDayPlan = "Plan my top priorities for today",
    aiQuickPromptBudget = "Analyze my spending & net cashflow",
    aiQuickPromptStudy = "Build a quick study & revision strategy",
    aiQuickPromptHabit = "Review my streak & wellness consistency",
    aiRetryButton = "Retry",
    customizeHomeButton = "Customize Home",
    customizeHomeTitle = "Customize Home Page",
    homeLayoutPresetLabel = "Home Section Order",
    homePresetBalanced = "Balanced",
    homePresetFocus = "Focus First",
    homePresetFinance = "Finance First",
    homePresetCompact = "Compact",
    homeKpiColumnsLabel = "KPI Grid Columns",
    homeTaglineLabel = "Custom Home Focus Note",
    homeTaglinePlaceholder = "e.g. Stay consistent & calm today",
    showDashHeroLabel = "Show Hero Banner on Home",
    showDashAiBriefLabel = "Show AI Brief Card on Home",
    showDashTodaysTasksLabel = "Show Today's Tasks on Home",
    showDashTodaysStudyLabel = "Show Revision & Tutoring on Home",
    resetHomeLayoutButton = "Reset Home Layout",
    customCurrencyOption = "Custom...",
    enterCustomCurrencyTitle = "Custom Currency Code",
    pinLabel = "Pin",
    unpinLabel = "Unpin",
    pinnedItemsTitle = "Pinned Workspace",
    pinnedOnlyFilter = "Pinned Only",
    noPinnedItemsHint = "Pin tasks, trackers, reports, or prompts from any tab for quick access.",
    renameLabel = "Rename",
    moveUpLabel = "Move Up",
    moveDownLabel = "Move Down",
    sortByLabel = "Sort",
    sortCustomOrder = "Custom Order",
    sortPinnedFirst = "Pinned First",
    sortPriority = "Priority",
    sortDueDate = "Due Date",
    sortTitle = "Title",
    sortStatus = "Incomplete First",
    groupByLabel = "Group",
    groupNone = "No Group",
    groupCategory = "Category",
    groupPriority = "Priority",
    groupDate = "Date",
    groupStatus = "Status",
    viewCompactLabel = "Compact",
    viewBoardLabel = "Board",
    showCompletedLabel = "Show Completed",
    clearCompletedButton = "Clear Completed",
    subtasksLabel = "Subtasks",
    addSubtaskHint = "Add subtask...",
    customizeProductivityTitle = "Customize Tasks & Planner",
    manageCategoriesLabel = "Task Categories",
    managePlannerTagsLabel = "Planner Tags / Subjects",
    plannerViewTypesLabel = "Planner Views",
    showDashPinnedLabel = "Show Pinned Workspace on Home",
    customizeTabsSection = "Navigation Tabs Order & Names",
    resetOrderButton = "Reset Order & Names",
    savePromptLabel = "Save Prompt",
    savedPromptsTitle = "Saved & Pinned Prompts"
    ),
    os = EnglishOsStrings
)

val ArabicStrings = AppStrings(
    core = AppCoreStrings(
    appTitle = "دفتر الحياة",
    navHome = "الرئيسية",
    navTasks = "المهام والتخطيط",
    navTrackers = "المتابعات",
    navReports = "التقارير",
    navSettings = "الإعدادات",
    welcomeBack = "مرحباً بعودتك،",
    offlineFirstBadge = "يعمل دون إنترنت",
    quickActions = "إجراءات سريعة",
    addExpense = "تسجيل مصروف",
    addTask = "إضافة مهمة",
    logMetric = "قياس بدني",
    checkInHabit = "تسجيل اليوم",
    exportPdf = "تصدير PDF",
    todaysFocus = "تركيز اليوم",
    todaysTasks = "مهام اليوم",
    todaysRevision = "مراجعة اليوم",
    todaysTutoring = "حصص اليوم",
    netBalance = "الباقي الصافي",
    pendingTasks = "مهام مفتوحة",
    currentWeight = "الوزن / المؤشر",
    habitStreak = "سلسلة الالتزام",
    japanTotal = "مصاريف اليابان",
    revisionProgress = "تقدم المراجعة",
    mediaCompleted = "أعمال مكتملة",
    incomeLabel = "الداخل",
    expenseLabel = "الخارج",
    remainingLabel = "الباقي",
    todoManager = "مدير المهام",
    plannerView = "المخطط",
    dailyView = "يومي",
    weeklyView = "أسبوعي",
    examView = "العد التنازلي للامتحان",
    searchPlaceholder = "ابحث في العناصر أو الملاحظات...",
    allFilter = "الكل",
    priorityHigh = "عالية",
    priorityMedium = "متوسطة",
    priorityLow = "منخفضة",
    addButton = "إضافة",
    saveButton = "حفظ",
    cancelButton = "إلغاء",
    deleteButton = "حذف",
    editButton = "تعديل",
    confirmDelete = "هل أنت متأكد من حذف هذا العنصر؟",
    undoLabel = "تراجع",
    deletedNotice = "تم الحذف",
    trackersTitle = "وحدات المتابعة المتخصصة",
    trackerJapanTitle = "مصاريف اليابان",
    trackerJapanSub = "حساب الين ¥ والجنيه المصري والمتاجر",
    trackerBudgetTitle = "مقسمة المصاريف والثلث الأخير",
    trackerBudgetSub = "تقسيم الدخل وسجل الداخل والخارج",
    trackerFitnessTitle = "متابعة اللياقة وتكوين الجسم",
    trackerFitnessSub = "الوزن ومؤشر الكتلة والدهون والعضلات",
    trackerTutoringTitle = "جدول حصصي",
    trackerTutoringSub = "حصص الطلاب وأوقات الفراغ والتعارضات",
    trackerRevisionTitle = "جدول زنقة الكلاب",
    trackerRevisionSub = "خطة المراجعة المرنة بالمادة والتاريخ واليوم",
    trackerHabitTitle = "متابعة العادات والانضباط",
    trackerHabitSub = "السلسلة اليومية والأنواع والوضع الخفي المقفل",
    trackerMediaTitle = "كل ما شاهدته وأنجزته",
    trackerMediaSub = "الأنمي والكتب والحلقات وشبكة التقدم",
    inJapan = "في اليابان",
    inEgypt = "في مصر",
    grandTotal = "الإجمالي الكلي",
    exchangeRateLabel = "سعر الصرف",
    dayLabel = "اليوم / التاريخ",
    storeLabel = "المتجر",
    productLabel = "المنتج / الصنف",
    qtyLabel = "الكمية",
    unitPriceYen = "سعر الوحدة",
    budgetSplitterTitle = "مقسمة المصاريف الحرة",
    cashflowLedgerTitle = "سجل الداخل والخارج",
    allocationTotalLabel = "إجمالي التوزيع",
    bmiLabel = "مؤشر الكتلة",
    bodyFatLabel = "نسبة الدهون",
    waterLabel = "الماء",
    muscleLabel = "العضلات",
    boneLabel = "العظام",
    visceralFatLabel = "دهون الأحشاء",
    bmrLabel = "الأيض الأساسي",
    targetWeightLabel = "الوزن المستهدف",
    normalRangeLabel = "المعدل الطبيعي",
    freeTimeSlot = "وقت الفراغ",
    conflictDetected = "يوجد تعارض في المواعيد!",
    dayNamesShort = listOf("السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة"),
    cleanDayAction = "تسجيل التزام اليوم",
    relapseAction = "تسجيل حدث / ملاحظة",
    currentStreakLabel = "السلسلة الحالية",
    bestStreakLabel = "أطول سلسلة",
    discreteModeLabel = "الوضع الخفي للتركيز",
    unlockWithPin = "فتح المتابعة",
    enterPinPrompt = "أدخل رمز PIN من 4 أرقام",
    listViewLabel = "قائمة",
    gridViewLabel = "شبكة",
    episodesLabel = "الحلقات",
    ratingLabel = "التقييم",
    reportsHeader = "مُصدِّر تقارير PDF",
    reportPeriodDay = "يومي",
    reportPeriodWeek = "أسبوعي",
    reportPeriodMonth = "شهري",
    reportPeriodYear = "سنوي",
    reportModeBrief = "مختصر",
    reportModeDetailed = "مفصل",
    generatePdfButton = "إنشاء وتصدير PDF",
    reportsArchiveTitle = "سجلات التقريرات",
    previewButton = "معاينة",
    shareButton = "مشاركة / حفظ",
    noReportsYet = "لا توجد تقارير مُصدَّرة بعد.",
    settingsTitle = "الإعدادات والمزامنة والنسخ الاحتياطي",
    profileSection = "الملف الشخصي والتفضيلات",
    userNameLabel = "الاسم الظاهر في تقارير PDF",
    languageLabel = "اللغة",
    themeLabel = "المظهر",
    themeSystem = "النظام",
    themeLight = "فاتح",
    themeDark = "داكن",
    syncSection = "مزامنة السحابة وحساب جوجل",
    signInGoogleButton = "تسجيل الدخول بجوجل",
    signOutButton = "تسجيل الخروج",
    syncNowButton = "مزامنة الآن",
    lastSyncedLabel = "آخر مزامنة",
    exportJsonButton = "تصدير نسخة JSON",
    importJsonButton = "استيراد ودمج JSON",
    exportCsvButton = "تصدير جدول CSV",
    privacyPinLabel = "رمز قفل العادات (4 أرقام اختياري)",
    backLabel = "رجوع",
    notesLabel = "ملاحظات",
    emptyStateMessage = "لا توجد سجلات بعد. اضغط + للإضافة.",
    authTagline = "حياتك اليومية وميزانيتك ومذاكرتك في مكان واحد",
    authSubtitle = "سجّل الدخول بحساب جوجل اختيارياً للمزامنة السحابية، أو تخطَّ للعمل محلياً دون إنترنت.",
    addBudgetRuleButton = "إضافة بند",
    applyStarterSplitButton = "تحميل قالب التقسيم المقترح",
    ruleNameLabel = "اسم البند",
    percentageLabel = "النسبة (%)",
    skipSignInButton = "تخطي والمتابعة دون مزامنة",
    optionalSyncHint = "تسجيل الدخول اختياري ومخصص للمزامنة السحابية فقط.",
    offlineModeLabel = "الوضع المحلي (بدون حساب)",
    signInForSyncButton = "ربط حساب جوجل للمزامنة",
    currencyLabel = "العملة",
    habitTypeLabel = "النوع",
    habitTimeLabel = "الوقت (اختياري)",
    habitSourceLabel = "الموقع / المصدر (اختياري)",
    addCustomTypeLabel = "إضافة نوع مخصص",
    manageCustomTypesLabel = "إدارة الأنواع",
    customSubjectHint = "المادة (اكتب أي مادة)"
    ),
    extra = AppExtraStrings(
    viewCards = "بطاقات",
    viewTable = "جدول",
    viewGrid = "شبكة",
    viewSchedule = "مواعيد",
    viewChart = "رسوم",
    addCustomTrackerButton = "إضافة جدول / متابعة جديدة",
    fromTemplateButton = "القوالب",
    duplicateLabel = "تكرار",
    restoreHiddenTrackers = "استعادة المتابعات المخفية",
    loadTemplateButton = "تحميل القالب المقترح",
    customTrackersSection = "الجداول والمتابعات المخصصة",
    builtinTrackersSection = "الوحدات الأساسية",
    addColumnButton = "إضافة عمود",
    addRowButton = "إضافة صف",
    startDateLabel = "تاريخ البدء",
    finishDateLabel = "تاريخ الانتهاء",
    customizationSection = "تخصيص الواجهة والمظهر",
    navbarPositionLabel = "موضع شريط التنقل",
    navPosAuto = "تلقائي",
    navPosBottom = "أسفل",
    navPosTop = "أعلى",
    navPosLeft = "يسار",
    navPosRight = "يمين",
    accentPaletteLabel = "لوحة الألوان الأساسية",
    uiDensityLabel = "كثافة التخطيط والمسافات",
    densityCompact = "مضغوط",
    densityStandard = "قياسي",
    densitySpacious = "واسع",
    cornerStyleLabel = "استدارة الحواف",
    cornerSharp = "حادة",
    cornerRounded = "دائرية",
    cornerPill = "كبسولة",
    startTabLabel = "الشاشة الافتراضية عند البدء",
    showTopBarLangLabel = "إظهار زر اللغة في الشريط العلوي",
    showTopBarThemeLabel = "إظهار زر المظهر في الشريط العلوي",
    showDashQuickActionsLabel = "إظهار الإجراءات السريعة بالرئيسية",
    showDashKpisLabel = "إظهار بطاقات المؤشرات بالرئيسية",
    showDashCashflowLabel = "إظهار ملخص التدفق المالي بالرئيسية",
    resetAppearanceButton = "إعادة تعيين المظهر والتخطيط",
    workflowSettingsSection = "تفضيلات المتابعات وسير العمل",
    confirmBeforeDeleteLabel = "طلب التأكيد قبل الحذف",
    weekStartDayLabel = "بداية الأسبوع",
    defaultRevisionMinutesLabel = "مدة جلسة المراجعة الافتراضية (دقيقة)",
    defaultReportPeriodLabel = "فترة التقرير الافتراضية",
    defaultReportModeLabel = "نمط التقرير الافتراضي",
    appearanceResetNotice = "تمت استعادة المظهر والتخطيط الافتراضي",
    navAi = "الذكاء",
    aiBriefTitle = "الموجز الذكي اليومي",
    aiBriefSubtitle = "ملخص فوري لمهامك وميزانيتك ومذاكرتك وسلسلة التزامك",
    aiBriefGenerateButton = "توليد الموجز",
    aiBriefRefreshButton = "تحديث الموجز",
    aiBriefAskFollowUp = "اسأل في تبويب الذكاء",
    aiBriefLoading = "جارٍ تحليل بياناتك الحالية...",
    aiBriefEmptyHint = "اضغط توليد الموجز للحصول على ملخص ذكي ليومك.",
    aiAssistantTitle = "مساعد دفتر الحياة الذكي",
    aiAssistantSubtitle = "مدربك ومحللك الشخصي استناداً إلى بياناتك الحية",
    aiPromptHint = "اسأل عن يومك أو مصاريفك أو جدول المراجعة...",
    aiSendButton = "إرسال",
    aiClearChatButton = "مسح المحادثة",
    aiIncludeContextLabel = "تضمين بيانات مساحة العمل الحية",
    aiQuickPromptDayPlan = "رتب لي أهم أولويات اليوم",
    aiQuickPromptBudget = "حلل مصاريفي وصافي الميزانية",
    aiQuickPromptStudy = "اقترح خطة مراجعة سريعة للمواد المتبقية",
    aiQuickPromptHabit = "قيّم سلسلة الالتزام واللياقة الحالية",
    aiRetryButton = "إعادة المحاولة",
    customizeHomeButton = "تخصيص الرئيسية",
    customizeHomeTitle = "تخصيص الصفحة الرئيسية",
    homeLayoutPresetLabel = "ترتيب أقسام الرئيسية",
    homePresetBalanced = "متوازن",
    homePresetFocus = "التركيز أولاً",
    homePresetFinance = "المالية أولاً",
    homePresetCompact = "موجز مضغوط",
    homeKpiColumnsLabel = "أعمدة بطاقات المؤشرات",
    homeTaglineLabel = "رسالة تركيز مخصصة للرئيسية",
    homeTaglinePlaceholder = "مثال: خطوة ثابتة كل يوم",
    showDashHeroLabel = "إظهار البطاقة الترحيبية بالرئيسية",
    showDashAiBriefLabel = "إظهار بطاقة الموجز الذكي بالرئيسية",
    showDashTodaysTasksLabel = "إظهار مهام اليوم بالرئيسية",
    showDashTodaysStudyLabel = "إظهار المراجعة والحصص بالرئيسية",
    resetHomeLayoutButton = "إعادة ضبط تخطيط الرئيسية",
    customCurrencyOption = "عملة مخصصة...",
    enterCustomCurrencyTitle = "إدخال رمز العملة",
    pinLabel = "تثبيت",
    unpinLabel = "إلغاء التثبيت",
    pinnedItemsTitle = "المثبتات السريعة",
    pinnedOnlyFilter = "المثبتة فقط",
    noPinnedItemsHint = "ثبّت أي مهمة أو متابعة أو تقرير أو أمر ذكي من أي تبويب للوصول الفوري.",
    renameLabel = "إعادة تسمية",
    moveUpLabel = "تحريك لأعلى",
    moveDownLabel = "تحريك لأسفل",
    sortByLabel = "ترتيب",
    sortCustomOrder = "ترتيب مخصص",
    sortPinnedFirst = "المثبت أولاً",
    sortPriority = "الأولوية",
    sortDueDate = "تاريخ الاستحقاق",
    sortTitle = "العنوان",
    sortStatus = "غير المكتمل أولاً",
    groupByLabel = "تجميع",
    groupNone = "بدون تجميع",
    groupCategory = "الفئة",
    groupPriority = "الأولوية",
    groupDate = "التاريخ",
    groupStatus = "الحالة",
    viewCompactLabel = "مضغوط",
    viewBoardLabel = "لوحة",
    showCompletedLabel = "إظهار المكتملة",
    clearCompletedButton = "مسح المكتملة",
    subtasksLabel = "المهام الفرعية",
    addSubtaskHint = "أضف مهمة فرعية...",
    customizeProductivityTitle = "تخصيص المهام والمخطط",
    manageCategoriesLabel = "فئات المهام",
    managePlannerTagsLabel = "وسوم ومواد المخطط",
    plannerViewTypesLabel = "طرق عرض المخطط",
    showDashPinnedLabel = "إظهار المثبتات السريعة بالرئيسية",
    customizeTabsSection = "ترتيب وتسمية التبويبات",
    resetOrderButton = "إعادة الترتيب والأسماء",
    savePromptLabel = "حفظ الطلب",
    savedPromptsTitle = "الأوامر المحفوظة والمثبتة"
    ),
    os = ArabicOsStrings
)

val JapaneseStrings = AppStrings(
    core = AppCoreStrings(
    appTitle = "生活台帳",
    navHome = "ホーム",
    navTasks = "予定・課題",
    navTrackers = "記録帳",
    navReports = "報告書",
    navSettings = "設定",
    welcomeBack = "おかえりなさい、",
    offlineFirstBadge = "オフライン対応",
    quickActions = "クイック操作",
    addExpense = "支出記録",
    addTask = "課題追加",
    logMetric = "体組成記録",
    checkInHabit = "本日記録",
    exportPdf = "PDF出力",
    todaysFocus = "本日の焦点",
    todaysTasks = "本日の課題",
    todaysRevision = "本日の復習",
    todaysTutoring = "本日の授業",
    netBalance = "純残高",
    pendingTasks = "未完了課題",
    currentWeight = "体重・BMI",
    habitStreak = "継続日数",
    japanTotal = "日本旅行費",
    revisionProgress = "復習進捗",
    mediaCompleted = "視聴完了",
    incomeLabel = "収入",
    expenseLabel = "支出",
    remainingLabel = "残高",
    todoManager = "課題管理",
    plannerView = "予定表",
    dailyView = "日別",
    weeklyView = "週別",
    examView = "試験対策",
    searchPlaceholder = "項目・分類・メモを検索...",
    allFilter = "すべて",
    priorityHigh = "高",
    priorityMedium = "中",
    priorityLow = "低",
    addButton = "追加",
    saveButton = "保存",
    cancelButton = "キャンセル",
    deleteButton = "削除",
    editButton = "編集",
    confirmDelete = "この項目を削除してもよろしいですか？",
    undoLabel = "元に戻す",
    deletedNotice = "削除しました",
    trackersTitle = "専用記録モジュール",
    trackerJapanTitle = "日本旅行費記録",
    trackerJapanSub = "円・エジプトポンド換算と店舗別集計",
    trackerBudgetTitle = "月次予算・収支台帳",
    trackerBudgetSub = "配分ルールと収入・支出・残高管理",
    trackerFitnessTitle = "フィットネス・体組成",
    trackerFitnessSub = "体重・BMI・体脂肪・筋肉量・基礎代謝",
    trackerTutoringTitle = "家庭教師予定表",
    trackerTutoringSub = "生徒別授業枠・空き時間・重複検知",
    trackerRevisionTitle = "集中復習計画表",
    trackerRevisionSub = "科目別・日付別の柔軟な復習計画",
    trackerHabitTitle = "習慣・節制記録",
    trackerHabitSub = "種類分類・連続達成・非表示ロック機能",
    trackerMediaTitle = "娯楽・メディア記録",
    trackerMediaSub = "アニメ・書籍・話数と一覧グリッド",
    inJapan = "日本国内",
    inEgypt = "エジプト",
    grandTotal = "総合計",
    exchangeRateLabel = "換算レート",
    dayLabel = "日・日付",
    storeLabel = "店舗名",
    productLabel = "商品名",
    qtyLabel = "数量",
    unitPriceYen = "単価",
    budgetSplitterTitle = "自由予算配分",
    cashflowLedgerTitle = "収支明細台帳",
    allocationTotalLabel = "配分合計",
    bmiLabel = "BMI",
    bodyFatLabel = "体脂肪率",
    waterLabel = "体水分率",
    muscleLabel = "筋肉率",
    boneLabel = "推定骨量",
    visceralFatLabel = "内臓脂肪",
    bmrLabel = "基礎代謝",
    targetWeightLabel = "目標体重",
    normalRangeLabel = "標準範囲",
    freeTimeSlot = "空き時間",
    conflictDetected = "時間の重複があります！",
    dayNamesShort = listOf("土", "日", "月", "火", "水", "木", "金"),
    cleanDayAction = "本日達成を記録",
    relapseAction = "リセット・種類記録",
    currentStreakLabel = "現在の連続日数",
    bestStreakLabel = "最長記録",
    discreteModeLabel = "非表示集中モード",
    unlockWithPin = "ロック解除",
    enterPinPrompt = "4桁の暗証番号を入力",
    listViewLabel = "一覧",
    gridViewLabel = "グリッド",
    episodesLabel = "話数",
    ratingLabel = "評価",
    reportsHeader = "PDF報告書作成",
    reportPeriodDay = "本日",
    reportPeriodWeek = "今週",
    reportPeriodMonth = "今月",
    reportPeriodYear = "今年",
    reportModeBrief = "要約版",
    reportModeDetailed = "詳細版",
    generatePdfButton = "PDFを生成して出力",
    reportsArchiveTitle = "作成済み報告書履歴",
    previewButton = "閲覧",
    shareButton = "共有・保存",
    noReportsYet = "生成されたPDF報告書はまだありません。",
    settingsTitle = "設定・同期・バックアップ",
    profileSection = "プロフィールと表示設定",
    userNameLabel = "表示名（PDFヘッダー用）",
    languageLabel = "言語",
    themeLabel = "外観テーマ",
    themeSystem = "システム準拠",
    themeLight = "ライト",
    themeDark = "ダーク",
    syncSection = "Googleアカウント同期とバックアップ",
    signInGoogleButton = "Googleでログイン",
    signOutButton = "ログアウト",
    syncNowButton = "今すぐ同期",
    lastSyncedLabel = "最終同期",
    exportJsonButton = "JSON書き出し",
    importJsonButton = "JSON読み込み・統合",
    exportCsvButton = "CSV書き出し",
    privacyPinLabel = "習慣ロック用暗証番号（4桁・任意）",
    backLabel = "戻る",
    notesLabel = "メモ",
    emptyStateMessage = "記録がまだありません。「＋」から追加してください。",
    authTagline = "日々の予定・家計・学習・健康をひとつに",
    authSubtitle = "クラウド同期用にGoogleでログインするか、スキップして端末内のみで利用できます。",
    addBudgetRuleButton = "配分ルール追加",
    applyStarterSplitButton = "基本配分テンプレートを適用",
    ruleNameLabel = "項目名",
    percentageLabel = "割合 (%)",
    skipSignInButton = "スキップしてオフラインで利用",
    optionalSyncHint = "Googleログインはクラウド同期のための任意機能です。",
    offlineModeLabel = "オフラインモード",
    signInForSyncButton = "同期用Googleアカウントを連携",
    currencyLabel = "通貨",
    habitTypeLabel = "種類・分類",
    habitTimeLabel = "時刻（任意）",
    habitSourceLabel = "サイト・参照元（任意）",
    addCustomTypeLabel = "カスタム種類を追加",
    manageCustomTypesLabel = "種類を管理",
    customSubjectHint = "科目（自由入力）"
    ),
    extra = AppExtraStrings(
    viewCards = "カード",
    viewTable = "表",
    viewGrid = "グリッド",
    viewSchedule = "予定表",
    viewChart = "グラフ",
    addCustomTrackerButton = "新規カスタム記録表を作成",
    fromTemplateButton = "テンプレート",
    duplicateLabel = "複製",
    restoreHiddenTrackers = "非表示の記録帳を復元",
    loadTemplateButton = "テンプレートを読み込む",
    customTrackersSection = "カスタム記録表",
    builtinTrackersSection = "標準モジュール",
    addColumnButton = "列を追加",
    addRowButton = "行を追加",
    startDateLabel = "開始日",
    finishDateLabel = "完了日",
    customizationSection = "配置・外観のカスタマイズ",
    navbarPositionLabel = "ナビゲーションバーの位置",
    navPosAuto = "自動",
    navPosBottom = "下",
    navPosTop = "上",
    navPosLeft = "左",
    navPosRight = "右",
    accentPaletteLabel = "アクセントカラー",
    uiDensityLabel = "表示密度・余白",
    densityCompact = "コンパクト",
    densityStandard = "標準",
    densitySpacious = "ゆったり",
    cornerStyleLabel = "角丸スタイル",
    cornerSharp = "シャープ",
    cornerRounded = "丸角",
    cornerPill = "ピル型",
    startTabLabel = "起動時の初期タブ",
    showTopBarLangLabel = "上部バーに言語切替を表示",
    showTopBarThemeLabel = "上部バーにテーマ切替を表示",
    showDashQuickActionsLabel = "ホームにクイック操作を表示",
    showDashKpisLabel = "ホームに主要指標カードを表示",
    showDashCashflowLabel = "ホームに収支概要を表示",
    resetAppearanceButton = "配置とテーマを初期化",
    workflowSettingsSection = "記録帳と作業の既定設定",
    confirmBeforeDeleteLabel = "削除前に確認ダイアログを表示",
    weekStartDayLabel = "週の開始曜日",
    defaultRevisionMinutesLabel = "標準復習時間（分）",
    defaultReportPeriodLabel = "既定の報告書期間",
    defaultReportModeLabel = "既定の報告書形式",
    appearanceResetNotice = "配置と外観を初期設定に戻しました",
    navAi = "人工知能",
    aiBriefTitle = "本日の知能要約",
    aiBriefSubtitle = "課題・収支・復習・継続日数の最新分析",
    aiBriefGenerateButton = "要約を作成",
    aiBriefRefreshButton = "要約を更新",
    aiBriefAskFollowUp = "対話画面で質問",
    aiBriefLoading = "台帳データを分析しています...",
    aiBriefEmptyHint = "「要約を作成」を押すと本日の要点が生成されます。",
    aiAssistantTitle = "生活台帳・知能相談",
    aiAssistantSubtitle = "現在の記録データに基づく学習・家計コーチ",
    aiPromptHint = "今日の予定・収支・復習計画について質問...",
    aiSendButton = "送信",
    aiClearChatButton = "履歴を消去",
    aiIncludeContextLabel = "現在の台帳データを含める",
    aiQuickPromptDayPlan = "今日の最優先課題を整理して",
    aiQuickPromptBudget = "現在の収支と予算配分を分析して",
    aiQuickPromptStudy = "残りの復習計画を効率化したい",
    aiQuickPromptHabit = "継続記録と体調の傾向を振り返りたい",
    aiRetryButton = "再試行",
    customizeHomeButton = "ホーム編集",
    customizeHomeTitle = "ホーム画面のカスタマイズ",
    homeLayoutPresetLabel = "セクション表示順",
    homePresetBalanced = "標準バランス",
    homePresetFocus = "課題・学習優先",
    homePresetFinance = "収支・家計優先",
    homePresetCompact = "要点コンパクト",
    homeKpiColumnsLabel = "指標カードの列数",
    homeTaglineLabel = "ホーム表示メッセージ",
    homeTaglinePlaceholder = "例：毎日少しずつ着実に",
    showDashHeroLabel = "ホームにバナーを表示",
    showDashAiBriefLabel = "ホームに知能要約を表示",
    showDashTodaysTasksLabel = "ホームに本日の課題を表示",
    showDashTodaysStudyLabel = "ホームに復習・授業を表示",
    resetHomeLayoutButton = "ホーム配置を初期化",
    customCurrencyOption = "カスタム通貨...",
    enterCustomCurrencyTitle = "通貨コードを入力",
    pinLabel = "固定",
    unpinLabel = "固定解除",
    pinnedItemsTitle = "固定ワークスペース",
    pinnedOnlyFilter = "固定のみ",
    noPinnedItemsHint = "どの画面からでも課題・記録表・報告書・質問を固定できます。",
    renameLabel = "名前変更",
    moveUpLabel = "上へ移動",
    moveDownLabel = "下へ移動",
    sortByLabel = "並び替え",
    sortCustomOrder = "任意順",
    sortPinnedFirst = "固定優先",
    sortPriority = "優先度順",
    sortDueDate = "期日順",
    sortTitle = "名前順",
    sortStatus = "未完了優先",
    groupByLabel = "分類表示",
    groupNone = "分類なし",
    groupCategory = "カテゴリ別",
    groupPriority = "優先度別",
    groupDate = "日付別",
    groupStatus = "状態別",
    viewCompactLabel = "簡易表示",
    viewBoardLabel = "ボード",
    showCompletedLabel = "完了済みを表示",
    clearCompletedButton = "完了済みを消去",
    subtasksLabel = "小タスク",
    addSubtaskHint = "小タスクを追加...",
    customizeProductivityTitle = "課題・予定表のカスタマイズ",
    manageCategoriesLabel = "課題カテゴリ管理",
    managePlannerTagsLabel = "予定タグ・科目管理",
    plannerViewTypesLabel = "予定の表示区分",
    showDashPinnedLabel = "ホームに固定ワークスペースを表示",
    customizeTabsSection = "タブの並び順と名称変更",
    resetOrderButton = "並び順と名前を初期化",
    savePromptLabel = "質問を保存",
    savedPromptsTitle = "保存・固定済みの質問"
    ),
    os = JapaneseOsStrings
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.EN -> EnglishStrings
    AppLanguage.AR -> ArabicStrings
    AppLanguage.JA -> JapaneseStrings
    AppLanguage.FR -> FrenchStrings
    AppLanguage.ES -> SpanishStrings
    AppLanguage.DE -> GermanStrings
    AppLanguage.TR -> TurkishStrings
    AppLanguage.ZH -> ChineseStrings
}

val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }
