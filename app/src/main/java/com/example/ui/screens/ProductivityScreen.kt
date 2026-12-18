package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.OrganizationCodec
import com.example.data.model.PinnedItem
import com.example.data.model.PlannerBlock
import com.example.data.model.PlannerViewStyle
import com.example.data.model.TodoGroupMode
import com.example.data.model.TodoItem
import com.example.data.model.TodoSortMode
import com.example.data.model.TodoViewStyle
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MoveUpDownButtons
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.RenameItemDialog
import com.example.ui.components.SectionCard
import com.example.ui.components.SpreadsheetTableCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductivityScreen(
    state: LifeLedgerUiState,
    openAddTodoDialogInitially: Boolean = false,
    onConsumedInitialDialog: () -> Unit = {},
    onUpsertTodo: (TodoItem) -> Unit,
    onToggleTodo: (TodoItem) -> Unit,
    onToggleTodoSubtask: (TodoItem, String) -> Unit,
    onDuplicateTodo: (TodoItem) -> Unit,
    onMoveTodoOrder: (List<String>, String, Int) -> Unit,
    onClearCompletedTodos: () -> Unit,
    onDeleteTodo: (TodoItem) -> Unit,
    onUpsertPlannerBlock: (PlannerBlock) -> Unit,
    onTogglePlannerBlock: (PlannerBlock) -> Unit,
    onDuplicatePlannerBlock: (PlannerBlock) -> Unit,
    onMovePlannerOrder: (List<String>, String, Int) -> Unit,
    onClearCompletedPlannerBlocks: () -> Unit,
    onDeletePlannerBlock: (PlannerBlock) -> Unit,
    onTogglePin: (PinnedItem) -> Unit,
    onSetTodoSortMode: (TodoSortMode) -> Unit,
    onSetTodoGroupMode: (TodoGroupMode) -> Unit,
    onSetTodoViewStyle: (TodoViewStyle) -> Unit,
    onSetTodoShowCompleted: (Boolean) -> Unit,
    onSetPlannerSortMode: (TodoSortMode) -> Unit,
    onSetPlannerViewStyle: (PlannerViewStyle) -> Unit,
    onSetPlannerShowCompleted: (Boolean) -> Unit,
    onAddTodoCategory: (String) -> Unit,
    onRenameTodoCategory: (String, String) -> Unit,
    onDeleteTodoCategory: (String) -> Unit,
    onMoveTodoCategory: (String, Int) -> Unit,
    onAddPlannerTag: (String) -> Unit,
    onRenamePlannerTag: (String, String) -> Unit,
    onDeletePlannerTag: (String) -> Unit,
    onAddPlannerViewType: (String) -> Unit,
    onRenamePlannerViewType: (String, String) -> Unit,
    onDeletePlannerViewType: (String) -> Unit,
    onResetProductivityCustomization: () -> Unit
) {
    val strings = LocalAppStrings.current
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = To-Do, 1 = Planner
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var pinnedOnly by remember { mutableStateOf(false) }
    var plannerSubView by remember { mutableStateOf("ALL") }
    var selectedPlannerTag by remember { mutableStateOf("ALL") }

    var showCustomizeSheet by remember { mutableStateOf(false) }
    var editingTodo by remember { mutableStateOf<TodoItem?>(null) }
    var showTodoDialog by remember { mutableStateOf(openAddTodoDialogInitially) }
    if (openAddTodoDialogInitially) onConsumedInitialDialog()

    var editingBlock by remember { mutableStateOf<PlannerBlock?>(null) }
    var showPlannerDialog by remember { mutableStateOf(false) }

    var pendingDeleteTodo by remember { mutableStateOf<TodoItem?>(null) }
    var pendingDeleteBlock by remember { mutableStateOf<PlannerBlock?>(null) }
    var renamingTodo by remember { mutableStateOf<TodoItem?>(null) }
    var renamingBlock by remember { mutableStateOf<PlannerBlock?>(null) }

    val categories = state.settings.customTodoCategories()
    val plannerTags = state.settings.customPlannerTags()
    val plannerViews = state.settings.customPlannerViewTypes()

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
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
                    IconButton(
                        onClick = { showCustomizeSheet = true },
                        modifier = Modifier.testTag("customize_productivity_button")
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = strings.customizeProductivityTitle)
                    }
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
                // To-Do Controls Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            FilterChip(
                                selected = pinnedOnly,
                                onClick = { pinnedOnly = !pinnedOnly },
                                leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(strings.pinnedOnlyFilter) },
                                modifier = Modifier.testTag("todo_pinned_only_chip")
                            )
                            FilterChip(
                                selected = state.settings.todoShowCompleted,
                                onClick = { onSetTodoShowCompleted(!state.settings.todoShowCompleted) },
                                label = { Text(strings.showCompletedLabel) }
                            )
                        }

                        var sortMenuOpen by remember { mutableStateOf(false) }
                        var groupMenuOpen by remember { mutableStateOf(false) }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                FilterChip(
                                    selected = true,
                                    onClick = { sortMenuOpen = true },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("${strings.sortByLabel}: ${sortModeLabel(state.settings.todoSortMode, strings)}") },
                                    modifier = Modifier.testTag("todo_sort_chip")
                                )
                                DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                    TodoSortMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = { Text(sortModeLabel(mode, strings)) },
                                            onClick = {
                                                onSetTodoSortMode(mode)
                                                sortMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                            Box {
                                FilterChip(
                                    selected = state.settings.todoGroupMode != TodoGroupMode.NONE,
                                    onClick = { groupMenuOpen = true },
                                    leadingIcon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("${strings.groupByLabel}: ${groupModeLabel(state.settings.todoGroupMode, strings)}") },
                                    modifier = Modifier.testTag("todo_group_chip")
                                )
                                DropdownMenu(expanded = groupMenuOpen, onDismissRequest = { groupMenuOpen = false }) {
                                    TodoGroupMode.entries.forEach { gm ->
                                        DropdownMenuItem(
                                            text = { Text(groupModeLabel(gm, strings)) },
                                            onClick = {
                                                onSetTodoGroupMode(gm)
                                                groupMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                            listOf(
                                TodoViewStyle.CARDS to strings.viewCards,
                                TodoViewStyle.COMPACT to strings.viewCompactLabel,
                                TodoViewStyle.BOARD to strings.viewBoardLabel
                            ).forEach { (vs, label) ->
                                FilterChip(
                                    selected = state.settings.todoViewStyle == vs,
                                    onClick = { onSetTodoViewStyle(vs) },
                                    label = { Text(label) }
                                )
                            }
                            if (state.todos.any { it.isCompleted }) {
                                TextButton(onClick = onClearCompletedTodos) {
                                    Text(strings.clearCompletedButton)
                                }
                            }
                        }
                    }
                }

                val customOrderMap = state.settings.todoCustomOrder().withIndex().associate { it.value to it.index }
                val filtered = state.todos.filter { item ->
                    val matchesCat = selectedCategory == "ALL" || item.category.equals(selectedCategory, ignoreCase = true)
                    val matchesSearch = searchQuery.isBlank() ||
                        item.title.contains(searchQuery, ignoreCase = true) ||
                        item.notes.contains(searchQuery, ignoreCase = true) ||
                        item.category.contains(searchQuery, ignoreCase = true)
                    val matchesPin = !pinnedOnly || state.settings.isPinned("todo:${item.id}")
                    val matchesDone = state.settings.todoShowCompleted || !item.isCompleted
                    matchesCat && matchesSearch && matchesPin && matchesDone
                }
                val sorted = sortTodos(filtered, state.settings.todoSortMode, customOrderMap) { key ->
                    state.settings.isPinned(key)
                }
                val visibleIds = sorted.map { it.id }

                if (sorted.isEmpty()) {
                    item { EmptyStateCard(strings.emptyStateMessage) }
                } else if (state.settings.todoViewStyle == TodoViewStyle.BOARD) {
                    item {
                        val boardGroups = if (state.settings.todoGroupMode == TodoGroupMode.STATUS) {
                            sorted.groupBy { if (it.isCompleted) "Completed" else "Open" }
                        } else {
                            sorted.groupBy { it.category.ifBlank { "Personal" } }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            boardGroups.forEach { (groupName, groupItems) ->
                                SectionCard(modifier = Modifier.width(270.dp)) {
                                    Text(
                                        text = "$groupName (${groupItems.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    groupItems.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
                                                Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                                if (item.dueDate.isNotBlank()) {
                                                    Text(item.dueDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            PinToggleIconButton(
                                                isPinned = state.settings.isPinned("todo:${item.id}"),
                                                onClick = {
                                                    onTogglePin(
                                                        PinnedItem(
                                                            key = "todo:${item.id}",
                                                            kind = "TODO",
                                                            targetTab = "TASKS",
                                                            targetId = item.id,
                                                            title = item.title,
                                                            subtitle = "${item.category} ${item.dueDate}".trim()
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val grouped = groupTodos(sorted, state.settings.todoGroupMode)
                    grouped.forEach { (groupHeader, groupItems) ->
                        if (groupHeader != null) {
                            item(key = "hdr_$groupHeader") {
                                Text(
                                    text = "$groupHeader (${groupItems.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                        itemsIndexed(groupItems, key = { _, item -> item.id }) { idx, item ->
                            val isPinned = state.settings.isPinned("todo:${item.id}")
                            val priorityColor = when (item.priority) {
                                "High" -> CrimsonError
                                "Medium" -> WarmAmberSecondary
                                else -> EmeraldSuccess
                            }
                            val subtasks = OrganizationCodec.parseSubtasksJson(item.subtasksJson)
                            val doneSubs = subtasks.count { it.done }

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
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Surface(color = priorityColor.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                                                Text(
                                                    text = item.priority,
                                                    color = priorityColor,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = "${item.category}${if (item.dueDate.isNotBlank()) " • ${item.dueDate}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (subtasks.isNotEmpty()) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                    shape = MaterialTheme.shapes.small
                                                ) {
                                                    Text(
                                                        text = "$doneSubs/${subtasks.size}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (state.settings.todoViewStyle == TodoViewStyle.CARDS && item.notes.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    PinToggleIconButton(
                                        isPinned = isPinned,
                                        onClick = {
                                            onTogglePin(
                                                PinnedItem(
                                                    key = "todo:${item.id}",
                                                    kind = "TODO",
                                                    targetTab = "TASKS",
                                                    targetId = item.id,
                                                    title = item.title,
                                                    subtitle = "${item.category} ${item.dueDate}".trim()
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("pin_todo_${item.id}")
                                    )
                                }

                                if (state.settings.todoViewStyle == TodoViewStyle.CARDS && subtasks.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    subtasks.forEach { sub ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = sub.done,
                                                onCheckedChange = { onToggleTodoSubtask(item, sub.id) }
                                            )
                                            Text(
                                                text = sub.title,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    textDecoration = if (sub.done) TextDecoration.LineThrough else TextDecoration.None
                                                )
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (state.settings.todoSortMode == TodoSortMode.CUSTOM) {
                                        val globalIdx = visibleIds.indexOf(item.id)
                                        MoveUpDownButtons(
                                            canMoveUp = globalIdx > 0,
                                            canMoveDown = globalIdx in 0 until visibleIds.lastIndex,
                                            onMoveUp = { onMoveTodoOrder(visibleIds, item.id, -1) },
                                            onMoveDown = { onMoveTodoOrder(visibleIds, item.id, 1) }
                                        )
                                    }
                                    IconButton(onClick = { renamingTodo = item }) {
                                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = strings.renameLabel, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { onDuplicateTodo(item) }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = strings.duplicateLabel, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { editingTodo = item; showTodoDialog = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = strings.editButton, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { pendingDeleteTodo = item }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Planner Controls Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = plannerSubView == "ALL",
                                onClick = { plannerSubView = "ALL" },
                                label = { Text(strings.allFilter) }
                            )
                            plannerViews.forEach { vt ->
                                FilterChip(
                                    selected = plannerSubView == vt,
                                    onClick = { plannerSubView = vt },
                                    label = { Text(vt) }
                                )
                            }
                            FilterChip(
                                selected = pinnedOnly,
                                onClick = { pinnedOnly = !pinnedOnly },
                                leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(strings.pinnedOnlyFilter) }
                            )
                            FilterChip(
                                selected = state.settings.plannerShowCompleted,
                                onClick = { onSetPlannerShowCompleted(!state.settings.plannerShowCompleted) },
                                label = { Text(strings.showCompletedLabel) }
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedPlannerTag == "ALL",
                                onClick = { selectedPlannerTag = "ALL" },
                                label = { Text(strings.allFilter) }
                            )
                            plannerTags.forEach { tag ->
                                FilterChip(
                                    selected = selectedPlannerTag == tag,
                                    onClick = { selectedPlannerTag = tag },
                                    label = { Text(tag) }
                                )
                            }
                        }
                        var pSortOpen by remember { mutableStateOf(false) }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box {
                                FilterChip(
                                    selected = true,
                                    onClick = { pSortOpen = true },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("${strings.sortByLabel}: ${sortModeLabel(state.settings.plannerSortMode, strings)}") }
                                )
                                DropdownMenu(expanded = pSortOpen, onDismissRequest = { pSortOpen = false }) {
                                    listOf(TodoSortMode.CUSTOM, TodoSortMode.PINNED, TodoSortMode.DUE_DATE, TodoSortMode.TITLE, TodoSortMode.STATUS).forEach { m ->
                                        DropdownMenuItem(
                                            text = { Text(sortModeLabel(m, strings)) },
                                            onClick = { onSetPlannerSortMode(m); pSortOpen = false }
                                        )
                                    }
                                }
                            }
                            listOf(
                                PlannerViewStyle.CARDS to strings.viewCards,
                                PlannerViewStyle.SCHEDULE to strings.viewSchedule,
                                PlannerViewStyle.TABLE to strings.viewTable
                            ).forEach { (pv, label) ->
                                FilterChip(
                                    selected = state.settings.plannerViewStyle == pv,
                                    onClick = { onSetPlannerViewStyle(pv) },
                                    label = { Text(label) }
                                )
                            }
                            if (state.plannerBlocks.any { it.isCompleted }) {
                                TextButton(onClick = onClearCompletedPlannerBlocks) {
                                    Text(strings.clearCompletedButton)
                                }
                            }
                        }
                    }
                }

                val pCustomMap = state.settings.plannerCustomOrder().withIndex().associate { it.value to it.index }
                val filteredBlocks = state.plannerBlocks.filter { b ->
                    val matchesType = plannerSubView == "ALL" || b.viewType.equals(plannerSubView, ignoreCase = true)
                    val matchesTag = selectedPlannerTag == "ALL" || b.subjectOrTag.equals(selectedPlannerTag, ignoreCase = true)
                    val matchesQ = searchQuery.isBlank() ||
                        b.title.contains(searchQuery, ignoreCase = true) ||
                        b.subjectOrTag.contains(searchQuery, ignoreCase = true) ||
                        b.notes.contains(searchQuery, ignoreCase = true)
                    val matchesPin = !pinnedOnly || state.settings.isPinned("planner:${b.id}")
                    val matchesDone = state.settings.plannerShowCompleted || !b.isCompleted
                    matchesType && matchesTag && matchesQ && matchesPin && matchesDone
                }
                val sortedBlocks = sortPlannerBlocks(filteredBlocks, state.settings.plannerSortMode, pCustomMap) { key ->
                    state.settings.isPinned(key)
                }
                val visibleBlockIds = sortedBlocks.map { it.id }

                if (sortedBlocks.isEmpty()) {
                    item { EmptyStateCard(strings.emptyStateMessage) }
                } else if (state.settings.plannerViewStyle == PlannerViewStyle.TABLE) {
                    item {
                        SpreadsheetTableCard(
                            headers = listOf(strings.dayLabel, strings.habitTimeLabel, strings.productLabel, strings.managePlannerTagsLabel, strings.plannerViewTypesLabel),
                            rows = sortedBlocks.map { b ->
                                listOf(b.date, "${b.startTime}-${b.endTime}", b.title, b.subjectOrTag, b.viewType)
                            },
                            onRowClick = { rowIdx ->
                                sortedBlocks.getOrNull(rowIdx)?.let { editingBlock = it; showPlannerDialog = true }
                            }
                        )
                    }
                } else {
                    itemsIndexed(sortedBlocks, key = { _, b -> b.id }) { idx, block ->
                        val isPinned = state.settings.isPinned("planner:${block.id}")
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
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                    )
                                    Text(
                                        text = "${block.date} • ${block.startTime}–${block.endTime} • ${block.subjectOrTag} (${block.viewType})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (block.notes.isNotBlank() && state.settings.plannerViewStyle == PlannerViewStyle.CARDS) {
                                        Text(block.notes, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                PinToggleIconButton(
                                    isPinned = isPinned,
                                    onClick = {
                                        onTogglePin(
                                            PinnedItem(
                                                key = "planner:${block.id}",
                                                kind = "PLANNER",
                                                targetTab = "TASKS",
                                                targetId = block.id,
                                                title = block.title,
                                                subtitle = "${block.date} ${block.startTime}-${block.endTime}"
                                            )
                                        )
                                    },
                                    modifier = Modifier.testTag("pin_planner_${block.id}")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (state.settings.plannerSortMode == TodoSortMode.CUSTOM) {
                                    MoveUpDownButtons(
                                        canMoveUp = idx > 0,
                                        canMoveDown = idx < visibleBlockIds.lastIndex,
                                        onMoveUp = { onMovePlannerOrder(visibleBlockIds, block.id, -1) },
                                        onMoveDown = { onMovePlannerOrder(visibleBlockIds, block.id, 1) }
                                    )
                                }
                                IconButton(onClick = { renamingBlock = block }) {
                                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = strings.renameLabel, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { onDuplicatePlannerBlock(block) }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = strings.duplicateLabel, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { editingBlock = block; showPlannerDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { pendingDeleteBlock = block }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showCustomizeSheet) {
        CustomizeProductivitySheet(
            settings = state.settings,
            onSetTodoSortMode = onSetTodoSortMode,
            onSetTodoGroupMode = onSetTodoGroupMode,
            onSetTodoViewStyle = onSetTodoViewStyle,
            onSetTodoShowCompleted = onSetTodoShowCompleted,
            onSetPlannerSortMode = onSetPlannerSortMode,
            onSetPlannerViewStyle = onSetPlannerViewStyle,
            onSetPlannerShowCompleted = onSetPlannerShowCompleted,
            onAddTodoCategory = onAddTodoCategory,
            onRenameTodoCategory = onRenameTodoCategory,
            onDeleteTodoCategory = onDeleteTodoCategory,
            onMoveTodoCategory = onMoveTodoCategory,
            onAddPlannerTag = onAddPlannerTag,
            onRenamePlannerTag = onRenamePlannerTag,
            onDeletePlannerTag = onDeletePlannerTag,
            onAddPlannerViewType = onAddPlannerViewType,
            onRenamePlannerViewType = onRenamePlannerViewType,
            onDeletePlannerViewType = onDeletePlannerViewType,
            onReset = onResetProductivityCustomization,
            onDismiss = { showCustomizeSheet = false }
        )
    }

    if (showTodoDialog) {
        TodoEditorDialog(
            initial = editingTodo,
            categories = categories,
            language = state.settings.language,
            onAddCategory = onAddTodoCategory,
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
            defaultViewType = if (plannerSubView == "ALL") plannerViews.firstOrNull() ?: "Daily" else plannerSubView,
            availableTags = plannerTags,
            availableViewTypes = plannerViews,
            onAddTag = onAddPlannerTag,
            onAddViewType = onAddPlannerViewType,
            onDismiss = { showPlannerDialog = false },
            onSave = {
                onUpsertPlannerBlock(it)
                showPlannerDialog = false
            }
        )
    }

    renamingTodo?.let { target ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = target.title,
            onDismiss = { renamingTodo = null },
            onConfirm = { newTitle ->
                onUpsertTodo(target.copy(title = newTitle, updatedAt = System.currentTimeMillis()))
                renamingTodo = null
            }
        )
    }

    renamingBlock?.let { target ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = target.title,
            onDismiss = { renamingBlock = null },
            onConfirm = { newTitle ->
                onUpsertPlannerBlock(target.copy(title = newTitle, updatedAt = System.currentTimeMillis()))
                renamingBlock = null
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

private fun sortTodos(
    items: List<TodoItem>,
    mode: TodoSortMode,
    customOrder: Map<String, Int>,
    isPinned: (String) -> Boolean
): List<TodoItem> = when (mode) {
    TodoSortMode.CUSTOM -> items.sortedWith(compareBy<TodoItem> { customOrder[it.id] ?: Int.MAX_VALUE }.thenBy { it.isCompleted })
    TodoSortMode.PINNED -> items.sortedWith(compareByDescending<TodoItem> { isPinned("todo:${it.id}") }.thenBy { it.isCompleted }.thenBy { it.dueDate.ifBlank { "9999-99-99" } })
    TodoSortMode.PRIORITY -> items.sortedWith(compareBy<TodoItem> { priorityRank(it.priority) }.thenBy { it.isCompleted })
    TodoSortMode.DUE_DATE -> items.sortedBy { it.dueDate.ifBlank { "9999-99-99" } }
    TodoSortMode.TITLE -> items.sortedBy { it.title.lowercase() }
    TodoSortMode.STATUS -> items.sortedWith(compareBy<TodoItem> { it.isCompleted }.thenBy { priorityRank(it.priority) })
}

private fun priorityRank(priority: String): Int = when (priority) {
    "High" -> 0
    "Medium" -> 1
    else -> 2
}

private fun groupTodos(items: List<TodoItem>, mode: TodoGroupMode): List<Pair<String?, List<TodoItem>>> = when (mode) {
    TodoGroupMode.NONE -> listOf(null to items)
    TodoGroupMode.CATEGORY -> items.groupBy { it.category.ifBlank { "Personal" } }.entries.map { it.key to it.value }
    TodoGroupMode.PRIORITY -> items.groupBy { it.priority.ifBlank { "Medium" } }.entries.map { it.key to it.value }
    TodoGroupMode.DATE -> items.groupBy { it.dueDate.ifBlank { "No Date" } }.entries.map { it.key to it.value }
    TodoGroupMode.STATUS -> items.groupBy { if (it.isCompleted) "Completed" else "Open" }.entries.map { it.key to it.value }
}

private fun sortPlannerBlocks(
    items: List<PlannerBlock>,
    mode: TodoSortMode,
    customOrder: Map<String, Int>,
    isPinned: (String) -> Boolean
): List<PlannerBlock> = when (mode) {
    TodoSortMode.CUSTOM -> items.sortedWith(compareBy<PlannerBlock> { customOrder[it.id] ?: Int.MAX_VALUE }.thenBy { it.date }.thenBy { it.startTime })
    TodoSortMode.PINNED -> items.sortedWith(compareByDescending<PlannerBlock> { isPinned("planner:${it.id}") }.thenBy { it.date }.thenBy { it.startTime })
    TodoSortMode.DUE_DATE, TodoSortMode.PRIORITY -> items.sortedWith(compareBy<PlannerBlock> { it.date }.thenBy { it.startTime })
    TodoSortMode.TITLE -> items.sortedBy { it.title.lowercase() }
    TodoSortMode.STATUS -> items.sortedWith(compareBy<PlannerBlock> { it.isCompleted }.thenBy { it.date }.thenBy { it.startTime })
}
