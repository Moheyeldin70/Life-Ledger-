package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiBriefUiState
import com.example.data.model.PinnedItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.prefs.HomeLayoutPreset
import com.example.domain.AnalyticsRangeFilter
import com.example.domain.InsightSeverity
import com.example.domain.LifeScoreBreakdown
import com.example.domain.RangePreset
import com.example.domain.SmartInsight
import com.example.domain.TimelineEvent
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.AnimatedProgressCapsule
import com.example.ui.components.DatePickerField
import com.example.ui.components.EnhancedBarComparisonChart
import com.example.ui.components.InputSanitizers
import com.example.ui.components.KpiTile
import com.example.ui.components.LifeScoreRing
import com.example.ui.components.MoveUpDownButtons
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.RenameItemDialog
import com.example.ui.components.SectionCard
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DashboardCommandMode(val key: String) {
    OVERVIEW("overview"),
    TODAY("today"),
    INSIGHTS("insights"),
    ACTIVITY("activity")
}

private enum class HomeSectionKey(val prefKey: String) {
    HERO("HERO"),
    PINNED("PINNED"),
    AI_BRIEF("AI_BRIEF"),
    QUICK_ACTIONS("QUICK_ACTIONS"),
    KPIS("KPIS"),
    CASHFLOW("CASHFLOW_CHART"),
    GOALS("GOALS"),
    DEADLINES("DEADLINES"),
    MILESTONES("MILESTONES"),
    TODAYS_TASKS("TASKS"),
    TODAYS_STUDY("STUDY"),
    RECENT_ACTIVITY("RECENT_ACTIVITY");

