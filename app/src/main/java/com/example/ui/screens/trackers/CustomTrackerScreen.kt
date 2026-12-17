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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.data.local.CustomColumnSpec
import com.example.data.local.SeedDataProvider
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InputSanitizers
import com.example.ui.components.SectionCard
import com.example.ui.components.SpreadsheetTableCard
import com.example.ui.components.TimePickerField
import com.example.ui.components.TrackerViewMode
import com.example.ui.components.TrackerViewSwitcher
import com.example.ui.components.TrendSparkChart
import com.example.ui.theme.CrimsonError
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomTrackerScreen(
    table: CustomTrackerTable,
    rows: List<CustomTrackerRow>,
    onUpdateTable: (CustomTrackerTable) -> Unit,
    onUpsertRow: (CustomTrackerRow) -> Unit,
    onDeleteRow: (CustomTrackerRow) -> Unit
) {
    val strings = LocalAppStrings.current
    val columns = remember(table.columnsJson) {
        SeedDataProvider.parseColumnsJson(table.columnsJson).ifEmpty {
            listOf(CustomColumnSpec("item", "Item", "TEXT"))
        }
    }
    val viewMode = TrackerViewMode.fromKey(table.viewMode)
    val accent = Color(table.accentColorHex)

    var editingRow by remember { mutableStateOf<CustomTrackerRow?>(null) }
    var showRowDialog by remember { mutableStateOf(false) }
    var showColumnsDialog by remember { mutableStateOf(false) }
    var pendingDeleteRow by remember { mutableStateOf<CustomTrackerRow?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingRow = null; showRowDialog = true },
                modifier = Modifier.testTag("add_custom_row_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.addRowButton)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(table.title, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
                            if (table.description.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(table.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(
                            onClick = { showColumnsDialog = true },
                            modifier = Modifier.testTag("manage_custom_columns_button")
                        ) {
                            Icon(Icons.Filled.ViewColumn, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addColumnButton)
                        }
                    }
                }
            }

            item {
                TrackerViewSwitcher(
                    selectedMode = viewMode,
                    availableModes = TrackerViewMode.entries,
                    onSelectMode = { mode -> onUpdateTable(table.copy(viewMode = mode.key)) }
                )
            }

            if (rows.isEmpty()) {
                item { EmptyStateCard(strings.emptyStateMessage) }
            } else if (viewMode == TrackerViewMode.TABLE) {
                item {
                    SpreadsheetTableCard(
                        headers = columns.map { it.label },
                        rows = rows.map { row ->
                            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                            columns.map { col -> cells[col.key].orEmpty() }
                        },
                        accentColor = accent,
                        onRowClick = { idx ->
                            rows.getOrNull(idx)?.let { editingRow = it; showRowDialog = true }
                        }
                    )
                }
            } else if (viewMode == TrackerViewMode.GRID) {
                items(rows.chunked(2)) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { row ->
                            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                            val primary = columns.firstOrNull()?.let { cells[it.key] }.orEmpty().ifBlank { "—" }
                            SectionCard(modifier = Modifier.weight(1f)) {
                                Text(primary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
                                Spacer(Modifier.height(4.dp))
                                columns.drop(1).take(3).forEach { col ->
                                    val v = cells[col.key].orEmpty()
                                    if (v.isNotBlank()) {
                                        Text("${col.label}: $v", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingRow = row; showRowDialog = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                    }
                                    IconButton(onClick = { pendingDeleteRow = row }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else if (viewMode == TrackerViewMode.SCHEDULE) {
                val groupCol = columns.firstOrNull { it.type == "DATE" || it.key.contains("day", true) || it.key.contains("date", true) }
                val grouped = rows.groupBy { row ->
                    val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                    (groupCol?.let { cells[it.key] } ?: row.dateOrGroup).ifBlank { "—" }
                }
                items(grouped.keys.toList(), key = { it }) { gKey ->
                    val groupRows = grouped[gKey].orEmpty()
                    SectionCard {
                        Text(gKey, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
                        Spacer(Modifier.height(6.dp))
                        groupRows.forEach { row ->
                            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                            val line = columns.filter { it.key != groupCol?.key }
                                .mapNotNull { col -> cells[col.key]?.takeIf { it.isNotBlank() } }
                                .joinToString(" • ")
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(line.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { editingRow = row; showRowDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                }
                            }
                        }
                    }
                }
            } else if (viewMode == TrackerViewMode.CHART) {
                val numCol = columns.firstOrNull { it.type == "NUMBER" }
                val points = rows.map { row ->
                    val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                    val label = columns.firstOrNull()?.let { cells[it.key] }.orEmpty().ifBlank { row.dateOrGroup.ifBlank { "#" } }
                    val v = numCol?.let { cells[it.key]?.toDoubleOrNull() } ?: row.numericValue
                    label to v
                }
                item {
                    SectionCard {
                        Text(numCol?.label ?: strings.viewChart, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        if (points.size >= 2) {
                            TrendSparkChart(values = points.map { it.second }, lineColor = accent)
                            Spacer(Modifier.height(10.dp))
                        }
                        val maxVal = points.maxOfOrNull { it.second }?.coerceAtLeast(1.0) ?: 1.0
                        points.forEach { (label, value) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label, style = MaterialTheme.typography.bodySmall)
                                Text(String.format(Locale.US, "%.2f", value), style = MaterialTheme.typography.labelMedium, color = accent)
                            }
                            LinearProgressIndicator(
                                progress = { (value / maxVal).toFloat().coerceIn(0f, 1f) },
                                color = accent,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            } else {
                items(rows, key = { it.id }) { row ->
                    val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                    val titleVal = columns.firstOrNull()?.let { cells[it.key] }.orEmpty().ifBlank { "Row" }
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(titleVal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                columns.drop(1).forEach { col ->
                                    val v = cells[col.key].orEmpty()
                                    if (v.isNotBlank()) {
                                        Text("${col.label}: $v", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (row.notes.isNotBlank()) {
                                    Text(row.notes, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = { editingRow = row; showRowDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                            }
                            IconButton(onClick = { pendingDeleteRow = row }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showRowDialog) {
        val existing = editingRow
        val initialCells = remember(existing?.id, columns) {
            val map = existing?.let { SeedDataProvider.parseCellsJson(it.cellsJson) } ?: emptyMap()
            mutableStateMapOf<String, String>().apply {
                columns.forEach { col -> put(col.key, map[col.key] ?: "") }
            }
        }
        var notes by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showRowDialog = false; editingRow = null },
            title = { Text(if (existing == null) strings.addRowButton else strings.editButton) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    columns.forEach { col ->
                        val currentVal = initialCells[col.key].orEmpty()
                        when (col.type) {
                            "CHECK" -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = currentVal.equals("true", true) || currentVal == "✓",
                                        onCheckedChange = { checked -> initialCells[col.key] = if (checked) "✓" else "" }
                                    )
                                    Text(col.label)
                                }
                            }
                            "DATE" -> {
                                DatePickerField(
                                    value = currentVal,
                                    onValueChange = { initialCells[col.key] = it },
                                    label = col.label,
                                    allowBlank = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "custom_date_${col.key}"
                                )
                            }
                            "TIME" -> {
                                TimePickerField(
                                    value = currentVal,
                                    onValueChange = { initialCells[col.key] = it },
                                    label = col.label,
                                    allowBlank = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "custom_time_${col.key}"
                                )
                            }
                            "NUMBER" -> {
                                OutlinedTextField(
                                    value = currentVal,
                                    onValueChange = { initialCells[col.key] = InputSanitizers.filterDecimalInput(it) },
                                    label = { Text(col.label) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            else -> {
                                OutlinedTextField(
                                    value = currentVal,
                                    onValueChange = { initialCells[col.key] = it },
                                    label = { Text(col.label) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(strings.notesLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val allCellsValid = columns.all { col ->
                    val cellVal = initialCells[col.key].orEmpty()
                    when (col.type) {
                        "DATE" -> InputSanitizers.isValidIsoDate(cellVal, allowBlank = true)
                        "TIME" -> InputSanitizers.isValidTime24(cellVal, allowBlank = true)
                        else -> true
                    }
                }
                TextButton(
                    enabled = allCellsValid,
                    onClick = {
                        val cleaned = initialCells.mapValues { it.value.trim() }
                        val firstNum = columns.firstOrNull { it.type == "NUMBER" }?.let { cleaned[it.key]?.toDoubleOrNull() }
                            ?: cleaned.values.firstNotNullOfOrNull { it.toDoubleOrNull() }
                            ?: 0.0
                        val dateGroup = columns.firstOrNull { it.type == "DATE" || it.key.contains("day", true) || it.key.contains("date", true) }
                            ?.let { cleaned[it.key] }.orEmpty()
                        val base = existing ?: CustomTrackerRow(tableId = table.id, sortOrder = rows.size)
                        onUpsertRow(
                            base.copy(
                                dateOrGroup = dateGroup,
                                cellsJson = SeedDataProvider.encodeCellsJson(cleaned),
                                numericValue = firstNum,
                                notes = notes.trim()
                            )
                        )
                        showRowDialog = false
                        editingRow = null
                    }
                ) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { showRowDialog = false; editingRow = null }) { Text(strings.cancelButton) }
            }
        )
    }

    if (showColumnsDialog) {
        var titleInput by remember(table.id) { mutableStateOf(table.title) }
        var descInput by remember(table.id) { mutableStateOf(table.description) }
        val editableCols = remember(table.columnsJson) {
            mutableStateListOf<CustomColumnSpec>().apply { addAll(columns) }
        }
        var newColLabel by remember { mutableStateOf("") }
        var newColType by remember { mutableStateOf("TEXT") }

        AlertDialog(
            onDismissRequest = { showColumnsDialog = false },
            title = { Text(strings.addColumnButton) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = descInput, onValueChange = { descInput = it }, label = { Text(strings.notesLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    editableCols.forEachIndexed { idx, col ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = col.label,
                                onValueChange = { editableCols[idx] = col.copy(label = it) },
                                label = { Text(col.type) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (editableCols.size > 1) {
                                IconButton(onClick = { editableCols.removeAt(idx) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = newColLabel,
                            onValueChange = { newColLabel = it },
                            label = { Text(strings.addColumnButton) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            if (newColLabel.isNotBlank()) {
                                val key = "col_${System.currentTimeMillis()}"
                                editableCols.add(CustomColumnSpec(key, newColLabel.trim(), newColType))
                                newColLabel = ""
                            }
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = strings.addColumnButton)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TEXT", "NUMBER", "DATE", "TIME", "CHECK").forEach { t ->
                            FilterChip(selected = newColType == t, onClick = { newColType = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = titleInput.isNotBlank() && editableCols.isNotEmpty(),
                    onClick = {
                        onUpdateTable(
                            table.copy(
                                title = titleInput.trim(),
                                description = descInput.trim(),
                                columnsJson = SeedDataProvider.encodeColumnsJson(editableCols.toList())
                            )
                        )
                        showColumnsDialog = false
                    }
                ) { Text(strings.saveButton) }
            },
            dismissButton = { TextButton(onClick = { showColumnsDialog = false }) { Text(strings.cancelButton) } }
        )
    }

    pendingDeleteRow?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.dateOrGroup.ifBlank { "Row" },
            onConfirm = { onDeleteRow(target); pendingDeleteRow = null },
            onDismiss = { pendingDeleteRow = null }
        )
    }
}
