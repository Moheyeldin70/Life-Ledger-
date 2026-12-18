package com.example.ui.screens.trackers

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AttachmentValue
import com.example.data.local.CustomColumnSpec
import com.example.data.local.FormulaEngine
import com.example.data.local.SeedDataProvider
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.i18n.LocalAppStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InputSanitizers
import com.example.ui.components.MoveUpDownButtons
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.RenameItemDialog
import com.example.ui.components.SectionCard
import com.example.ui.components.SpreadsheetTableCard
import com.example.ui.components.TimePickerField
import com.example.ui.components.TrackerViewMode
import com.example.ui.components.TrackerViewSwitcher
import com.example.ui.components.TrendSparkChart
import com.example.ui.theme.CrimsonError
import java.util.Locale

private val ALL_COLUMN_TYPES = listOf(
    "TEXT", "NUMBER", "DATE", "TIME", "CHECK", "DROPDOWN", "MULTI_SELECT", "ATTACHMENT", "RELATION", "FORMULA"
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CustomTrackerScreen(
    table: CustomTrackerTable,
    rows: List<CustomTrackerRow>,
    allTables: List<CustomTrackerTable> = emptyList(),
    allRows: List<CustomTrackerRow> = emptyList(),
    isTablePinned: Boolean = false,
    onToggleTablePin: () -> Unit = {},
    pinnedRowKeys: Set<String> = emptySet(),
    onToggleRowPin: (CustomTrackerRow) -> Unit = {},
    onMoveRow: (CustomTrackerRow, List<CustomTrackerRow>, Int) -> Unit = { _, _, _ -> },
    onUpdateTable: (CustomTrackerTable) -> Unit,
    onUpsertRow: (CustomTrackerRow) -> Unit,
    onDeleteRow: (CustomTrackerRow) -> Unit,
    onSaveAsTemplate: (CustomTrackerTable) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val columns = remember(table.columnsJson) {
        SeedDataProvider.parseColumnsJson(table.columnsJson).ifEmpty {
            listOf(CustomColumnSpec("item", "Item", "TEXT"))
        }
    }
    val viewMode = TrackerViewMode.fromKey(table.viewMode)
    val accent = Color(table.accentColorHex)

    val allRowsById = remember(allRows, rows) {
        (allRows + rows).associateBy { it.id }
    }
    val tablesById = remember(allTables) { allTables.associateBy { it.id } }

    var searchQuery by remember { mutableStateOf("") }
    var pinnedOnly by remember { mutableStateOf(false) }
    var rowSortMode by remember { mutableStateOf("CUSTOM") } // CUSTOM, PINNED, TITLE, NUMERIC, DATE, COL
    var sortColKey by remember(table.id) { mutableStateOf<String?>(null) }
    var sortDescending by remember(table.id) { mutableStateOf(false) }
    var filterColKey by remember(table.id) { mutableStateOf<String?>(null) }
    var filterValue by remember(table.id) { mutableStateOf("") }

    var editingRow by remember { mutableStateOf<CustomTrackerRow?>(null) }
    var showRowDialog by remember { mutableStateOf(false) }
    var showColumnsDialog by remember { mutableStateOf(false) }
    var showRenameTableDialog by remember { mutableStateOf(false) }
    var renamingRowTarget by remember { mutableStateOf<CustomTrackerRow?>(null) }
    var pendingDeleteRow by remember { mutableStateOf<CustomTrackerRow?>(null) }

    fun displayCell(col: CustomColumnSpec, cells: Map<String, String>): String {
        return when (col.type) {
            "FORMULA" -> {
                val res = FormulaEngine.evaluateRowFormula(
                    expression = col.formula,
                    rowCells = cells,
                    columns = columns,
                    allRowsById = allRowsById,
                    visitedCols = setOf(col.key)
                )
                FormulaEngine.formatCalculatedValue(res)
            }
            "MULTI_SELECT" -> SeedDataProvider.parseStringListJson(cells[col.key].orEmpty()).joinToString(", ")
            "ATTACHMENT" -> SeedDataProvider.parseAttachmentValue(cells[col.key].orEmpty())?.label.orEmpty()
            "RELATION" -> {
                val ids = SeedDataProvider.parseStringListJson(cells[col.key].orEmpty())
                val targetCols = tablesById[col.relationTableId]?.let { SeedDataProvider.parseColumnsJson(it.columnsJson) }.orEmpty()
                ids.mapNotNull { id ->
                    val targetRow = allRowsById[id] ?: return@mapNotNull null
                    val targetCells = SeedDataProvider.parseCellsJson(targetRow.cellsJson)
                    targetCols.firstOrNull()?.let { targetCells[it.key] }?.takeIf { it.isNotBlank() }
                        ?: targetCells.values.firstOrNull { it.isNotBlank() }
                        ?: targetRow.dateOrGroup.ifBlank { id.take(6) }
                }.joinToString(", ")
            }
            else -> cells[col.key].orEmpty()
        }
    }

    val displayRows = remember(
        rows, columns, searchQuery, pinnedOnly, rowSortMode, sortColKey, sortDescending,
        filterColKey, filterValue, pinnedRowKeys, allRowsById
    ) {
        val q = searchQuery.trim()
        val fVal = filterValue.trim()
        val fCol = columns.firstOrNull { it.key == filterColKey }
        val filtered = rows.filter { row ->
            val matchPin = !pinnedOnly || ("custom_row:${row.id}" in pinnedRowKeys)
            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
            val matchFieldFilter = if (fCol == null || fVal.isBlank()) {
                true
            } else {
                displayCell(fCol, cells).contains(fVal, ignoreCase = true)
            }
            val matchSearch = if (q.isBlank()) {
                true
            } else {
                row.notes.contains(q, ignoreCase = true) ||
                    row.dateOrGroup.contains(q, ignoreCase = true) ||
                    columns.any { col -> displayCell(col, cells).contains(q, ignoreCase = true) } ||
                    cells.values.any { it.contains(q, ignoreCase = true) }
            }
            matchPin && matchFieldFilter && matchSearch
        }
        val firstColKey = columns.firstOrNull()?.key
        when (rowSortMode) {
            "PINNED" -> filtered.sortedWith(
                compareByDescending<CustomTrackerRow> { "custom_row:${it.id}" in pinnedRowKeys }
                    .thenBy { it.sortOrder }
            )
            "TITLE" -> filtered.sortedBy { row ->
                val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                (firstColKey?.let { cells[it] } ?: row.dateOrGroup).lowercase()
            }
            "NUMERIC" -> filtered.sortedByDescending { it.numericValue }
            "DATE" -> filtered.sortedByDescending { it.dateOrGroup }
            "COL" -> {
                val targetCol = columns.firstOrNull { it.key == sortColKey }
                if (targetCol == null) filtered else {
                    val base = filtered.sortedWith { a, b ->
                        val cA = SeedDataProvider.parseCellsJson(a.cellsJson)
                        val cB = SeedDataProvider.parseCellsJson(b.cellsJson)
                        val vA = displayCell(targetCol, cA)
                        val vB = displayCell(targetCol, cB)
                        val nA = vA.toDoubleOrNull()
                        val nB = vB.toDoubleOrNull()
                        if (nA != null && nB != null) nA.compareTo(nB) else vA.lowercase().compareTo(vB.lowercase())
                    }
                    if (sortDescending) base.reversed() else base
                }
            }
            else -> filtered.sortedBy { it.sortOrder }
        }
    }
    val canReorderRows = rowSortMode == "CUSTOM" && searchQuery.isBlank() && !pinnedOnly && filterValue.isBlank()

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
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    table.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (table.description.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(table.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            PinToggleIconButton(
                                isPinned = isTablePinned,
                                onToggle = onToggleTablePin,
                                testTag = "custom_table_pin_button"
                            )
                            IconButton(
                                onClick = { showRenameTableDialog = true },
                                modifier = Modifier.testTag("rename_custom_table_button")
                            ) {
                                Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = strings.renameLabel, modifier = Modifier.size(20.dp))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showColumnsDialog = true },
                                modifier = Modifier.weight(1f).testTag("manage_custom_columns_button")
                            ) {
                                Icon(Icons.Filled.ViewColumn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addColumnButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onSaveAsTemplate(table) },
                                modifier = Modifier.weight(1f).testTag("save_custom_template_button")
                            ) {
                                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.os.saveAsTemplateButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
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

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("custom_rows_search_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = pinnedOnly,
                            onClick = { pinnedOnly = !pinnedOnly },
                            label = { Text(strings.pinnedOnlyFilter) },
                            modifier = Modifier.testTag("custom_rows_pinned_filter")
                        )
                        listOf(
                            "CUSTOM" to strings.sortCustomOrder,
                            "PINNED" to strings.sortPinnedFirst,
                            "TITLE" to strings.sortTitle,
                            "DATE" to strings.sortDueDate,
                            "NUMERIC" to "#"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = rowSortMode == key,
                                onClick = { rowSortMode = key },
                                label = { Text(label) }
                            )
                        }
                        if (columns.size > 1) {
                            FilterChip(
                                selected = rowSortMode == "COL",
                                onClick = {
                                    if (rowSortMode == "COL") {
                                        val nextIdx = (columns.indexOfFirst { it.key == sortColKey } + 1) % columns.size
                                        if (nextIdx == 0 && !sortDescending) {
                                            sortDescending = true
                                        } else {
                                            sortDescending = false
                                            sortColKey = columns[nextIdx].key
                                        }
                                    } else {
                                        rowSortMode = "COL"
                                        sortColKey = columns.first().key
                                        sortDescending = false
                                    }
                                },
                                leadingIcon = { Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = {
                                    val cName = columns.firstOrNull { it.key == sortColKey }?.label ?: strings.os.sortFieldLabel
                                    Text("$cName${if (rowSortMode == "COL") (if (sortDescending) " ↓" else " ↑") else ""}")
                                }
                            )
                        }
                    }

                    // Field filter bar
                    val filterableCols = remember(columns) { columns.filter { it.type != "ATTACHMENT" } }
                    if (filterableCols.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            var colMenuOpen by remember { mutableStateOf(false) }
                            val activeCol = filterableCols.firstOrNull { it.key == filterColKey }
                            ExposedDropdownMenuBox(
                                expanded = colMenuOpen,
                                onExpandedChange = { colMenuOpen = it },
                                modifier = Modifier.weight(0.9f)
                            ) {
                                OutlinedTextField(
                                    value = activeCol?.label ?: strings.os.filterFieldLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = colMenuOpen) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = colMenuOpen,
                                    onDismissRequest = { colMenuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(strings.allFilter) },
                                        onClick = { filterColKey = null; filterValue = ""; colMenuOpen = false }
                                    )
                                    filterableCols.forEach { col ->
                                        DropdownMenuItem(
                                            text = { Text(col.label) },
                                            onClick = { filterColKey = col.key; filterValue = ""; colMenuOpen = false }
                                        )
                                    }
                                }
                            }
                            if (activeCol != null) {
                                OutlinedTextField(
                                    value = filterValue,
                                    onValueChange = { filterValue = it },
                                    label = { Text(activeCol.label) },
                                    singleLine = true,
                                    trailingIcon = if (filterValue.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { filterValue = "" }) {
                                                Icon(Icons.Filled.Clear, contentDescription = strings.cancelButton)
                                            }
                                        }
                                    } else null,
                                    modifier = Modifier.weight(1.1f).testTag("custom_field_filter_input")
                                )
                            }
                        }
                    }
                }
            }

            if (displayRows.isEmpty()) {
                item { EmptyStateCard(strings.emptyStateMessage) }
            } else if (viewMode == TrackerViewMode.TABLE) {
                item {
                    SpreadsheetTableCard(
                        headers = columns.map { it.label },
                        rows = displayRows.map { row ->
                            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                            columns.map { col -> displayCell(col, cells) }
                        },
                        accentColor = accent,
                        onRowClick = { idx ->
                            displayRows.getOrNull(idx)?.let { editingRow = it; showRowDialog = true }
                        }
                    )
                }
            } else if (viewMode == TrackerViewMode.GRID) {
                itemsIndexed(displayRows.chunked(2)) { _, pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { row ->
                            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                            val primary = columns.firstOrNull()?.let { displayCell(it, cells) }.orEmpty().ifBlank { "—" }
                            val isRowPinned = "custom_row:${row.id}" in pinnedRowKeys
                            SectionCard(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        primary,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PinToggleIconButton(
                                        isPinned = isRowPinned,
                                        onToggle = { onToggleRowPin(row) }
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                columns.drop(1).take(3).forEach { col ->
                                    val v = displayCell(col, cells)
                                    if (v.isNotBlank()) {
                                        Text("${col.label}: $v", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            } else if (viewMode == TrackerViewMode.KANBAN) {
                val statusCol = columns.firstOrNull {
                    it.type == "DROPDOWN" || it.key.contains("status", true) || it.key.contains("stage", true) || it.type == "CHECK"
                } ?: columns.lastOrNull()
                val optionList = if (statusCol?.type == "DROPDOWN") {
                    SeedDataProvider.parseStringListJson(statusCol.optionsJson)
                } else emptyList()
                val buckets = linkedMapOf<String, MutableList<CustomTrackerRow>>()
                optionList.forEach { buckets[it] = mutableListOf() }
                displayRows.forEach { row ->
                    val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                    val key = statusCol?.let { displayCell(it, cells) }.orEmpty().ifBlank { "—" }
                    buckets.getOrPut(key) { mutableListOf() }.add(row)
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        buckets.forEach { (laneTitle, laneRows) ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.width(248.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            laneTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("${laneRows.size}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                    laneRows.forEach { row ->
                                        val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                                        val cardTitle = columns.firstOrNull()?.let { displayCell(it, cells) }.orEmpty().ifBlank { "Row" }
                                        SectionCard {
                                            Text(cardTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            columns.drop(1).filter { it.key != statusCol?.key }.take(2).forEach { col ->
                                                val v = displayCell(col, cells)
                                                if (v.isNotBlank()) {
                                                    Text("${col.label}: $v", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                if (statusCol != null && statusCol.type == "DROPDOWN" && optionList.size > 1) {
                                                    TextButton(onClick = {
                                                        val curIdx = optionList.indexOf(laneTitle)
                                                        val nextOpt = optionList[(curIdx + 1) % optionList.size]
                                                        val nextCells = cells.toMutableMap().apply { put(statusCol.key, nextOpt) }
                                                        onUpsertRow(row.copy(cellsJson = SeedDataProvider.encodeCellsJson(nextCells)))
                                                    }) {
                                                        Text("→", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                IconButton(onClick = { editingRow = row; showRowDialog = true }) {
                                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (viewMode == TrackerViewMode.CALENDAR) {
                val dateCol = columns.firstOrNull { it.type == "DATE" || it.key.contains("date", true) }
                val grouped = displayRows.groupBy { row ->
                    val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                    (dateCol?.let { cells[it.key] } ?: row.dateOrGroup).ifBlank { "No Date" }
                }.toSortedMap()
                itemsIndexed(grouped.keys.toList(), key = { _, k -> "cal_$k" }) { _, dateKey ->
                    val dayRows = grouped[dateKey].orEmpty()
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(dateKey, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
                            Text("${dayRows.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        dayRows.forEach { row ->
                            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                            val line = columns.filter { it.key != dateCol?.key }
                                .mapNotNull { col -> displayCell(col, cells).takeIf { it.isNotBlank() } }
                                .joinToString(" • ")
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(line.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                PinToggleIconButton(
                                    isPinned = "custom_row:${row.id}" in pinnedRowKeys,
                                    onToggle = { onToggleRowPin(row) }
                                )
                                IconButton(onClick = { editingRow = row; showRowDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            } else if (viewMode == TrackerViewMode.SCHEDULE) {
                val groupCol = columns.firstOrNull { it.type == "DATE" || it.key.contains("day", true) || it.key.contains("date", true) }
                val grouped = displayRows.groupBy { row ->
                    val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                    (groupCol?.let { cells[it.key] } ?: row.dateOrGroup).ifBlank { "—" }
                }
                itemsIndexed(grouped.keys.toList(), key = { _, k -> k }) { _, gKey ->
                    val groupRows = grouped[gKey].orEmpty()
                    SectionCard {
                        Text(gKey, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
                        Spacer(Modifier.height(6.dp))
                        groupRows.forEach { row ->
                            val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                            val line = columns.filter { it.key != groupCol?.key }
                                .mapNotNull { col -> displayCell(col, cells).takeIf { it.isNotBlank() } }
                                .joinToString(" • ")
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(line.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                PinToggleIconButton(
                                    isPinned = "custom_row:${row.id}" in pinnedRowKeys,
                                    onToggle = { onToggleRowPin(row) }
                                )
                                IconButton(onClick = { editingRow = row; showRowDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                }
                            }
                        }
                    }
                }
            } else if (viewMode == TrackerViewMode.CHART) {
                val numCol = columns.firstOrNull { it.type == "NUMBER" || it.type == "FORMULA" }
                val points = displayRows.map { row ->
                    val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                    val label = columns.firstOrNull()?.let { displayCell(it, cells) }.orEmpty().ifBlank { row.dateOrGroup.ifBlank { "#" } }
                    val v = when {
                        numCol?.type == "FORMULA" -> FormulaEngine.evaluateRowFormula(numCol.formula, cells, columns, allRowsById) ?: 0.0
                        numCol != null -> cells[numCol.key]?.toDoubleOrNull() ?: row.numericValue
                        else -> row.numericValue
                    }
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
                itemsIndexed(displayRows, key = { _, row -> row.id }) { idx, row ->
                    val cells = SeedDataProvider.parseCellsJson(row.cellsJson)
                    val titleVal = columns.firstOrNull()?.let { displayCell(it, cells) }.orEmpty().ifBlank { "Row" }
                    val isRowPinned = "custom_row:${row.id}" in pinnedRowKeys
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(titleVal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                columns.drop(1).forEach { col ->
                                    val v = displayCell(col, cells)
                                    if (v.isNotBlank()) {
                                        if (col.type == "ATTACHMENT") {
                                            val att = SeedDataProvider.parseAttachmentValue(cells[col.key].orEmpty())
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent)
                                                Spacer(Modifier.width(4.dp))
                                                Text("${col.label}: $v", style = MaterialTheme.typography.bodySmall, color = accent, modifier = Modifier.weight(1f, fill = false))
                                                if (att != null) {
                                                    IconButton(onClick = {
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(att.uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                                                        }
                                                    }) {
                                                        Icon(Icons.Outlined.OpenInNew, contentDescription = att.label, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        } else {
                                            Text(
                                                "${col.label}: $v",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (col.type == "FORMULA") accent else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (row.notes.isNotBlank()) {
                                    Text(row.notes, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            PinToggleIconButton(
                                isPinned = isRowPinned,
                                onToggle = { onToggleRowPin(row) },
                                testTag = "pin_custom_row_${row.id}"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (canReorderRows) {
                                MoveUpDownButtons(
                                    canMoveUp = idx > 0,
                                    canMoveDown = idx < displayRows.lastIndex,
                                    onMoveUp = { onMoveRow(row, rows, -1) },
                                    onMoveDown = { onMoveRow(row, rows, 1) }
                                )
                            }
                            if (columns.isNotEmpty() && columns.first().type != "FORMULA") {
                                IconButton(onClick = { renamingRowTarget = row }) {
                                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { editingRow = row; showRowDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.editButton, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { pendingDeleteRow = row }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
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
        var activeAttachmentColKey by remember { mutableStateOf<String?>(null) }

        val attachLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            val targetKey = activeAttachmentColKey
            if (uri != null && targetKey != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val label = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "File" } ?: "File"
                initialCells[targetKey] = SeedDataProvider.encodeAttachmentValue(AttachmentValue(label, uri.toString()))
            }
        }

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
                            "DROPDOWN" -> {
                                val options = remember(col.optionsJson) {
                                    SeedDataProvider.parseStringListJson(col.optionsJson)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(col.label, style = MaterialTheme.typography.labelMedium)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        options.forEach { opt ->
                                            FilterChip(
                                                selected = currentVal == opt,
                                                onClick = { initialCells[col.key] = if (currentVal == opt) "" else opt },
                                                label = { Text(opt) }
                                            )
                                        }
                                    }
                                }
                            }
                            "MULTI_SELECT" -> {
                                val options = remember(col.optionsJson) {
                                    SeedDataProvider.parseStringListJson(col.optionsJson)
                                }
                                val selected = SeedDataProvider.parseStringListJson(currentVal).toSet()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(col.label, style = MaterialTheme.typography.labelMedium)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        options.forEach { opt ->
                                            val isChecked = opt in selected
                                            FilterChip(
                                                selected = isChecked,
                                                onClick = {
                                                    val next = if (isChecked) selected - opt else selected + opt
                                                    initialCells[col.key] = SeedDataProvider.encodeStringListJson(next.toList())
                                                },
                                                label = { Text(opt) }
                                            )
                                        }
                                    }
                                }
                            }
                            "ATTACHMENT" -> {
                                val att = SeedDataProvider.parseAttachmentValue(currentVal)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            activeAttachmentColKey = col.key
                                            attachLauncher.launch(arrayOf("*/*"))
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(att?.label ?: "${col.label}: ${strings.os.attachFileButton}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (att != null) {
                                        IconButton(onClick = { initialCells[col.key] = "" }) {
                                            Icon(Icons.Filled.Clear, contentDescription = strings.cancelButton)
                                        }
                                    }
                                }
                            }
                            "RELATION" -> {
                                val targetTable = tablesById[col.relationTableId]
                                val targetCols = targetTable?.let { SeedDataProvider.parseColumnsJson(it.columnsJson) }.orEmpty()
                                val targetRows = allRows.filter { it.tableId == col.relationTableId }
                                val selectedIds = SeedDataProvider.parseStringListJson(currentVal).toSet()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                                        Text("${col.label} (${targetTable?.title ?: strings.os.fieldRelation})", style = MaterialTheme.typography.labelMedium)
                                    }
                                    if (targetRows.isEmpty()) {
                                        Text(strings.emptyStateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            targetRows.forEach { tRow ->
                                                val tCells = SeedDataProvider.parseCellsJson(tRow.cellsJson)
                                                val tLabel = targetCols.firstOrNull()?.let { tCells[it.key] }?.takeIf { it.isNotBlank() }
                                                    ?: tCells.values.firstOrNull { it.isNotBlank() }
                                                    ?: tRow.dateOrGroup.ifBlank { tRow.id.take(6) }
                                                val isLinked = tRow.id in selectedIds
                                                FilterChip(
                                                    selected = isLinked,
                                                    onClick = {
                                                        val next = if (isLinked) selectedIds - tRow.id else selectedIds + tRow.id
                                                        initialCells[col.key] = SeedDataProvider.encodeStringListJson(next.toList())
                                                    },
                                                    label = { Text(tLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            "FORMULA" -> {
                                val evaluated = FormulaEngine.evaluateRowFormula(
                                    expression = col.formula,
                                    rowCells = initialCells.toMap(),
                                    columns = columns,
                                    allRowsById = allRowsById,
                                    visitedCols = setOf(col.key)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.copy(alpha = 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Functions, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                            Text("${col.label} (${col.formula})", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            FormulaEngine.formatCalculatedValue(evaluated),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                    }
                                }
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
                            ?: columns.firstOrNull { it.type == "FORMULA" }?.let {
                                FormulaEngine.evaluateRowFormula(it.formula, cleaned, columns, allRowsById)
                            }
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
        var newColOptionsCsv by remember { mutableStateOf("") }
        var newColFormula by remember { mutableStateOf("") }
        var newColRelTableId by remember { mutableStateOf(allTables.firstOrNull { it.id != table.id }?.id ?: "") }

        AlertDialog(
            onDismissRequest = { showColumnsDialog = false },
            title = { Text(strings.addColumnButton) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = descInput, onValueChange = { descInput = it }, label = { Text(strings.notesLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    editableCols.forEachIndexed { idx, col ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = col.label,
                                onValueChange = { editableCols[idx] = col.copy(label = it) },
                                label = { Text("${col.type} (${col.key})") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            MoveUpDownButtons(
                                canMoveUp = idx > 0,
                                canMoveDown = idx < editableCols.lastIndex,
                                onMoveUp = {
                                    val moved = editableCols.removeAt(idx)
                                    editableCols.add(idx - 1, moved)
                                },
                                onMoveDown = {
                                    val moved = editableCols.removeAt(idx)
                                    editableCols.add(idx + 1, moved)
                                }
                            )
                            if (editableCols.size > 1) {
                                IconButton(onClick = { editableCols.removeAt(idx) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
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
                                val slug = newColLabel.trim().lowercase(Locale.US)
                                    .replace(Regex("[^a-z0-9]+"), "_").trim('_')
                                    .ifBlank { "col_${System.currentTimeMillis()}" }
                                val uniqueKey = if (editableCols.any { it.key == slug }) "${slug}_${editableCols.size}" else slug
                                val optsJson = if (newColType == "DROPDOWN" || newColType == "MULTI_SELECT") {
                                    SeedDataProvider.encodeStringListJson(newColOptionsCsv.split(",").map { it.trim() })
                                } else "[]"
                                editableCols.add(
                                    CustomColumnSpec(
                                        key = uniqueKey,
                                        label = newColLabel.trim(),
                                        type = newColType,
                                        optionsJson = optsJson,
                                        formula = if (newColType == "FORMULA") newColFormula.trim() else "",
                                        relationTableId = if (newColType == "RELATION") newColRelTableId else ""
                                    )
                                )
                                newColLabel = ""
                                newColOptionsCsv = ""
                                newColFormula = ""
                            }
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = strings.addColumnButton)
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ALL_COLUMN_TYPES.forEach { t ->
                            FilterChip(selected = newColType == t, onClick = { newColType = t }, label = { Text(t) })
                        }
                    }
                    if (newColType == "DROPDOWN" || newColType == "MULTI_SELECT") {
                        OutlinedTextField(
                            value = newColOptionsCsv,
                            onValueChange = { newColOptionsCsv = it },
                            label = { Text(strings.os.optionsCsvHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (newColType == "FORMULA") {
                        OutlinedTextField(
                            value = newColFormula,
                            onValueChange = { newColFormula = it },
                            label = { Text(strings.os.formulaHint) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (newColType == "RELATION") {
                        val candidates = allTables.filter { it.id != table.id }
                        if (candidates.isNotEmpty()) {
                            Text(strings.os.targetTableLabel, style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                candidates.forEach { tbl ->
                                    FilterChip(
                                        selected = newColRelTableId == tbl.id,
                                        onClick = { newColRelTableId = tbl.id },
                                        label = { Text(tbl.title) }
                                    )
                                }
                            }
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

    if (showRenameTableDialog) {
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = table.title,
            onDismiss = { showRenameTableDialog = false },
            onConfirm = { newTitle ->
                onUpdateTable(table.copy(title = newTitle.trim()))
                showRenameTableDialog = false
            }
        )
    }

    renamingRowTarget?.let { targetRow ->
        val firstCol = columns.firstOrNull()
        val cells = SeedDataProvider.parseCellsJson(targetRow.cellsJson).toMutableMap()
        val initialVal = firstCol?.let { cells[it.key] }.orEmpty().ifBlank { targetRow.dateOrGroup }
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = initialVal,
            onDismiss = { renamingRowTarget = null },
            onConfirm = { newName ->
                if (firstCol != null) {
                    cells[firstCol.key] = newName.trim()
                    onUpsertRow(targetRow.copy(cellsJson = SeedDataProvider.encodeCellsJson(cells)))
                }
                renamingRowTarget = null
            }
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
