package com.example.ui.screens.trackers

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.model.PinnedItem
import com.example.data.model.TutoringSession
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencySelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InputSanitizers
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.SectionCard
import com.example.ui.components.SpreadsheetTableCard
import com.example.ui.components.TimePickerField
import com.example.ui.components.TrackerViewMode
import com.example.ui.components.TrackerViewSwitcher
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TutoringScreen(
    state: LifeLedgerUiState,
    onUpsert: (TutoringSession) -> Unit,
    onDelete: (TutoringSession) -> Unit,
    onLoadTemplate: () -> Unit = {},
    onTogglePin: (PinnedItem) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val fallbackCur = state.settings.defaultCurrency.ifBlank { "EGP" }
    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }
    var viewMode by remember { mutableStateOf(TrackerViewMode.CARDS) }
    var selectedDay by remember { mutableIntStateOf(-1) } // -1 = All
    var editingSession by remember { mutableStateOf<TutoringSession?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TutoringSession?>(null) }

    val filtered = state.tutoringSessions.filter { selectedDay == -1 || it.dayOfWeek == selectedDay }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingSession = null; showDialog = true },
                modifier = Modifier.testTag("add_tutoring_fab")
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
            if (state.conflictingSessionIds.isNotEmpty()) {
                item {
                    SectionCard(containerColor = CrimsonError.copy(alpha = 0.12f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonError)
                            Text(strings.conflictDetected, color = CrimsonError, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }

            item {
                TrackerViewSwitcher(
                    selectedMode = viewMode,
                    availableModes = listOf(TrackerViewMode.CARDS, TrackerViewMode.TABLE, TrackerViewMode.SCHEDULE),
                    onSelectMode = { viewMode = it }
                )
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedDay == -1, onClick = { selectedDay = -1 }, label = { Text(strings.allFilter) })
                    strings.dayNamesShort.forEachIndexed { idx, label ->
                        FilterChip(selected = selectedDay == idx, onClick = { selectedDay = idx }, label = { Text(label) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(strings.emptyStateMessage) }
                if (state.tutoringSessions.isEmpty()) {
                    item {
                        OutlinedButton(
                            onClick = onLoadTemplate,
                            modifier = Modifier.fillMaxWidth().testTag("load_tutoring_template_button")
                        ) {
                            Text(strings.loadTemplateButton)
                        }
                    }
                }
            } else if (viewMode == TrackerViewMode.TABLE) {
                item {
                    SpreadsheetTableCard(
                        headers = listOf("Day", "Time", "Student / Block", "Subject", "Fee", "Status"),
                        rows = filtered.map { s ->
                            val dayName = strings.dayNamesShort.getOrElse(s.dayOfWeek) { "D${s.dayOfWeek}" }
                            val feeLabel = if (s.isFreeBlock || s.feeAmount <= 0) "-" else "${s.feeAmount.toInt()} ${s.currency.ifBlank { fallbackCur }}"
                            listOf(
                                dayName,
                                "${s.startTime}-${s.endTime}",
                                if (s.isFreeBlock) strings.freeTimeSlot else s.studentName,
                                s.subject,
                                feeLabel,
                                s.status
                            )
                        },
                        onRowClick = { idx ->
                            filtered.getOrNull(idx)?.let { editingSession = it; showDialog = true }
                        }
                    )
                }
            } else if (viewMode == TrackerViewMode.SCHEDULE) {
                val grouped = filtered.groupBy { it.dayOfWeek }.toSortedMap()
                items(grouped.keys.toList(), key = { it }) { dayIdx ->
                    val dayName = strings.dayNamesShort.getOrElse(dayIdx) { "Day $dayIdx" }
                    val daySessions = grouped[dayIdx].orEmpty()
                    SectionCard {
                        Text(dayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        daySessions.forEach { s ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${s.startTime}–${s.endTime}", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = if (s.isFreeBlock) strings.freeTimeSlot else listOf(s.studentName, s.subject).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                                )
                                IconButton(onClick = { editingSession = s; showDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                }
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { session ->
                    val hasConflict = state.conflictingSessionIds.contains(session.id)
                    val dayName = strings.dayNamesShort.getOrElse(session.dayOfWeek) { "" }
                    val cur = session.currency.ifBlank { fallbackCur }
                    SectionCard(
                        containerColor = when {
                            hasConflict -> CrimsonError.copy(alpha = 0.08f)
                            session.isFreeBlock -> EmeraldSuccess.copy(alpha = 0.08f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (session.isFreeBlock) EmeraldSuccess.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = "$dayName • ${session.startTime}–${session.endTime}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (hasConflict) {
                                        Text(strings.conflictDetected, style = MaterialTheme.typography.labelSmall, color = CrimsonError)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (session.isFreeBlock) strings.freeTimeSlot else session.studentName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val subParts = buildList {
                                    if (session.subject.isNotBlank()) add(session.subject)
                                    add(session.status)
                                    if (!session.isFreeBlock && session.feeAmount > 0) add("${session.feeAmount.toInt()} $cur")
                                }
                                Text(
                                    text = subParts.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                val nextStatus = when (session.status) {
                                    "UPCOMING" -> "COMPLETED"
                                    "COMPLETED" -> "CANCELLED"
                                    else -> "UPCOMING"
                                }
                                onUpsert(session.copy(status = nextStatus))
                            }) {
                                Surface(
                                    color = (if (session.status == "COMPLETED") EmeraldSuccess else WarmAmberSecondary).copy(alpha = 0.14f),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(session.status.take(4), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp))
                                }
                            }
                            PinToggleIconButton(
                                isPinned = "tutoring:${session.id}" in pinnedKeys,
                                onToggle = {
                                    onTogglePin(
                                        PinnedItem(
                                            key = "tutoring:${session.id}",
                                            kind = "TUTORING",
                                            targetTab = "TRACKERS",
                                            trackerRoute = "TUTORING",
                                            targetId = session.id,
                                            title = if (session.isFreeBlock) strings.freeTimeSlot else session.studentName,
                                            subtitle = "$dayName • ${session.startTime}–${session.endTime}"
                                        )
                                    )
                                }
                            )
                            IconButton(onClick = { editingSession = session; showDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                            }
                            IconButton(onClick = { pendingDelete = session }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showDialog) {
        TutoringDialog(
            initial = editingSession,
            dayNames = strings.dayNamesShort,
            freeLabel = strings.freeTimeSlot,
            defaultCurrency = fallbackCur,
            onDismiss = { showDialog = false },
            onSave = { onUpsert(it); showDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.studentName.ifBlank { target.startTime },
            onConfirm = { onDelete(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TutoringDialog(
    initial: TutoringSession?,
    dayNames: List<String>,
    freeLabel: String,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (TutoringSession) -> Unit
) {
    val strings = LocalAppStrings.current
    var dayOfWeek by remember { mutableIntStateOf(initial?.dayOfWeek ?: 0) }
    var startTime by remember { mutableStateOf(initial?.startTime?.takeIf { InputSanitizers.isValidTime24(it) } ?: "18:00") }
    var endTime by remember { mutableStateOf(initial?.endTime?.takeIf { InputSanitizers.isValidTime24(it) } ?: "19:00") }
    var studentName by remember { mutableStateOf(initial?.studentName ?: "") }
    var subject by remember { mutableStateOf(initial?.subject ?: "") }
    var fee by remember { mutableStateOf(if (initial != null && initial.feeAmount > 0) initial.feeAmount.toString() else "") }
    var currency by remember { mutableStateOf(initial?.currency ?: defaultCurrency) }
    var isFree by remember { mutableStateOf(initial?.isFreeBlock ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.trackerTutoringTitle else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayNames.forEachIndexed { idx, label ->
                        FilterChip(selected = dayOfWeek == idx, onClick = { dayOfWeek = idx }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimePickerField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = "Start",
                        modifier = Modifier.weight(1f),
                        testTag = "tutoring_start_time_input"
                    )
                    TimePickerField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = "End",
                        modifier = Modifier.weight(1f),
                        testTag = "tutoring_end_time_input"
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFree, onCheckedChange = { isFree = it })
                    Text(freeLabel)
                }
                if (!isFree) {
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = fee,
                            onValueChange = { fee = InputSanitizers.filterDecimalInput(it, 10) },
                            label = { Text("Fee") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        CurrencySelectorField(
                            value = currency,
                            onValueChange = { currency = it },
                            label = strings.currencyLabel,
                            modifier = Modifier.weight(1f),
                            testTag = "tutoring_currency_select"
                        )
                    }
                }
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = (isFree || studentName.isNotBlank()) &&
                    InputSanitizers.isValidTime24(startTime) &&
                    InputSanitizers.isValidTime24(endTime),
                onClick = {
                    val base = initial ?: TutoringSession(dayOfWeek = dayOfWeek, startTime = startTime, endTime = endTime, studentName = studentName)
                    onSave(
                        base.copy(
                            dayOfWeek = dayOfWeek,
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            studentName = if (isFree) freeLabel else studentName.trim(),
                            subject = subject.trim(),
                            isFreeBlock = isFree,
                            feeAmount = if (isFree) 0.0 else (fee.toDoubleOrNull() ?: 0.0),
                            currency = currency.trim().ifBlank { defaultCurrency }
                        )
                    )
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
