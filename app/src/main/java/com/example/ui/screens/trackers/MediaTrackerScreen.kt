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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaItem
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
fun MediaTrackerScreen(
    state: LifeLedgerUiState,
    onUpsert: (MediaItem) -> Unit,
    onIncrementEpisode: (MediaItem, Int) -> Unit,
    onDelete: (MediaItem) -> Unit
) {
    val strings = LocalAppStrings.current
    var viewMode by remember { mutableIntStateOf(0) } // 0 = List, 1 = Matrix Grid
    var statusFilter by remember { mutableStateOf("ALL") }
    var editingItem by remember { mutableStateOf<MediaItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<MediaItem?>(null) }

    val filtered = state.mediaItems.filter { statusFilter == "ALL" || it.status == statusFilter }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingItem = null; showDialog = true },
                modifier = Modifier.testTag("add_media_fab")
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
                    SegmentedButton(selected = viewMode == 0, onClick = { viewMode = 0 }, shape = SegmentedButtonDefaults.itemShape(0, 2)) {
                        Text(strings.listViewLabel)
                    }
                    SegmentedButton(selected = viewMode == 1, onClick = { viewMode = 1 }, shape = SegmentedButtonDefaults.itemShape(1, 2)) {
                        Text(strings.gridViewLabel)
                    }
                }
            }

            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "COMPLETED", "WATCHING", "PLANNED").forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(if (st == "ALL") strings.allFilter else st) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(strings.emptyStateMessage) }
            } else if (viewMode == 0) {
                items(filtered, key = { it.id }) { item ->
                    val ratio = if (item.totalEpisodes > 0) item.completedEpisodes.toFloat() / item.totalEpisodes.toFloat() else 0f
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text("${item.mediaType} • ${item.status} • ★ ${item.rating}/10", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { ratio.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                )
                                if (item.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.notes, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = { onIncrementEpisode(item, -1) }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                            }
                            Text("${item.completedEpisodes}/${item.totalEpisodes}", style = MaterialTheme.typography.labelLarge)
                            IconButton(onClick = { onIncrementEpisode(item, 1) }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase")
                            }
                            IconButton(onClick = { editingItem = item; showDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                            }
                            IconButton(onClick = { pendingDelete = item }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                            }
                        }
                    }
                }
            } else {
                items(filtered.chunked(2)) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { item ->
                            val statusColor = when (item.status) {
                                "COMPLETED" -> EmeraldSuccess
                                "WATCHING" -> WarmAmberSecondary
                                else -> MaterialTheme.colorScheme.primary
                            }
                            SectionCard(modifier = Modifier.weight(1f)) {
                                Surface(color = statusColor.copy(alpha = 0.14f), shape = MaterialTheme.shapes.small) {
                                    Text(item.mediaType, color = statusColor, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = WarmAmberSecondary, modifier = Modifier.size(16.dp))
                                    Text(" ${item.rating}/10 • ${item.completedEpisodes}/${item.totalEpisodes}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showDialog) {
        MediaEditorDialog(
            initial = editingItem,
            onDismiss = { showDialog = false },
            onSave = { onUpsert(it); showDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.title,
            onConfirm = { onDelete(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaEditorDialog(
    initial: MediaItem?,
    onDismiss: () -> Unit,
    onSave: (MediaItem) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var type by remember { mutableStateOf(initial?.mediaType ?: "Anime") }
    var status by remember { mutableStateOf(initial?.status ?: "WATCHING") }
    var completed by remember { mutableStateOf((initial?.completedEpisodes ?: 0).toString()) }
    var total by remember { mutableStateOf((initial?.totalEpisodes ?: 12).toString()) }
    var rating by remember { mutableStateOf((initial?.rating ?: 8).toString()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.trackerMediaTitle else strings.editButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Anime", "Series", "Movie", "Book", "Course").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("COMPLETED", "WATCHING", "PLANNED").forEach { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.take(5)) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = completed, onValueChange = { completed = it }, label = { Text("Done") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = total, onValueChange = { total = it }, label = { Text("Total") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rating, onValueChange = { rating = it }, label = { Text("1-10") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesLabel) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    val base = initial ?: MediaItem(title = title)
                    onSave(
                        base.copy(
                            title = title.trim(),
                            mediaType = type,
                            status = status,
                            completedEpisodes = completed.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                            totalEpisodes = total.toIntOrNull()?.coerceAtLeast(1) ?: 12,
                            rating = rating.toIntOrNull()?.coerceIn(1, 10) ?: 8,
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