    companion object {
        fun fromPrefKey(key: String): HomeSectionKey? = entries.firstOrNull { it.prefKey == key }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: LifeLedgerUiState,
    aiBriefState: AiBriefUiState,
    isWideScreen: Boolean,
    onAutoLoadAiBrief: () -> Unit,
    onRefreshAiBrief: () -> Unit,
    onOpenAiTab: () -> Unit,
    onQuickAddTask: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickLogFitness: () -> Unit,
    onQuickCheckInHabit: () -> Unit,
    onNavigateReports: () -> Unit,
    onOpenTracker: (String) -> Unit,
    onOpenPinnedItem: (PinnedItem) -> Unit,
    onTogglePin: (PinnedItem) -> Unit,
    onMovePinnedItem: (String, Int) -> Unit,
    onRenamePinnedItem: (String, String) -> Unit,
    onToggleTodo: (TodoItem) -> Unit,
    onTogglePlannerBlock: (PlannerBlock) -> Unit = {},
    onToggleRevision: (RevisionBlock) -> Unit,
    onOpenTimelineTarget: (TimelineEvent) -> Unit = {},
    onUpdateRangeFilter: (AnalyticsRangeFilter) -> Unit = {},
    onUpdateShowHero: (Boolean) -> Unit,
    onUpdateShowPinned: (Boolean) -> Unit,
    onUpdateShowAiBrief: (Boolean) -> Unit,
    onUpdateShowQuickActions: (Boolean) -> Unit,
    onUpdateShowKpis: (Boolean) -> Unit,
    onUpdateShowCashflow: (Boolean) -> Unit,
    onUpdateShowGoals: (Boolean) -> Unit = {},
    onUpdateShowDeadlines: (Boolean) -> Unit = {},
    onUpdateShowMilestones: (Boolean) -> Unit = {},
    onUpdateShowTodaysTasks: (Boolean) -> Unit,
    onUpdateShowTodaysStudy: (Boolean) -> Unit,
    onUpdateShowRecentActivity: (Boolean) -> Unit = {},
    onUpdateHomeLayoutPreset: (HomeLayoutPreset) -> Unit,
    onMoveHomeSection: (String, Int) -> Unit,
    onRenameHomeSection: (String, String) -> Unit,
    onUpdateKpiColumns: (Int) -> Unit,
    onUpdateHomeTagline: (String) -> Unit,
    onResetHomeCustomization: () -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var commandMode by rememberSaveable { mutableStateOf(DashboardCommandMode.OVERVIEW) }
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var showLifeScoreDialog by remember { mutableStateOf(false) }
    var renamingPinned by remember { mutableStateOf<PinnedItem?>(null) }

    LaunchedEffect(state.settings.showDashboardAiBrief) {
        if (state.settings.showDashboardAiBrief) {
            onAutoLoadAiBrief()
        }
    }

    val intel = state.intelligenceSnapshot
    val totalIncome = intel.totalIncome
    val totalExpense = intel.totalExpense
    val netBalance = intel.netCashflow

    val openTodos = state.todos.filter { !it.isCompleted }
    val todaysTodos = state.todos.filter { it.dueDate.isBlank() || it.dueDate == today }.take(4)
    val todaysRevision = state.revisionBlocks.filter { it.date == today }.ifEmpty { state.revisionBlocks.filter { !it.isCompleted }.take(3) }
    val todaysTutoring = state.tutoringSessions.take(3)

    val latestFit = state.fitnessRecords.firstOrNull()
    val japanTotalYen = state.japanExpenses.sumOf { it.totalYen }
    val japanTotalEgp = state.japanExpenses.sumOf { it.totalEgp }
    val revDone = state.revisionBlocks.count { it.isCompleted }
    val revTotal = state.revisionBlocks.size.coerceAtLeast(1)
    val mediaDone = state.mediaItems.count { it.status == "COMPLETED" }

    val sectionNames = state.settings.homeSectionNames()
    val hasCustomOrder = state.settings.homeSectionOrderJson.let { it.isNotBlank() && it != "[]" }
    val orderedSections = remember(state.settings.homeLayoutPreset, state.settings.homeSectionOrderJson) {
        if (hasCustomOrder) {
            state.settings.orderedHomeSections().mapNotNull { HomeSectionKey.fromPrefKey(it) }
        } else {
            when (state.settings.homeLayoutPreset) {
                HomeLayoutPreset.BALANCED -> listOf(
                    HomeSectionKey.HERO,
                    HomeSectionKey.PINNED,
                    HomeSectionKey.AI_BRIEF,
                    HomeSectionKey.QUICK_ACTIONS,
                    HomeSectionKey.KPIS,
                    HomeSectionKey.CASHFLOW,
                    HomeSectionKey.GOALS,
                    HomeSectionKey.DEADLINES,
                    HomeSectionKey.MILESTONES,
                    HomeSectionKey.TODAYS_TASKS,
                    HomeSectionKey.TODAYS_STUDY,
                    HomeSectionKey.RECENT_ACTIVITY
                )
                HomeLayoutPreset.FOCUS_FIRST -> listOf(
                    HomeSectionKey.HERO,
                    HomeSectionKey.PINNED,
                    HomeSectionKey.DEADLINES,
                    HomeSectionKey.TODAYS_TASKS,
                    HomeSectionKey.GOALS,
                    HomeSectionKey.TODAYS_STUDY,
                    HomeSectionKey.AI_BRIEF,
                    HomeSectionKey.QUICK_ACTIONS,
                    HomeSectionKey.KPIS,
                    HomeSectionKey.MILESTONES,
                    HomeSectionKey.CASHFLOW,
                    HomeSectionKey.RECENT_ACTIVITY
                )
                HomeLayoutPreset.FINANCE_FIRST -> listOf(
                    HomeSectionKey.HERO,
                    HomeSectionKey.PINNED,
                    HomeSectionKey.CASHFLOW,
                    HomeSectionKey.KPIS,
                    HomeSectionKey.GOALS,
                    HomeSectionKey.AI_BRIEF,
                    HomeSectionKey.QUICK_ACTIONS,
                    HomeSectionKey.DEADLINES,
                    HomeSectionKey.TODAYS_TASKS,
                    HomeSectionKey.TODAYS_STUDY,
                    HomeSectionKey.MILESTONES,
                    HomeSectionKey.RECENT_ACTIVITY
                )
                HomeLayoutPreset.COMPACT -> listOf(
                    HomeSectionKey.PINNED,
                    HomeSectionKey.AI_BRIEF,
                    HomeSectionKey.QUICK_ACTIONS,
                    HomeSectionKey.KPIS,
                    HomeSectionKey.GOALS,
                    HomeSectionKey.DEADLINES,
                    HomeSectionKey.TODAYS_TASKS,
                    HomeSectionKey.TODAYS_STUDY,
                    HomeSectionKey.CASHFLOW,
                    HomeSectionKey.MILESTONES,
                    HomeSectionKey.RECENT_ACTIVITY,
                    HomeSectionKey.HERO
                )
            }
        }
    }
    val pinnedItems = state.settings.pinnedItems()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Home Customization Header Bar + Command Modes + Date Range Filter
        item(key = "home_toolbar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.settings.dashboardGreetingTagline.ifBlank { strings.todaysFocus },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    AssistChip(
                        onClick = { showCustomizeSheet = true },
                        label = { Text(strings.customizeHomeButton) },
                        leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("customize_home_button")
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        DashboardCommandMode.OVERVIEW to strings.os.modeOverview,
                        DashboardCommandMode.TODAY to strings.os.modeToday,
                        DashboardCommandMode.INSIGHTS to strings.os.modeInsights,
                        DashboardCommandMode.ACTIVITY to strings.os.modeActivity
                    ).forEach { (m, label) ->
                        FilterChip(
                            selected = commandMode == m,
                            onClick = { commandMode = m },
                            label = { Text(label) },
                            modifier = Modifier.testTag("dashboard_mode_${m.key}")
                        )
                    }
                }

