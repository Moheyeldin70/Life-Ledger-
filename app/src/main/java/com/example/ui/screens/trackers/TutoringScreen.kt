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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.TutoringSession
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TutoringScreen(
    state: LifeLedgerUiState,
    onUpsert: (TutoringSession) -> Unit,
    onDelete: (TutoringSession) -> Unit
) {
    val strings = LocalAppStrings.current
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedDay == -1, onClick = { selectedDay = -1 }, label = { Text(strings.allFilter) })
                    strings.dayNamesShort.forEachIndexed { idx, label ->
                        FilterChip(selected = selectedDay == idx, onClick = { selectedDay = idx }, label = { Text(label) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(strings.emptyStateMessage) }
            } else {
                items(filtered, key = { it.id }) { session ->
                    val hasConflict = state.conflictingSessionIds.contains(session.id)
                    val dayName = strings.dayNamesShort.getOrElse(session.dayOfWeek) { "" }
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
                                Text(
                                    text = "${session.subject} • ${session.status}" + if (!session.isFreeBlock && session.feeAmount > 0) " • ${session.feeAmount.toInt()} EGP" else "",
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
            onDismiss = { showDialog = false },
            onSave = { onUpsert(it); showDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.studentName,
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
    onDismiss: () -> Unit,
    onSave: (TutoringSession) -> Unit
) {
    val strings = LocalAppStrings.current
    var dayOfWeek by remember { mutableIntStateOf(initial?.dayOfWeek ?: 0) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "16:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "17:30") }
    var studentName by remember { mutableStateOf(initial?.studentName ?: "") }
    var subject by remember { mutableStateOf(initial?.subject ?: "Physics") }
    var fee by remember { mutableStateOf((initial?.feeAmount ?: 450.0).toString()) }
    var isFree by remember { mutableStateOf(initial?.isFreeBlock ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.trackerTutoringTitle else strings.editButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayNames.forEachIndexed { idx, label ->
                        FilterChip(selected = dayOfWeek == idx, onClick = { dayOfWeek = idx }, label = { Text(label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFree, onCheckedChange = { isFree = it })
                    Text(freeLabel)
                }
                if (!isFree) {
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fee, onValueChange = { fee = it }, label = { Text("Fee (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = isFree || studentName.isNotBlank(),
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
                            feeAmount = if (isFree) 0.0 else (fee.toDoubleOrNull() ?: 0.0)
                        )
                    )
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
