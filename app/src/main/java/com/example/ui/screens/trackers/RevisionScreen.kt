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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.RevisionBlock
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RevisionScreen(
    state: LifeLedgerUiState,
    onUpsert: (RevisionBlock) -> Unit,
    onToggle: (RevisionBlock) -> Unit,
    onDelete: (RevisionBlock) -> Unit
) {
    val strings = LocalAppStrings.current
    val subjects = listOf("Mathematics", "Calculus", "Physics", "Chemistry", "Arabic", "Islamic", "History", "English")
    var selectedSubject by remember { mutableStateOf("ALL") }
    var editingBlock by remember { mutableStateOf<RevisionBlock?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<RevisionBlock?>(null) }

    val doneCount = state.revisionBlocks.count { it.isCompleted }
    val totalCount = state.revisionBlocks.size.coerceAtLeast(1)
    val filtered = state.revisionBlocks.filter { selectedSubject == "ALL" || it.subject.equals(selectedSubject, ignoreCase = true) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingBlock = null; showDialog = true },
                modifier = Modifier.testTag("add_revision_fab")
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
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.trackerRevisionTitle, style = MaterialTheme.typography.headlineSmall)
                        Text("$doneCount / ${state.revisionBlocks.size}", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedSubject == "ALL", onClick = { selectedSubject = "ALL" }, label = { Text(strings.allFilter) })
                    subjects.forEach { subj ->
                        FilterChip(selected = selectedSubject == subj, onClick = { selectedSubject = subj }, label = { Text(subj) })
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(strings.emptyStateMessage) }
            } else {
                items(filtered, key = { it.id }) { block ->
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onToggle(block) }) {
                                Icon(
                                    imageVector = if (block.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = block.topic,
                                    tint = if (block.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${block.subject}: ${block.topic}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        textDecoration = if (block.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                )
                                Text(
                                    text = "${block.dayLabel} (${block.date}) • ${block.durationMinutes} min",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (block.notes.isNotBlank()) Text(block.notes, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { editingBlock = block; showDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                            }
                            IconButton(onClick = { pendingDelete = block }) {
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
        RevisionDialog(
            initial = editingBlock,
            subjects = subjects,
            onDismiss = { showDialog = false },
            onSave = { onUpsert(it); showDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.topic,
            onConfirm = { onDelete(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevisionDialog(
    initial: RevisionBlock?,
    subjects: List<String>,
    onDismiss: () -> Unit,
    onSave: (RevisionBlock) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var date by remember { mutableStateOf(initial?.date ?: today) }
    var dayLabel by remember { mutableStateOf(initial?.dayLabel ?: "Day 1") }
    var subject by remember { mutableStateOf(initial?.subject ?: "Mathematics") }
    var topic by remember { mutableStateOf(initial?.topic ?: "") }
    var minutes by remember { mutableStateOf((initial?.durationMinutes ?: 90).toString()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.trackerRevisionTitle else strings.editButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dayLabel, onValueChange = { dayLabel = it }, label = { Text("Day") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1.4f))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { s ->
                        FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) })
                    }
                }
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic / Chapters") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = minutes, onValueChange = { minutes = it }, label = { Text("Duration (min)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesLabel) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = topic.isNotBlank(),
                onClick = {
                    val base = initial ?: RevisionBlock(date = date, dayLabel = dayLabel, subject = subject, topic = topic)
                    onSave(base.copy(date = date.trim(), dayLabel = dayLabel.trim(), subject = subject, topic = topic.trim(), durationMinutes = minutes.toIntOrNull() ?: 90, notes = notes.trim()))
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
