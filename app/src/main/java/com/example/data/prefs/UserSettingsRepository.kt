package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.OrganizationCodec
import com.example.data.model.PinnedItem
import com.example.data.model.PlannerViewStyle
import com.example.data.model.SavedAiPrompt
import com.example.data.model.TodoGroupMode
import com.example.data.model.TodoSortMode
import com.example.data.model.TodoViewStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "life_ledger_prefs")

enum class AppLanguage(val code: String, val nativeLabel: String) {
    EN("en", "English"),
    AR("ar", "العربية"),
    JA("ja", "日本語"),
    FR("fr", "Français"),
    ES("es", "Español"),
    DE("de", "Deutsch"),
    TR("tr", "Türkçe"),
    ZH("zh", "中文")
}

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

enum class NavbarPosition { AUTO, BOTTOM, TOP, LEFT, RIGHT }

enum class AccentPalette(val swatchHex: Long) {
    NAVY_ORANGE(0xFFF97316L),
    OCEAN_TEAL(0xFF164E63L),
    EMERALD_MINT(0xFF047857L),
    ROYAL_BLUE(0xFF1D4ED8L),
    AMETHYST(0xFF6D28D9L),
    WARM_AMBER(0xFFB45309L),
    CRIMSON_ROSE(0xFFBE123CL)
}

enum class UiDensity { COMPACT, STANDARD, SPACIOUS }

enum class CornerStyle { SHARP, ROUNDED, PILL }

enum class StartTab { HOME, AI, TASKS, TRACKERS, REPORTS }

enum class HomeLayoutPreset { BALANCED, FOCUS_FIRST, FINANCE_FIRST, COMPACT }

data class AiModulePermissions(
    val allowTasks: Boolean = true,
    val allowFinance: Boolean = true,
    val allowFitness: Boolean = true,
    val allowStudy: Boolean = true,
    val allowHabits: Boolean = true,
    val allowGoals: Boolean = true,
    val allowTrackers: Boolean = true
)

