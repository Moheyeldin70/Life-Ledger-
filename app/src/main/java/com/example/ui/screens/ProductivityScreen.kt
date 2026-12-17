package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.model.PlannerBlock
import com.example.data.model.TodoItem
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InputSanitizers
import com.example.ui.components.SectionCard
import com.example.ui.components.TimePickerField
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductivityScreen(
    state: LifeLedgerUiState,
    openAddTodoDialogInitially: Boolean = false,
    onConsumedInitialDialog: () -> Unit = {},
    onUpsertTodo: (TodoItem) -> Unit,
    onToggleTodo: (TodoItem) -> Unit,
    onDeleteTodo: (TodoItem) -> Unit,
    onUpsertPlannerBlock: (PlannerBlock) -> Unit,
    onTogglePlannerBlock: (PlannerBlock) -> Unit,
    onDeletePlannerBlock: (PlannerBlock) -> Unit
) {
    val strings = LocalAppStrings.current
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = To-Do, 1 = Planner
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var plannerSubView by remember { mutableStateOf("Daily") } // Daily, Weekly, Exam

    var editingTodo by remember { mutableStateOf<TodoItem?>(null) }
    var showTodoDialog by remember { mutableStateOf(openAddTodoDialogInitially) }
    if (openAddTodoDialogInitially) {
        onConsumedInitialDialog()
    }

    var editingBlock by remember { mutableStateOf<PlannerBlock?>(null) }
    var showPlannerDialog by remember { mutableStateOf(false) }

    var pendingDeleteTodo by remember { mutableStateOf<TodoItem?>(null) }
    var pendingDeleteBlock by remember { mutableStateOf<PlannerBlock?>(null) }

    val categories = listOf("Study", "Finance", "Teaching", "Health", "Travel", "Personal")

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (modeIndex == 0) {
                        editingTodo = null
                        showTodoDialog = true
                    } else {
                        editingBlock = null
                        showPlannerDialog = true
                    }
                },
                modifier = Modifier.testTag("productivity_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addButton)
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
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = modeIndex == 0,
                        onClick = { modeIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("tab_todo_manager")
                    ) { Text(strings.todoManager) }
                    SegmentedButton(
                        selected = modeIndex == 1,
                        onClick = { modeIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("tab_planner_view")
                    ) { Text(strings.plannerView) }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (modeIndex == 0) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == "ALL",
                            onClick = { selectedCategory = "ALL" },
                            label = { Text(strings.allFilter) }
                        )
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                val filtered = state.todos.filter { item ->
                    val matchesCat = selectedCategory == "ALL" || item.category.equals(selectedCategory, ignoreCase = true)
                    val matchesSearch = searchQuery.isBlank() ||
                        item.title.contains(searchQuery, ignoreCase = true) ||
                        item.notes.contains(searchQuery, ignoreCase = true)
                    matchesCat && matchesSearch
                }

                if (filtered.isEmpty()) {
                    item { EmptyStateCard(strings.emptyStateMessage) }
                } else {
                    items(filtered, key = { it.id }) { item ->
                        val priorityColor = when (item.priority) {
                            "High" -> CrimsonError
                            "Medium" -> WarmAmberSecondary
                            else -> EmeraldSuccess
                        }
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onToggleTodo(item) }) {
                                    Icon(
                                        imageVector = if (item.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = item.title,
                                        tint = if (item.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            color = priorityColor.copy(alpha = 0.14f),
                                            shape = MaterialTheme.shapes.small
                                        ) {
                                            Text(
                                                text = item.priority,
                                                color = priorityColor,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "${item.category} ${if (item.dueDate.isNotBlank()) "• ${item.dueDate}" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (item.notes.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { editingTodo = item; showTodoDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                }
                                IconButton(onClick = { pendingDeleteTodo = item }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Daily" to strings.dailyView, "Weekly" to strings.weeklyView, "Exam" to strings.examView).forEach { (key, label) ->
                            FilterChip(
                                selected = plannerSubView == key,
                                onClick = { plannerSubView = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                val filteredBlocks = state.plannerBlocks.filter { b ->
                    val matchesType = plannerSubView == "Weekly" || b.viewType.equals(plannerSubView, ignoreCase = true)
                    val matchesQ = searchQuery.isBlank() || b.title.contains(searchQuery, ignoreCase = true) || b.subjectOrTag.contains(searchQuery, ignoreCase = true)
                    matchesType && matchesQ
                }

                if (filteredBlocks.isEmpty()) {
                    item { EmptyStateCard(strings.emptyStateMessage) }
                } else {
                    items(filteredBlocks, key = { it.id }) { block ->
                        SectionCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onTogglePlannerBlock(block) }) {
                                    Icon(
                                        imageVector = if (block.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = block.title,
                                        tint = if (block.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(block.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${block.date} • ${block.startTime}–${block.endTime} • ${block.subjectOrTag} (${block.viewType})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (block.notes.isNotBlank()) {
                                        Text(block.notes, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                IconButton(onClick = { editingBlock = block; showPlannerDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                }
                                IconButton(onClick = { pendingDeleteBlock = block }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showTodoDialog) {
        TodoEditorDialog(
            initial = editingTodo,
            categories = categories,
            onDismiss = { showTodoDialog = false },
            onSave = {
                onUpsertTodo(it)
                showTodoDialog = false
            }
        )
    }

    if (showPlannerDialog) {
        PlannerEditorDialog(
            initial = editingBlock,
            defaultViewType = plannerSubView,
            onDismiss = { showPlannerDialog = false },
            onSave = {
                onUpsertPlannerBlock(it)
                showPlannerDialog = false
            }
        )
    }

    pendingDeleteTodo?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.title,
            onConfirm = { onDeleteTodo(target); pendingDeleteTodo = null },
            onDismiss = { pendingDeleteTodo = null }
        )
    }

    pendingDeleteBlock?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.title,
            onConfirm = { onDeletePlannerBlock(target); pendingDeleteBlock = null },
            onDismiss = { pendingDeleteBlock = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodoEditorDialog(
    initial: TodoItem?,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (TodoItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Personal") }
    var priority by remember { mutableStateOf(initial?.priority ?: "Medium") }
    var dueDate by remember { mutableStateOf(initial?.dueDate ?: today) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addTask else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.productLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DatePickerField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = strings.dayLabel,
                    allowBlank = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "todo_due_date_input"
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("High", "Medium", "Low").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesLabel) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && InputSanitizers.isValidIsoDate(dueDate, allowBlank = true),
                onClick = {
                    val base = initial ?: TodoItem(title = title.trim())
                    onSave(base.copy(title = title.trim(), category = category, priority = priority, dueDate = dueDate.trim(), notes = notes.trim()))
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}

@Composable
private fun PlannerEditorDialog(
    initial: PlannerBlock?,
    defaultViewType: String,
    onDismiss: () -> Unit,
    onSave: (PlannerBlock) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: today) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "10:30") }
    var subject by remember { mutableStateOf(initial?.subjectOrTag ?: "Study") }
    var viewType by remember { mutableStateOf(initial?.viewType ?: defaultViewType) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.plannerView else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DatePickerField(
                    value = date,
                    onValueChange = { date = it },
                    label = strings.dayLabel,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "planner_date_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimePickerField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = "Start",
                        modifier = Modifier.weight(1f),
                        testTag = "planner_start_time_input"
                    )
                    TimePickerField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = "End",
                        modifier = Modifier.weight(1f),
                        testTag = "planner_end_time_input"
                    )
                }
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Tag / Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Daily", "Weekly", "Exam").forEach { vt ->
                        FilterChip(selected = viewType == vt, onClick = { viewType = vt }, label = { Text(vt) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesLabel) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() &&
                    InputSanitizers.isValidIsoDate(date) &&
                    InputSanitizers.isValidTime24(startTime) &&
                    InputSanitizers.isValidTime24(endTime),
                onClick = {
                    val base = initial ?: PlannerBlock(date = date, startTime = startTime, endTime = endTime, title = title)
                    onSave(base.copy(title = title.trim(), date = date.trim(), startTime = startTime.trim(), endTime = endTime.trim(), subjectOrTag = subject.trim(), viewType = viewType, notes = notes.trim()))
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
