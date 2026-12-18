package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.OrganizationCodec
import com.example.data.model.PlannerBlock
import com.example.data.model.PlannerViewStyle
import com.example.data.model.TodoGroupMode
import com.example.data.model.TodoItem
import com.example.data.model.TodoSortMode
import com.example.data.model.TodoSubtask
import com.example.data.model.TodoViewStyle
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.UserSettings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.DatePickerField
import com.example.ui.components.InputSanitizers
import com.example.ui.components.MoveUpDownButtons
import com.example.ui.components.RenameItemDialog
import com.example.ui.components.TimePickerField
import com.example.ui.components.VoiceInputUiState
import com.example.ui.components.VoiceMicIconButton
import com.example.ui.components.VoiceStatusBanner
import com.example.ui.components.rememberVoiceInputController
import com.example.ui.theme.CrimsonError
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodoEditorDialog(
    initial: TodoItem?,
    categories: List<String>,
    language: AppLanguage = AppLanguage.EN,
    onAddCategory: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (TodoItem) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var titleVoiceBase by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initial?.category ?: categories.firstOrNull() ?: "Personal") }
    var priority by remember { mutableStateOf(initial?.priority ?: "Medium") }
    var dueDate by remember { mutableStateOf(initial?.dueDate ?: today) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var newCategoryText by remember { mutableStateOf("") }
    var newSubtaskText by remember { mutableStateOf("") }
    val subtasks = remember(initial?.id) {
        mutableStateListOf<TodoSubtask>().apply {
            if (initial != null) addAll(OrganizationCodec.parseSubtasksJson(initial.subtasksJson))
        }
    }

    val titleVoiceController = rememberVoiceInputController(
        language = language,
        onTranscriptUpdate = { transcript, _ ->
            title = if (titleVoiceBase.isBlank()) transcript else "$titleVoiceBase $transcript"
        }
    )

    val allCategoryChoices = remember(categories, category) {
        (categories + category).filter { it.isNotBlank() }.distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addTask else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(strings.productLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("todo_title_input")
                    )
                    VoiceMicIconButton(
                        controller = titleVoiceController.copy(
                            onToggle = {
                                if (titleVoiceController.state !is VoiceInputUiState.Recording &&
                                    titleVoiceController.state !is VoiceInputUiState.Transcribing
                                ) {
                                    titleVoiceBase = title.trim()
                                }
                                titleVoiceController.onToggle()
                            }
                        ),
                        testTag = "todo_voice_mic_button"
                    )
                }
                VoiceStatusBanner(controller = titleVoiceController)
                DatePickerField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = strings.dayLabel,
                    allowBlank = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "todo_due_date_input"
                )
                Text(strings.manageCategoriesLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    allCategoryChoices.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newCategoryText,
                        onValueChange = { newCategoryText = it },
                        label = { Text(strings.addCustomTypeLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = newCategoryText.trim().isNotBlank(),
                        onClick = {
                            val trimmed = newCategoryText.trim()
                            onAddCategory(trimmed)
                            category = trimmed
                            newCategoryText = ""
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = strings.addButton)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "High" to strings.priorityHigh,
                        "Medium" to strings.priorityMedium,
                        "Low" to strings.priorityLow
                    ).forEach { (key, label) ->
                        FilterChip(selected = priority == key, onClick = { priority = key }, label = { Text(label) })
                    }
                }

                HorizontalDivider()
                Text(strings.subtasksLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                subtasks.forEachIndexed { idx, sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = sub.done,
                            onCheckedChange = { checked ->
                                subtasks[idx] = sub.copy(done = checked)
                            }
                        )
                        Text(
                            text = sub.title,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { subtasks.removeAt(idx) }) {
                            Icon(Icons.Filled.Close, contentDescription = strings.deleteButton, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newSubtaskText,
                        onValueChange = { newSubtaskText = it },
                        label = { Text(strings.addSubtaskHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("todo_add_subtask_input")
                    )
                    IconButton(
                        enabled = newSubtaskText.trim().isNotBlank(),
                        onClick = {
                            subtasks.add(TodoSubtask(id = UUID.randomUUID().toString(), title = newSubtaskText.trim(), done = false))
                            newSubtaskText = ""
                        },
                        modifier = Modifier.testTag("todo_add_subtask_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = strings.addButton)
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.notesLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && InputSanitizers.isValidIsoDate(dueDate, allowBlank = true),
                onClick = {
                    val base = initial ?: TodoItem(title = title.trim())
                    onSave(
                        base.copy(
                            title = title.trim(),
                            category = category.trim().ifBlank { "Personal" },
                            priority = priority,
                            dueDate = dueDate.trim(),
                            subtasksJson = OrganizationCodec.encodeSubtasksJson(subtasks),
                            notes = notes.trim(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.testTag("todo_save_button")
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerEditorDialog(
    initial: PlannerBlock?,
    defaultViewType: String,
    availableTags: List<String>,
    availableViewTypes: List<String>,
    onAddTag: (String) -> Unit,
    onAddViewType: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (PlannerBlock) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: today) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "10:30") }
    var subject by remember { mutableStateOf(initial?.subjectOrTag ?: availableTags.firstOrNull() ?: "General") }
    var viewType by remember { mutableStateOf(initial?.viewType ?: defaultViewType) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var newViewText by remember { mutableStateOf("") }

    val tagChoices = remember(availableTags, subject) { (availableTags + subject).filter { it.isNotBlank() }.distinct() }
    val viewChoices = remember(availableViewTypes, viewType) { (availableViewTypes + viewType).filter { it.isNotBlank() }.distinct() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.plannerView else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.productLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("planner_title_input")
                )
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
                        label = strings.startDateLabel,
                        modifier = Modifier.weight(1f),
                        testTag = "planner_start_time_input"
                    )
                    TimePickerField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = strings.finishDateLabel,
                        modifier = Modifier.weight(1f),
                        testTag = "planner_end_time_input"
                    )
                }
                Text(strings.managePlannerTagsLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tagChoices.forEach { tag ->
                        FilterChip(selected = subject == tag, onClick = { subject = tag }, label = { Text(tag) })
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(strings.customSubjectHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(strings.plannerViewTypesLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    viewChoices.forEach { vt ->
                        FilterChip(selected = viewType == vt, onClick = { viewType = vt }, label = { Text(vt) })
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newViewText,
                        onValueChange = { newViewText = it },
                        label = { Text(strings.addCustomTypeLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = newViewText.trim().isNotBlank(),
                        onClick = {
                            val trimmed = newViewText.trim()
                            onAddViewType(trimmed)
                            viewType = trimmed
                            newViewText = ""
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = strings.addButton)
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
                    val cleanTag = subject.trim().ifBlank { "General" }
                    if (cleanTag !in availableTags) onAddTag(cleanTag)
                    val base = initial ?: PlannerBlock(date = date, startTime = startTime, endTime = endTime, title = title)
                    onSave(
                        base.copy(
                            title = title.trim(),
                            date = date.trim(),
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            subjectOrTag = cleanTag,
                            viewType = viewType.trim().ifBlank { "Daily" },
                            notes = notes.trim(),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.testTag("planner_save_button")
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizeProductivitySheet(
    settings: UserSettings,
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
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newCategory by remember { mutableStateOf("") }
    var newTag by remember { mutableStateOf("") }
    var newViewType by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<Triple<String, String, (String) -> Unit>?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.customizeProductivityTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            // To-Do defaults
            Text(strings.todoManager, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(strings.sortByLabel, style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TodoSortMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.todoSortMode == mode,
                        onClick = { onSetTodoSortMode(mode) },
                        label = { Text(sortModeLabel(mode, strings)) }
                    )
                }
            }
            Text(strings.groupByLabel, style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TodoGroupMode.entries.forEach { gm ->
                    FilterChip(
                        selected = settings.todoGroupMode == gm,
                        onClick = { onSetTodoGroupMode(gm) },
                        label = { Text(groupModeLabel(gm, strings)) }
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    TodoViewStyle.CARDS to strings.viewCards,
                    TodoViewStyle.COMPACT to strings.viewCompactLabel,
                    TodoViewStyle.BOARD to strings.viewBoardLabel
                ).forEach { (vs, label) ->
                    FilterChip(
                        selected = settings.todoViewStyle == vs,
                        onClick = { onSetTodoViewStyle(vs) },
                        label = { Text(label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.showCompletedLabel)
                Switch(checked = settings.todoShowCompleted, onCheckedChange = onSetTodoShowCompleted)
            }

            HorizontalDivider()

            // Manage To-Do Categories (Reorder, Rename, Delete, Add)
            Text(strings.manageCategoriesLabel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            val cats = settings.customTodoCategories()
            cats.forEachIndexed { idx, cat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(cat, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    MoveUpDownButtons(
                        canMoveUp = idx > 0,
                        canMoveDown = idx < cats.lastIndex,
                        onMoveUp = { onMoveTodoCategory(cat, -1) },
                        onMoveDown = { onMoveTodoCategory(cat, 1) }
                    )
                    IconButton(onClick = {
                        renameTarget = Triple(strings.renameLabel, cat) { next -> onRenameTodoCategory(cat, next) }
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                    }
                    if (cats.size > 1) {
                        IconButton(onClick = { onDeleteTodoCategory(cat) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newCategory,
                    onValueChange = { newCategory = it },
                    label = { Text(strings.addCustomTypeLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("add_todo_category_input")
                )
                IconButton(
                    enabled = newCategory.trim().isNotBlank(),
                    onClick = { onAddTodoCategory(newCategory); newCategory = "" },
                    modifier = Modifier.testTag("add_todo_category_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addButton)
                }
            }

            HorizontalDivider()

            // Planner defaults & Tags & Views
            Text(strings.plannerView, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    PlannerViewStyle.CARDS to strings.viewCards,
                    PlannerViewStyle.SCHEDULE to strings.viewSchedule,
                    PlannerViewStyle.TABLE to strings.viewTable
                ).forEach { (pv, label) ->
                    FilterChip(
                        selected = settings.plannerViewStyle == pv,
                        onClick = { onSetPlannerViewStyle(pv) },
                        label = { Text(label) }
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TodoSortMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.plannerSortMode == mode,
                        onClick = { onSetPlannerSortMode(mode) },
                        label = { Text(sortModeLabel(mode, strings)) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.showCompletedLabel)
                Switch(checked = settings.plannerShowCompleted, onCheckedChange = onSetPlannerShowCompleted)
            }

            Text(strings.managePlannerTagsLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            val tags = settings.customPlannerTags()
            tags.forEach { tag ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tag, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        renameTarget = Triple(strings.renameLabel, tag) { next -> onRenamePlannerTag(tag, next) }
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                    }
                    if (tags.size > 1) {
                        IconButton(onClick = { onDeletePlannerTag(tag) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newTag,
                    onValueChange = { newTag = it },
                    label = { Text(strings.addCustomTypeLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(enabled = newTag.trim().isNotBlank(), onClick = { onAddPlannerTag(newTag); newTag = "" }) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addButton)
                }
            }

            Text(strings.plannerViewTypesLabel, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            val views = settings.customPlannerViewTypes()
            views.forEach { vt ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(vt, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        renameTarget = Triple(strings.renameLabel, vt) { next -> onRenamePlannerViewType(vt, next) }
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                    }
                    if (views.size > 1) {
                        IconButton(onClick = { onDeletePlannerViewType(vt) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newViewType,
                    onValueChange = { newViewType = it },
                    label = { Text(strings.addCustomTypeLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(enabled = newViewType.trim().isNotBlank(), onClick = { onAddPlannerViewType(newViewType); newViewType = "" }) {
                    Icon(Icons.Filled.Add, contentDescription = strings.addButton)
                }
            }

            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(strings.resetOrderButton)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    renameTarget?.let { (dialogTitle, initialVal, applyFn) ->
        RenameItemDialog(
            title = dialogTitle,
            initialValue = initialVal,
            onDismiss = { renameTarget = null },
            onConfirm = { newVal ->
                applyFn(newVal)
                renameTarget = null
            }
        )
    }
}

fun sortModeLabel(mode: TodoSortMode, strings: com.example.i18n.AppStrings): String = when (mode) {
    TodoSortMode.CUSTOM -> strings.sortCustomOrder
    TodoSortMode.PINNED -> strings.sortPinnedFirst
    TodoSortMode.PRIORITY -> strings.sortPriority
    TodoSortMode.DUE_DATE -> strings.sortDueDate
    TodoSortMode.TITLE -> strings.sortTitle
    TodoSortMode.STATUS -> strings.sortStatus
}

fun groupModeLabel(mode: TodoGroupMode, strings: com.example.i18n.AppStrings): String = when (mode) {
    TodoGroupMode.NONE -> strings.groupNone
    TodoGroupMode.CATEGORY -> strings.groupCategory
    TodoGroupMode.PRIORITY -> strings.groupPriority
    TodoGroupMode.DATE -> strings.groupDate
    TodoGroupMode.STATUS -> strings.groupStatus
}
