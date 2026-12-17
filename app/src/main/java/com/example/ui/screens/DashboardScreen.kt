package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.CashflowBarChart
import com.example.ui.components.KpiTile
import com.example.ui.components.SectionCard
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: LifeLedgerUiState,
    isWideScreen: Boolean,
    onQuickAddTask: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickLogFitness: () -> Unit,
    onQuickCheckInHabit: () -> Unit,
    onNavigateReports: () -> Unit,
    onOpenTracker: (String) -> Unit,
    onToggleTodo: (com.example.data.model.TodoItem) -> Unit,
    onToggleRevision: (com.example.data.model.RevisionBlock) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val totalIncome = state.cashflowEntries.filter { it.type == "INCOME" }.sumOf { it.amount }
    val totalExpense = state.cashflowEntries.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val netBalance = totalIncome - totalExpense

    val openTodos = state.todos.filter { !it.isCompleted }
    val todaysTodos = state.todos.filter { it.dueDate.isBlank() || it.dueDate == today }.take(4)
    val todaysRevision = state.revisionBlocks.filter { it.date == today }.ifEmpty { state.revisionBlocks.filter { !it.isCompleted }.take(3) }
    val todaysTutoring = state.tutoringSessions.take(3)

    val latestFit = state.fitnessRecords.firstOrNull()
    val japanTotalYen = state.japanExpenses.sumOf { it.totalYen }
    val japanTotalEgp = state.japanExpenses.sumOf { it.totalEgp }
    val revDone = state.revisionBlocks.count { it.isCompleted }
    val revTotal = state.revisionBlocks.size.coerceAtLeast(1)
    val mediaDone = state.mediaItems.count { it.status == "COMPLETED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(168.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xE60F172A),
                                        Color(0xB3164E63),
                                        Color(0x660F172A)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${strings.offlineFirstBadge} • $today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = WarmAmberSecondary
                            ) {
                                Text(
                                    text = "${state.currentStreak}d",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = strings.welcomeBack,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = state.settings.userName.ifBlank {
                                    state.settings.googleAccountName.ifBlank {
                                        state.settings.googleAccountEmail.substringBefore("@").ifBlank { strings.appTitle }
                                    }
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions
        if (state.settings.showDashboardQuickActions) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.quickActions,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = onQuickAddTask,
                            label = { Text(strings.addTask) },
                            leadingIcon = { Icon(Icons.Filled.AddTask, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("quick_add_task_chip")
                        )
                        AssistChip(
                            onClick = onQuickAddExpense,
                            label = { Text(strings.addExpense) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("quick_add_expense_chip")
                        )
                        AssistChip(
                            onClick = onQuickLogFitness,
                            label = { Text(strings.logMetric) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("quick_log_fitness_chip")
                        )
                        AssistChip(
                            onClick = onQuickCheckInHabit,
                            label = { Text(strings.checkInHabit) },
                            leadingIcon = { Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("quick_checkin_habit_chip")
                        )
                        AssistChip(
                            onClick = onNavigateReports,
                            label = { Text(strings.exportPdf) },
                            leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("quick_export_pdf_chip")
                        )
                    }
                }
            }
        }

        // KPI Grid (Adaptive columns)
        if (state.settings.showDashboardKpis) {
            item {
                val cur = state.settings.defaultCurrency.ifBlank { "EGP" }
                val kpis = listOf(
                    Triple(strings.netBalance, "${String.format(Locale.US, "%.0f", netBalance)} $cur", "${strings.incomeLabel}: ${String.format(Locale.US, "%.0f", totalIncome)}"),
                    Triple(strings.pendingTasks, "${openTodos.size}", "${state.todos.count { it.isCompleted }} / ${state.todos.size} done"),
                    Triple(strings.currentWeight, latestFit?.let { String.format(Locale.US, "%.1f kg", it.weightKg) } ?: "—", latestFit?.let { "BMI ${String.format(Locale.US, "%.1f", it.bmi)}" } ?: "No logs"),
                    Triple(strings.habitStreak, "${state.currentStreak}d", "${strings.bestStreakLabel}: ${state.bestStreak}d"),
                    Triple(strings.japanTotal, String.format(Locale.US, "%.0f", japanTotalYen), "${String.format(Locale.US, "%.0f", japanTotalEgp)} $cur"),
                    Triple(strings.revisionProgress, "$revDone / ${state.revisionBlocks.size}", "${(revDone * 100 / revTotal)}%"),
                    Triple(strings.mediaCompleted, "$mediaDone", "${state.mediaItems.size} tracked")
                )
                val icons = listOf(
                    Icons.Filled.Savings,
                    Icons.Filled.AddTask,
                    Icons.AutoMirrored.Filled.DirectionsRun,
                    Icons.Filled.LocalFireDepartment,
                    Icons.Filled.FlightTakeoff,
                    Icons.AutoMirrored.Filled.MenuBook,
                    Icons.Filled.Movie
                )
                val colors = listOf(
                    EmeraldSuccess,
                    MaterialTheme.colorScheme.primary,
                    CoralAccent,
                    WarmAmberSecondary,
                    Color(0xFF2563EB),
                    Color(0xFF7C3AED),
                    Color(0xFF0D9488)
                )
                val routes = listOf("budget", "tasks", "fitness", "habit", "japan", "revision", "media")

                val cols = if (isWideScreen) 3 else 2
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    kpis.chunked(cols).forEachIndexed { rowIdx, chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            chunk.forEachIndexed { colIdx, (title, value, sub) ->
                                val idx = rowIdx * cols + colIdx
                                KpiTile(
                                    title = title,
                                    value = value,
                                    subtitle = sub,
                                    icon = icons[idx],
                                    accentColor = colors[idx],
                                    modifier = Modifier.weight(1f),
                                    onClick = { onOpenTracker(routes[idx]) }
                                )
                            }
                            if (chunk.size < cols) {
                                repeat(cols - chunk.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        // Cashflow Visual Chart
        if (state.settings.showDashboardCashflowChart) {
            item {
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.cashflowLedgerTitle, style = MaterialTheme.typography.titleMedium)
                        val cur = state.settings.defaultCurrency.ifBlank { "EGP" }
                        Text(
                            text = "${String.format(Locale.US, "%.0f", netBalance)} $cur",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (netBalance >= 0) EmeraldSuccess else CrimsonError
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    CashflowBarChart(incomeTotal = totalIncome, expenseTotal = totalExpense)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("${strings.incomeLabel}: ${String.format(Locale.US, "%.0f", totalIncome)}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                        Text("${strings.expenseLabel}: ${String.format(Locale.US, "%.0f", totalExpense)}", style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                    }
                }
            }
        }

        // Today's Tasks & Revision
        item {
            SectionCard {
                Text(strings.todaysTasks, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (todaysTodos.isEmpty()) {
                    Text(strings.emptyStateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    todaysTodos.forEach { todo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleTodo(todo) }) {
                                Icon(
                                    imageVector = if (todo.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = todo.title,
                                    tint = if (todo.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(todo.title, style = MaterialTheme.typography.bodyLarge)
                                Text("${todo.category} • ${todo.priority}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Today's Revision & Tutoring
        item {
            SectionCard {
                Text(strings.todaysRevision, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (revDone.toFloat() / revTotal.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(10.dp))
                todaysRevision.forEach { rev ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleRevision(rev) }) {
                            Icon(
                                imageVector = if (rev.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = rev.topic,
                                tint = if (rev.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rev.subject}: ${rev.topic}", style = MaterialTheme.typography.bodyMedium)
                            Text("${rev.date} • ${rev.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.todaysTutoring, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                todaysTutoring.forEach { session ->
                    val dayName = strings.dayNamesShort.getOrElse(session.dayOfWeek) { "" }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (session.isFreeBlock) "$dayName • ${strings.freeTimeSlot}" else "$dayName • ${session.studentName} (${session.subject})",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${session.startTime}-${session.endTime}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
