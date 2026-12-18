package com.example.ui.screens.trackers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.PinnedItem
import com.example.data.prefs.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import androidx.compose.material3.Surface
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CurrencySelectorField
import com.example.ui.components.DatePickerField
import com.example.ui.components.DonutSlice
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnhancedBarComparisonChart
import com.example.ui.components.InputSanitizers
import com.example.ui.components.MoveUpDownButtons
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.RenameItemDialog
import com.example.ui.components.SectionCard
import com.example.ui.components.SpreadsheetTableCard
import com.example.ui.components.TrackerViewMode
import com.example.ui.components.TrackerViewSwitcher
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BudgetLedgerScreen(
    state: LifeLedgerUiState,
    openAddExpenseInitially: Boolean = false,
    onConsumedInitialDialog: () -> Unit = {},
    onUpsertCashflow: (CashflowEntry) -> Unit,
    onDeleteCashflow: (CashflowEntry) -> Unit,
    onUpsertBudgetRule: (BudgetRule) -> Unit,
    onDeleteBudgetRule: (BudgetRule) -> Unit,
    onMoveBudgetRule: (BudgetRule, Int) -> Unit = { _, _ -> },
    onApplyStarterSplit: () -> Unit,
    onTogglePin: (PinnedItem) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val cur = state.settings.defaultCurrency.ifBlank { "EGP" }
    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }
    var viewMode by remember { mutableStateOf(TrackerViewMode.CARDS) }
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE
    var editingEntry by remember { mutableStateOf<CashflowEntry?>(null) }
    var showEntryDialog by remember { mutableStateOf(openAddExpenseInitially) }
    if (openAddExpenseInitially) onConsumedInitialDialog()

    var editingRule by remember { mutableStateOf<BudgetRule?>(null) }
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CashflowEntry?>(null) }
    var pendingDeleteRule by remember { mutableStateOf<BudgetRule?>(null) }
    var renamingRule by remember { mutableStateOf<BudgetRule?>(null) }

    val totalIncome = state.cashflowEntries.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = state.cashflowEntries.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val remaining = totalIncome - totalExpense
    val totalPercent = state.budgetRules.sumOf { it.percentage }

    val filtered = state.cashflowEntries.filter { typeFilter == "ALL" || it.type == typeFilter }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingEntry = null; showEntryDialog = true },
                modifier = Modifier.testTag("add_cashflow_fab")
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
            // Summary Card
            item {
                SectionCard {
                    val savingsRate = if (totalIncome > 0.0) ((totalIncome - totalExpense) / totalIncome) * 100.0 else null
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.trackerBudgetTitle, style = MaterialTheme.typography.headlineSmall)
                        if (savingsRate != null) {
                            val srColor = if (savingsRate >= 0) EmeraldSuccess else CrimsonError
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = srColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "${strings.os.savingsRateLabel}: ${String.format(Locale.US, "%.0f%%", savingsRate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = srColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(strings.incomeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(Locale.US, "%,.0f", totalIncome)} $cur", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(strings.expenseLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(Locale.US, "%,.0f", totalExpense)} $cur", style = MaterialTheme.typography.titleMedium, color = CrimsonError, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(strings.remainingLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${String.format(Locale.US, "%,.0f", remaining)} $cur",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (remaining >= 0) MaterialTheme.colorScheme.primary else CrimsonError,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    EnhancedBarComparisonChart(
                        incomeTotal = totalIncome,
                        expenseTotal = totalExpense,
                        incomeLabel = strings.incomeLabel,
                        expenseLabel = strings.expenseLabel,
                        currency = cur
                    )
                }
            }

            item {
                TrackerViewSwitcher(
                    selectedMode = viewMode,
                    availableModes = listOf(TrackerViewMode.CARDS, TrackerViewMode.TABLE, TrackerViewMode.CHART),
                    onSelectMode = { viewMode = it }
                )
            }

            // Flexible Rule-Based Budget Splitter (any arbitrary percentages allowed)
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.budgetSplitterTitle, style = MaterialTheme.typography.titleMedium)
                            if (state.budgetRules.isNotEmpty()) {
                                Text(
                                    text = "${strings.allocationTotalLabel}: ${String.format(Locale.US, "%.1f%%", totalPercent)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        TextButton(
                            onClick = { editingRule = null; showAddRuleDialog = true },
                            modifier = Modifier.testTag("add_budget_rule_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addBudgetRuleButton)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.budgetRules.isEmpty()) {
                        OutlinedButton(
                            onClick = onApplyStarterSplit,
                            modifier = Modifier.fillMaxWidth().testTag("apply_starter_split_button")
                        ) {
                            Text(strings.applyStarterSplitButton)
                        }
                    } else {
                        val sortedRules = state.budgetRules.sortedBy { it.sortOrder }
                        sortedRules.forEachIndexed { idx, rule ->
                            val label = when (state.settings.language) {
                                AppLanguage.AR -> rule.nameAr.ifBlank { rule.name }
                                AppLanguage.JA -> rule.nameJa.ifBlank { rule.name }
                                else -> rule.name
                            }
                            val allocated = totalIncome * (rule.percentage / 100.0)
                            val ruleColor = Color(rule.colorHex)
                            val ruleCur = rule.currency.ifBlank { cur }
                            val rulePinKey = "budget_rule:${rule.id}"
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("$label (${String.format(Locale.US, "%.1f", rule.percentage)}%)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                            Text("${String.format(Locale.US, "%,.0f", allocated)} $ruleCur", style = MaterialTheme.typography.labelLarge, color = ruleColor)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { (rule.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                            color = ruleColor,
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                        )
                                    }
                                    PinToggleIconButton(
                                        isPinned = rulePinKey in pinnedKeys,
                                        onToggle = {
                                            onTogglePin(
                                                PinnedItem(
                                                    key = rulePinKey,
                                                    kind = "BUDGET_RULE",
                                                    targetTab = "TRACKERS",
                                                    trackerRoute = "BUDGET",
                                                    targetId = rule.id,
                                                    title = label,
                                                    subtitle = "${String.format(Locale.US, "%.1f", rule.percentage)}% • $ruleCur"
                                                )
                                            )
                                        }
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    MoveUpDownButtons(
                                        canMoveUp = idx > 0,
                                        canMoveDown = idx < sortedRules.lastIndex,
                                        onMoveUp = { onMoveBudgetRule(rule, -1) },
                                        onMoveDown = { onMoveBudgetRule(rule, 1) }
                                    )
                                    IconButton(onClick = { renamingRule = rule }) {
                                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = strings.renameLabel)
                                    }
                                    IconButton(onClick = { editingRule = rule; showAddRuleDialog = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                                    }
                                    IconButton(onClick = { pendingDeleteRule = rule }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Cashflow Filter & Rows
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = typeFilter == "ALL", onClick = { typeFilter = "ALL" }, label = { Text(strings.allFilter) })
                    FilterChip(selected = typeFilter == "INCOME", onClick = { typeFilter = "INCOME" }, label = { Text(strings.incomeLabel) })
                    FilterChip(selected = typeFilter == "EXPENSE", onClick = { typeFilter = "EXPENSE" }, label = { Text(strings.expenseLabel) })
                }
            }

            if (filtered.isEmpty()) {
                item { EmptyStateCard(strings.emptyStateMessage) }
            } else if (viewMode == TrackerViewMode.TABLE) {
                item {
                    SpreadsheetTableCard(
                        headers = listOf("Date", "Type", "Item", "Category", "Amount"),
                        rows = filtered.map { e ->
                            listOf(
                                e.date,
                                if (e.type == "INCOME") strings.incomeLabel else strings.expenseLabel,
                                e.partyOrItem,
                                e.category,
                                "${String.format(Locale.US, "%.2f", e.amount)} ${e.currency.ifBlank { cur }}"
                            )
                        },
                        onRowClick = { idx ->
                            filtered.getOrNull(idx)?.let { editingEntry = it; showEntryDialog = true }
                        }
                    )
                }
            } else if (viewMode == TrackerViewMode.CHART) {
                item {
                    SectionCard {
                        Text(strings.os.spendingBreakdownTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        val byCategory = filtered.groupBy { it.category.ifBlank { "General" } }
                        val palette = listOf(CoralAccent, WarmAmberSecondary, Color(0xFF2563EB), Color(0xFF7C3AED), EmeraldSuccess, CrimsonError)
                        val slices = byCategory.entries
                            .map { (cat, list) -> cat to list.sumOf { it.amount } }
                            .sortedByDescending { it.second }
                            .take(6)
                            .mapIndexed { idx, (cat, sum) -> DonutSlice(cat, sum, palette[idx % palette.size]) }
                        val totalFiltered = filtered.sumOf { it.amount }
                        CategoryDonutChart(
                            slices = slices,
                            centerLabel = cur,
                            centerValue = String.format(Locale.US, "%,.0f", totalFiltered)
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    val isIncome = entry.type == "INCOME"
                    val entryCur = entry.currency.ifBlank { cur }
                    val pinKey = "cashflow:${entry.id}"
                    SectionCard {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.partyOrItem, style = MaterialTheme.typography.titleMedium)
                                Text("${entry.date} • ${entry.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (entry.notes.isNotBlank()) {
                                    Text(entry.notes, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                text = "${if (isIncome) "+" else "-"}${String.format(Locale.US, "%,.0f", entry.amount)} $entryCur",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isIncome) EmeraldSuccess else CrimsonError,
                                fontWeight = FontWeight.Bold
                            )
                            PinToggleIconButton(
                                isPinned = pinKey in pinnedKeys,
                                onToggle = {
                                    onTogglePin(
                                        PinnedItem(
                                            key = pinKey,
                                            kind = "CASHFLOW",
                                            targetTab = "TRACKERS",
                                            trackerRoute = "BUDGET",
                                            targetId = entry.id,
                                            title = entry.partyOrItem,
                                            subtitle = "${entry.date} • ${String.format(Locale.US, "%,.0f", entry.amount)} $entryCur"
                                        )
                                    )
                                }
                            )
                            IconButton(onClick = { editingEntry = entry; showEntryDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = strings.editButton)
                            }
                            IconButton(onClick = { pendingDelete = entry }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(64.dp)) }
        }
    }

    if (showEntryDialog) {
        CashflowDialog(
            initial = editingEntry,
            defaultType = if (openAddExpenseInitially) "EXPENSE" else "INCOME",
            defaultCurrency = cur,
            onDismiss = { showEntryDialog = false },
            onSave = { onUpsertCashflow(it); showEntryDialog = false }
        )
    }

    if (showAddRuleDialog) {
        val rule = editingRule
        var name by remember(rule?.id) { mutableStateOf(rule?.name ?: "") }
        var pctText by remember(rule?.id) { mutableStateOf(rule?.percentage?.toString() ?: "") }
        var pctSlider by remember(rule?.id) { mutableDoubleStateOf(rule?.percentage ?: 0.0) }
        var ruleCurrency by remember(rule?.id) { mutableStateOf(rule?.currency ?: cur) }
        val palette = listOf(0xFF0284C7L, 0xFF059669L, 0xFFD97706L, 0xFF7C3AEDL, 0xFF164E63L)
        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false; editingRule = null },
            title = { Text(if (rule == null) strings.addBudgetRuleButton else strings.editButton) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.ruleNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pctText,
                        onValueChange = { raw ->
                            val clean = InputSanitizers.filterDecimalInput(raw, maxLength = 6)
                            pctText = clean
                            clean.toDoubleOrNull()?.let { v -> pctSlider = v.coerceIn(0.0, 100.0) }
                        },
                        label = { Text(strings.percentageLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Slider(
                        value = pctSlider.toFloat().coerceIn(0f, 100f),
                        onValueChange = {
                            pctSlider = it.toDouble()
                            pctText = String.format(Locale.US, "%.1f", it)
                        },
                        valueRange = 0f..100f
                    )
                    CurrencySelectorField(
                        value = ruleCurrency,
                        onValueChange = { ruleCurrency = it },
                        label = strings.currencyLabel,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "budget_rule_currency_select"
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val trimmed = name.trim()
                        val finalPct = (pctText.toDoubleOrNull() ?: pctSlider).coerceAtLeast(0.0)
                        val updated = if (rule != null) {
                            rule.copy(name = trimmed, percentage = finalPct, currency = ruleCurrency.trim().ifBlank { cur })
                        } else {
                            BudgetRule(
                                name = trimmed,
                                percentage = finalPct,
                                categoryKey = trimmed,
                                colorHex = palette[state.budgetRules.size % palette.size],
                                currency = ruleCurrency.trim().ifBlank { cur },
                                sortOrder = state.budgetRules.size
                            )
                        }
                        onUpsertBudgetRule(updated)
                        showAddRuleDialog = false
                        editingRule = null
                    }
                ) {
                    Text(strings.saveButton)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRuleDialog = false; editingRule = null }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.partyOrItem,
            onConfirm = { onDeleteCashflow(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }

    pendingDeleteRule?.let { targetRule ->
        ConfirmDeleteDialog(
            itemName = targetRule.name,
            onConfirm = { onDeleteBudgetRule(targetRule); pendingDeleteRule = null },
            onDismiss = { pendingDeleteRule = null }
        )
    }

    renamingRule?.let { targetRule ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = targetRule.name,
            onDismiss = { renamingRule = null },
            onConfirm = { newName ->
                onUpsertBudgetRule(targetRule.copy(name = newName.trim()))
                renamingRule = null
            }
        )
    }
}

@Composable
private fun CashflowDialog(
    initial: CashflowEntry?,
    defaultType: String,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (CashflowEntry) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var date by remember { mutableStateOf(initial?.date ?: today) }
    var type by remember { mutableStateOf(initial?.type ?: defaultType) }
    var party by remember { mutableStateOf(initial?.partyOrItem ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var amount by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var currency by remember { mutableStateOf(initial?.currency ?: defaultCurrency) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.cashflowLedgerTitle else strings.editButton) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text(strings.incomeLabel) })
                    FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text(strings.expenseLabel) })
                }
                DatePickerField(
                    value = date,
                    onValueChange = { date = it },
                    label = strings.dayLabel,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "cashflow_date_input"
                )
                OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text("Source / Item") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = InputSanitizers.filterDecimalInput(it) },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    CurrencySelectorField(
                        value = currency,
                        onValueChange = { currency = it },
                        label = strings.currencyLabel,
                        modifier = Modifier.weight(1f),
                        testTag = "cashflow_currency_select"
                    )
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesLabel) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = party.isNotBlank() &&
                    InputSanitizers.isValidIsoDate(date) &&
                    (amount.toDoubleOrNull() ?: -1.0) >= 0.0 &&
                    amount.isNotBlank(),
                onClick = {
                    val base = initial ?: CashflowEntry(date = date, type = type, partyOrItem = party, amount = 0.0)
                    onSave(
                        base.copy(
                            date = date.trim(),
                            type = type,
                            partyOrItem = party.trim(),
                            category = category.trim().ifBlank { "General" },
                            amount = amount.toDoubleOrNull() ?: 0.0,
                            currency = currency.trim().ifBlank { defaultCurrency },
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
