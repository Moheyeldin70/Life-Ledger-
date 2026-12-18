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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.model.MediaItem
import com.example.data.model.PinnedItem
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InputSanitizers
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.SectionCard
import com.example.ui.components.SpreadsheetTableCard
import com.example.ui.components.TrackerViewMode
import com.example.ui.components.TrackerViewSwitcher
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaTrackerScreen(
    state: LifeLedgerUiState,
    onUpsert: (MediaItem) -> Unit,
    onIncrementEpisode: (MediaItem, Int) -> Unit,
    onDelete: (MediaItem) -> Unit,
    onTogglePin: (PinnedItem) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }
    var viewMode by remember { mutableStateOf(TrackerViewMode.CARDS) }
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
                TrackerViewSwitcher(
                    selectedMode = viewMode,
                    availableModes = listOf(TrackerViewMode.CARDS, TrackerViewMode.TABLE, TrackerViewMode.GRID),
                    onSelectMode = { viewMode = it }
                )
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
            } else if (viewMode == TrackerViewMode.TABLE) {
                item {
                    SpreadsheetTableCard(
                        headers = listOf(
                            "Title",
                            strings.habitTypeLabel,
                            "Status",
                            strings.startDateLabel,
                            strings.finishDateLabel,
                            strings.episodesLabel,
                            strings.ratingLabel
                        ),
                        rows = filtered.map { item ->
                            listOf(
                                item.title,
                                item.mediaType,
                                item.status,
                                item.startDate,
                                item.finishDate,
                                "${item.completedEpisodes}/${item.totalEpisodes}",
                                if (item.rating > 0) "${item.rating}/10" else "-"
                            )
                        },
                        onRowClick = { idx ->
                            filtered.getOrNull(idx)?.let { editingItem = it; showDialog = true }
                        }
                    )
                }
            } else if (viewMode == TrackerViewMode.CARDS) {
                items(filtered, key = { it.id }) { item ->
                    val ratio = if (item.totalEpisodes > 0) item.completedEpisodes.toFloat() / item.totalEpisodes.toFloat() else 0f
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                val metaParts = buildList {
                                    if (item.mediaType.isNotBlank()) add(item.mediaType)
                                    add(item.status)
                                    if (item.rating > 0) add("★ ${item.rating}/10")
                                }
                                Text(metaParts.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val dateSpan = listOf(item.startDate, item.finishDate).filter { it.isNotBlank() }.joinToString(" → ")
                                if (dateSpan.isNotBlank()) {
                                    Text(dateSpan, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (item.totalEpisodes > 0 || item.completedEpisodes > 0) {
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { ratio.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                    )
                                }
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
                            PinToggleIconButton(
                                isPinned = "media:${item.id}" in pinnedKeys,
                                onToggle = {
                                    onTogglePin(
                                        PinnedItem(
                                            key = "media:${item.id}",
                                            kind = "MEDIA",
                                            targetTab = "TRACKERS",
                                            trackerRoute = "MEDIA",
                                            targetId = item.id,
                                            title = item.title,
                                            subtitle = "${item.mediaType} • ${item.completedEpisodes}/${item.totalEpisodes}"
                                        )
                                    )
                                }
                            )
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
                                    Text(
                                        " ${if (item.rating > 0) "${item.rating}/10" else "-"} • ${item.completedEpisodes}/${item.totalEpisodes}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Row {
                                    PinToggleIconButton(
                                        isPinned = "media:${item.id}" in pinnedKeys,
                                        onToggle = {
                                            onTogglePin(
                                                PinnedItem(
                                                    key = "media:${item.id}",
                                                    kind = "MEDIA",
                                                    targetTab = "TRACKERS",
                                                    trackerRoute = "MEDIA",
                                                    targetId = item.id,
                                                    title = item.title,
                                                    subtitle = "${item.mediaType} • ${item.completedEpisodes}/${item.totalEpisodes}"
                                                )
                                            )
                                        }
                                    )
                                    IconButton(onClick = { editingItem = item; showDialog = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                    }
                                    IconButton(onClick = { pendingDelete = item }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                    }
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
    var type by remember { mutableStateOf(initial?.mediaType ?: "") }
    var status by remember { mutableStateOf(initial?.status ?: "WATCHING") }
    var startDate by remember { mutableStateOf(initial?.startDate ?: "") }
    var finishDate by remember { mutableStateOf(initial?.finishDate ?: "") }
    var completed by remember { mutableStateOf(if (initial != null && initial.completedEpisodes > 0) initial.completedEpisodes.toString() else "") }
    var total by remember { mutableStateOf(if (initial != null && initial.totalEpisodes > 0) initial.totalEpisodes.toString() else "") }
    var rating by remember { mutableStateOf(if (initial != null && initial.rating > 0) initial.rating.toString() else "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    val quickTypes = listOf("Anime", "Manga", "Movies", "Books", "Stories & Novels", "Series", "Course")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.trackerMediaTitle else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = type, onValueChange = { type = it }, label = { Text(strings.habitTypeLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickTypes.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("COMPLETED", "WATCHING", "PLANNED").forEach { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.take(5)) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DatePickerField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = strings.startDateLabel,
                        allowBlank = true,
                        modifier = Modifier.weight(1f),
                        testTag = "media_start_date_input"
                    )
                    DatePickerField(
                        value = finishDate,
                        onValueChange = { finishDate = it },
                        label = strings.finishDateLabel,
                        allowBlank = true,
                        modifier = Modifier.weight(1f),
                        testTag = "media_finish_date_input"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = completed,
                        onValueChange = { completed = InputSanitizers.filterIntInput(it, 5) },
                        label = { Text("Done") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = total,
                        onValueChange = { total = InputSanitizers.filterIntInput(it, 5) },
                        label = { Text("Total") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rating,
                        onValueChange = { raw ->
                            val clean = InputSanitizers.filterIntInput(raw, 2)
                            rating = if (clean.isEmpty() || (clean.toIntOrNull() ?: 99) <= 10) clean else "10"
                        },
                        label = { Text("1-10") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesLabel) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() &&
                    InputSanitizers.isValidIsoDate(startDate, allowBlank = true) &&
                    InputSanitizers.isValidIsoDate(finishDate, allowBlank = true),
                onClick = {
                    val base = initial ?: MediaItem(title = title)
                    onSave(
                        base.copy(
                            title = title.trim(),
                            mediaType = type.trim().ifBlank { "Custom" },
                            status = status,
                            startDate = startDate.trim(),
                            finishDate = finishDate.trim(),
                            completedEpisodes = completed.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                            totalEpisodes = total.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                            rating = rating.toIntOrNull()?.coerceIn(0, 10) ?: 0,
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
