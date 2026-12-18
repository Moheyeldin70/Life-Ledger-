package com.example.ui.screens.trackers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.model.HabitLog
import com.example.data.model.PinnedItem
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HabitCalendarHeatmap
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitTrackerScreen(
    state: LifeLedgerUiState,
    onMarkCleanToday: (String) -> Unit,
    onLogHabitEntry: (date: String, status: String, timeStr: String, habitType: String, sourceOrWebsite: String, note: String) -> Unit,
    onDeleteHabitLog: (HabitLog) -> Unit,
    onToggleDiscrete: (Boolean) -> Unit,
    onAddCustomType: (String) -> Unit,
    onRenameCustomType: (String, String) -> Unit,
    onDeleteCustomType: (String) -> Unit,
    onTogglePin: (PinnedItem) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var isPinUnlocked by remember(state.settings.habitPinCode) { mutableStateOf(state.settings.habitPinCode.isBlank()) }
    var pinInput by remember { mutableStateOf("") }
    var viewMode by remember { mutableStateOf(TrackerViewMode.CARDS) }

    var editingLog by remember { mutableStateOf<HabitLog?>(null) }
    var showEntryDialog by remember { mutableStateOf(false) }
    var showManageTypesDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HabitLog?>(null) }

    if (!isPinUnlocked) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            SectionCard {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(strings.discreteModeLabel, style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = InputSanitizers.filterIntInput(it, maxLength = 4) },
                        label = { Text(strings.enterPinPrompt) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (pinInput == state.settings.habitPinCode) {
                                isPinUnlocked = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("unlock_habit_button")
                    ) {
                        Text(strings.unlockWithPin)
                    }
                }
            }
        }
        return
    }

    val discrete = state.settings.habitDiscreteMode
    val habitTypes = state.settings.customHabitTypes()
    val byDate = state.habitLogs.associateBy { it.date }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val last28Days = remember(state.habitLogs) {
        (27 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            fmt.format(cal.time)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.discreteModeLabel, style = MaterialTheme.typography.titleSmall)
                    }
                    Switch(checked = discrete, onCheckedChange = onToggleDiscrete)
                }
                Spacer(Modifier.height(10.dp))
                val cleanCount = state.habitLogs.count { it.status == "CLEAN" }
                val consistencyPct = if (state.habitLogs.isNotEmpty()) (cleanCount * 100 / state.habitLogs.size) else null
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.currentStreakLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${state.currentStreak}d", style = MaterialTheme.typography.displaySmall, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.bestStreakLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${state.bestStreak}d", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    if (consistencyPct != null) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.os.consistencyRateLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$consistencyPct%", style = MaterialTheme.typography.displaySmall, color = WarmAmberSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMarkCleanToday("")
                        },
                        modifier = Modifier.weight(1f).testTag("mark_clean_today_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (discrete) "Focus Day" else strings.cleanDayAction)
                    }
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            editingLog = null
                            showEntryDialog = true
                        },
                        modifier = Modifier.weight(1f).testTag("log_reset_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (discrete) "Log Note" else strings.relapseAction)
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showManageTypesDialog = true },
                    modifier = Modifier.fillMaxWidth().testTag("manage_habit_types_button")
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.manageCustomTypesLabel)
                }
            }
        }

        item {
            TrackerViewSwitcher(
                selectedMode = viewMode,
                availableModes = listOf(TrackerViewMode.CARDS, TrackerViewMode.TABLE, TrackerViewMode.GRID),
                onSelectMode = { viewMode = it }
            )
        }

        if (viewMode == TrackerViewMode.CARDS || viewMode == TrackerViewMode.GRID) {
            item {
                SectionCard(modifier = Modifier.testTag("habit_heatmap_card")) {
                    Text(strings.os.habitHeatmapTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    HabitCalendarHeatmap(
                        logs = state.habitLogs,
                        discreteMode = discrete,
                        onToggleDate = { iso, curStatus ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val log = byDate[iso]
                            val next = if (curStatus == "CLEAN") "RELAPSE" else "CLEAN"
                            onLogHabitEntry(
                                iso,
                                next,
                                log?.timeStr.orEmpty(),
                                log?.habitType.orEmpty(),
                                log?.sourceOrWebsite.orEmpty(),
                                log?.reflectionNote.orEmpty()
                            )
                        }
                    )
                }
            }
            item {
                SectionCard {
                    Text("28-Day Consistency Grid", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        last28Days.forEach { d ->
                            val log = byDate[d]
                            val cellColor = when (log?.status) {
                                "CLEAN" -> EmeraldSuccess
                                "RELAPSE" -> CrimsonError
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellColor.copy(alpha = if (log == null) 0.6f else 0.9f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = if (log?.status == "CLEAN") "RELAPSE" else "CLEAN"
                                        onLogHabitEntry(
                                            d,
                                            next,
                                            log?.timeStr.orEmpty(),
                                            log?.habitType.orEmpty(),
                                            log?.sourceOrWebsite.orEmpty(),
                                            log?.reflectionNote.orEmpty()
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = d.takeLast(2),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (log == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.habitLogs.isEmpty()) {
            item { EmptyStateCard(strings.emptyStateMessage) }
        } else if (viewMode == TrackerViewMode.TABLE) {
            item {
                SpreadsheetTableCard(
                    headers = listOf(
                        "Date",
                        strings.habitTimeLabel,
                        "Status",
                        strings.habitTypeLabel,
                        strings.habitSourceLabel,
                        strings.notesLabel
                    ),
                    rows = state.habitLogs.map { log ->
                        val statusText = if (discrete) (if (log.status == "CLEAN") "Target Met" else "Reset") else log.status
                        val typeText = if (discrete) (if (log.habitType.isBlank()) "" else "•••") else log.habitType
                        val sourceText = if (discrete) (if (log.sourceOrWebsite.isBlank()) "" else "•••") else log.sourceOrWebsite
                        listOf(log.date, log.timeStr, statusText, typeText, sourceText, log.reflectionNote)
                    },
                    onRowClick = { idx ->
                        state.habitLogs.getOrNull(idx)?.let { editingLog = it; showEntryDialog = true }
                    }
                )
            }
        } else if (viewMode == TrackerViewMode.CARDS) {
            items(state.habitLogs, key = { it.date }) { log ->
                val isClean = log.status == "CLEAN"
                val shownType = if (discrete) (if (log.habitType.isNotBlank()) "•••" else "") else log.habitType
                val shownSource = if (discrete) (if (log.sourceOrWebsite.isNotBlank()) "•••" else "") else log.sourceOrWebsite
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(log.date, style = MaterialTheme.typography.titleSmall)
                                if (log.timeStr.isNotBlank()) {
                                    Text(log.timeStr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (shownType.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = shownType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (discrete) (if (isClean) "Target Met" else "Reset") else log.status,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isClean) EmeraldSuccess else WarmAmberSecondary
                            )
                            if (shownSource.isNotBlank()) {
                                Text("${strings.habitSourceLabel}: $shownSource", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (log.reflectionNote.isNotBlank()) {
                                Text(log.reflectionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        PinToggleIconButton(
                            isPinned = "habit:${log.date}" in pinnedKeys,
                            onToggle = {
                                onTogglePin(
                                    PinnedItem(
                                        key = "habit:${log.date}",
                                        kind = "HABIT",
                                        targetTab = "TRACKERS",
                                        trackerRoute = "HABIT",
                                        targetId = log.date,
                                        title = "${log.date} • ${if (discrete) (if (isClean) "Target Met" else "Reset") else log.status}",
                                        subtitle = if (discrete) "" else log.habitType
                                    )
                                )
                            }
                        )
                        IconButton(onClick = { editingLog = log; showEntryDialog = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                        }
                        IconButton(onClick = { pendingDelete = log }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showEntryDialog) {
        val existing = editingLog
        var date by remember(existing?.date) { mutableStateOf(existing?.date ?: today) }
        var status by remember(existing?.date) { mutableStateOf(existing?.status ?: "RELAPSE") }
        var timeStr by remember(existing?.date) { mutableStateOf(existing?.timeStr ?: SimpleDateFormat("HH:mm", Locale.US).format(Date())) }
        var habitType by remember(existing?.date) { mutableStateOf(existing?.habitType ?: habitTypes.firstOrNull().orEmpty()) }
        var sourceOrWebsite by remember(existing?.date) { mutableStateOf(existing?.sourceOrWebsite ?: "") }
        var note by remember(existing?.date) { mutableStateOf(existing?.reflectionNote ?: "") }
        var quickNewType by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEntryDialog = false; editingLog = null },
            title = { Text(if (existing != null) strings.editButton else if (discrete) "Log Entry" else strings.relapseAction) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = status == "CLEAN", onClick = { status = "CLEAN" }, label = { Text(if (discrete) "Target Met" else strings.cleanDayAction) })
                        FilterChip(selected = status == "RELAPSE", onClick = { status = "RELAPSE" }, label = { Text(if (discrete) "Reset" else strings.relapseAction) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DatePickerField(
                            value = date,
                            onValueChange = { date = it },
                            label = strings.dayLabel,
                            modifier = Modifier.weight(1.3f),
                            testTag = "habit_date_input"
                        )
                        TimePickerField(
                            value = timeStr,
                            onValueChange = { timeStr = it },
                            label = strings.habitTimeLabel,
                            allowBlank = true,
                            modifier = Modifier.weight(1f),
                            testTag = "habit_time_input"
                        )
                    }
                    Text(strings.habitTypeLabel, style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        habitTypes.forEach { t ->
                            FilterChip(
                                selected = habitType == t,
                                onClick = { habitType = if (habitType == t) "" else t },
                                label = { Text(if (discrete) "•••" else t) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = quickNewType,
                            onValueChange = { quickNewType = it },
                            label = { Text(strings.addCustomTypeLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (quickNewType.isNotBlank()) {
                                    onAddCustomType(quickNewType.trim())
                                    habitType = quickNewType.trim()
                                    quickNewType = ""
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = strings.addCustomTypeLabel)
                        }
                    }
                    OutlinedTextField(
                        value = sourceOrWebsite,
                        onValueChange = { sourceOrWebsite = it },
                        label = { Text(strings.habitSourceLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.notesLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = InputSanitizers.isValidIsoDate(date) && InputSanitizers.isValidTime24(timeStr, allowBlank = true),
                    onClick = {
                        onLogHabitEntry(
                            date.trim(),
                            status,
                            timeStr.trim(),
                            habitType.trim(),
                            sourceOrWebsite.trim(),
                            note.trim()
                        )
                        showEntryDialog = false
                        editingLog = null
                    }
                ) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { showEntryDialog = false; editingLog = null }) { Text(strings.cancelButton) }
            }
        )
    }

    if (showManageTypesDialog) {
        var newTypeInput by remember { mutableStateOf("") }
        var renamingType by remember { mutableStateOf<String?>(null) }
        var renameValue by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showManageTypesDialog = false },
            title = { Text(strings.manageCustomTypesLabel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newTypeInput,
                            onValueChange = { newTypeInput = it },
                            label = { Text(strings.addCustomTypeLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (newTypeInput.isNotBlank()) {
                                onAddCustomType(newTypeInput.trim())
                                newTypeInput = ""
                            }
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = strings.addCustomTypeLabel)
                        }
                    }
                    habitTypes.forEach { t ->
                        if (renamingType == t) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, singleLine = true, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    if (renameValue.isNotBlank()) onRenameCustomType(t, renameValue.trim())
                                    renamingType = null
                                }) { Text(strings.saveButton) }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(t, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                IconButton(onClick = { renamingType = t; renameValue = t }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                }
                                IconButton(onClick = { onDeleteCustomType(t) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageTypesDialog = false }) { Text(strings.saveButton) }
            }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.date,
            onConfirm = { onDeleteHabitLog(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}
