package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.util.Locale

data class GlobalSearchResult(
    val id: String,
    val category: String, // TASKS, GOALS, FINANCE, STUDY, FITNESS, MEDIA, CUSTOM
    val title: String,
    val subtitle: String,
    val targetTab: String,
    val trackerRoute: String = "",
    val targetId: String = "",
    val accentHex: Long = 0xFFF97316L
)

object GlobalSearchEngine {

    fun search(
        state: LifeLedgerUiState,
        query: String,
        categoryFilter: String = "ALL",
        limit: Int = 40
    ): List<GlobalSearchResult> {
        val q = query.trim().lowercase(Locale.US)
        val cur = state.settings.defaultCurrency.ifBlank { "EGP" }
        val results = mutableListOf<GlobalSearchResult>()

        fun matches(vararg fields: String): Boolean {
            if (q.isBlank()) return true
            return fields.any { it.lowercase(Locale.US).contains(q) }
        }

        if (categoryFilter == "ALL" || categoryFilter == "TASKS") {
            state.todos.forEach { t ->
                if (matches(t.title, t.category, t.notes, t.priority)) {
                    results.add(
                        GlobalSearchResult(
                            id = "todo_${t.id}",
                            category = "TASKS",
                            title = t.title,
                            subtitle = listOf(t.category, t.priority, t.dueDate).filter { it.isNotBlank() }.joinToString(" • "),
                            targetTab = "TASKS",
                            targetId = t.id,
                            accentHex = 0xFF0284C7L
                        )
                    )
                }
            }
            state.plannerBlocks.forEach { p ->
                if (matches(p.title, p.subjectOrTag, p.notes, p.date)) {
                    results.add(
                        GlobalSearchResult(
                            id = "plan_${p.id}",
                            category = "TASKS",
                            title = p.title,
                            subtitle = listOf(p.date, "${p.startTime}-${p.endTime}", p.subjectOrTag).filter { it.isNotBlank() }.joinToString(" • "),
                            targetTab = "TASKS",
                            targetId = p.id,
                            accentHex = 0xFF6366F1L
                        )
                    )
                }
            }
        }

        if (categoryFilter == "ALL" || categoryFilter == "GOALS") {
            state.goals.forEach { g ->
                if (matches(g.title, g.description, g.category, g.deadline)) {
                    results.add(
                        GlobalSearchResult(
                            id = "goal_${g.id}",
                            category = "GOALS",
                            title = g.title,
                            subtitle = "${(g.progressRatio * 100f).toInt()}% • ${g.category}",
                            targetTab = "TRACKERS",
                            trackerRoute = "GOALS",
                            targetId = g.id,
                            accentHex = g.accentColorHex
                        )
                    )
                }
            }
        }

        if (categoryFilter == "ALL" || categoryFilter == "FINANCE") {
            state.cashflowEntries.forEach { c ->
                if (matches(c.partyOrItem, c.category, c.notes, c.date)) {
                    val cCur = c.currency.ifBlank { cur }
                    results.add(
                        GlobalSearchResult(
                            id = "cash_${c.id}",
                            category = "FINANCE",
                            title = c.partyOrItem,
                            subtitle = "${c.date} • ${String.format(Locale.US, "%,.0f", c.amount)} $cCur",
                            targetTab = "TRACKERS",
                            trackerRoute = "BUDGET",
                            targetId = c.id,
                            accentHex = if (c.type == "INCOME") 0xFF059669L else 0xFFEA580CL
                        )
                    )
                }
            }
            state.japanExpenses.forEach { j ->
                if (matches(j.productName, j.storeName, j.dayLabel, j.locationScope)) {
                    results.add(
                        GlobalSearchResult(
                            id = "jp_${j.id}",
                            category = "FINANCE",
                            title = j.productName.ifBlank { j.storeName },
                            subtitle = "${j.storeName} • ${String.format(Locale.US, "%,.0f", j.totalYen)} ${j.primaryCurrency}",
                            targetTab = "TRACKERS",
                            trackerRoute = "JAPAN",
                            targetId = j.id,
                            accentHex = 0xFF2563EBL
                        )
                    )
                }
            }
        }

        if (categoryFilter == "ALL" || categoryFilter == "STUDY") {
            state.revisionBlocks.forEach { r ->
                if (matches(r.subject, r.topic, r.notes, r.dayLabel)) {
                    results.add(
                        GlobalSearchResult(
                            id = "rev_${r.id}",
                            category = "STUDY",
                            title = listOf(r.subject, r.topic).filter { it.isNotBlank() }.joinToString(": "),
                            subtitle = "${r.date} • ${r.durationMinutes} min",
                            targetTab = "TRACKERS",
                            trackerRoute = "REVISION",
                            targetId = r.id,
                            accentHex = 0xFF7C3AEDL
                        )
                    )
                }
            }
            state.tutoringSessions.forEach { s ->
                if (matches(s.studentName, s.subject, s.startTime)) {
                    results.add(
                        GlobalSearchResult(
                            id = "tut_${s.id}",
                            category = "STUDY",
                            title = s.studentName.ifBlank { s.subject },
                            subtitle = "${s.startTime}-${s.endTime} • ${s.status}",
                            targetTab = "TRACKERS",
                            trackerRoute = "TUTORING",
                            targetId = s.id,
                            accentHex = 0xFF0284C7L
                        )
                    )
                }
            }
        }

        if (categoryFilter == "ALL" || categoryFilter == "FITNESS") {
            state.fitnessRecords.forEach { f ->
                if (matches(f.date, f.bodyType, f.notes, f.weightKg.toString())) {
                    results.add(
                        GlobalSearchResult(
                            id = "fit_${f.id}",
                            category = "FITNESS",
                            title = "${f.date} • ${String.format(Locale.US, "%.1f kg", f.weightKg)}",
                            subtitle = "BMI ${String.format(Locale.US, "%.1f", f.bmi)}",
                            targetTab = "TRACKERS",
                            trackerRoute = "FITNESS",
                            targetId = f.id,
                            accentHex = 0xFFEA580CL
                        )
                    )
                }
            }
        }

        if (categoryFilter == "ALL" || categoryFilter == "MEDIA") {
            state.mediaItems.forEach { m ->
                if (matches(m.title, m.mediaType, m.notes, m.status)) {
                    results.add(
                        GlobalSearchResult(
                            id = "med_${m.id}",
                            category = "MEDIA",
                            title = m.title,
                            subtitle = "${m.mediaType} • ${m.completedEpisodes}/${m.totalEpisodes}",
                            targetTab = "TRACKERS",
                            trackerRoute = "MEDIA",
                            targetId = m.id,
                            accentHex = 0xFF0D9488L
                        )
                    )
                }
            }
        }

        if (categoryFilter == "ALL" || categoryFilter == "CUSTOM") {
            val tablesById = state.customTrackerTables.associateBy { it.id }
            state.customTrackerTables.forEach { tbl ->
                if (matches(tbl.title, tbl.description)) {
                    results.add(
                        GlobalSearchResult(
                            id = "ctbl_${tbl.id}",
                            category = "CUSTOM",
                            title = tbl.title,
                            subtitle = tbl.description.ifBlank { tbl.viewMode },
                            targetTab = "TRACKERS",
                            trackerRoute = "CUSTOM",
                            targetId = tbl.id,
                            accentHex = tbl.accentColorHex
                        )
                    )
                }
            }
            state.customTrackerRows.forEach { row ->
                val tbl = tablesById[row.tableId]
                if (matches(row.cellsJson, row.notes, row.dateOrGroup, tbl?.title.orEmpty())) {
                    results.add(
                        GlobalSearchResult(
                            id = "crow_${row.id}",
                            category = "CUSTOM",
                            title = tbl?.title ?: "Custom Entry",
                            subtitle = row.dateOrGroup.ifBlank { row.notes.ifBlank { row.numericValue.toString() } },
                            targetTab = "TRACKERS",
                            trackerRoute = "CUSTOM",
                            targetId = row.tableId,
                            accentHex = tbl?.accentColorHex ?: 0xFF164E63L
                        )
                    )
                }
            }
        }

        if (categoryFilter == "ALL" || categoryFilter == "HABITS") {
            val discrete = state.settings.habitDiscreteMode
            state.habitLogs.forEach { h ->
                val searchTitle = if (discrete) "Daily Check-in" else "${h.status} ${h.habitType}".trim()
                val searchNote = if (discrete) "" else "${h.reflectionNote} ${h.sourceOrWebsite}"
                if (matches(h.date, searchTitle, searchNote)) {
                    results.add(
                        GlobalSearchResult(
                            id = "hab_${h.date}",
                            category = "HABITS",
                            title = if (discrete) h.date else "$searchTitle • ${h.date}",
                            subtitle = if (discrete) "Habit Log" else h.reflectionNote.ifBlank { h.sourceOrWebsite },
                            targetTab = "TRACKERS",
                            trackerRoute = "HABIT",
                            targetId = h.date,
                            accentHex = if (h.status == "CLEAN") 0xFF10B981L else 0xFFDC2626L
                        )
                    )
                }
            }
        }

        return results.take(limit)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GlobalSearchSheet(
    state: LifeLedgerUiState,
    onDismiss: () -> Unit,
    onSelectResult: (GlobalSearchResult) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var recentSearches by remember { mutableStateOf(emptyList<String>()) }

    val suggestions = remember(state.todos, state.goals, state.revisionBlocks) {
        buildList {
            state.todos.firstOrNull { !it.isCompleted }?.category?.let { add(it) }
            state.goals.firstOrNull { !it.isCompleted }?.title?.take(18)?.let { add(it) }
            state.revisionBlocks.firstOrNull { !it.isCompleted }?.subject?.let { add(it) }
            add("High")
        }.filter { it.isNotBlank() }.distinct().take(4)
    }

    val results = remember(state, query, filter) {
        GlobalSearchEngine.search(state, query, filter)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.os.globalSearchTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = strings.cancelButton)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.os.globalSearchHint) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = strings.cancelButton)
                        }
                    }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("global_search_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    "ALL" to strings.allFilter,
                    "TASKS" to strings.os.lifeScorePillarTasks,
                    "GOALS" to strings.os.lifeScorePillarGoals,
                    "FINANCE" to strings.os.lifeScorePillarFinance,
                    "STUDY" to strings.os.lifeScorePillarStudy,
                    "FITNESS" to strings.trackerFitnessTitle,
                    "HABITS" to strings.trackerHabitTitle,
                    "MEDIA" to strings.trackerMediaTitle,
                    "CUSTOM" to strings.customTrackersSection
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }

            if (query.isBlank() && (recentSearches.isNotEmpty() || suggestions.isNotEmpty())) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    recentSearches.forEach { term ->
                        Surface(
                            onClick = { query = term },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = term,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    suggestions.filterNot { it in recentSearches }.forEach { hint ->
                        Surface(
                            onClick = { query = hint },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (results.isEmpty()) {
                EmptyStateCard(strings.os.globalSearchEmpty, icon = Icons.Outlined.Search)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(results, key = { it.id }) { res ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val trimmed = query.trim()
                                    if (trimmed.isNotEmpty()) {
                                        recentSearches = (listOf(trimmed) + recentSearches.filterNot { it.equals(trimmed, ignoreCase = true) }).take(5)
                                    }
                                    onSelectResult(res)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(res.accentHex).copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = res.category.take(5),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(res.accentHex),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = res.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (res.subtitle.isNotBlank()) {
                                    Text(
                                        text = res.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                }
            }
        }
    }
}

private data class QuickAddActionSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalQuickAddSheet(
    onDismiss: () -> Unit,
    onAddTask: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenGoals: () -> Unit,
    onLogFitness: () -> Unit,
    onOpenRevision: () -> Unit,
    onCheckInHabit: () -> Unit,
    onOpenVoiceAi: () -> Unit,
    onOpenTrackersHub: () -> Unit
) {
    val strings = LocalAppStrings.current
    val actions = listOf(
        QuickAddActionSpec("task", strings.addTask, Icons.Filled.AddTask, Color(0xFF0284C7), onAddTask),
        QuickAddActionSpec("expense", strings.addExpense, Icons.AutoMirrored.Filled.ReceiptLong, EmeraldSuccess, onAddExpense),
        QuickAddActionSpec("goal", strings.os.quickAddGoal, Icons.Filled.Flag, Color(0xFFF97316), onOpenGoals),
        QuickAddActionSpec("fitness", strings.logMetric, Icons.AutoMirrored.Filled.DirectionsRun, CoralAccent, onLogFitness),
        QuickAddActionSpec("revision", strings.os.quickAddRevision, Icons.AutoMirrored.Filled.MenuBook, Color(0xFF7C3AED), onOpenRevision),
        QuickAddActionSpec("habit", strings.checkInHabit, Icons.Filled.LocalFireDepartment, WarmAmberSecondary, onCheckInHabit),
        QuickAddActionSpec("voice_ai", strings.os.quickAddVoiceAi, Icons.Filled.Mic, Color(0xFF0D9488), onOpenVoiceAi),
        QuickAddActionSpec("trackers", strings.trackersTitle, Icons.Filled.TableChart, Color(0xFF2563EB), onOpenTrackersHub)
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(strings.os.quickAddTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(strings.os.quickAddSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            actions.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { action ->
                        Surface(
                            onClick = {
                                onDismiss()
                                action.onClick()
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_add_${action.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(action.color.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = null,
                                        tint = action.color,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
