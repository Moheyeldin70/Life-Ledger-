package com.example.ui.screens.trackers

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomColumnSpec
import com.example.data.local.SeedDataProvider
import com.example.data.model.CustomTrackerTable
import com.example.data.model.PinnedItem
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.LifeLedgerViewModel
import androidx.compose.foundation.BorderStroke
import com.example.ui.components.AnimatedProgressCapsule
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MoveUpDownButtons
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.RenameItemDialog
import com.example.ui.components.TrackerViewMode
import com.example.ui.screens.GoalsScreen
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.util.Locale

enum class TrackerRoute {
    HUB, GOALS, JAPAN, BUDGET, FITNESS, TUTORING, REVISION, HABIT, MEDIA, CUSTOM
}

private data class TrackerCardSpec(
    val route: TrackerRoute,
    val key: String,
    val title: String,
    val subtitle: String,
    val metric: String,
    val icon: ImageVector,
    val color: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackersHubScreen(
    state: LifeLedgerUiState,
    activeTracker: TrackerRoute,
    selectedCustomTableId: String? = null,
    openAddExpenseInitially: Boolean,
    openAddFitnessInitially: Boolean,
    onConsumedQuickDialog: () -> Unit,
    onSelectTracker: (TrackerRoute) -> Unit,
    onSelectCustomTable: (String) -> Unit = {},
    viewModel: LifeLedgerViewModel
) {
    val strings = LocalAppStrings.current
    val cur = state.settings.defaultCurrency.ifBlank { "EGP" }
    val customTrackerNames = state.settings.builtinTrackerNames()
    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }

    if (activeTracker != TrackerRoute.HUB) {
        BackHandler { onSelectTracker(TrackerRoute.HUB) }
        val customTable = if (activeTracker == TrackerRoute.CUSTOM) {
            state.customTrackerTables.firstOrNull { it.id == selectedCustomTableId }
        } else null

        if (activeTracker == TrackerRoute.CUSTOM && customTable == null) {
            onSelectTracker(TrackerRoute.HUB)
            return
        }

        val defaultTitle = when (activeTracker) {
            TrackerRoute.GOALS -> strings.os.goalsTitle
            TrackerRoute.JAPAN -> strings.trackerJapanTitle
            TrackerRoute.BUDGET -> strings.trackerBudgetTitle
            TrackerRoute.FITNESS -> strings.trackerFitnessTitle
            TrackerRoute.TUTORING -> strings.trackerTutoringTitle
            TrackerRoute.REVISION -> strings.trackerRevisionTitle
            TrackerRoute.HABIT -> strings.trackerHabitTitle
            TrackerRoute.MEDIA -> strings.trackerMediaTitle
            TrackerRoute.CUSTOM -> customTable?.title ?: strings.customTrackersSection
            TrackerRoute.HUB -> strings.trackersTitle
        }
        val title = if (activeTracker == TrackerRoute.CUSTOM) {
            defaultTitle
        } else {
            customTrackerNames[activeTracker.name.lowercase()] ?: defaultTitle
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onSelectTracker(TrackerRoute.HUB) },
                        modifier = Modifier.testTag("tracker_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (activeTracker == TrackerRoute.CUSTOM && customTable != null) {
                        val tablePinKey = "custom_table:${customTable.id}"
                        PinToggleIconButton(
                            isPinned = tablePinKey in pinnedKeys,
                            onToggle = {
                                viewModel.togglePin(
                                    PinnedItem(
                                        key = tablePinKey,
                                        kind = "CUSTOM_TABLE",
                                        targetTab = "TRACKERS",
                                        trackerRoute = "CUSTOM",
                                        targetId = customTable.id,
                                        title = customTable.title,
                                        subtitle = customTable.description
                                    )
                                )
                            },
                            testTag = "pin_active_custom_tracker"
                        )
                    } else {
                        val trackerPinKey = "tracker:${activeTracker.name.lowercase()}"
                        PinToggleIconButton(
                            isPinned = trackerPinKey in pinnedKeys,
                            onToggle = {
                                viewModel.togglePin(
                                    PinnedItem(
                                        key = trackerPinKey,
                                        kind = "TRACKER_HUB",
                                        targetTab = "TRACKERS",
                                        trackerRoute = activeTracker.name,
                                        title = title
                                    )
                                )
                            },
                            testTag = "pin_active_builtin_tracker"
                        )
                    }
                }
            }
            when (activeTracker) {
                TrackerRoute.JAPAN -> JapanTripScreen(
                    state = state,
                    onUpsert = viewModel::upsertJapanExpense,
                    onDelete = viewModel::deleteJapanExpense,
                    onUpdateRate = viewModel::setYenToEgpRate,
                    onLoadTemplate = viewModel::loadJapanChecklistTemplate,
                    onTogglePin = viewModel::togglePin
                )
                TrackerRoute.BUDGET -> BudgetLedgerScreen(
                    state = state,
                    openAddExpenseInitially = openAddExpenseInitially,
                    onConsumedInitialDialog = onConsumedQuickDialog,
                    onUpsertCashflow = viewModel::upsertCashflowEntry,
                    onDeleteCashflow = viewModel::deleteCashflowEntry,
                    onUpsertBudgetRule = viewModel::upsertBudgetRule,
                    onDeleteBudgetRule = viewModel::deleteBudgetRule,
                    onMoveBudgetRule = viewModel::moveBudgetRule,
                    onApplyStarterSplit = viewModel::applyStarterBudgetSplit,
                    onTogglePin = viewModel::togglePin
                )
                TrackerRoute.FITNESS -> FitnessScreen(
                    state = state,
                    openAddMetricInitially = openAddFitnessInitially,
                    onConsumedInitialDialog = onConsumedQuickDialog,
                    onUpsert = viewModel::upsertFitnessRecord,
                    onDelete = viewModel::deleteFitnessRecord,
                    onUpdateTargetWeight = viewModel::setTargetWeightKg,
                    onTogglePin = viewModel::togglePin
                )
                TrackerRoute.TUTORING -> TutoringScreen(
                    state = state,
                    onUpsert = viewModel::upsertTutoringSession,
                    onDelete = viewModel::deleteTutoringSession,
                    onLoadTemplate = viewModel::loadWeeklyTutoringTemplate,
                    onTogglePin = viewModel::togglePin
                )
                TrackerRoute.REVISION -> RevisionScreen(
                    state = state,
                    onUpsert = viewModel::upsertRevisionBlock,
                    onToggle = viewModel::toggleRevisionBlock,
                    onDelete = viewModel::deleteRevisionBlock,
                    onLoadTemplate = viewModel::loadRevisionCramTemplate,
                    onTogglePin = viewModel::togglePin
                )
                TrackerRoute.HABIT -> HabitTrackerScreen(
                    state = state,
                    onMarkCleanToday = viewModel::markCleanToday,
                    onLogHabitEntry = viewModel::logHabitEntry,
                    onDeleteHabitLog = viewModel::deleteHabitLog,
                    onToggleDiscrete = viewModel::setHabitDiscreteMode,
                    onAddCustomType = viewModel::addCustomHabitType,
                    onRenameCustomType = viewModel::renameCustomHabitType,
                    onDeleteCustomType = viewModel::deleteCustomHabitType,
                    onTogglePin = viewModel::togglePin
                )
                TrackerRoute.MEDIA -> MediaTrackerScreen(
                    state = state,
                    onUpsert = viewModel::upsertMediaItem,
                    onIncrementEpisode = viewModel::incrementMediaEpisode,
                    onDelete = viewModel::deleteMediaItem,
                    onTogglePin = viewModel::togglePin
                )
                TrackerRoute.GOALS -> GoalsScreen(
                    state = state,
                    onUpsertGoal = viewModel::upsertGoal,
                    onDeleteGoal = viewModel::deleteGoal,
                    onLogGoalProgress = viewModel::logGoalProgress,
                    onUpsertMilestone = viewModel::upsertGoalMilestone,
                    onToggleMilestone = viewModel::toggleGoalMilestone,
                    onDeleteMilestone = viewModel::deleteGoalMilestone,
                    onTogglePin = viewModel::togglePin
                )
                TrackerRoute.CUSTOM -> customTable?.let { table ->
                    val tableRows = state.customTrackerRows
                        .filter { it.tableId == table.id }
                        .sortedBy { it.sortOrder }
                    CustomTrackerScreen(
                        table = table,
                        rows = tableRows,
                        allTables = state.customTrackerTables,
                        allRows = state.customTrackerRows,
                        isTablePinned = "custom_table:${table.id}" in pinnedKeys,
                        onToggleTablePin = {
                            viewModel.togglePin(
                                PinnedItem(
                                    key = "custom_table:${table.id}",
                                    kind = "CUSTOM_TABLE",
                                    targetTab = "TRACKERS",
                                    trackerRoute = "CUSTOM",
                                    targetId = table.id,
                                    title = table.title,
                                    subtitle = table.description
                                )
                            )
                        },
                        pinnedRowKeys = pinnedKeys,
                        onToggleRowPin = { row ->
                            val cols = SeedDataProvider.parseColumnsJson(table.columnsJson)
                            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                            val rowTitle = cols.firstOrNull()?.let { cells[it.key] }.orEmpty()
                                .ifBlank { row.dateOrGroup.ifBlank { "Row" } }
                            viewModel.togglePin(
                                PinnedItem(
                                    key = "custom_row:${row.id}",
                                    kind = "CUSTOM_ROW",
                                    targetTab = "TRACKERS",
                                    trackerRoute = "CUSTOM",
                                    targetId = table.id,
                                    title = rowTitle,
                                    subtitle = table.title
                                )
                            )
                        },
                        onMoveRow = viewModel::moveCustomTrackerRow,
                        onUpdateTable = viewModel::upsertCustomTrackerTable,
                        onUpsertRow = viewModel::upsertCustomTrackerRow,
                        onDeleteRow = viewModel::deleteCustomTrackerRow,
                        onSaveAsTemplate = viewModel::saveCustomTrackerAsTemplate
                    )
                }
                TrackerRoute.HUB -> Unit
            }
        }
        return
    }

    var hubQuery by remember { mutableStateOf("") }
    var hubFilter by remember { mutableStateOf("ALL") } // ALL, PINNED, CUSTOM, BUILTIN
    var showCreateCustomDialog by remember { mutableStateOf(false) }
    var showTemplatePickerDialog by remember { mutableStateOf(false) }
    var pendingDeleteCustomTable by remember { mutableStateOf<CustomTrackerTable?>(null) }
    var pendingHideBuiltin by remember { mutableStateOf<TrackerCardSpec?>(null) }
    var renamingCustomTable by remember { mutableStateOf<CustomTrackerTable?>(null) }
    var renamingBuiltin by remember { mutableStateOf<TrackerCardSpec?>(null) }

    val totalIncome = state.cashflowEntries.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = state.cashflowEntries.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val hiddenBuiltins = state.settings.hiddenBuiltinTrackers()

    val baseBuiltinSpecs = mapOf(
        "japan" to TrackerCardSpec(
            TrackerRoute.JAPAN,
            "japan",
            customTrackerNames["japan"] ?: strings.trackerJapanTitle,
            strings.trackerJapanSub,
            String.format(Locale.US, "%,.0f", state.japanExpenses.sumOf { it.totalYen }),
            Icons.Filled.FlightTakeoff,
            Color(0xFF2563EB)
        ),
        "budget" to TrackerCardSpec(
            TrackerRoute.BUDGET,
            "budget",
            customTrackerNames["budget"] ?: strings.trackerBudgetTitle,
            strings.trackerBudgetSub,
            "${String.format(Locale.US, "%,.0f", totalIncome - totalExpense)} $cur",
            Icons.Filled.Savings,
            EmeraldSuccess
        ),
        "fitness" to TrackerCardSpec(
            TrackerRoute.FITNESS,
            "fitness",
            customTrackerNames["fitness"] ?: strings.trackerFitnessTitle,
            strings.trackerFitnessSub,
            state.fitnessRecords.firstOrNull()?.let { "${it.weightKg} kg" } ?: "—",
            Icons.AutoMirrored.Filled.DirectionsRun,
            CoralAccent
        ),
        "tutoring" to TrackerCardSpec(
            TrackerRoute.TUTORING,
            "tutoring",
            customTrackerNames["tutoring"] ?: strings.trackerTutoringTitle,
            strings.trackerTutoringSub,
            "${state.tutoringSessions.size}",
            Icons.Filled.School,
            MaterialTheme.colorScheme.primary
        ),
        "revision" to TrackerCardSpec(
            TrackerRoute.REVISION,
            "revision",
            customTrackerNames["revision"] ?: strings.trackerRevisionTitle,
            strings.trackerRevisionSub,
            "${state.revisionBlocks.count { it.isCompleted }}/${state.revisionBlocks.size}",
            Icons.AutoMirrored.Filled.MenuBook,
            Color(0xFF7C3AED)
        ),
        "habit" to TrackerCardSpec(
            TrackerRoute.HABIT,
            "habit",
            customTrackerNames["habit"] ?: strings.trackerHabitTitle,
            strings.trackerHabitSub,
            "${state.currentStreak}d",
            Icons.Filled.LocalFireDepartment,
            WarmAmberSecondary
        ),
        "media" to TrackerCardSpec(
            TrackerRoute.MEDIA,
            "media",
            customTrackerNames["media"] ?: strings.trackerMediaTitle,
            strings.trackerMediaSub,
            "${state.mediaItems.size}",
            Icons.Filled.Movie,
            Color(0xFF0D9488)
        )
    )

    val orderedBuiltins = state.settings.orderedBuiltinTrackers()
        .mapNotNull { baseBuiltinSpecs[it] }
        .filterNot { it.route.name in hiddenBuiltins }

    val sortedCustomTables = state.customTrackerTables.sortedBy { it.sortOrder }

    val q = hubQuery.trim()
    val filteredCustomTables = sortedCustomTables.filter { table ->
        val matchesFilter = when (hubFilter) {
            "PINNED" -> "custom_table:${table.id}" in pinnedKeys
            "BUILTIN" -> false
            else -> true
        }
        val matchesQuery = q.isBlank() ||
            table.title.contains(q, ignoreCase = true) ||
            table.description.contains(q, ignoreCase = true)
        matchesFilter && matchesQuery
    }

    val filteredBuiltins = orderedBuiltins.filter { spec ->
        val matchesFilter = when (hubFilter) {
            "PINNED" -> "tracker:${spec.key}" in pinnedKeys
            "CUSTOM" -> false
            else -> true
        }
        val matchesQuery = q.isBlank() ||
            spec.title.contains(q, ignoreCase = true) ||
            spec.subtitle.contains(q, ignoreCase = true)
        matchesFilter && matchesQuery
    }

    val canReorder = q.isBlank() && hubFilter == "ALL"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.trackersTitle, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { showCreateCustomDialog = true },
                    modifier = Modifier.weight(1f).testTag("add_custom_tracker_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.addCustomTrackerButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { showTemplatePickerDialog = true },
                    modifier = Modifier.weight(1f).testTag("from_template_button")
                ) {
                    Icon(Icons.Filled.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.fromTemplateButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = hubQuery,
                onValueChange = { hubQuery = it },
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("trackers_search_input")
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "ALL" to strings.allFilter,
                    "PINNED" to strings.pinnedOnlyFilter,
                    "CUSTOM" to strings.customTrackersSection,
                    "BUILTIN" to strings.builtinTrackersSection
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = hubFilter == key,
                        onClick = { hubFilter = key },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("trackers_filter_${key.lowercase()}")
                    )
                }
            }
        }

        if (hubFilter == "ALL" && (q.isBlank() || strings.os.goalsTitle.contains(q, ignoreCase = true))) {
            item(key = "goals_featured_card") {
                val activeGoals = state.goals.count { !it.isCompleted }
                val completedGoals = state.goals.count { it.isCompleted }
                val avgPct = state.intelligenceSnapshot.averageGoalProgressPct.toInt()
                Card(
                    onClick = { onSelectTracker(TrackerRoute.GOALS) },
                    modifier = Modifier.fillMaxWidth().testTag("tracker_card_goals"),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), shape = MaterialTheme.shapes.small) {
                                Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp).size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.os.goalsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(strings.os.goalsSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = "$activeGoals / ${activeGoals + completedGoals}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        AnimatedProgressCapsule(
                            progress = (avgPct / 100f).coerceIn(0f, 1f),
                            color = MaterialTheme.colorScheme.primary,
                            height = 7.dp
                        )
                    }
                }
            }
        }

        if (filteredCustomTables.isNotEmpty()) {
            item {
                Text(strings.customTrackersSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            itemsIndexed(filteredCustomTables, key = { _, table -> table.id }) { idx, table ->
                val accent = Color(table.accentColorHex)
                val rowCount = state.customTrackerRows.count { it.tableId == table.id }
                val pinKey = "custom_table:${table.id}"
                val isPinned = pinKey in pinnedKeys
                Card(
                    onClick = { onSelectCustomTable(table.id) },
                    modifier = Modifier.fillMaxWidth().testTag("custom_tracker_card_${table.id}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = accent.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                                Icon(Icons.Filled.TableChart, contentDescription = null, tint = accent, modifier = Modifier.padding(10.dp).size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(table.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = listOfNotNull(
                                    table.description.takeIf { it.isNotBlank() },
                                    "$rowCount rows • ${table.viewMode}"
                                ).joinToString(" • ")
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            PinToggleIconButton(
                                isPinned = isPinned,
                                onToggle = {
                                    viewModel.togglePin(
                                        PinnedItem(
                                            key = pinKey,
                                            kind = "CUSTOM_TABLE",
                                            targetTab = "TRACKERS",
                                            trackerRoute = "CUSTOM",
                                            targetId = table.id,
                                            title = table.title,
                                            subtitle = table.description
                                        )
                                    )
                                },
                                testTag = "pin_custom_table_${table.id}"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (canReorder) {
                                MoveUpDownButtons(
                                    canMoveUp = idx > 0,
                                    canMoveDown = idx < filteredCustomTables.lastIndex,
                                    onMoveUp = { viewModel.moveCustomTrackerTable(table, -1) },
                                    onMoveDown = { viewModel.moveCustomTrackerTable(table, 1) }
                                )
                            }
                            IconButton(onClick = { renamingCustomTable = table }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.duplicateCustomTrackerTable(table) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = strings.duplicateLabel, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { pendingDeleteCustomTable = table }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        if (filteredBuiltins.isNotEmpty() || hubFilter == "ALL" || hubFilter == "BUILTIN") {
            item {
                Text(strings.builtinTrackersSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        if (filteredBuiltins.isEmpty() && filteredCustomTables.isEmpty()) {
            item { EmptyStateCard(strings.emptyStateMessage) }
        } else {
            itemsIndexed(filteredBuiltins, key = { _, spec -> spec.route.name }) { idx, spec ->
                val pinKey = "tracker:${spec.key}"
                val isPinned = pinKey in pinnedKeys
                Card(
                    onClick = { onSelectTracker(spec.route) },
                    modifier = Modifier.fillMaxWidth().testTag("tracker_card_${spec.key}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = spec.color.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                                Icon(spec.icon, contentDescription = null, tint = spec.color, modifier = Modifier.padding(10.dp).size(24.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                Text(spec.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(spec.metric, style = MaterialTheme.typography.titleSmall, color = spec.color, fontWeight = FontWeight.Bold)
                            PinToggleIconButton(
                                isPinned = isPinned,
                                onToggle = {
                                    viewModel.togglePin(
                                        PinnedItem(
                                            key = pinKey,
                                            kind = "TRACKER_HUB",
                                            targetTab = "TRACKERS",
                                            trackerRoute = spec.route.name,
                                            title = spec.title,
                                            subtitle = spec.metric
                                        )
                                    )
                                },
                                testTag = "pin_tracker_${spec.key}"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (canReorder) {
                                MoveUpDownButtons(
                                    canMoveUp = idx > 0,
                                    canMoveDown = idx < filteredBuiltins.lastIndex,
                                    onMoveUp = { viewModel.moveBuiltinTracker(spec.key, -1) },
                                    onMoveDown = { viewModel.moveBuiltinTracker(spec.key, 1) }
                                )
                            }
                            IconButton(onClick = { renamingBuiltin = spec }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { viewModel.duplicateBuiltinTrackerAsCustom(spec.route.name, spec.title) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = strings.duplicateLabel, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { pendingHideBuiltin = spec }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        if (hiddenBuiltins.isNotEmpty()) {
            item {
                OutlinedButton(
                    onClick = viewModel::restoreHiddenBuiltinTrackers,
                    modifier = Modifier.fillMaxWidth().testTag("restore_hidden_trackers_button")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.restoreHiddenTrackers)
                }
            }
        }
    }

    if (showCreateCustomDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var defaultView by remember { mutableStateOf(TrackerViewMode.TABLE) }
        val cols = remember {
            mutableStateListOf(
                CustomColumnSpec("item", "Item", "TEXT"),
                CustomColumnSpec("date", "Date", "DATE"),
                CustomColumnSpec("value", "Value", "NUMBER")
            )
        }
        var newColName by remember { mutableStateOf("") }
        var newColType by remember { mutableStateOf("TEXT") }
        var newColOptionsCsv by remember { mutableStateOf("") }
        var newColFormula by remember { mutableStateOf("") }
        var newColRelTableId by remember { mutableStateOf(state.customTrackerTables.firstOrNull()?.id ?: "") }

        AlertDialog(
            onDismissRequest = { showCreateCustomDialog = false },
            title = { Text(strings.addCustomTrackerButton) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.notesLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TrackerViewMode.entries.forEach { m ->
                            FilterChip(selected = defaultView == m, onClick = { defaultView = m }, label = { Text(m.key) })
                        }
                    }
                    cols.forEachIndexed { idx, col ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = col.label,
                                onValueChange = { cols[idx] = col.copy(label = it) },
                                label = { Text("${col.type} (${col.key})") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            MoveUpDownButtons(
                                canMoveUp = idx > 0,
                                canMoveDown = idx < cols.lastIndex,
                                onMoveUp = {
                                    val moved = cols.removeAt(idx)
                                    cols.add(idx - 1, moved)
                                },
                                onMoveDown = {
                                    val moved = cols.removeAt(idx)
                                    cols.add(idx + 1, moved)
                                }
                            )
                            if (cols.size > 1) {
                                IconButton(onClick = { cols.removeAt(idx) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = newColName, onValueChange = { newColName = it }, label = { Text(strings.addColumnButton) }, singleLine = true, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            if (newColName.isNotBlank()) {
                                val slug = newColName.trim().lowercase(Locale.US)
                                    .replace(Regex("[^a-z0-9]+"), "_").trim('_')
                                    .ifBlank { "col_${System.currentTimeMillis()}" }
                                val uniqueKey = if (cols.any { it.key == slug }) "${slug}_${cols.size}" else slug
                                val optsJson = if (newColType == "DROPDOWN" || newColType == "MULTI_SELECT") {
                                    SeedDataProvider.encodeStringListJson(newColOptionsCsv.split(",").map { it.trim() })
                                } else "[]"
                                cols.add(
                                    CustomColumnSpec(
                                        key = uniqueKey,
                                        label = newColName.trim(),
                                        type = newColType,
                                        optionsJson = optsJson,
                                        formula = if (newColType == "FORMULA") newColFormula.trim() else "",
                                        relationTableId = if (newColType == "RELATION") newColRelTableId else ""
                                    )
                                )
                                newColName = ""
                                newColOptionsCsv = ""
                                newColFormula = ""
                            }
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = strings.addColumnButton)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("TEXT", "NUMBER", "DATE", "TIME", "CHECK", "DROPDOWN", "MULTI_SELECT", "ATTACHMENT", "RELATION", "FORMULA").forEach { t ->
                            FilterChip(selected = newColType == t, onClick = { newColType = t }, label = { Text(t) })
                        }
                    }
                    if (newColType == "DROPDOWN" || newColType == "MULTI_SELECT") {
                        OutlinedTextField(
                            value = newColOptionsCsv,
                            onValueChange = { newColOptionsCsv = it },
                            label = { Text(strings.os.optionsCsvHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (newColType == "FORMULA") {
                        OutlinedTextField(
                            value = newColFormula,
                            onValueChange = { newColFormula = it },
                            label = { Text(strings.os.formulaHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (newColType == "RELATION" && state.customTrackerTables.isNotEmpty()) {
                        Text(strings.os.targetTableLabel, style = MaterialTheme.typography.labelSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.customTrackerTables.forEach { tbl ->
                                FilterChip(
                                    selected = newColRelTableId == tbl.id,
                                    onClick = { newColRelTableId = tbl.id },
                                    label = { Text(tbl.title) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank() && cols.isNotEmpty(),
                    onClick = {
                        viewModel.createCustomTrackerTable(title, desc, defaultView.key, cols.toList())
                        showCreateCustomDialog = false
                    }
                ) { Text(strings.saveButton) }
            },
            dismissButton = { TextButton(onClick = { showCreateCustomDialog = false }) { Text(strings.cancelButton) } }
        )
    }

    if (showTemplatePickerDialog) {
        val templates = remember(state.settings.language) {
            SeedDataProvider.getCustomTrackerTemplates(state.settings.language)
        }
        val savedTemplates = remember(state.settings.customTrackerTemplatesJson) {
            SeedDataProvider.parseSavedTemplates(state.settings.customTrackerTemplatesJson)
        }
        AlertDialog(
            onDismissRequest = { showTemplatePickerDialog = false },
            title = { Text(strings.fromTemplateButton) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (savedTemplates.isNotEmpty()) {
                        items(savedTemplates, key = { "saved_${it.id}" }) { tpl ->
                            Card(
                                onClick = {
                                    viewModel.instantiateSavedTrackerTemplate(tpl)
                                    showTemplatePickerDialog = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tpl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (tpl.description.isNotBlank()) {
                                            Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteSavedTrackerTemplate(tpl.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    items(templates, key = { it.key }) { spec ->
                        Card(
                            onClick = {
                                viewModel.instantiateCustomTemplate(spec)
                                showTemplatePickerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(spec.localizedTitle(state.settings.language), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(spec.localizedDesc(state.settings.language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplatePickerDialog = false }) { Text(strings.cancelButton) }
            }
        )
    }

    renamingCustomTable?.let { target ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = target.title,
            onDismiss = { renamingCustomTable = null },
            onConfirm = { newTitle ->
                viewModel.upsertCustomTrackerTable(target.copy(title = newTitle.trim()))
                renamingCustomTable = null
            }
        )
    }

    renamingBuiltin?.let { spec ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = spec.title,
            onDismiss = { renamingBuiltin = null },
            onConfirm = { newName ->
                viewModel.renameBuiltinTracker(spec.key, newName)
                renamingBuiltin = null
            }
        )
    }

    pendingDeleteCustomTable?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.title,
            onConfirm = { viewModel.deleteCustomTrackerTable(target); pendingDeleteCustomTable = null },
            onDismiss = { pendingDeleteCustomTable = null }
        )
    }

    pendingHideBuiltin?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.title,
            onConfirm = { viewModel.hideBuiltinTracker(target.route.name, target.title); pendingHideBuiltin = null },
            onDismiss = { pendingHideBuiltin = null }
        )
    }
}
