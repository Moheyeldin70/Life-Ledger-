package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Goal
import com.example.data.model.GoalMilestone
import com.example.data.model.GoalProgressLog
import com.example.data.model.PinnedItem
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InputSanitizers
import com.example.ui.components.KpiTile
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.SectionCard
import com.example.ui.components.TrendSparkChart
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    state: LifeLedgerUiState,
    onUpsertGoal: (Goal) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onLogGoalProgress: (Goal, Double, String) -> Unit,
    onUpsertMilestone: (GoalMilestone) -> Unit,
    onToggleMilestone: (GoalMilestone) -> Unit,
    onDeleteMilestone: (String) -> Unit,
    onTogglePin: (PinnedItem) -> Unit
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, COMPLETED, BEHIND
    var editingGoal by remember { mutableStateOf<Goal?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var logProgressTarget by remember { mutableStateOf<Goal?>(null) }
    var addMilestoneTarget by remember { mutableStateOf<Goal?>(null) }
    var pendingDeleteGoal by remember { mutableStateOf<Goal?>(null) }
    var expandedGoalIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }
    val behindGoalIds = remember(state.intelligenceSnapshot.fallingBehindGoals) {
        state.intelligenceSnapshot.fallingBehindGoals.map { it.id }.toSet()
    }

    val activeCount = state.goals.count { !it.isCompleted }
    val completedCount = state.goals.count { it.isCompleted }
    val avgPct = if (state.goals.isEmpty()) 0 else {
        (state.goals.map { it.progressRatio * 100f }.average()).roundToInt()
    }

    val filteredGoals = remember(state.goals, searchQuery, statusFilter, behindGoalIds) {
        val q = searchQuery.trim()
        state.goals.filter { goal ->
            val matchStatus = when (statusFilter) {
                "ACTIVE" -> !goal.isCompleted
                "COMPLETED" -> goal.isCompleted
                "BEHIND" -> goal.id in behindGoalIds
                else -> true
            }
            val matchQuery = q.isBlank() ||
                goal.title.contains(q, ignoreCase = true) ||
                goal.description.contains(q, ignoreCase = true) ||
                goal.category.contains(q, ignoreCase = true)
            matchStatus && matchQuery
        }.sortedWith(compareBy<Goal> { it.isCompleted }.thenBy { it.deadline.ifBlank { "9999-99-99" } }.thenBy { it.sortOrder })
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingGoal = null; showGoalDialog = true },
                modifier = Modifier.testTag("add_goal_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.os.newGoalButton)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.os.goalsTitle, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        strings.os.goalsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiTile(
                            title = strings.os.activeGoalsLabel,
                            value = "$activeCount",
                            subtitle = "${behindGoalIds.size} ${strings.os.fallingBehindLabel}",
                            icon = Icons.Filled.Flag,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiTile(
                            title = strings.os.completedGoalsLabel,
                            value = "$completedCount",
                            subtitle = "$avgPct% ${strings.os.completionRateLabel}",
                            icon = Icons.Filled.CheckCircle,
                            accentColor = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goals_search_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "ALL" to strings.allFilter,
                            "ACTIVE" to strings.os.activeGoalsLabel,
                            "COMPLETED" to strings.os.completedGoalsLabel,
                            "BEHIND" to strings.os.fallingBehindLabel
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.testTag("goals_filter_${key.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredGoals.isEmpty()) {
                item { EmptyStateCard(strings.os.noGoalsHint, icon = Icons.Filled.Flag) }
            } else {
                items(filteredGoals, key = { it.id }) { goal ->
                    val goalMilestones = state.goalMilestones
                        .filter { it.goalId == goal.id }
                        .sortedBy { it.sortOrder }
                    val goalLogs = state.goalProgressLogs
                        .filter { it.goalId == goal.id }
                        .sortedByDescending { it.updatedAt }
                    val linkedTodosDone = if (goal.linkedTodoCategory.isBlank()) null else {
                        val matching = state.todos.filter { it.category.equals(goal.linkedTodoCategory, ignoreCase = true) }
                        "${matching.count { it.isCompleted }}/${matching.size} ${strings.navTasks}"
                    }
                    val linkedTracker = state.customTrackerTables.firstOrNull { it.id == goal.linkedTrackerId }
                    val linkedRowsCount = linkedTracker?.let { t -> state.customTrackerRows.count { it.tableId == t.id } }
                    val isPinned = "goal:${goal.id}" in pinnedKeys
                    val isBehind = goal.id in behindGoalIds
                    val isExpanded = goal.id in expandedGoalIds

                    SectionCard(
                        modifier = Modifier.testTag("goal_card_${goal.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isBehind) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = CrimsonError.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                strings.os.fallingBehindLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CrimsonError,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (goal.isCompleted) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = EmeraldSuccess.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                strings.os.completedGoalsLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldSuccess,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (goal.description.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        goal.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            PinToggleIconButton(
                                isPinned = isPinned,
                                onToggle = {
                                    onTogglePin(
                                        PinnedItem(
                                            key = "goal:${goal.id}",
                                            kind = "GOAL",
                                            targetTab = "TRACKERS",
                                            trackerRoute = "GOALS",
                                            targetId = goal.id,
                                            title = goal.title,
                                            subtitle = "${formatNum(goal.currentValue)} / ${formatNum(goal.targetValue)} ${goal.unit}"
                                        )
                                    )
                                },
                                testTag = "pin_goal_${goal.id}"
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${formatNum(goal.currentValue)} / ${formatNum(goal.targetValue)} ${goal.unit}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (goal.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "${(goal.progressRatio * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { goal.progressRatio },
                            color = if (goal.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(goal.category, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            if (goal.deadline.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = WarmAmberSecondary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        "${strings.os.deadlineLabel}: ${goal.deadline}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmAmberSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (linkedTodosDone != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        "${goal.linkedTodoCategory}: $linkedTodosDone",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (linkedTracker != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        "${linkedTracker.title}: ${linkedRowsCount ?: 0}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        if (goalMilestones.isNotEmpty() || goalLogs.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    expandedGoalIds = if (isExpanded) expandedGoalIds - goal.id else expandedGoalIds + goal.id
                                }
                            ) {
                                Text(
                                    "${strings.os.milestonesLabel} (${goalMilestones.count { it.isCompleted }}/${goalMilestones.size}) • ${strings.os.progressHistoryLabel} (${goalLogs.size})"
                                )
                            }
                        }

                        if (isExpanded) {
                            if (goalMilestones.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                Spacer(Modifier.height(6.dp))
                                Text(strings.os.milestonesLabel, style = MaterialTheme.typography.labelLarge)
                                goalMilestones.forEach { ms ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = ms.isCompleted,
                                            onCheckedChange = { onToggleMilestone(ms) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ms.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textDecoration = if (ms.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                            )
                                            if (ms.targetThreshold > 0.0) {
                                                Text(
                                                    "${formatNum(ms.targetThreshold)} ${goal.unit}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onDeleteMilestone(ms.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            if (goalLogs.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text(strings.os.progressHistoryLabel, style = MaterialTheme.typography.labelLarge)
                                if (goalLogs.size >= 2) {
                                    Spacer(Modifier.height(6.dp))
                                    TrendSparkChart(
                                        values = goalLogs.asReversed().map { it.totalAfter },
                                        lineColor = MaterialTheme.colorScheme.primary
                                    )
                                }
                                goalLogs.take(5).forEach { log ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "${log.date}${if (log.note.isNotBlank()) " • ${log.note}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sign = if (log.valueDelta >= 0) "+" else ""
                                        Text(
                                            "$sign${formatNum(log.valueDelta)} → ${formatNum(log.totalAfter)} ${goal.unit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (log.valueDelta >= 0) EmeraldSuccess else CrimsonError
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { logProgressTarget = goal },
                                    modifier = Modifier.testTag("log_progress_${goal.id}")
                                ) {
                                    Icon(Icons.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.os.logProgressButton, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        expandedGoalIds = expandedGoalIds + goal.id
                                        addMilestoneTarget = goal
                                    },
                                    modifier = Modifier.testTag("add_milestone_${goal.id}")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.os.addMilestoneButton, maxLines = 1)
                                }
                            }
                            Row {
                                IconButton(onClick = { editingGoal = goal; showGoalDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { pendingDeleteGoal = goal }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showGoalDialog) {
        val existing = editingGoal
        var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
        var description by remember(existing?.id) { mutableStateOf(existing?.description ?: "") }
        var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "Personal") }
        var targetInput by remember(existing?.id) { mutableStateOf(existing?.targetValue?.toString() ?: "100") }
        var currentInput by remember(existing?.id) { mutableStateOf(existing?.currentValue?.toString() ?: "0") }
        var unit by remember(existing?.id) { mutableStateOf(existing?.unit ?: "%") }
        var deadline by remember(existing?.id) { mutableStateOf(existing?.deadline ?: "") }
        var linkedCat by remember(existing?.id) { mutableStateOf(existing?.linkedTodoCategory ?: "") }
        var linkedTrackerId by remember(existing?.id) { mutableStateOf(existing?.linkedTrackerId ?: "") }
        var trackerMenuExpanded by remember { mutableStateOf(false) }

        val targetVal = targetInput.toDoubleOrNull()
        val currentVal = currentInput.toDoubleOrNull() ?: 0.0
        val valid = title.trim().isNotBlank() &&
            targetVal != null && targetVal > 0.0 &&
            InputSanitizers.isValidIsoDate(deadline, allowBlank = true)

        AlertDialog(
            onDismissRequest = { showGoalDialog = false; editingGoal = null },
            title = { Text(if (existing == null) strings.os.newGoalButton else strings.editButton) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.notesLabel) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(strings.groupCategory) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetInput,
                            onValueChange = { targetInput = InputSanitizers.filterDecimalInput(it) },
                            label = { Text(strings.os.targetValueLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("goal_target_input")
                        )
                        OutlinedTextField(
                            value = currentInput,
                            onValueChange = { currentInput = InputSanitizers.filterDecimalInput(it) },
                            label = { Text(strings.os.currentValueLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it.take(16) },
                        label = { Text(strings.os.unitLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DatePickerField(
                        value = deadline,
                        onValueChange = { deadline = it },
                        label = strings.os.deadlineLabel,
                        allowBlank = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "goal_deadline_picker"
                    )
                    OutlinedTextField(
                        value = linkedCat,
                        onValueChange = { linkedCat = it },
                        label = { Text(strings.os.linkedCategoryLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.customTrackerTables.isNotEmpty()) {
                        val selectedTitle = state.customTrackerTables.firstOrNull { it.id == linkedTrackerId }?.title ?: "—"
                        ExposedDropdownMenuBox(
                            expanded = trackerMenuExpanded,
                            onExpandedChange = { trackerMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedTitle,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.os.linkedTrackerLabel) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = trackerMenuExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = trackerMenuExpanded,
                                onDismissRequest = { trackerMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("—") },
                                    onClick = { linkedTrackerId = ""; trackerMenuExpanded = false }
                                )
                                state.customTrackerTables.forEach { tbl ->
                                    DropdownMenuItem(
                                        text = { Text(tbl.title) },
                                        onClick = { linkedTrackerId = tbl.id; trackerMenuExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = valid,
                    onClick = {
                        val base = existing ?: Goal(title = title.trim())
                        onUpsertGoal(
                            base.copy(
                                title = title.trim(),
                                description = description.trim(),
                                category = category.trim().ifBlank { "Personal" },
                                targetValue = targetVal ?: 100.0,
                                currentValue = currentVal.coerceAtLeast(0.0),
                                unit = unit.trim().ifBlank { "%" },
                                deadline = deadline.trim(),
                                linkedTodoCategory = linkedCat.trim(),
                                linkedTrackerId = linkedTrackerId
                            )
                        )
                        showGoalDialog = false
                        editingGoal = null
                    },
                    modifier = Modifier.testTag("save_goal_button")
                ) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false; editingGoal = null }) { Text(strings.cancelButton) }
            }
        )
    }

    logProgressTarget?.let { target ->
        var deltaInput by remember(target.id) { mutableStateOf("10") }
        var noteInput by remember(target.id) { mutableStateOf("") }
        val deltaVal = deltaInput.toDoubleOrNull()
        AlertDialog(
            onDismissRequest = { logProgressTarget = null },
            title = { Text("${strings.os.logProgressButton}: ${target.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deltaInput,
                        onValueChange = { deltaInput = InputSanitizers.filterDecimalInput(it) },
                        label = { Text("+ ${target.unit}") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_progress_delta_input")
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text(strings.notesLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = deltaVal != null && deltaVal > 0.0,
                    onClick = {
                        onLogGoalProgress(target, deltaVal ?: 0.0, noteInput)
                        logProgressTarget = null
                    },
                    modifier = Modifier.testTag("confirm_log_progress_button")
                ) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { logProgressTarget = null }) { Text(strings.cancelButton) }
            }
        )
    }

    addMilestoneTarget?.let { target ->
        var msTitle by remember(target.id) { mutableStateOf("") }
        var thresholdInput by remember(target.id) { mutableStateOf("") }
        val existingCount = state.goalMilestones.count { it.goalId == target.id }
        AlertDialog(
            onDismissRequest = { addMilestoneTarget = null },
            title = { Text(strings.os.addMilestoneButton) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = msTitle,
                        onValueChange = { msTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("milestone_title_input")
                    )
                    OutlinedTextField(
                        value = thresholdInput,
                        onValueChange = { thresholdInput = InputSanitizers.filterDecimalInput(it) },
                        label = { Text("${strings.os.targetValueLabel} (${target.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = msTitle.trim().isNotBlank(),
                    onClick = {
                        onUpsertMilestone(
                            GoalMilestone(
                                goalId = target.id,
                                title = msTitle.trim(),
                                targetThreshold = thresholdInput.toDoubleOrNull() ?: 0.0,
                                sortOrder = existingCount
                            )
                        )
                        addMilestoneTarget = null
                    },
                    modifier = Modifier.testTag("save_milestone_button")
                ) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { addMilestoneTarget = null }) { Text(strings.cancelButton) }
            }
        )
    }

    pendingDeleteGoal?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.title,
            onConfirm = { onDeleteGoal(target.id); pendingDeleteGoal = null },
            onDismiss = { pendingDeleteGoal = null }
        )
    }
}

private fun formatNum(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString()
    else String.format(Locale.US, "%.1f", value)
}
