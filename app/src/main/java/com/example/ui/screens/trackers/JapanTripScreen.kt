package com.example.ui.screens.trackers

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import com.example.R
import com.example.data.model.JapanExpense
import com.example.data.model.PinnedItem
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencySelectorField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InputSanitizers
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.SectionCard
import com.example.ui.components.SpreadsheetTableCard
import com.example.ui.components.TrackerViewMode
import com.example.ui.components.TrackerViewSwitcher
import com.example.ui.theme.CrimsonError
import java.util.Locale

@Composable
fun JapanTripScreen(
    state: LifeLedgerUiState,
    onUpsert: (JapanExpense) -> Unit,
    onDelete: (JapanExpense) -> Unit,
    onUpdateRate: (Double) -> Unit,
    onLoadTemplate: () -> Unit = {},
    onTogglePin: (PinnedItem) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val fallbackCur = state.settings.defaultCurrency.ifBlank { "EGP" }
    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }
    var viewMode by remember { mutableStateOf(TrackerViewMode.CARDS) }
    var scopeFilter by remember { mutableStateOf("ALL") } // ALL, JAPAN, EGYPT
    var editingItem by remember { mutableStateOf<JapanExpense?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<JapanExpense?>(null) }

    val inJapanItems = state.japanExpenses.filter { it.locationScope.equals("JAPAN", ignoreCase = true) }
    val inEgyptItems = state.japanExpenses.filter { it.locationScope.equals("EGYPT", ignoreCase = true) }
    val japanSubYen = inJapanItems.sumOf { it.totalYen }
    val egyptSubYen = inEgyptItems.sumOf { it.totalYen }
    val grandYen = state.japanExpenses.sumOf { it.totalYen }
    val grandEgp = state.japanExpenses.sumOf { it.totalEgp }

    val filtered = state.japanExpenses.filter {
        scopeFilter == "ALL" || it.locationScope.equals(scopeFilter, ignoreCase = true)
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingItem = null; showDialog = true },
                modifier = Modifier.testTag("add_japan_expense_fab")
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_japan_banner),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color(0x33000000), Color(0xCC0F172A))))
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(strings.trackerJapanTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text(
                                text = "${String.format(Locale.US, "%,.0f", grandYen)} JPY  •  ${String.format(Locale.US, "%,.0f", grandEgp)} $fallbackCur",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFBBF24)
                            )
                        }
                    }
                }
            }

            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.inJapan, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(Locale.US, "%,.0f", japanSubYen)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${String.format(Locale.US, "%,.0f", inJapanItems.sumOf { it.totalEgp })} $fallbackCur", style = MaterialTheme.typography.bodySmall)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.inEgypt, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(Locale.US, "%,.0f", egyptSubYen)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${String.format(Locale.US, "%,.0f", inEgyptItems.sumOf { it.totalEgp })} $fallbackCur", style = MaterialTheme.typography.bodySmall)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.grandTotal, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(Locale.US, "%,.0f", grandYen)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("${String.format(Locale.US, "%,.0f", grandEgp)} $fallbackCur", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    var rateInput by remember(state.settings.yenToEgpRate) { mutableStateOf(state.settings.yenToEgpRate.toString()) }
                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = { raw ->
                            val clean = InputSanitizers.filterDecimalInput(raw, maxLength = 10)
                            rateInput = clean
                            clean.toDoubleOrNull()?.let { r -> if (r > 0) onUpdateRate(r) }
                        },
                        label = { Text(strings.exchangeRateLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                TrackerViewSwitcher(
                    selectedMode = viewMode,
                    availableModes = listOf(TrackerViewMode.CARDS, TrackerViewMode.TABLE, TrackerViewMode.GRID),
                    onSelectMode = { viewMode = it }
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = scopeFilter == "ALL", onClick = { scopeFilter = "ALL" }, label = { Text(strings.allFilter) })
                    FilterChip(selected = scopeFilter == "JAPAN", onClick = { scopeFilter = "JAPAN" }, label = { Text(strings.inJapan) })
                    FilterChip(selected = scopeFilter == "EGYPT", onClick = { scopeFilter = "EGYPT" }, label = { Text(strings.inEgypt) })
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(strings.emptyStateMessage)
                }
                if (state.japanExpenses.isEmpty()) {
                    item {
                        OutlinedButton(
                            onClick = onLoadTemplate,
                            modifier = Modifier.fillMaxWidth().testTag("load_japan_template_button")
                        ) {
                            Text(strings.loadTemplateButton)
                        }
                    }
                }
            } else if (viewMode == TrackerViewMode.TABLE) {
                item {
                    SpreadsheetTableCard(
                        headers = listOf(
                            strings.dayLabel,
                            strings.storeLabel,
                            strings.productLabel,
                            strings.qtyLabel,
                            strings.unitPriceYen,
                            strings.grandTotal,
                            "Scope"
                        ),
                        rows = filtered.map { item ->
                            listOf(
                                item.dayLabel,
                                item.storeName,
                                item.productName,
                                item.quantity.toString(),
                                "${String.format(Locale.US, "%.0f", item.unitPriceYen)} ${item.primaryCurrency}",
                                "${String.format(Locale.US, "%.0f", item.totalEgp)} ${item.secondaryCurrency}",
                                item.locationScope
                            )
                        },
                        onRowClick = { idx ->
                            filtered.getOrNull(idx)?.let { editingItem = it; showDialog = true }
                        }
                    )
                }
            } else if (viewMode == TrackerViewMode.GRID) {
                items(filtered.chunked(2)) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { item ->
                            SectionCard(modifier = Modifier.weight(1f)) {
                                Text(item.productName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(item.storeName.ifBlank { item.locationScope }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text("${item.quantity} × ${String.format(Locale.US, "%.0f", item.unitPriceYen)} ${item.primaryCurrency}", style = MaterialTheme.typography.labelSmall)
                                Text("${String.format(Locale.US, "%.0f", item.totalEgp)} ${item.secondaryCurrency}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Row {
                                    PinToggleIconButton(
                                        isPinned = "japan:${item.id}" in pinnedKeys,
                                        onToggle = {
                                            onTogglePin(
                                                PinnedItem(
                                                    key = "japan:${item.id}",
                                                    kind = "JAPAN",
                                                    targetTab = "TRACKERS",
                                                    trackerRoute = "JAPAN",
                                                    targetId = item.id,
                                                    title = item.productName,
                                                    subtitle = "${String.format(Locale.US, "%,.0f", item.totalYen)} ${item.primaryCurrency}"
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
            } else {
                items(filtered, key = { it.id }) { item ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.productName, style = MaterialTheme.typography.titleMedium)
                                val meta = listOf(
                                    item.dayLabel,
                                    item.storeName,
                                    if (item.locationScope.equals("JAPAN", true)) strings.inJapan else if (item.locationScope.equals("EGYPT", true)) strings.inEgypt else item.locationScope
                                ).filter { it.isNotBlank() }.joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${item.quantity} × ${String.format(Locale.US, "%.0f", item.unitPriceYen)} ${item.primaryCurrency} = ${String.format(Locale.US, "%,.0f", item.totalYen)} (${String.format(Locale.US, "%.0f", item.totalEgp)} ${item.secondaryCurrency})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            PinToggleIconButton(
                                isPinned = "japan:${item.id}" in pinnedKeys,
                                onToggle = {
                                    onTogglePin(
                                        PinnedItem(
                                            key = "japan:${item.id}",
                                            kind = "JAPAN",
                                            targetTab = "TRACKERS",
                                            trackerRoute = "JAPAN",
                                            targetId = item.id,
                                            title = item.productName,
                                            subtitle = "${String.format(Locale.US, "%,.0f", item.totalYen)} ${item.primaryCurrency}"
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
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showDialog) {
        JapanExpenseDialog(
            initial = editingItem,
            defaultRate = state.settings.yenToEgpRate,
            defaultSecondaryCurrency = fallbackCur,
            onDismiss = { showDialog = false },
            onSave = {
                onUpsert(it)
                showDialog = false
            }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.productName,
            onConfirm = { onDelete(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JapanExpenseDialog(
    initial: JapanExpense?,
    defaultRate: Double,
    defaultSecondaryCurrency: String,
    onDismiss: () -> Unit,
    onSave: (JapanExpense) -> Unit
) {
    val strings = LocalAppStrings.current
    var dayLabel by remember { mutableStateOf(initial?.dayLabel ?: "") }
    var storeName by remember { mutableStateOf(initial?.storeName ?: "") }
    var productName by remember { mutableStateOf(initial?.productName ?: "") }
    var quantity by remember { mutableStateOf(initial?.quantity?.toString() ?: "1") }
    var unitPrice by remember { mutableStateOf(if (initial != null && initial.unitPriceYen > 0) initial.unitPriceYen.toString() else "") }
    var primaryCur by remember { mutableStateOf(initial?.primaryCurrency ?: "JPY") }
    var secondaryCur by remember { mutableStateOf(initial?.secondaryCurrency ?: defaultSecondaryCurrency) }
    var scope by remember { mutableStateOf(initial?.locationScope ?: "JAPAN") }
    var showDayDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addExpense else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = productName, onValueChange = { productName = it }, label = { Text(strings.productLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dayLabel,
                        onValueChange = { dayLabel = it },
                        label = { Text(strings.dayLabel) },
                        trailingIcon = {
                            IconButton(onClick = { showDayDatePicker = true }) {
                                Icon(Icons.Filled.CalendarToday, contentDescription = strings.dayLabel)
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text(strings.storeLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = InputSanitizers.filterIntInput(it, maxLength = 5) },
                        label = { Text(strings.qtyLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitPrice,
                        onValueChange = { unitPrice = InputSanitizers.filterDecimalInput(it, maxLength = 12) },
                        label = { Text(strings.unitPriceYen) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencySelectorField(
                        value = primaryCur,
                        onValueChange = { primaryCur = it },
                        label = "${strings.currencyLabel} 1",
                        modifier = Modifier.weight(1f),
                        testTag = "japan_primary_currency_select"
                    )
                    CurrencySelectorField(
                        value = secondaryCur,
                        onValueChange = { secondaryCur = it },
                        label = "${strings.currencyLabel} 2",
                        modifier = Modifier.weight(1f),
                        testTag = "japan_secondary_currency_select"
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = scope == "JAPAN", onClick = { scope = "JAPAN" }, label = { Text(strings.inJapan) })
                    FilterChip(selected = scope == "EGYPT", onClick = { scope = "EGYPT" }, label = { Text(strings.inEgypt) })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = productName.isNotBlank(),
                onClick = {
                    val base = initial ?: JapanExpense(dayLabel = dayLabel, storeName = storeName, productName = productName)
                    onSave(
                        base.copy(
                            dayLabel = dayLabel.trim(),
                            storeName = storeName.trim(),
                            productName = productName.trim(),
                            quantity = quantity.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            unitPriceYen = unitPrice.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            exchangeRateEgpPerYen = defaultRate,
                            primaryCurrency = primaryCur.trim().ifBlank { "JPY" },
                            secondaryCurrency = secondaryCur.trim().ifBlank { defaultSecondaryCurrency },
                            locationScope = scope
                        )
                    )
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )

    if (showDayDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = InputSanitizers.isoDateToUtcMillis(dayLabel) ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDayDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { dayLabel = InputSanitizers.utcMillisToIsoDate(it) }
                    showDayDatePicker = false
                }) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { showDayDatePicker = false }) { Text(strings.cancelButton) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