                if (commandMode == DashboardCommandMode.OVERVIEW || commandMode == DashboardCommandMode.INSIGHTS) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            RangePreset.SEVEN_DAYS to strings.os.range7Days,
                            RangePreset.THIRTY_DAYS to strings.os.range30Days,
                            RangePreset.NINETY_DAYS to strings.os.range90Days,
                            RangePreset.ALL_TIME to strings.os.rangeAllTime
                        ).forEach { (preset, label) ->
                            FilterChip(
                                selected = state.rangeFilter.preset == preset,
                                onClick = { onUpdateRangeFilter(AnalyticsRangeFilter(preset = preset)) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("dashboard_range_${preset.name.lowercase()}")
                            )
                        }
                        FilterChip(
                            selected = state.rangeFilter.preset == RangePreset.CUSTOM,
                            onClick = { showCustomRangeDialog = true },
                            label = {
                                val labelText = if (state.rangeFilter.preset == RangePreset.CUSTOM && state.rangeFilter.customStartIso.isNotBlank()) {
                                    "${state.rangeFilter.customStartIso}..${state.rangeFilter.customEndIso}"
                                } else strings.os.rangeCustom
                                Text(labelText)
                            },
                            modifier = Modifier.testTag("dashboard_range_custom")
                        )
                    }
                }
            }
        }

        when (commandMode) {
            DashboardCommandMode.TODAY -> {
                item(key = "dashboard_today_view") {
                    TodayCommandSection(
                        state = state,
                        todayIso = today,
                        onToggleTodo = onToggleTodo,
                        onTogglePlannerBlock = onTogglePlannerBlock,
                        onToggleRevision = onToggleRevision,
                        onQuickCheckInHabit = onQuickCheckInHabit,
                        onOpenGoals = { onOpenTracker("goals") }
                    )
                }
            }
            DashboardCommandMode.INSIGHTS -> {
                item(key = "dashboard_insights_view") {
                    InsightsIntelligenceSection(
                        state = state,
                        onOpenGoals = { onOpenTracker("goals") }
                    )
                }
            }
            DashboardCommandMode.ACTIVITY -> {
                item(key = "dashboard_activity_view") {
                    ActivityTimelineSection(
                        timeline = state.universalTimeline,
                        onOpenEvent = onOpenTimelineTarget
                    )
                }
            }
            DashboardCommandMode.OVERVIEW -> {
                orderedSections.forEach { section ->
                    when (section) {
                        HomeSectionKey.HERO -> if (state.settings.showDashboardHero) {
                            item(key = "home_hero") {
                                val isCompact = state.settings.homeLayoutPreset == HomeLayoutPreset.COMPACT
                                val heroHeight = if (isCompact) 148.dp else 188.dp
                                val todayScopedTodos = state.todos.filter { it.dueDate.isBlank() || it.dueDate == today }
                                val dailyTotal = todayScopedTodos.size
                                val dailyDone = todayScopedTodos.count { it.isCompleted }
                                val dailyRatio = if (dailyTotal > 0) (dailyDone.toFloat() / dailyTotal.toFloat()).coerceIn(0f, 1f) else 0f
                                val breakdown = intel.lifeScoreBreakdown

                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth().height(heroHeight)) {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_dashboard_hero),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            Color(0xEB080E1A),
                                                            Color(0xD0131F36),
                                                            Color(0x88080E1A)
                                                        )
                                                    )
                                                )
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(20.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Color.White.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "${strings.offlineFirstBadge} • $today",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = WarmAmberSecondary
                                                ) {
                                                    Text(
                                                        text = "${state.currentStreak}d",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = Color(0xFF080E1A),
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = strings.welcomeBack,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = Color.White.copy(alpha = 0.82f)
                                                    )
                                                    Text(
                                                        text = state.settings.userName.ifBlank {
                                                            state.settings.googleAccountName.ifBlank {
                                                                state.settings.googleAccountEmail.substringBefore("@").ifBlank { strings.appTitle }
                                                            }
                                                        },
                                                        style = MaterialTheme.typography.headlineMedium,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (dailyTotal > 0) {
                                                        Spacer(Modifier.height(2.dp))
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = strings.os.dailyProgressTitle,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color.White.copy(alpha = 0.78f)
                                                            )
                                                            Text(
                                                                text = "$dailyDone/$dailyTotal",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color(0xFFFDBA74)
                                                            )
                                                        }
                                                        AnimatedProgressCapsule(
                                                            progress = dailyRatio,
                                                            color = Color(0xFFFB923C),
                                                            trackColor = Color.White.copy(alpha = 0.2f),
                                                            height = 6.dp
                                                        )
                                                    }
                                                }

                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    LifeScoreRing(
                                                        score = breakdown.overallScore,
                                                        activePillars = breakdown.activePillarCount,
                                                        totalPillars = breakdown.totalPillars,
                                                        size = if (isCompact) 76.dp else 88.dp,
                                                        strokeWidth = if (isCompact) 7.dp else 8.dp,
                                                        modifier = Modifier.testTag("hero_life_score_ring"),
                                                        onClick = { showLifeScoreDialog = true }
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = strings.os.lifeScoreTitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White.copy(alpha = 0.85f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "home_smart_insights") {
                                SmartInsightsSection(
                                    insights = intel.smartInsights,
                                    onSelectInsight = { insight ->
                                        if (insight.trackerRoute.isNotBlank()) {
                                            onOpenTracker(insight.trackerRoute.lowercase(Locale.US))
                                        } else {
                                            when (insight.targetTab) {
                                                "TASKS" -> onOpenTracker("tasks")
                                                "REPORTS" -> onNavigateReports()
                                                "AI" -> onOpenAiTab()
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        HomeSectionKey.PINNED -> if (state.settings.showDashboardPinned) {
                            item(key = "home_pinned") {
                                SectionCard(modifier = Modifier.testTag("home_pinned_section")) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.PushPin,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = sectionNames[HomeSectionKey.PINNED.prefKey] ?: strings.pinnedItemsTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (pinnedItems.isNotEmpty()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = "${pinnedItems.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    if (pinnedItems.isEmpty()) {
                                        Text(
                                            text = strings.noPinnedItemsHint,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        pinnedItems.forEachIndexed { idx, pin ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onOpenPinnedItem(pin) }
                                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = pin.title,
                                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val meta = buildString {
                                                        append(pin.kind)
                                                        if (pin.subtitle.isNotBlank()) append(" • ${pin.subtitle}")
                                                    }
                                                    Text(
                                                        text = meta,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                MoveUpDownButtons(
                                                    canMoveUp = idx > 0,
                                                    canMoveDown = idx < pinnedItems.lastIndex,
                                                    onMoveUp = { onMovePinnedItem(pin.key, -1) },
                                                    onMoveDown = { onMovePinnedItem(pin.key, 1) }
                                                )
                                                IconButton(onClick = { renamingPinned = pin }) {
                                                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                                                }
                                                PinToggleIconButton(
                                                    isPinned = true,
                                                    onClick = { onTogglePin(pin) }
                                                )
                                            }
                                            if (idx < pinnedItems.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HomeSectionKey.AI_BRIEF -> if (state.settings.showDashboardAiBrief) {
                            item(key = "home_ai_brief") {
                                AiBriefCard(
                                    briefState = aiBriefState,
                                    onRefresh = onRefreshAiBrief,
                                    onOpenAiTab = onOpenAiTab
                                )
                            }
                        }

                        HomeSectionKey.QUICK_ACTIONS -> if (state.settings.showDashboardQuickActions) {
                            item(key = "home_quick_actions") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = sectionNames[HomeSectionKey.QUICK_ACTIONS.prefKey] ?: strings.quickActions,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AssistChip(
                                            onClick = onQuickAddTask,
                                            label = { Text(strings.addTask) },
                                            leadingIcon = { Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.testTag("quick_add_task_chip")
                                        )
                                        AssistChip(
                                            onClick = onQuickAddExpense,
                                            label = { Text(strings.addExpense) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.testTag("quick_add_expense_chip")
                                        )
                                        AssistChip(
                                            onClick = { onOpenTracker("goals") },
                                            label = { Text(strings.os.goalsTitle) },
                                            leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.testTag("quick_goals_chip")
                                        )
                                        AssistChip(
                                            onClick = onQuickLogFitness,
                                            label = { Text(strings.logMetric) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.testTag("quick_log_fitness_chip")
                                        )
                                        AssistChip(
                                            onClick = onQuickCheckInHabit,
                                            label = { Text(strings.checkInHabit) },
                                            leadingIcon = { Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.testTag("quick_checkin_habit_chip")
                                        )
                                        AssistChip(
                                            onClick = onNavigateReports,
                                            label = { Text(strings.exportPdf) },
                                            leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            modifier = Modifier.testTag("quick_export_pdf_chip")
                                        )
                                    }
                                }
                            }
                        }

                        HomeSectionKey.KPIS -> if (state.settings.showDashboardKpis) {
                            item(key = "home_kpis") {
                                val cur = state.settings.defaultCurrency.ifBlank { "EGP" }
                                val kpis = listOf(
                                    Triple(strings.netBalance, "${String.format(Locale.US, "%.0f", netBalance)} $cur", "${strings.incomeLabel}: ${String.format(Locale.US, "%.0f", totalIncome)}"),
                                    Triple(strings.pendingTasks, "${openTodos.size}", "${state.todos.count { it.isCompleted }} / ${state.todos.size}"),
                                    Triple(strings.os.activeGoalsLabel, "${intel.activeGoalsCount}", "${intel.averageGoalProgressPct.toInt()}%"),
                                    Triple(strings.currentWeight, latestFit?.let { String.format(Locale.US, "%.1f kg", it.weightKg) } ?: "—", latestFit?.let { "BMI ${String.format(Locale.US, "%.1f", it.bmi)}" } ?: "—"),
                                    Triple(strings.habitStreak, "${state.currentStreak}d", "${strings.bestStreakLabel}: ${state.bestStreak}d"),
                                    Triple(strings.japanTotal, String.format(Locale.US, "%.0f", japanTotalYen), "${String.format(Locale.US, "%.0f", japanTotalEgp)} $cur"),
                                    Triple(strings.revisionProgress, "$revDone / ${state.revisionBlocks.size}", "${(revDone * 100 / revTotal)}%"),
                                    Triple(strings.mediaCompleted, "$mediaDone", "${state.mediaItems.size}")
                                )
                                val icons = listOf(
                                    Icons.Filled.Savings,
                                    Icons.Filled.AddTask,
                                    Icons.Filled.Flag,
                                    Icons.AutoMirrored.Filled.DirectionsRun,
                                    Icons.Filled.LocalFireDepartment,
                                    Icons.Filled.FlightTakeoff,
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    Icons.Filled.Movie
                                )
                                val colors = listOf(
                                    EmeraldSuccess,
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary,
                                    CoralAccent,
                                    WarmAmberSecondary,
                                    Color(0xFF2563EB),
                                    Color(0xFF7C3AED),
                                    Color(0xFF0D9488)
                                )
                                val routes = listOf("budget", "tasks", "goals", "fitness", "habit", "japan", "revision", "media")

                                val cols = when (state.settings.dashboardKpiColumns) {
                                    1, 2, 3 -> state.settings.dashboardKpiColumns
                                    else -> if (isWideScreen) 3 else 2
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    kpis.chunked(cols).forEachIndexed { rowIdx, chunk ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            chunk.forEachIndexed { colIdx, (title, value, sub) ->
                                                val idx = rowIdx * cols + colIdx
                                                KpiTile(
                                                    title = title,
                                                    value = value,
                                                    subtitle = sub,
                                                    icon = icons[idx],
                                                    accentColor = colors[idx],
                                                    modifier = Modifier.weight(1f),
                                                    onClick = { onOpenTracker(routes[idx]) }
                                                )
                                            }
                                            if (chunk.size < cols) {
                                                repeat(cols - chunk.size) { Spacer(Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HomeSectionKey.CASHFLOW -> if (state.settings.showDashboardCashflowChart) {
                            item(key = "home_cashflow") {
                                SectionCard {
                                    val cur = state.settings.defaultCurrency.ifBlank { "EGP" }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = sectionNames[HomeSectionKey.CASHFLOW.prefKey] ?: strings.cashflowLedgerTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            intel.savingsRatePct?.let { sr ->
                                                val srColor = if (sr >= 0) EmeraldSuccess else CrimsonError
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = srColor.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "${strings.os.savingsRateLabel}: ${String.format(Locale.US, "%.0f%%", sr)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = srColor,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${String.format(Locale.US, "%,.0f", netBalance)} $cur",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (netBalance >= 0) EmeraldSuccess else CrimsonError,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    EnhancedBarComparisonChart(
                                        incomeTotal = totalIncome,
                                        expenseTotal = totalExpense,
                                        incomeLabel = strings.incomeLabel,
                                        expenseLabel = strings.expenseLabel,
                                        currency = cur
                                    )
                                }
                            }
                        }

                        HomeSectionKey.GOALS -> if (state.settings.showDashboardGoals) {
                            item(key = "home_goals") {
                                SectionCard(modifier = Modifier.testTag("home_goals_section")) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { onOpenTracker("goals") },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            Text(sectionNames[HomeSectionKey.GOALS.prefKey] ?: strings.os.goalsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                        Text("${intel.completedGoalsCount}/${state.goals.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    val activeGoals = state.goals.filter { !it.isCompleted }.take(3)
                                    if (activeGoals.isEmpty()) {
                                        Text(strings.os.noGoalsHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        activeGoals.forEach { goal ->
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(goal.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                Text("${(goal.progressRatio * 100f).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            AnimatedProgressCapsule(
                                                progress = goal.progressRatio,
                                                color = MaterialTheme.colorScheme.primary,
                                                height = 7.dp
                                            )
                                            Spacer(Modifier.height(8.dp))
                                        }
                                    }
                                }
                            }
                        }

                        HomeSectionKey.DEADLINES -> if (state.settings.showDashboardDeadlines) {
                            item(key = "home_deadlines") {
                                SectionCard(modifier = Modifier.testTag("home_deadlines_section")) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = WarmAmberSecondary, modifier = Modifier.size(18.dp))
                                        Text(sectionNames[HomeSectionKey.DEADLINES.prefKey] ?: strings.os.upcomingDeadlinesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    if (intel.upcomingDeadlines.isEmpty()) {
                                        Text(strings.os.noUpcomingDeadlinesHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        intel.upcomingDeadlines.take(5).forEach { dl ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("${dl.kind}: ${dl.title}", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                Text(
                                                    dl.date,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (dl.isOverdue) CrimsonError else WarmAmberSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HomeSectionKey.MILESTONES -> if (state.settings.showDashboardMilestones && intel.personalMilestones.isNotEmpty()) {
                            item(key = "home_milestones") {
                                SectionCard(modifier = Modifier.testTag("home_milestones_section")) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                        Text(sectionNames[HomeSectionKey.MILESTONES.prefKey] ?: strings.os.personalMilestonesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    intel.personalMilestones.take(4).forEach { ms ->
                                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ms.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text(ms.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (ms.date.isNotBlank()) {
                                                Text(ms.date, style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HomeSectionKey.TODAYS_TASKS -> if (state.settings.showDashboardTodaysTasks) {
                            item(key = "home_tasks") {
                                SectionCard {
                                    Text(sectionNames[HomeSectionKey.TODAYS_TASKS.prefKey] ?: strings.todaysTasks, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(8.dp))
                                    if (todaysTodos.isEmpty()) {
                                        Text(strings.emptyStateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        todaysTodos.forEach { todo ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IconButton(onClick = { onToggleTodo(todo) }) {
                                                    Icon(
                                                        imageVector = if (todo.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                        contentDescription = todo.title,
                                                        tint = if (todo.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(todo.title, style = MaterialTheme.typography.bodyLarge)
                                                    Text("${todo.category} • ${todo.priority}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HomeSectionKey.TODAYS_STUDY -> if (state.settings.showDashboardTodaysStudy) {
                            item(key = "home_study") {
                                SectionCard {
                                    Text(sectionNames[HomeSectionKey.TODAYS_STUDY.prefKey] ?: strings.todaysRevision, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { (revDone.toFloat() / revTotal.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    todaysRevision.forEach { rev ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(onClick = { onToggleRevision(rev) }) {
                                                Icon(
                                                    imageVector = if (rev.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                    contentDescription = rev.topic,
                                                    tint = if (rev.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${rev.subject}: ${rev.topic}", style = MaterialTheme.typography.bodyMedium)
                                                Text("${rev.date} • ${rev.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))
                                    Text(strings.todaysTutoring, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(6.dp))
                                    todaysTutoring.forEach { session ->
                                        val dayName = strings.dayNamesShort.getOrElse(session.dayOfWeek) { "" }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (session.isFreeBlock) "$dayName • ${strings.freeTimeSlot}" else "$dayName • ${session.studentName} (${session.subject})",
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${session.startTime}-${session.endTime}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HomeSectionKey.RECENT_ACTIVITY -> if (state.settings.showDashboardRecentActivity && state.universalTimeline.isNotEmpty()) {
                            item(key = "home_recent_activity") {
                                SectionCard(modifier = Modifier.testTag("home_recent_activity_section")) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            Text(sectionNames[HomeSectionKey.RECENT_ACTIVITY.prefKey] ?: strings.os.recentActivityTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(onClick = { commandMode = DashboardCommandMode.ACTIVITY }) {
                                            Text(strings.os.modeActivity)
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    state.universalTimeline.take(5).forEach { ev ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenTimelineTarget(ev) }
                                                .padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ev.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${ev.moduleKey} • ${ev.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            if (ev.badge.isNotBlank()) {
                                                Text(ev.badge, style = MaterialTheme.typography.labelSmall, color = Color(ev.accentHex))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomRangeDialog) {
        var fromDate by remember(state.rangeFilter.customStartIso) {
            mutableStateOf(state.rangeFilter.customStartIso.ifBlank { intel.startDateIso })
        }
        var toDate by remember(state.rangeFilter.customEndIso) {
            mutableStateOf(state.rangeFilter.customEndIso.ifBlank { today })
        }
        AlertDialog(
            onDismissRequest = { showCustomRangeDialog = false },
            title = { Text(strings.os.rangeCustom) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DatePickerField(value = fromDate, onValueChange = { fromDate = it }, label = "From", modifier = Modifier.fillMaxWidth())
                    DatePickerField(value = toDate, onValueChange = { toDate = it }, label = "To", modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = InputSanitizers.isValidIsoDate(fromDate) && InputSanitizers.isValidIsoDate(toDate),
                    onClick = {
                        onUpdateRangeFilter(AnalyticsRangeFilter(RangePreset.CUSTOM, fromDate, toDate))
                        showCustomRangeDialog = false
                    }
                ) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRangeDialog = false }) { Text(strings.cancelButton) }
            }
        )
    }

    if (showCustomizeSheet) {
        ModalBottomSheet(onDismissRequest = { showCustomizeSheet = false }) {
            CustomizeHomeSheetContent(
                state = state,
                onUpdateShowHero = onUpdateShowHero,
                onUpdateShowPinned = onUpdateShowPinned,
                onUpdateShowAiBrief = onUpdateShowAiBrief,
                onUpdateShowQuickActions = onUpdateShowQuickActions,
                onUpdateShowKpis = onUpdateShowKpis,
                onUpdateShowCashflow = onUpdateShowCashflow,
                onUpdateShowGoals = onUpdateShowGoals,
                onUpdateShowDeadlines = onUpdateShowDeadlines,
                onUpdateShowMilestones = onUpdateShowMilestones,
                onUpdateShowTodaysTasks = onUpdateShowTodaysTasks,
                onUpdateShowTodaysStudy = onUpdateShowTodaysStudy,
                onUpdateShowRecentActivity = onUpdateShowRecentActivity,
                onUpdateHomeLayoutPreset = onUpdateHomeLayoutPreset,
                onMoveHomeSection = onMoveHomeSection,
                onRenameHomeSection = onRenameHomeSection,
                onUpdateKpiColumns = onUpdateKpiColumns,
                onUpdateHomeTagline = onUpdateHomeTagline,
                onResetHomeCustomization = onResetHomeCustomization,
                onDismiss = { showCustomizeSheet = false }
            )
        }
    }

    if (showLifeScoreDialog) {
        LifeScoreBreakdownDialog(
            breakdown = intel.lifeScoreBreakdown,
            onDismiss = { showLifeScoreDialog = false }
        )
    }

    renamingPinned?.let { target ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = target.title,
            onDismiss = { renamingPinned = null },
            onConfirm = { newTitle ->
                onRenamePinnedItem(target.key, newTitle)
                renamingPinned = null
            }
        )
    }
}

@Composable
private fun SmartInsightsSection(
    insights: List<SmartInsight>,
    onSelectInsight: (SmartInsight) -> Unit
) {
    val strings = LocalAppStrings.current
    SectionCard(modifier = Modifier.testTag("home_smart_insights_section")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.os.smartInsightsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (insights.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = strings.os.insightDataBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (insights.isEmpty()) {
            Text(
                text = strings.os.insightEmptyHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                insights.take(4).forEach { insight ->
                    val tint = when (insight.severity) {
                        InsightSeverity.POSITIVE -> EmeraldSuccess
                        InsightSeverity.WARNING -> WarmAmberSecondary
                        InsightSeverity.INFO -> MaterialTheme.colorScheme.primary
                    }
                    val icon = when (insight.severity) {
                        InsightSeverity.POSITIVE -> Icons.Filled.TrendingUp
                        InsightSeverity.WARNING -> Icons.Filled.Info
                        InsightSeverity.INFO -> Icons.Filled.Insights
                    }
                    Surface(
                        onClick = { onSelectInsight(insight) },
                        shape = MaterialTheme.shapes.small,
                        color = tint.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth().testTag("insight_card_${insight.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = insight.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = insight.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = tint.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (insight.sourceTag == "AI") strings.os.insightAiBadge else strings.os.insightDataBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tint,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeScoreBreakdownDialog(
    breakdown: LifeScoreBreakdown,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(strings.os.lifeScoreTitle, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${breakdown.activePillarCount}/${breakdown.totalPillars} ${strings.os.lifeScoreActivePillars}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LifeScoreRing(
                        score = breakdown.overallScore,
                        activePillars = breakdown.activePillarCount,
                        totalPillars = breakdown.totalPillars,
                        size = 76.dp,
                        strokeWidth = 7.dp,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (breakdown.overallScore == null) strings.os.lifeScoreNoData else strings.os.lifeScoreExplainer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                breakdown.pillars.forEach { pillar ->
                    val label = when (pillar.key) {
                        "TASKS" -> strings.os.lifeScorePillarTasks
                        "GOALS" -> strings.os.lifeScorePillarGoals
                        "HABITS" -> strings.os.lifeScorePillarHabits
                        "STUDY" -> strings.os.lifeScorePillarStudy
                        "FINANCE" -> strings.os.lifeScorePillarFinance
                        else -> pillar.key
                    }
                    val pScore = pillar.score
                    val barColor = when {
                        pScore == null -> MaterialTheme.colorScheme.outlineVariant
                        pScore >= 75 -> EmeraldSuccess
                        pScore >= 45 -> WarmAmberSecondary
                        else -> CrimsonError
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$label (${pillar.weight}%)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = pScore?.let { "$it / 100" } ?: strings.os.lifeScoreUnlogged,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pScore != null) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedProgressCapsule(
                            progress = ((pScore ?: 0) / 100f).coerceIn(0f, 1f),
                            color = barColor,
                            height = 6.dp
                        )
                        if (pillar.detailText.isNotBlank()) {
                            Text(
                                text = pillar.detailText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.os.lifeScoreDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.saveButton) }
        }
    )
}

@Composable
private fun AiBriefCard(
    briefState: AiBriefUiState,
    onRefresh: () -> Unit,
    onOpenAiTab: () -> Unit
) {
    val strings = LocalAppStrings.current
    SectionCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        modifier = Modifier.testTag("home_ai_brief_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(7.dp).size(18.dp)
                    )
                }
                Column {
                    Text(strings.aiBriefTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(strings.aiBriefSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(
                onClick = onRefresh,
                enabled = briefState !is AiBriefUiState.Loading,
                modifier = Modifier.testTag("ai_brief_refresh_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = strings.aiBriefRefreshButton)
            }
        }

        Spacer(Modifier.height(10.dp))

        when (briefState) {
            AiBriefUiState.Idle -> {
                Text(strings.aiBriefEmptyHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("ai_brief_generate_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.aiBriefGenerateButton)
                }
            }
            AiBriefUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(strings.aiBriefLoading, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            is AiBriefUiState.Streaming -> {
                Text(briefState.partialText, style = MaterialTheme.typography.bodyMedium)
            }
            is AiBriefUiState.Success -> {
                Text(briefState.text, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenAiTab,
                        modifier = Modifier.testTag("ai_brief_ask_followup_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.aiBriefAskFollowUp)
                    }
                }
            }
            is AiBriefUiState.Error -> {
                Surface(
                    color = CrimsonError.copy(alpha = 0.1f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(briefState.message, style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = onRefresh, modifier = Modifier.testTag("ai_brief_retry_button")) {
                                Text(strings.aiRetryButton)
                            }
                            TextButton(onClick = onOpenAiTab) {
                                Text(strings.aiBriefAskFollowUp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomizeHomeSheetContent(
    state: LifeLedgerUiState,
    onUpdateShowHero: (Boolean) -> Unit,
    onUpdateShowPinned: (Boolean) -> Unit,
    onUpdateShowAiBrief: (Boolean) -> Unit,
    onUpdateShowQuickActions: (Boolean) -> Unit,
    onUpdateShowKpis: (Boolean) -> Unit,
    onUpdateShowCashflow: (Boolean) -> Unit,
    onUpdateShowGoals: (Boolean) -> Unit,
    onUpdateShowDeadlines: (Boolean) -> Unit,
    onUpdateShowMilestones: (Boolean) -> Unit,
    onUpdateShowTodaysTasks: (Boolean) -> Unit,
    onUpdateShowTodaysStudy: (Boolean) -> Unit,
    onUpdateShowRecentActivity: (Boolean) -> Unit,
    onUpdateHomeLayoutPreset: (HomeLayoutPreset) -> Unit,
    onMoveHomeSection: (String, Int) -> Unit,
    onRenameHomeSection: (String, String) -> Unit,
    onUpdateKpiColumns: (Int) -> Unit,
    onUpdateHomeTagline: (String) -> Unit,
    onResetHomeCustomization: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var taglineInput by remember(state.settings.dashboardGreetingTagline) {
        mutableStateOf(state.settings.dashboardGreetingTagline)
    }
    var renamingSection by remember { mutableStateOf<Pair<String, String>?>(null) }
    val orderedKeys = state.settings.orderedHomeSections()
    val customNames = state.settings.homeSectionNames()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.customizeHomeTitle, style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onDismiss) { Text(strings.saveButton) }
        }

        OutlinedTextField(
            value = taglineInput,
            onValueChange = {
                taglineInput = it.take(80)
                onUpdateHomeTagline(taglineInput)
            },
            label = { Text(strings.homeTaglineLabel) },
            placeholder = { Text(strings.homeTaglinePlaceholder) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("home_tagline_input")
        )

        Text(strings.homeLayoutPresetLabel, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(
                HomeLayoutPreset.BALANCED to strings.homePresetBalanced,
                HomeLayoutPreset.FOCUS_FIRST to strings.homePresetFocus,
                HomeLayoutPreset.FINANCE_FIRST to strings.homePresetFinance,
                HomeLayoutPreset.COMPACT to strings.homePresetCompact
            ).forEach { (preset, label) ->
                FilterChip(
                    selected = state.settings.homeLayoutPreset == preset,
                    onClick = { onUpdateHomeLayoutPreset(preset) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("home_preset_${preset.name.lowercase()}")
                )
            }
        }

        Text(strings.homeKpiColumnsLabel, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                0 to strings.navPosAuto,
                1 to "1",
                2 to "2",
                3 to "3"
            ).forEach { (cols, label) ->
                FilterChip(
                    selected = state.settings.dashboardKpiColumns == cols,
                    onClick = { onUpdateKpiColumns(cols) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("home_kpi_cols_$cols")
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

        orderedKeys.forEachIndexed { idx, key ->
            val defaultLabel = when (key) {
                "HERO" -> strings.showDashHeroLabel
                "PINNED" -> strings.pinnedItemsTitle
                "AI_BRIEF" -> strings.aiBriefTitle
                "QUICK_ACTIONS" -> strings.quickActions
                "KPIS" -> strings.showDashKpisLabel
                "CASHFLOW_CHART" -> strings.cashflowLedgerTitle
                "GOALS" -> strings.os.goalsTitle
                "DEADLINES" -> strings.os.upcomingDeadlinesTitle
                "MILESTONES" -> strings.os.personalMilestonesTitle
                "TASKS" -> strings.todaysTasks
                "STUDY" -> strings.todaysRevision
                "RECENT_ACTIVITY" -> strings.os.recentActivityTitle
                else -> key
            }
            val displayLabel = customNames[key] ?: defaultLabel
            val (checked, onToggle) = when (key) {
                "HERO" -> state.settings.showDashboardHero to onUpdateShowHero
                "PINNED" -> state.settings.showDashboardPinned to onUpdateShowPinned
                "AI_BRIEF" -> state.settings.showDashboardAiBrief to onUpdateShowAiBrief
                "QUICK_ACTIONS" -> state.settings.showDashboardQuickActions to onUpdateShowQuickActions
                "KPIS" -> state.settings.showDashboardKpis to onUpdateShowKpis
                "CASHFLOW_CHART" -> state.settings.showDashboardCashflowChart to onUpdateShowCashflow
                "GOALS" -> state.settings.showDashboardGoals to onUpdateShowGoals
                "DEADLINES" -> state.settings.showDashboardDeadlines to onUpdateShowDeadlines
                "MILESTONES" -> state.settings.showDashboardMilestones to onUpdateShowMilestones
                "TASKS" -> state.settings.showDashboardTodaysTasks to onUpdateShowTodaysTasks
                "RECENT_ACTIVITY" -> state.settings.showDashboardRecentActivity to onUpdateShowRecentActivity
                else -> state.settings.showDashboardTodaysStudy to onUpdateShowTodaysStudy
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MoveUpDownButtons(
                    canMoveUp = idx > 0,
                    canMoveDown = idx < orderedKeys.lastIndex,
                    onMoveUp = { onMoveHomeSection(key, -1) },
                    onMoveDown = { onMoveHomeSection(key, 1) }
                )
                IconButton(onClick = { renamingSection = key to displayLabel }) {
                    Icon(Icons.Outlined.Edit, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("sheet_toggle_${key.lowercase()}")
                )
            }
        }

        OutlinedButton(
            onClick = onResetHomeCustomization,
            modifier = Modifier.fillMaxWidth().testTag("reset_home_layout_button")
        ) {
            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.resetHomeLayoutButton)
        }
        Spacer(Modifier.height(16.dp))
    }

    renamingSection?.let { (sectionKey, currentLabel) ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = currentLabel,
            onDismiss = { renamingSection = null },
            onConfirm = { newName ->
                onRenameHomeSection(sectionKey, newName)
                renamingSection = null
            }
        )
    }
}
