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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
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
import com.example.data.model.FitnessRecord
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.example.ui.components.SmoothTrendChart
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FitnessScreen(
    state: LifeLedgerUiState,
    openAddMetricInitially: Boolean = false,
    onConsumedInitialDialog: () -> Unit = {},
    onUpsert: (FitnessRecord) -> Unit,
    onDelete: (FitnessRecord) -> Unit,
    onUpdateTargetWeight: (Double) -> Unit,
    onTogglePin: (PinnedItem) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }
    var viewMode by remember { mutableStateOf(TrackerViewMode.CARDS) }
    var editingRecord by remember { mutableStateOf<FitnessRecord?>(null) }
    var showDialog by remember { mutableStateOf(openAddMetricInitially) }
    if (openAddMetricInitially) onConsumedInitialDialog()

    var pendingDelete by remember { mutableStateOf<FitnessRecord?>(null) }

    val sortedAsc = state.fitnessRecords.sortedBy { it.date }
    val latest = state.fitnessRecords.firstOrNull()
    val previous = state.fitnessRecords.drop(1).firstOrNull()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingRecord = null; showDialog = true },
                modifier = Modifier.testTag("add_fitness_fab")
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
            if (latest != null) {
                item {
                    SectionCard {
                        Text(strings.trackerFitnessTitle, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(8.dp))
                        val weightDelta = previous?.let { latest.weightKg - it.weightKg }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = String.format(Locale.US, "%.1f kg", latest.weightKg),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (weightDelta != null) {
                                    Text(
                                        text = String.format(Locale.US, "%+.1f kg", weightDelta),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (weightDelta <= 0) EmeraldSuccess else WarmAmberSecondary
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${strings.bmiLabel}: ${String.format(Locale.US, "%.1f", latest.bmi)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (latest.bodyType.isNotBlank()) {
                                    Text(latest.bodyType, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${strings.bmrLabel}: ${latest.bmrKcal} kcal", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        var targetInput by remember(state.settings.targetWeightKg) { mutableStateOf(state.settings.targetWeightKg.toString()) }
                        OutlinedTextField(
                            value = targetInput,
                            onValueChange = { raw ->
                                val clean = InputSanitizers.filterDecimalInput(raw, maxLength = 6)
                                targetInput = clean
                                clean.toDoubleOrNull()?.let { w -> if (w > 20) onUpdateTargetWeight(w) }
                            },
                            label = { Text("${strings.targetWeightLabel} (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        val goalDist = kotlin.math.abs(latest.weightKg - state.settings.targetWeightKg)
                        val goalProgress = (1.0 - (goalDist / 20.0)).toFloat().coerceIn(0.1f, 1f)
                        LinearProgressIndicator(
                            progress = { goalProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricPill(strings.bodyFatLabel, "${latest.bodyFatPercent}%", "10–20%", latest.bodyFatPercent in 10.0..20.0)
                            MetricPill(strings.muscleLabel, "${latest.musclePercent}%", "36–46%", latest.musclePercent >= 36.0)
                            MetricPill(strings.waterLabel, "${latest.waterPercent}%", "55–65%", latest.waterPercent in 55.0..65.0)
                            MetricPill(strings.boneLabel, "${latest.boneDensityKg} kg", "2.6–3.6", latest.boneDensityKg >= 2.6)
                            MetricPill(strings.visceralFatLabel, "${latest.visceralFat}", "1–12", latest.visceralFat <= 12.0)
                        }
                    }
                }
            }

            item {
                TrackerViewSwitcher(
                    selectedMode = viewMode,
                    availableModes = listOf(TrackerViewMode.CARDS, TrackerViewMode.TABLE, TrackerViewMode.CHART),
                    onSelectMode = { viewMode = it }
                )
            }

            if (state.fitnessRecords.isEmpty()) {
                item { EmptyStateCard(strings.emptyStateMessage) }
            } else if (viewMode == TrackerViewMode.CHART) {
                item {
                    SectionCard {
                        Text("${strings.currentWeight} Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        if (sortedAsc.size >= 2) {
                            SmoothTrendChart(
                                values = sortedAsc.map { it.weightKg },
                                lineColor = MaterialTheme.colorScheme.primary,
                                valueFormatter = { String.format(Locale.US, "%.1f kg", it) }
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("${strings.bodyFatLabel} % Trend", style = MaterialTheme.typography.titleSmall, color = CoralAccent, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            SmoothTrendChart(
                                values = sortedAsc.map { it.bodyFatPercent },
                                lineColor = CoralAccent,
                                valueFormatter = { String.format(Locale.US, "%.1f%%", it) }
                            )
                        } else {
                            Text(strings.emptyStateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else if (viewMode == TrackerViewMode.TABLE) {
                item {
                    SpreadsheetTableCard(
                        headers = listOf("Date", "Weight", "BMI", strings.bodyFatLabel, strings.muscleLabel, strings.waterLabel, strings.bmrLabel),
                        rows = state.fitnessRecords.map { rec ->
                            listOf(
                                rec.date,
                                "${rec.weightKg} kg",
                                String.format(Locale.US, "%.1f", rec.bmi),
                                "${rec.bodyFatPercent}%",
                                "${rec.musclePercent}%",
                                "${rec.waterPercent}%",
                                "${rec.bmrKcal}"
                            )
                        },
                        onRowClick = { idx ->
                            state.fitnessRecords.getOrNull(idx)?.let { editingRecord = it; showDialog = true }
                        }
                    )
                }
            } else {
                if (sortedAsc.size >= 2) {
                    item {
                        SectionCard {
                            Text("${strings.currentWeight} Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            SmoothTrendChart(
                                values = sortedAsc.map { it.weightKg },
                                lineColor = MaterialTheme.colorScheme.primary,
                                valueFormatter = { String.format(Locale.US, "%.1f kg", it) }
                            )
                        }
                    }
                }
                items(state.fitnessRecords, key = { it.id }) { rec ->
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${rec.date} • ${rec.weightKg} kg (BMI ${String.format(Locale.US, "%.1f", rec.bmi)})", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Fat ${rec.bodyFatPercent}% • Muscle ${rec.musclePercent}% • Water ${rec.waterPercent}% • BMR ${rec.bmrKcal}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (rec.notes.isNotBlank()) Text(rec.notes, style = MaterialTheme.typography.bodySmall)
                            }
                            PinToggleIconButton(
                                isPinned = "fitness:${rec.id}" in pinnedKeys,
                                onToggle = {
                                    onTogglePin(
                                        PinnedItem(
                                            key = "fitness:${rec.id}",
                                            kind = "FITNESS",
                                            targetTab = "TRACKERS",
                                            trackerRoute = "FITNESS",
                                            targetId = rec.id,
                                            title = "${rec.date} • ${rec.weightKg} kg",
                                            subtitle = "BMI ${String.format(Locale.US, "%.1f", rec.bmi)}"
                                        )
                                    )
                                }
                            )
                            IconButton(onClick = { editingRecord = rec; showDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                            }
                            IconButton(onClick = { pendingDelete = rec }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                            }
                        }
                    }
                }
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().testTag("fitness_info_note")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.os.fitnessInfoNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showDialog) {
        FitnessEditorDialog(
            initial = editingRecord,
            onDismiss = { showDialog = false },
            onSave = { onUpsert(it); showDialog = false }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.date,
            onConfirm = { onDelete(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun MetricPill(label: String, value: String, range: String, inNormal: Boolean) {
    Surface(
        color = (if (inNormal) EmeraldSuccess else WarmAmberSecondary).copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.small
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(range, style = MaterialTheme.typography.labelSmall, color = if (inNormal) EmeraldSuccess else WarmAmberSecondary)
        }
    }
}

@Composable
private fun FitnessEditorDialog(
    initial: FitnessRecord?,
    onDismiss: () -> Unit,
    onSave: (FitnessRecord) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var date by remember { mutableStateOf(initial?.date ?: today) }
    var height by remember { mutableStateOf(if (initial != null && initial.heightCm > 0) initial.heightCm.toString() else "") }
    var weight by remember { mutableStateOf(if (initial != null && initial.weightKg > 0) initial.weightKg.toString() else "") }
    var bodyType by remember { mutableStateOf(initial?.bodyType ?: "") }
    var fat by remember { mutableStateOf(if (initial != null && initial.bodyFatPercent > 0) initial.bodyFatPercent.toString() else "") }
    var water by remember { mutableStateOf(if (initial != null && initial.waterPercent > 0) initial.waterPercent.toString() else "") }
    var muscle by remember { mutableStateOf(if (initial != null && initial.musclePercent > 0) initial.musclePercent.toString() else "") }
    var bone by remember { mutableStateOf(if (initial != null && initial.boneDensityKg > 0) initial.boneDensityKg.toString() else "") }
    var visceral by remember { mutableStateOf(if (initial != null && initial.visceralFat > 0) initial.visceralFat.toString() else "") }
    var bmr by remember { mutableStateOf(if (initial != null && initial.bmrKcal > 0) initial.bmrKcal.toString() else "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.logMetric else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DatePickerField(
                    value = date,
                    onValueChange = { date = it },
                    label = strings.dayLabel,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "fitness_date_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = height, onValueChange = { height = InputSanitizers.filterDecimalInput(it, 6) }, label = { Text("Height cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weight, onValueChange = { weight = InputSanitizers.filterDecimalInput(it, 6) }, label = { Text("Weight kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = fat, onValueChange = { fat = InputSanitizers.filterDecimalInput(it, 5) }, label = { Text("Fat %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = muscle, onValueChange = { muscle = InputSanitizers.filterDecimalInput(it, 5) }, label = { Text("Muscle %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = water, onValueChange = { water = InputSanitizers.filterDecimalInput(it, 5) }, label = { Text("Water %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bone, onValueChange = { bone = InputSanitizers.filterDecimalInput(it, 5) }, label = { Text("Bone kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = visceral, onValueChange = { visceral = InputSanitizers.filterDecimalInput(it, 5) }, label = { Text("Visceral") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = bmr, onValueChange = { bmr = InputSanitizers.filterIntInput(it, 5) }, label = { Text("BMR kcal") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = bodyType, onValueChange = { bodyType = it }, label = { Text("Body Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = InputSanitizers.isValidIsoDate(date) &&
                    weight.toDoubleOrNull()?.let { it > 0.0 } == true,
                onClick = {
                    val base = initial ?: FitnessRecord(date = date, weightKg = 0.0)
                    onSave(
                        base.copy(
                            date = date.trim(),
                            heightCm = height.toDoubleOrNull() ?: 0.0,
                            weightKg = weight.toDoubleOrNull() ?: 0.0,
                            bodyType = bodyType.trim(),
                            bodyFatPercent = fat.toDoubleOrNull() ?: 0.0,
                            waterPercent = water.toDoubleOrNull() ?: 0.0,
                            musclePercent = muscle.toDoubleOrNull() ?: 0.0,
                            boneDensityKg = bone.toDoubleOrNull() ?: 0.0,
                            visceralFat = visceral.toDoubleOrNull() ?: 0.0,
                            bmrKcal = bmr.toIntOrNull() ?: 0,
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
