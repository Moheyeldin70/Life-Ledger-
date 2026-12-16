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
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.prefs.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.CashflowBarChart
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun BudgetLedgerScreen(
    state: LifeLedgerUiState,
    openAddExpenseInitially: Boolean = false,
    onConsumedInitialDialog: () -> Unit = {},
    onUpsertCashflow: (CashflowEntry) -> Unit,
    onDeleteCashflow: (CashflowEntry) -> Unit,
    onUpsertBudgetRule: (BudgetRule) -> Unit,
    onDeleteBudgetRule: (BudgetRule) -> Unit,
    onApplyStarterSplit: () -> Unit
) {
    val strings = LocalAppStrings.current
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE
    var editingEntry by remember { mutableStateOf<CashflowEntry?>(null) }
    var showEntryDialog by remember { mutableStateOf(openAddExpenseInitially) }
    if (openAddExpenseInitially) onConsumedInitialDialog()

    var editingRule by remember { mutableStateOf<BudgetRule?>(null) }
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CashflowEntry?>(null) }
    var pendingDeleteRule by remember { mutableStateOf<BudgetRule?>(null) }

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
                    Text(strings.trackerBudgetTitle, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(strings.incomeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(Locale.US, "%,.0f", totalIncome)} EGP", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(strings.expenseLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${String.format(Locale.US, "%,.0f", totalExpense)} EGP", style = MaterialTheme.typography.titleMedium, color = CrimsonError, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text(strings.remainingLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${String.format(Locale.US, "%,.0f", remaining)} EGP",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (remaining >= 0) MaterialTheme.colorScheme.primary else CrimsonError,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    CashflowBarChart(incomeTotal = totalIncome, expenseTotal = totalExpense)
                }
            }

            // Rule-Based Budget Splitter
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.budgetSplitterTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (state.budgetRules.isNotEmpty()) {
                            Text(
                                text = "${strings.allocationTotalLabel}: ${String.format(Locale.US, "%.0f%%", totalPercent)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (totalPercent.roundToInt() == 100) EmeraldSuccess else CrimsonError
                            )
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
                        state.budgetRules.forEach { rule ->
                            val label = when (state.settings.language) {
                                AppLanguage.AR -> rule.nameAr.ifBlank { rule.name }
                                AppLanguage.JA -> rule.nameJa.ifBlank { rule.name }
                                AppLanguage.EN -> rule.name
                            }
                            val allocated = totalIncome * (rule.percentage / 100.0)
                            val ruleColor = Color(rule.colorHex)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("$label (${rule.percentage.roundToInt()}%)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text("${String.format(Locale.US, "%,.0f", allocated)} EGP", style = MaterialTheme.typography.labelLarge, color = ruleColor)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (rule.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                        color = ruleColor,
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                    )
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
            } else {
                items(filtered, key = { it.id }) { entry ->
                    val isIncome = entry.type == "INCOME"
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
                                text = "${if (isIncome) "+" else "-"}${String.format(Locale.US, "%,.0f", entry.amount)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isIncome) EmeraldSuccess else CrimsonError,
                                fontWeight = FontWeight.Bold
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
            onDismiss = { showEntryDialog = false },
            onSave = { onUpsertCashflow(it); showEntryDialog = false }
        )
    }

    if (showAddRuleDialog) {
        val rule = editingRule
        var name by remember(rule?.id) { mutableStateOf(rule?.name ?: "") }
        var pct by remember(rule?.id) { mutableDoubleStateOf(rule?.percentage ?: 25.0) }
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
                    Text("${strings.percentageLabel}: ${pct.roundToInt()}%", style = MaterialTheme.typography.titleMedium)
                    Slider(value = pct.toFloat(), onValueChange = { pct = it.toDouble() }, valueRange = 0f..100f)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val trimmed = name.trim()
                        val updated = if (rule != null) {
                            rule.copy(name = trimmed, percentage = pct.roundToInt().toDouble())
                        } else {
                            BudgetRule(
                                name = trimmed,
                                percentage = pct.roundToInt().toDouble(),
                                categoryKey = trimmed,
                                colorHex = palette[state.budgetRules.size % palette.size],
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
}

@Composable
private fun CashflowDialog(
    initial: CashflowEntry?,
    defaultType: String,
    onDismiss: () -> Unit,
    onSave: (CashflowEntry) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var date by remember { mutableStateOf(initial?.date ?: today) }
    var type by remember { mutableStateOf(initial?.type ?: defaultType) }
    var party by remember { mutableStateOf(initial?.partyOrItem ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Personal") }
    var amount by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.cashflowLedgerTitle else strings.editButton) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text(strings.incomeLabel) })
                    FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text(strings.expenseLabel) })
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text("Source / Item") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount (EGP)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text(strings.notesLabel) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = party.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0,
                onClick = {
                    val base = initial ?: CashflowEntry(date = date, type = type, partyOrItem = party, amount = 0.0)
                    onSave(base.copy(date = date.trim(), type = type, partyOrItem = party.trim(), category = category.trim(), amount = amount.toDoubleOrNull() ?: 0.0, notes = notes.trim()))
                }
            ) { Text(strings.saveButton) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancelButton) } }
    )
}
