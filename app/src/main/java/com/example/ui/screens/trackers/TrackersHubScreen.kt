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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomColumnSpec
import com.example.data.local.SeedDataProvider
import com.example.data.model.CustomTrackerTable
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.LifeLedgerViewModel
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TrackerViewMode
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.util.Locale

enum class TrackerRoute {
    HUB, JAPAN, BUDGET, FITNESS, TUTORING, REVISION, HABIT, MEDIA, CUSTOM
}

private data class TrackerCardSpec(
    val route: TrackerRoute,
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

    if (activeTracker != TrackerRoute.HUB) {
        BackHandler { onSelectTracker(TrackerRoute.HUB) }
        val customTable = if (activeTracker == TrackerRoute.CUSTOM) {
            state.customTrackerTables.firstOrNull { it.id == selectedCustomTableId }
        } else null

        if (activeTracker == TrackerRoute.CUSTOM && customTable == null) {
            onSelectTracker(TrackerRoute.HUB)
            return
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
                    val title = when (activeTracker) {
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
                    Text(title, style = MaterialTheme.typography.titleLarge)
                }
            }
            when (activeTracker) {
                TrackerRoute.JAPAN -> JapanTripScreen(
                    state = state,
                    onUpsert = viewModel::upsertJapanExpense,
                    onDelete = viewModel::deleteJapanExpense,
                    onUpdateRate = viewModel::setYenToEgpRate,
                    onLoadTemplate = viewModel::loadJapanChecklistTemplate
                )
                TrackerRoute.BUDGET -> BudgetLedgerScreen(
                    state = state,
                    openAddExpenseInitially = openAddExpenseInitially,
                    onConsumedInitialDialog = onConsumedQuickDialog,
                    onUpsertCashflow = viewModel::upsertCashflowEntry,
                    onDeleteCashflow = viewModel::deleteCashflowEntry,
                    onUpsertBudgetRule = viewModel::upsertBudgetRule,
                    onDeleteBudgetRule = viewModel::deleteBudgetRule,
                    onApplyStarterSplit = viewModel::applyStarterBudgetSplit
                )
                TrackerRoute.FITNESS -> FitnessScreen(
                    state = state,
                    openAddMetricInitially = openAddFitnessInitially,
                    onConsumedInitialDialog = onConsumedQuickDialog,
                    onUpsert = viewModel::upsertFitnessRecord,
                    onDelete = viewModel::deleteFitnessRecord,
                    onUpdateTargetWeight = viewModel::setTargetWeightKg
                )
                TrackerRoute.TUTORING -> TutoringScreen(
                    state = state,
                    onUpsert = viewModel::upsertTutoringSession,
                    onDelete = viewModel::deleteTutoringSession,
                    onLoadTemplate = viewModel::loadWeeklyTutoringTemplate
                )
                TrackerRoute.REVISION -> RevisionScreen(
                    state = state,
                    onUpsert = viewModel::upsertRevisionBlock,
                    onToggle = viewModel::toggleRevisionBlock,
                    onDelete = viewModel::deleteRevisionBlock,
                    onLoadTemplate = viewModel::loadRevisionCramTemplate
                )
                TrackerRoute.HABIT -> HabitTrackerScreen(
                    state = state,
                    onMarkCleanToday = viewModel::markCleanToday,
                    onLogHabitEntry = viewModel::logHabitEntry,
                    onDeleteHabitLog = viewModel::deleteHabitLog,
                    onToggleDiscrete = viewModel::setHabitDiscreteMode,
                    onAddCustomType = viewModel::addCustomHabitType,
                    onRenameCustomType = viewModel::renameCustomHabitType,
                    onDeleteCustomType = viewModel::deleteCustomHabitType
                )
                TrackerRoute.MEDIA -> MediaTrackerScreen(
                    state = state,
                    onUpsert = viewModel::upsertMediaItem,
                    onIncrementEpisode = viewModel::incrementMediaEpisode,
                    onDelete = viewModel::deleteMediaItem
                )
                TrackerRoute.CUSTOM -> customTable?.let { table ->
                    CustomTrackerScreen(
                        table = table,
                        rows = state.customTrackerRows.filter { it.tableId == table.id },
                        onUpdateTable = viewModel::upsertCustomTrackerTable,
                        onUpsertRow = viewModel::upsertCustomTrackerRow,
                        onDeleteRow = viewModel::deleteCustomTrackerRow
                    )
                }
                TrackerRoute.HUB -> Unit
            }
        }
        return
    }

    var showCreateCustomDialog by remember { mutableStateOf(false) }
    var showTemplatePickerDialog by remember { mutableStateOf(false) }
    var pendingDeleteCustomTable by remember { mutableStateOf<CustomTrackerTable?>(null) }
    var pendingHideBuiltin by remember { mutableStateOf<TrackerCardSpec?>(null) }

    val totalIncome = state.cashflowEntries.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = state.cashflowEntries.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val hiddenBuiltins = state.settings.hiddenBuiltinTrackers()

    val allBuiltinCards = listOf(
        TrackerCardSpec(
            TrackerRoute.JAPAN,
            strings.trackerJapanTitle,
            strings.trackerJapanSub,
            String.format(Locale.US, "%,.0f", state.japanExpenses.sumOf { it.totalYen }),
            Icons.Filled.FlightTakeoff,
            Color(0xFF2563EB)
        ),
        TrackerCardSpec(
            TrackerRoute.BUDGET,
            strings.trackerBudgetTitle,
            strings.trackerBudgetSub,
            "${String.format(Locale.US, "%,.0f", totalIncome - totalExpense)} $cur",
            Icons.Filled.Savings,
            EmeraldSuccess
        ),
        TrackerCardSpec(
            TrackerRoute.FITNESS,
            strings.trackerFitnessTitle,
            strings.trackerFitnessSub,
            state.fitnessRecords.firstOrNull()?.let { "${it.weightKg} kg" } ?: "—",
            Icons.AutoMirrored.Filled.DirectionsRun,
            CoralAccent
        ),
        TrackerCardSpec(
            TrackerRoute.TUTORING,
            strings.trackerTutoringTitle,
            strings.trackerTutoringSub,
            "${state.tutoringSessions.size}",
            Icons.Filled.School,
            MaterialTheme.colorScheme.primary
        ),
        TrackerCardSpec(
            TrackerRoute.REVISION,
            strings.trackerRevisionTitle,
            strings.trackerRevisionSub,
            "${state.revisionBlocks.count { it.isCompleted }}/${state.revisionBlocks.size}",
            Icons.AutoMirrored.Filled.MenuBook,
            Color(0xFF7C3AED)
        ),
        TrackerCardSpec(
            TrackerRoute.HABIT,
            strings.trackerHabitTitle,
            strings.trackerHabitSub,
            "${state.currentStreak}d",
            Icons.Filled.LocalFireDepartment,
            WarmAmberSecondary
        ),
        TrackerCardSpec(
            TrackerRoute.MEDIA,
            strings.trackerMediaTitle,
            strings.trackerMediaSub,
            "${state.mediaItems.size}",
            Icons.Filled.Movie,
            Color(0xFF0D9488)
        )
    )
    val visibleBuiltinCards = allBuiltinCards.filterNot { it.route.name in hiddenBuiltins }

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
                    Text(strings.addCustomTrackerButton, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showTemplatePickerDialog = true },
                    modifier = Modifier.weight(1f).testTag("from_template_button")
                ) {
                    Icon(Icons.Filled.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.fromTemplateButton, maxLines = 1)
                }
            }
        }

        if (state.customTrackerTables.isNotEmpty()) {
            item {
                Text(strings.customTrackersSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(state.customTrackerTables, key = { it.id }) { table ->
                val accent = Color(table.accentColorHex)
                val rowCount = state.customTrackerRows.count { it.tableId == table.id }
                Card(
                    onClick = { onSelectCustomTable(table.id) },
                    modifier = Modifier.fillMaxWidth().testTag("custom_tracker_card_${table.id}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = accent.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                            Icon(Icons.Filled.TableChart, contentDescription = null, tint = accent, modifier = Modifier.padding(10.dp).size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(table.title, style = MaterialTheme.typography.titleMedium)
                            val sub = listOfNotNull(
                                table.description.takeIf { it.isNotBlank() },
                                "$rowCount rows • ${table.viewMode}"
                            ).joinToString(" • ")
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        IconButton(onClick = { viewModel.duplicateCustomTrackerTable(table) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = strings.duplicateLabel)
                        }
                        IconButton(onClick = { pendingDeleteCustomTable = table }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                        }
                    }
                }
            }
        }

        item {
            Text(strings.builtinTrackersSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (visibleBuiltinCards.isEmpty()) {
            item { EmptyStateCard(strings.emptyStateMessage) }
        } else {
            items(visibleBuiltinCards, key = { it.route.name }) { spec ->
                Card(
                    onClick = { onSelectTracker(spec.route) },
                    modifier = Modifier.fillMaxWidth().testTag("tracker_card_${spec.route.name.lowercase()}"),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = spec.color.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                            Icon(spec.icon, contentDescription = null, tint = spec.color, modifier = Modifier.padding(10.dp).size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(2.dp))
                            Text(spec.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(spec.metric, style = MaterialTheme.typography.titleSmall, color = spec.color, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { viewModel.duplicateBuiltinTrackerAsCustom(spec.route.name, spec.title) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = strings.duplicateLabel)
                        }
                        IconButton(onClick = { pendingHideBuiltin = spec }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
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
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TrackerViewMode.entries.forEach { m ->
                            FilterChip(selected = defaultView == m, onClick = { defaultView = m }, label = { Text(m.key) })
                        }
                    }
                    cols.forEachIndexed { idx, col ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = col.label,
                                onValueChange = { cols[idx] = col.copy(label = it) },
                                label = { Text(col.type) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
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
                                cols.add(CustomColumnSpec("col_${System.currentTimeMillis()}", newColName.trim(), newColType))
                                newColName = ""
                            }
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = strings.addColumnButton)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TEXT", "NUMBER", "DATE", "TIME", "CHECK").forEach { t ->
                            FilterChip(selected = newColType == t, onClick = { newColType = t }, label = { Text(t) })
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
        AlertDialog(
            onDismissRequest = { showTemplatePickerDialog = false },
            title = { Text(strings.fromTemplateButton) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