data class UserSettings(
    val activeUserUid: String = "",
    val skippedAuthOffline: Boolean = false,
    val userName: String = "",
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val habitDiscreteMode: Boolean = false,
    val habitPinCode: String = "",
    val googleAccountEmail: String = "",
    val googleAccountName: String = "",
    val lastSyncTimestamp: Long = 0L,
    val syncStatus: String = "OFFLINE", // SYNCED, SYNCING, OFFLINE, ERROR
    val yenToEgpRate: Double = 0.33,
    val targetWeightKg: Double = 70.0,
    val defaultCurrency: String = "EGP",
    val customHabitTypesJson: String = DEFAULT_CUSTOM_HABIT_TYPES_JSON,
    val hiddenBuiltinTrackersJson: String = "[]",
    val navbarPosition: NavbarPosition = NavbarPosition.AUTO,
    val accentPalette: AccentPalette = AccentPalette.NAVY_ORANGE,
    val uiDensity: UiDensity = UiDensity.STANDARD,
    val cornerStyle: CornerStyle = CornerStyle.ROUNDED,
    val startTab: StartTab = StartTab.HOME,
    val showTopBarLangToggle: Boolean = true,
    val showTopBarThemeToggle: Boolean = true,
    val showDashboardHero: Boolean = true,
    val showDashboardAiBrief: Boolean = true,
    val showDashboardQuickActions: Boolean = true,
    val showDashboardKpis: Boolean = true,
    val showDashboardCashflowChart: Boolean = true,
    val showDashboardTodaysTasks: Boolean = true,
    val showDashboardTodaysStudy: Boolean = true,
    val showDashboardGoals: Boolean = true,
    val showDashboardDeadlines: Boolean = true,
    val showDashboardMilestones: Boolean = true,
    val showDashboardRecentActivity: Boolean = true,
    val homeLayoutPreset: HomeLayoutPreset = HomeLayoutPreset.BALANCED,
    val dashboardKpiColumns: Int = 0, // 0 = Auto, 1, 2, 3
    val dashboardGreetingTagline: String = "",
    val confirmBeforeDelete: Boolean = true,
    val weekStartDay: Int = 0,
    val defaultRevisionMinutes: Int = 60,
    val defaultReportPeriod: String = "WEEK",
    val defaultReportMode: String = "BRIEF",
    // Universal Pinning & Organizing
    val pinnedItemsJson: String = "[]",
    val showDashboardPinned: Boolean = true,
    val todoCategoriesJson: String = "",
    val plannerTagsJson: String = "",
    val plannerViewTypesJson: String = "",
    val todoSortMode: TodoSortMode = TodoSortMode.CUSTOM,
    val todoGroupMode: TodoGroupMode = TodoGroupMode.NONE,
    val todoViewStyle: TodoViewStyle = TodoViewStyle.CARDS,
    val todoShowCompleted: Boolean = true,
    val todoCustomOrderJson: String = "[]",
    val plannerSortMode: TodoSortMode = TodoSortMode.DUE_DATE,
    val plannerViewStyle: PlannerViewStyle = PlannerViewStyle.CARDS,
    val plannerShowCompleted: Boolean = true,
    val plannerCustomOrderJson: String = "[]",
    val navTabOrderJson: String = "[]",
    val navTabNamesJson: String = "{}",
    val homeSectionOrderJson: String = "[]",
    val homeSectionNamesJson: String = "{}",
    val builtinTrackersOrderJson: String = "[]",
    val builtinTrackersNamesJson: String = "{}",
    val reportCustomTitlesJson: String = "{}",
    val savedAiPromptsJson: String = "[]",
    // AI Privacy & Data OS
    val aiPermissions: AiModulePermissions = AiModulePermissions(),
    val autoBackupEnabled: Boolean = true,
    val lastAutoBackupTimestamp: Long = 0L,
    val customTrackerTemplatesJson: String = "[]"
) {
    fun customHabitTypes(): List<String> = parseJsonStringList(customHabitTypesJson)
        .ifEmpty { DEFAULT_CUSTOM_HABIT_TYPES }

    fun hiddenBuiltinTrackers(): Set<String> = parseJsonStringList(hiddenBuiltinTrackersJson).toSet()

    fun pinnedItems(): List<PinnedItem> = OrganizationCodec.parsePinnedItems(pinnedItemsJson)

    fun isPinned(key: String): Boolean = pinnedItems().any { it.key == key }

    fun customTodoCategories(): List<String> =
        if (todoCategoriesJson.isBlank()) OrganizationCodec.DEFAULT_TODO_CATEGORIES
        else parseJsonStringList(todoCategoriesJson).ifEmpty { OrganizationCodec.DEFAULT_TODO_CATEGORIES }

    fun customPlannerTags(): List<String> =
        if (plannerTagsJson.isBlank()) OrganizationCodec.DEFAULT_PLANNER_TAGS
        else parseJsonStringList(plannerTagsJson).ifEmpty { OrganizationCodec.DEFAULT_PLANNER_TAGS }

    fun customPlannerViewTypes(): List<String> =
        if (plannerViewTypesJson.isBlank()) OrganizationCodec.DEFAULT_PLANNER_VIEWS
        else parseJsonStringList(plannerViewTypesJson).ifEmpty { OrganizationCodec.DEFAULT_PLANNER_VIEWS }

    fun todoCustomOrder(): List<String> = parseJsonStringList(todoCustomOrderJson)

    fun plannerCustomOrder(): List<String> = parseJsonStringList(plannerCustomOrderJson)

    fun orderedNavTabs(): List<String> = OrganizationCodec.normalizeOrderedKeys(
        parseJsonStringList(navTabOrderJson),
        OrganizationCodec.DEFAULT_NAV_TAB_ORDER
    )

    fun navTabNames(): Map<String, String> = OrganizationCodec.parseStringMap(navTabNamesJson)

    fun orderedHomeSections(): List<String> = OrganizationCodec.normalizeOrderedKeys(
        parseJsonStringList(homeSectionOrderJson),
        OrganizationCodec.DEFAULT_HOME_SECTION_ORDER
    )

    fun homeSectionNames(): Map<String, String> = OrganizationCodec.parseStringMap(homeSectionNamesJson)

    fun orderedBuiltinTrackers(): List<String> = OrganizationCodec.normalizeOrderedKeys(
        parseJsonStringList(builtinTrackersOrderJson),
        OrganizationCodec.DEFAULT_BUILTIN_TRACKERS_ORDER
    )

    fun builtinTrackerNames(): Map<String, String> = OrganizationCodec.parseStringMap(builtinTrackersNamesJson)

    fun reportCustomTitles(): Map<String, String> = OrganizationCodec.parseStringMap(reportCustomTitlesJson)

    fun savedAiPrompts(): List<SavedAiPrompt> = OrganizationCodec.parseSavedAiPrompts(savedAiPromptsJson)

    companion object {
        val DEFAULT_CUSTOM_HABIT_TYPES = listOf("Hentai", "Regular Porn", "Masturbation")
        const val DEFAULT_CUSTOM_HABIT_TYPES_JSON = "[\"Hentai\",\"Regular Porn\",\"Masturbation\"]"

        fun parseJsonStringList(json: String): List<String> {
            return runCatching {
                val arr = org.json.JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i).trim()
                        if (v.isNotBlank() && !contains(v)) add(v)
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun encodeJsonStringList(items: List<String>): String {
            val arr = org.json.JSONArray()
            items.map { it.trim() }.filter { it.isNotBlank() }.distinct().forEach { arr.put(it) }
            return arr.toString()
        }
    }
}

class UserSettingsRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_UID = stringPreferencesKey("active_user_uid")
        val SKIPPED_AUTH_OFFLINE = booleanPreferencesKey("skipped_auth_offline")
        val USER_NAME = stringPreferencesKey("user_name")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HABIT_DISCRETE = booleanPreferencesKey("habit_discrete")
        val HABIT_PIN = stringPreferencesKey("habit_pin")
        val GOOGLE_EMAIL = stringPreferencesKey("google_email")
        val GOOGLE_NAME = stringPreferencesKey("google_name")
        val LAST_SYNC = longPreferencesKey("last_sync")
        val SYNC_STATUS = stringPreferencesKey("sync_status")
        val YEN_RATE = doublePreferencesKey("yen_rate")
        val TARGET_WEIGHT = doublePreferencesKey("target_weight")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val CUSTOM_HABIT_TYPES = stringPreferencesKey("custom_habit_types")
        val HIDDEN_BUILTIN_TRACKERS = stringPreferencesKey("hidden_builtin_trackers")
        val NAVBAR_POSITION = stringPreferencesKey("navbar_position")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val UI_DENSITY = stringPreferencesKey("ui_density")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val START_TAB = stringPreferencesKey("start_tab")
        val SHOW_TOPBAR_LANG = booleanPreferencesKey("show_topbar_lang")
        val SHOW_TOPBAR_THEME = booleanPreferencesKey("show_topbar_theme")
        val SHOW_DASH_HERO = booleanPreferencesKey("show_dash_hero")
        val SHOW_DASH_AI_BRIEF = booleanPreferencesKey("show_dash_ai_brief")
        val SHOW_DASH_QUICK = booleanPreferencesKey("show_dash_quick")
        val SHOW_DASH_KPIS = booleanPreferencesKey("show_dash_kpis")
        val SHOW_DASH_CASHFLOW = booleanPreferencesKey("show_dash_cashflow")
        val SHOW_DASH_TASKS = booleanPreferencesKey("show_dash_tasks")
        val SHOW_DASH_STUDY = booleanPreferencesKey("show_dash_study")
        val HOME_LAYOUT_PRESET = stringPreferencesKey("home_layout_preset")
        val DASH_KPI_COLUMNS = intPreferencesKey("dash_kpi_columns")
        val DASH_TAGLINE = stringPreferencesKey("dash_tagline")
        val CONFIRM_BEFORE_DELETE = booleanPreferencesKey("confirm_before_delete")
        val WEEK_START_DAY = intPreferencesKey("week_start_day")
        val DEFAULT_REV_MINUTES = intPreferencesKey("default_rev_minutes")
        val DEFAULT_REPORT_PERIOD = stringPreferencesKey("default_report_period")
        val DEFAULT_REPORT_MODE = stringPreferencesKey("default_report_mode")
        val PINNED_ITEMS = stringPreferencesKey("pinned_items")
        val SHOW_DASH_PINNED = booleanPreferencesKey("show_dash_pinned")
        val TODO_CATEGORIES = stringPreferencesKey("todo_categories")
        val PLANNER_TAGS = stringPreferencesKey("planner_tags")
        val PLANNER_VIEW_TYPES = stringPreferencesKey("planner_view_types")
        val TODO_SORT_MODE = stringPreferencesKey("todo_sort_mode")
        val TODO_GROUP_MODE = stringPreferencesKey("todo_group_mode")
        val TODO_VIEW_STYLE = stringPreferencesKey("todo_view_style")
        val TODO_SHOW_COMPLETED = booleanPreferencesKey("todo_show_completed")
        val TODO_CUSTOM_ORDER = stringPreferencesKey("todo_custom_order")
        val PLANNER_SORT_MODE = stringPreferencesKey("planner_sort_mode")
        val PLANNER_VIEW_STYLE = stringPreferencesKey("planner_view_style")
        val PLANNER_SHOW_COMPLETED = booleanPreferencesKey("planner_show_completed")
        val PLANNER_CUSTOM_ORDER = stringPreferencesKey("planner_custom_order")
        val NAV_TAB_ORDER = stringPreferencesKey("nav_tab_order")
        val NAV_TAB_NAMES = stringPreferencesKey("nav_tab_names")
        val HOME_SECTION_ORDER = stringPreferencesKey("home_section_order")
        val HOME_SECTION_NAMES = stringPreferencesKey("home_section_names")
        val BUILTIN_TRACKERS_ORDER = stringPreferencesKey("builtin_trackers_order")
        val BUILTIN_TRACKERS_NAMES = stringPreferencesKey("builtin_trackers_names")
        val REPORT_CUSTOM_TITLES = stringPreferencesKey("report_custom_titles")
        val SAVED_AI_PROMPTS = stringPreferencesKey("saved_ai_prompts")
        val SHOW_DASH_GOALS = booleanPreferencesKey("show_dash_goals")
        val SHOW_DASH_DEADLINES = booleanPreferencesKey("show_dash_deadlines")
        val SHOW_DASH_MILESTONES = booleanPreferencesKey("show_dash_milestones")
        val SHOW_DASH_RECENT_ACTIVITY = booleanPreferencesKey("show_dash_recent_activity")
        val AI_ALLOW_TASKS = booleanPreferencesKey("ai_allow_tasks")
        val AI_ALLOW_FINANCE = booleanPreferencesKey("ai_allow_finance")
        val AI_ALLOW_FITNESS = booleanPreferencesKey("ai_allow_fitness")
        val AI_ALLOW_STUDY = booleanPreferencesKey("ai_allow_study")
        val AI_ALLOW_HABITS = booleanPreferencesKey("ai_allow_habits")
        val AI_ALLOW_GOALS = booleanPreferencesKey("ai_allow_goals")
        val AI_ALLOW_TRACKERS = booleanPreferencesKey("ai_allow_trackers")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_AUTO_BACKUP = longPreferencesKey("last_auto_backup")
        val CUSTOM_TRACKER_TEMPLATES = stringPreferencesKey("custom_tracker_templates")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            activeUserUid = prefs[Keys.ACTIVE_USER_UID] ?: "",
            skippedAuthOffline = prefs[Keys.SKIPPED_AUTH_OFFLINE] ?: false,
            userName = prefs[Keys.USER_NAME] ?: "",
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.EN,
            themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: AppThemeMode.SYSTEM,
            habitDiscreteMode = prefs[Keys.HABIT_DISCRETE] ?: false,
            habitPinCode = prefs[Keys.HABIT_PIN] ?: "",
            googleAccountEmail = prefs[Keys.GOOGLE_EMAIL] ?: "",
            googleAccountName = prefs[Keys.GOOGLE_NAME] ?: "",
            lastSyncTimestamp = prefs[Keys.LAST_SYNC] ?: 0L,
            syncStatus = prefs[Keys.SYNC_STATUS] ?: if ((prefs[Keys.ACTIVE_USER_UID] ?: "").isBlank()) "OFFLINE" else "SYNCED",
            yenToEgpRate = prefs[Keys.YEN_RATE] ?: 0.33,
            targetWeightKg = prefs[Keys.TARGET_WEIGHT] ?: 70.0,
            defaultCurrency = prefs[Keys.DEFAULT_CURRENCY]?.takeIf { it.isNotBlank() } ?: "EGP",
            customHabitTypesJson = prefs[Keys.CUSTOM_HABIT_TYPES] ?: UserSettings.DEFAULT_CUSTOM_HABIT_TYPES_JSON,
            hiddenBuiltinTrackersJson = prefs[Keys.HIDDEN_BUILTIN_TRACKERS] ?: "[]",
            navbarPosition = NavbarPosition.entries.firstOrNull { it.name == prefs[Keys.NAVBAR_POSITION] } ?: NavbarPosition.AUTO,
            accentPalette = AccentPalette.entries.firstOrNull { it.name == prefs[Keys.ACCENT_PALETTE] } ?: AccentPalette.NAVY_ORANGE,
            uiDensity = UiDensity.entries.firstOrNull { it.name == prefs[Keys.UI_DENSITY] } ?: UiDensity.STANDARD,
            cornerStyle = CornerStyle.entries.firstOrNull { it.name == prefs[Keys.CORNER_STYLE] } ?: CornerStyle.ROUNDED,
            startTab = StartTab.entries.firstOrNull { it.name == prefs[Keys.START_TAB] } ?: StartTab.HOME,
            showTopBarLangToggle = prefs[Keys.SHOW_TOPBAR_LANG] ?: true,
            showTopBarThemeToggle = prefs[Keys.SHOW_TOPBAR_THEME] ?: true,
            showDashboardHero = prefs[Keys.SHOW_DASH_HERO] ?: true,
            showDashboardAiBrief = prefs[Keys.SHOW_DASH_AI_BRIEF] ?: true,
            showDashboardQuickActions = prefs[Keys.SHOW_DASH_QUICK] ?: true,
            showDashboardKpis = prefs[Keys.SHOW_DASH_KPIS] ?: true,
            showDashboardCashflowChart = prefs[Keys.SHOW_DASH_CASHFLOW] ?: true,
            showDashboardTodaysTasks = prefs[Keys.SHOW_DASH_TASKS] ?: true,
            showDashboardTodaysStudy = prefs[Keys.SHOW_DASH_STUDY] ?: true,
            showDashboardGoals = prefs[Keys.SHOW_DASH_GOALS] ?: true,
            showDashboardDeadlines = prefs[Keys.SHOW_DASH_DEADLINES] ?: true,
            showDashboardMilestones = prefs[Keys.SHOW_DASH_MILESTONES] ?: true,
            showDashboardRecentActivity = prefs[Keys.SHOW_DASH_RECENT_ACTIVITY] ?: true,
            homeLayoutPreset = HomeLayoutPreset.entries.firstOrNull { it.name == prefs[Keys.HOME_LAYOUT_PRESET] } ?: HomeLayoutPreset.BALANCED,
            dashboardKpiColumns = (prefs[Keys.DASH_KPI_COLUMNS] ?: 0).coerceIn(0, 3),
            dashboardGreetingTagline = prefs[Keys.DASH_TAGLINE] ?: "",
            confirmBeforeDelete = prefs[Keys.CONFIRM_BEFORE_DELETE] ?: true,
            weekStartDay = (prefs[Keys.WEEK_START_DAY] ?: 0).coerceIn(0, 6),
            defaultRevisionMinutes = (prefs[Keys.DEFAULT_REV_MINUTES] ?: 60).coerceIn(5, 720),
            defaultReportPeriod = prefs[Keys.DEFAULT_REPORT_PERIOD]?.takeIf { it in listOf("DAY", "WEEK", "MONTH", "YEAR") } ?: "WEEK",
            defaultReportMode = prefs[Keys.DEFAULT_REPORT_MODE]?.takeIf { it in listOf("BRIEF", "DETAILED") } ?: "BRIEF",
            pinnedItemsJson = prefs[Keys.PINNED_ITEMS] ?: "[]",
            showDashboardPinned = prefs[Keys.SHOW_DASH_PINNED] ?: true,
            todoCategoriesJson = prefs[Keys.TODO_CATEGORIES] ?: "",
            plannerTagsJson = prefs[Keys.PLANNER_TAGS] ?: "",
            plannerViewTypesJson = prefs[Keys.PLANNER_VIEW_TYPES] ?: "",
            todoSortMode = TodoSortMode.entries.firstOrNull { it.name == prefs[Keys.TODO_SORT_MODE] } ?: TodoSortMode.CUSTOM,
            todoGroupMode = TodoGroupMode.entries.firstOrNull { it.name == prefs[Keys.TODO_GROUP_MODE] } ?: TodoGroupMode.NONE,
            todoViewStyle = TodoViewStyle.entries.firstOrNull { it.name == prefs[Keys.TODO_VIEW_STYLE] } ?: TodoViewStyle.CARDS,
            todoShowCompleted = prefs[Keys.TODO_SHOW_COMPLETED] ?: true,
            todoCustomOrderJson = prefs[Keys.TODO_CUSTOM_ORDER] ?: "[]",
            plannerSortMode = TodoSortMode.entries.firstOrNull { it.name == prefs[Keys.PLANNER_SORT_MODE] } ?: TodoSortMode.DUE_DATE,
            plannerViewStyle = PlannerViewStyle.entries.firstOrNull { it.name == prefs[Keys.PLANNER_VIEW_STYLE] } ?: PlannerViewStyle.CARDS,
            plannerShowCompleted = prefs[Keys.PLANNER_SHOW_COMPLETED] ?: true,
            plannerCustomOrderJson = prefs[Keys.PLANNER_CUSTOM_ORDER] ?: "[]",
            navTabOrderJson = prefs[Keys.NAV_TAB_ORDER] ?: "[]",
            navTabNamesJson = prefs[Keys.NAV_TAB_NAMES] ?: "{}",
            homeSectionOrderJson = prefs[Keys.HOME_SECTION_ORDER] ?: "[]",
            homeSectionNamesJson = prefs[Keys.HOME_SECTION_NAMES] ?: "{}",
            builtinTrackersOrderJson = prefs[Keys.BUILTIN_TRACKERS_ORDER] ?: "[]",
            builtinTrackersNamesJson = prefs[Keys.BUILTIN_TRACKERS_NAMES] ?: "{}",
            reportCustomTitlesJson = prefs[Keys.REPORT_CUSTOM_TITLES] ?: "{}",
            savedAiPromptsJson = prefs[Keys.SAVED_AI_PROMPTS] ?: "[]",
            aiPermissions = AiModulePermissions(
                allowTasks = prefs[Keys.AI_ALLOW_TASKS] ?: true,
                allowFinance = prefs[Keys.AI_ALLOW_FINANCE] ?: true,
                allowFitness = prefs[Keys.AI_ALLOW_FITNESS] ?: true,
                allowStudy = prefs[Keys.AI_ALLOW_STUDY] ?: true,
                allowHabits = prefs[Keys.AI_ALLOW_HABITS] ?: true,
                allowGoals = prefs[Keys.AI_ALLOW_GOALS] ?: true,
                allowTrackers = prefs[Keys.AI_ALLOW_TRACKERS] ?: true
            ),
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastAutoBackupTimestamp = prefs[Keys.LAST_AUTO_BACKUP] ?: 0L,
            customTrackerTemplatesJson = prefs[Keys.CUSTOM_TRACKER_TEMPLATES] ?: "[]"
        )
    }

    suspend fun setSkippedAuthOffline(skipped: Boolean) {
        context.dataStore.edit {
            it[Keys.SKIPPED_AUTH_OFFLINE] = skipped
            if (skipped && (it[Keys.ACTIVE_USER_UID] ?: "").isBlank()) {
                it[Keys.SYNC_STATUS] = "OFFLINE"
            }
        }
    }

    suspend fun setActiveUserProfile(uid: String, email: String, displayName: String) {
        context.dataStore.edit {
            val previousUid = it[Keys.ACTIVE_USER_UID] ?: ""
            it[Keys.ACTIVE_USER_UID] = uid
            it[Keys.SKIPPED_AUTH_OFFLINE] = false
            it[Keys.GOOGLE_EMAIL] = email
            it[Keys.GOOGLE_NAME] = displayName
            val switchingAccounts = previousUid.isNotBlank() && previousUid != uid
            if (switchingAccounts || (it[Keys.USER_NAME].isNullOrBlank() && (displayName.isNotBlank() || email.isNotBlank()))) {
                it[Keys.USER_NAME] = displayName.ifBlank { email.substringBefore("@") }
            }
            if (switchingAccounts) {
                it[Keys.HABIT_PIN] = ""
                it[Keys.HABIT_DISCRETE] = false
                it[Keys.LAST_SYNC] = 0L
            }
            it[Keys.SYNC_STATUS] = "SYNCED"
        }
    }

    suspend fun clearSessionOnSignOut() {
        context.dataStore.edit {
            it[Keys.ACTIVE_USER_UID] = ""
            it[Keys.SKIPPED_AUTH_OFFLINE] = false
            it[Keys.GOOGLE_EMAIL] = ""
            it[Keys.GOOGLE_NAME] = ""
            it[Keys.LAST_SYNC] = 0L
            it[Keys.SYNC_STATUS] = "OFFLINE"
        }
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHabitDiscreteMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HABIT_DISCRETE] = enabled }
    }

    suspend fun setHabitPinCode(pin: String) {
        context.dataStore.edit { it[Keys.HABIT_PIN] = pin }
    }

    suspend fun updateSyncState(timestamp: Long, status: String) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC] = timestamp
            it[Keys.SYNC_STATUS] = status
        }
    }

    suspend fun setYenToEgpRate(rate: Double) {
        context.dataStore.edit { it[Keys.YEN_RATE] = rate }
    }

    suspend fun setTargetWeightKg(weight: Double) {
        context.dataStore.edit { it[Keys.TARGET_WEIGHT] = weight }
    }

    suspend fun setDefaultCurrency(currency: String) {
        context.dataStore.edit { it[Keys.DEFAULT_CURRENCY] = currency.trim().ifBlank { "EGP" } }
    }

    suspend fun setCustomHabitTypes(types: List<String>) {
        context.dataStore.edit { it[Keys.CUSTOM_HABIT_TYPES] = UserSettings.encodeJsonStringList(types) }
    }

    suspend fun setHiddenBuiltinTrackers(trackerIds: List<String>) {
        context.dataStore.edit { it[Keys.HIDDEN_BUILTIN_TRACKERS] = UserSettings.encodeJsonStringList(trackerIds) }
    }

    suspend fun setNavbarPosition(pos: NavbarPosition) {
        context.dataStore.edit { it[Keys.NAVBAR_POSITION] = pos.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setUiDensity(density: UiDensity) {
        context.dataStore.edit { it[Keys.UI_DENSITY] = density.name }
    }

    suspend fun setCornerStyle(style: CornerStyle) {
        context.dataStore.edit { it[Keys.CORNER_STYLE] = style.name }
    }

    suspend fun setStartTab(tab: StartTab) {
        context.dataStore.edit { it[Keys.START_TAB] = tab.name }
    }

    suspend fun setShowTopBarLangToggle(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TOPBAR_LANG] = show }
    }

    suspend fun setShowTopBarThemeToggle(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TOPBAR_THEME] = show }
    }

    suspend fun setShowDashboardHero(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_HERO] = show }
    }

    suspend fun setShowDashboardAiBrief(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_AI_BRIEF] = show }
    }

    suspend fun setShowDashboardQuickActions(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_QUICK] = show }
    }

    suspend fun setShowDashboardKpis(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_KPIS] = show }
    }

    suspend fun setShowDashboardCashflowChart(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_CASHFLOW] = show }
    }

    suspend fun setShowDashboardTodaysTasks(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_TASKS] = show }
    }

    suspend fun setShowDashboardTodaysStudy(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_STUDY] = show }
    }

    suspend fun setHomeLayoutPreset(preset: HomeLayoutPreset) {
        context.dataStore.edit { it[Keys.HOME_LAYOUT_PRESET] = preset.name }
    }

    suspend fun setDashboardKpiColumns(cols: Int) {
        context.dataStore.edit { it[Keys.DASH_KPI_COLUMNS] = cols.coerceIn(0, 3) }
    }

    suspend fun setDashboardGreetingTagline(tagline: String) {
        context.dataStore.edit { it[Keys.DASH_TAGLINE] = tagline.take(80) }
    }

    suspend fun resetHomeCustomizationToDefaults() {
        context.dataStore.edit {
            it[Keys.SHOW_DASH_HERO] = true
            it[Keys.SHOW_DASH_PINNED] = true
            it[Keys.SHOW_DASH_AI_BRIEF] = true
            it[Keys.SHOW_DASH_QUICK] = true
            it[Keys.SHOW_DASH_KPIS] = true
            it[Keys.SHOW_DASH_CASHFLOW] = true
            it[Keys.SHOW_DASH_TASKS] = true
            it[Keys.SHOW_DASH_STUDY] = true
            it[Keys.SHOW_DASH_GOALS] = true
            it[Keys.SHOW_DASH_DEADLINES] = true
            it[Keys.SHOW_DASH_MILESTONES] = true
            it[Keys.SHOW_DASH_RECENT_ACTIVITY] = true
            it[Keys.HOME_LAYOUT_PRESET] = HomeLayoutPreset.BALANCED.name
            it[Keys.DASH_KPI_COLUMNS] = 0
            it[Keys.DASH_TAGLINE] = ""
            it[Keys.HOME_SECTION_ORDER] = "[]"
            it[Keys.HOME_SECTION_NAMES] = "{}"
        }
    }

    suspend fun setShowDashboardGoals(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_GOALS] = show }
    }

    suspend fun setShowDashboardDeadlines(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_DEADLINES] = show }
    }

    suspend fun setShowDashboardMilestones(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_MILESTONES] = show }
    }

    suspend fun setShowDashboardRecentActivity(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_RECENT_ACTIVITY] = show }
    }

    suspend fun setAiModulePermission(module: String, allowed: Boolean) {
        context.dataStore.edit {
            when (module) {
                "TASKS" -> it[Keys.AI_ALLOW_TASKS] = allowed
                "FINANCE" -> it[Keys.AI_ALLOW_FINANCE] = allowed
                "FITNESS" -> it[Keys.AI_ALLOW_FITNESS] = allowed
                "STUDY" -> it[Keys.AI_ALLOW_STUDY] = allowed
                "HABITS" -> it[Keys.AI_ALLOW_HABITS] = allowed
                "GOALS" -> it[Keys.AI_ALLOW_GOALS] = allowed
                "TRACKERS" -> it[Keys.AI_ALLOW_TRACKERS] = allowed
            }
        }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setLastAutoBackupTimestamp(ts: Long) {
        context.dataStore.edit { it[Keys.LAST_AUTO_BACKUP] = ts }
    }

    suspend fun setCustomTrackerTemplatesJson(json: String) {
        context.dataStore.edit { it[Keys.CUSTOM_TRACKER_TEMPLATES] = json }
    }

    suspend fun setConfirmBeforeDelete(confirm: Boolean) {
        context.dataStore.edit { it[Keys.CONFIRM_BEFORE_DELETE] = confirm }
    }

    suspend fun setWeekStartDay(day: Int) {
        context.dataStore.edit { it[Keys.WEEK_START_DAY] = day.coerceIn(0, 6) }
    }

    suspend fun setDefaultRevisionMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REV_MINUTES] = minutes.coerceIn(5, 720) }
    }

    suspend fun setDefaultReportPeriod(period: String) {
        context.dataStore.edit {
            it[Keys.DEFAULT_REPORT_PERIOD] = period.takeIf { p -> p in listOf("DAY", "WEEK", "MONTH", "YEAR") } ?: "WEEK"
        }
    }

    suspend fun setDefaultReportMode(mode: String) {
        context.dataStore.edit {
            it[Keys.DEFAULT_REPORT_MODE] = mode.takeIf { m -> m in listOf("BRIEF", "DETAILED") } ?: "BRIEF"
        }
    }

    suspend fun setPinnedItemsJson(json: String) {
        context.dataStore.edit { it[Keys.PINNED_ITEMS] = json }
    }

    suspend fun setShowDashboardPinned(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DASH_PINNED] = show }
    }

    suspend fun setTodoCategories(categories: List<String>) {
        context.dataStore.edit { it[Keys.TODO_CATEGORIES] = UserSettings.encodeJsonStringList(categories) }
    }

    suspend fun setPlannerTags(tags: List<String>) {
        context.dataStore.edit { it[Keys.PLANNER_TAGS] = UserSettings.encodeJsonStringList(tags) }
    }

    suspend fun setPlannerViewTypes(views: List<String>) {
        context.dataStore.edit { it[Keys.PLANNER_VIEW_TYPES] = UserSettings.encodeJsonStringList(views) }
    }

    suspend fun setTodoSortMode(mode: TodoSortMode) {
        context.dataStore.edit { it[Keys.TODO_SORT_MODE] = mode.name }
    }

    suspend fun setTodoGroupMode(mode: TodoGroupMode) {
        context.dataStore.edit { it[Keys.TODO_GROUP_MODE] = mode.name }
    }

    suspend fun setTodoViewStyle(style: TodoViewStyle) {
        context.dataStore.edit { it[Keys.TODO_VIEW_STYLE] = style.name }
    }

    suspend fun setTodoShowCompleted(show: Boolean) {
        context.dataStore.edit { it[Keys.TODO_SHOW_COMPLETED] = show }
    }

    suspend fun setTodoCustomOrder(ids: List<String>) {
        context.dataStore.edit { it[Keys.TODO_CUSTOM_ORDER] = UserSettings.encodeJsonStringList(ids) }
    }

    suspend fun setPlannerSortMode(mode: TodoSortMode) {
        context.dataStore.edit { it[Keys.PLANNER_SORT_MODE] = mode.name }
    }

    suspend fun setPlannerViewStyle(style: PlannerViewStyle) {
        context.dataStore.edit { it[Keys.PLANNER_VIEW_STYLE] = style.name }
    }

    suspend fun setPlannerShowCompleted(show: Boolean) {
        context.dataStore.edit { it[Keys.PLANNER_SHOW_COMPLETED] = show }
    }

    suspend fun setPlannerCustomOrder(ids: List<String>) {
        context.dataStore.edit { it[Keys.PLANNER_CUSTOM_ORDER] = UserSettings.encodeJsonStringList(ids) }
    }

    suspend fun setNavTabOrder(order: List<String>) {
        context.dataStore.edit { it[Keys.NAV_TAB_ORDER] = UserSettings.encodeJsonStringList(order) }
    }

    suspend fun setNavTabNames(names: Map<String, String>) {
        context.dataStore.edit { it[Keys.NAV_TAB_NAMES] = OrganizationCodec.encodeStringMap(names) }
    }

    suspend fun setHomeSectionOrder(order: List<String>) {
        context.dataStore.edit { it[Keys.HOME_SECTION_ORDER] = UserSettings.encodeJsonStringList(order) }
    }

    suspend fun setHomeSectionNames(names: Map<String, String>) {
        context.dataStore.edit { it[Keys.HOME_SECTION_NAMES] = OrganizationCodec.encodeStringMap(names) }
    }

    suspend fun setBuiltinTrackersOrder(order: List<String>) {
        context.dataStore.edit { it[Keys.BUILTIN_TRACKERS_ORDER] = UserSettings.encodeJsonStringList(order) }
    }

    suspend fun setBuiltinTrackersNames(names: Map<String, String>) {
        context.dataStore.edit { it[Keys.BUILTIN_TRACKERS_NAMES] = OrganizationCodec.encodeStringMap(names) }
    }

    suspend fun setReportCustomTitles(titles: Map<String, String>) {
        context.dataStore.edit { it[Keys.REPORT_CUSTOM_TITLES] = OrganizationCodec.encodeStringMap(titles) }
    }

    suspend fun setSavedAiPromptsJson(json: String) {
        context.dataStore.edit { it[Keys.SAVED_AI_PROMPTS] = json }
    }

    suspend fun resetProductivityCustomization() {
        context.dataStore.edit {
            it[Keys.TODO_CATEGORIES] = ""
            it[Keys.PLANNER_TAGS] = ""
            it[Keys.PLANNER_VIEW_TYPES] = ""
            it[Keys.TODO_SORT_MODE] = TodoSortMode.CUSTOM.name
            it[Keys.TODO_GROUP_MODE] = TodoGroupMode.NONE.name
            it[Keys.TODO_VIEW_STYLE] = TodoViewStyle.CARDS.name
            it[Keys.TODO_SHOW_COMPLETED] = true
            it[Keys.PLANNER_SORT_MODE] = TodoSortMode.DUE_DATE.name
            it[Keys.PLANNER_VIEW_STYLE] = PlannerViewStyle.CARDS.name
            it[Keys.PLANNER_SHOW_COMPLETED] = true
        }
    }

    suspend fun resetOrganizationCustomization() {
        context.dataStore.edit {
            it[Keys.NAV_TAB_ORDER] = "[]"
            it[Keys.NAV_TAB_NAMES] = "{}"
            it[Keys.HOME_SECTION_ORDER] = "[]"
            it[Keys.HOME_SECTION_NAMES] = "{}"
            it[Keys.BUILTIN_TRACKERS_ORDER] = "[]"
            it[Keys.BUILTIN_TRACKERS_NAMES] = "{}"
        }
    }

    suspend fun applyImportedPreferences(jsonObj: org.json.JSONObject) {
        context.dataStore.edit { prefs ->
            fun optSet(key: androidx.datastore.preferences.core.Preferences.Key<String>, field: String) {
                if (jsonObj.has(field)) prefs[key] = jsonObj.optString(field, "")
            }
            optSet(Keys.PINNED_ITEMS, "pinnedItemsJson")
            optSet(Keys.TODO_CATEGORIES, "todoCategoriesJson")
            optSet(Keys.PLANNER_TAGS, "plannerTagsJson")
            optSet(Keys.PLANNER_VIEW_TYPES, "plannerViewTypesJson")
            optSet(Keys.TODO_SORT_MODE, "todoSortMode")
            optSet(Keys.TODO_GROUP_MODE, "todoGroupMode")
            optSet(Keys.TODO_VIEW_STYLE, "todoViewStyle")
            if (jsonObj.has("todoShowCompleted")) prefs[Keys.TODO_SHOW_COMPLETED] = jsonObj.optBoolean("todoShowCompleted", true)
            optSet(Keys.TODO_CUSTOM_ORDER, "todoCustomOrderJson")
            optSet(Keys.PLANNER_SORT_MODE, "plannerSortMode")
            optSet(Keys.PLANNER_VIEW_STYLE, "plannerViewStyle")
            if (jsonObj.has("plannerShowCompleted")) prefs[Keys.PLANNER_SHOW_COMPLETED] = jsonObj.optBoolean("plannerShowCompleted", true)
            optSet(Keys.PLANNER_CUSTOM_ORDER, "plannerCustomOrderJson")
            optSet(Keys.NAV_TAB_ORDER, "navTabOrderJson")
            optSet(Keys.NAV_TAB_NAMES, "navTabNamesJson")
            optSet(Keys.HOME_SECTION_ORDER, "homeSectionOrderJson")
            optSet(Keys.HOME_SECTION_NAMES, "homeSectionNamesJson")
            optSet(Keys.BUILTIN_TRACKERS_ORDER, "builtinTrackersOrderJson")
            optSet(Keys.BUILTIN_TRACKERS_NAMES, "builtinTrackersNamesJson")
            optSet(Keys.REPORT_CUSTOM_TITLES, "reportCustomTitlesJson")
            optSet(Keys.SAVED_AI_PROMPTS, "savedAiPromptsJson")
            optSet(Keys.CUSTOM_TRACKER_TEMPLATES, "customTrackerTemplatesJson")
            if (jsonObj.has("showDashboardPinned")) prefs[Keys.SHOW_DASH_PINNED] = jsonObj.optBoolean("showDashboardPinned", true)
            if (jsonObj.has("showDashboardGoals")) prefs[Keys.SHOW_DASH_GOALS] = jsonObj.optBoolean("showDashboardGoals", true)
            if (jsonObj.has("showDashboardDeadlines")) prefs[Keys.SHOW_DASH_DEADLINES] = jsonObj.optBoolean("showDashboardDeadlines", true)
            if (jsonObj.has("showDashboardMilestones")) prefs[Keys.SHOW_DASH_MILESTONES] = jsonObj.optBoolean("showDashboardMilestones", true)
            if (jsonObj.has("showDashboardRecentActivity")) prefs[Keys.SHOW_DASH_RECENT_ACTIVITY] = jsonObj.optBoolean("showDashboardRecentActivity", true)
        }
    }

    suspend fun resetCustomizationToDefaults() {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = AppThemeMode.SYSTEM.name
            it[Keys.NAVBAR_POSITION] = NavbarPosition.AUTO.name
            it[Keys.ACCENT_PALETTE] = AccentPalette.NAVY_ORANGE.name
            it[Keys.UI_DENSITY] = UiDensity.STANDARD.name
            it[Keys.CORNER_STYLE] = CornerStyle.ROUNDED.name
            it[Keys.START_TAB] = StartTab.HOME.name
            it[Keys.SHOW_TOPBAR_LANG] = true
            it[Keys.SHOW_TOPBAR_THEME] = true
            it[Keys.SHOW_DASH_HERO] = true
            it[Keys.SHOW_DASH_PINNED] = true
            it[Keys.SHOW_DASH_AI_BRIEF] = true
            it[Keys.SHOW_DASH_QUICK] = true
            it[Keys.SHOW_DASH_KPIS] = true
            it[Keys.SHOW_DASH_CASHFLOW] = true
            it[Keys.SHOW_DASH_TASKS] = true
            it[Keys.SHOW_DASH_STUDY] = true
            it[Keys.SHOW_DASH_GOALS] = true
            it[Keys.SHOW_DASH_DEADLINES] = true
            it[Keys.SHOW_DASH_MILESTONES] = true
            it[Keys.SHOW_DASH_RECENT_ACTIVITY] = true
            it[Keys.HOME_LAYOUT_PRESET] = HomeLayoutPreset.BALANCED.name
            it[Keys.DASH_KPI_COLUMNS] = 0
            it[Keys.DASH_TAGLINE] = ""
            it[Keys.NAV_TAB_ORDER] = "[]"
            it[Keys.NAV_TAB_NAMES] = "{}"
            it[Keys.HOME_SECTION_ORDER] = "[]"
            it[Keys.HOME_SECTION_NAMES] = "{}"
            it[Keys.BUILTIN_TRACKERS_ORDER] = "[]"
            it[Keys.BUILTIN_TRACKERS_NAMES] = "{}"
        }
    }
}
