package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.domain.TimelineEvent
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.AnimatedProgressCapsule
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DonutSlice
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiTile
import com.example.ui.components.LifeScoreRing
import com.example.ui.components.SectionCard
import com.example.ui.components.SmoothTrendChart
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun TodayCommandSection(
    state: LifeLedgerUiState,
    todayIso: String,
    onToggleTodo: (TodoItem) -> Unit,
    onTogglePlannerBlock: (PlannerBlock) -> Unit,
    onToggleRevision: (RevisionBlock) -> Unit,
    onQuickCheckInHabit: () -> Unit,
    onOpenGoals: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dueTodayTodos = remember(state.todos, todayIso) {
        state.todos.filter { !it.isCompleted && (it.dueDate.isBlank() || it.dueDate <= todayIso) }
    }
    val todayBlocks = remember(state.plannerBlocks, todayIso) {
        state.plannerBlocks.filter { it.date == todayIso }.sortedBy { it.startTime }
    }
    val todayRev = remember(state.revisionBlocks, todayIso) {
        state.revisionBlocks.filter { it.date == todayIso }
    }
    val todayDeadlines = remember(state.intelligenceSnapshot.upcomingDeadlines, todayIso) {
        state.intelligenceSnapshot.upcomingDeadlines.filter { it.daysRemaining <= 1 }
    }
    val hasHabitToday = remember(state.habitLogs, todayIso) {
        state.habitLogs.any { it.date == todayIso }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!hasHabitToday) {
            SectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.habitStreak, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${state.currentStreak}d • $todayIso", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = onQuickCheckInHabit) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.checkInHabit)
                    }
                }
            }
        }

        if (todayDeadlines.isNotEmpty()) {
            SectionCard {
                Text(strings.os.upcomingDeadlinesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                todayDeadlines.forEach { d ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (d.kind == "GOAL") onOpenGoals() }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${d.kind}: ${d.title}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            d.date,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (d.isOverdue) CrimsonError else WarmAmberSecondary
                        )
                    }
                }
            }
        }

        SectionCard {
            Text("${strings.todaysTasks} (${dueTodayTodos.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            if (dueTodayTodos.isEmpty()) {
                Text(strings.emptyStateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                dueTodayTodos.take(8).forEach { todo ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onToggleTodo(todo) }) {
                            Icon(
                                imageVector = if (todo.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = todo.title,
                                tint = if (todo.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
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

        SectionCard {
            Text("${strings.plannerView} (${todayBlocks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            if (todayBlocks.isEmpty()) {
                Text(strings.emptyStateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                todayBlocks.forEach { block ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onTogglePlannerBlock(block) }) {
                            Icon(
                                imageVector = if (block.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = block.title,
                                tint = if (block.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(block.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${block.startTime}-${block.endTime} • ${block.subjectOrTag}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (todayRev.isNotEmpty()) {
            SectionCard {
                Text(strings.todaysRevision, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                todayRev.forEach { rev ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleRevision(rev) }) {
                            Icon(
                                imageVector = if (rev.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = rev.topic,
                                tint = if (rev.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rev.subject}: ${rev.topic}", style = MaterialTheme.typography.bodyMedium)
                            Text("${rev.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InsightsIntelligenceSection(
    state: LifeLedgerUiState,
    onOpenGoals: () -> Unit
) {
    val strings = LocalAppStrings.current
    val intel = state.intelligenceSnapshot
    val cur = state.settings.defaultCurrency.ifBlank { "EGP" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Life Score Transparent Pillar Summary
        val breakdown = intel.lifeScoreBreakdown
        SectionCard(modifier = Modifier.testTag("insights_life_score_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LifeScoreRing(
                    score = breakdown.overallScore,
                    activePillars = breakdown.activePillarCount,
                    totalPillars = breakdown.totalPillars,
                    size = 82.dp,
                    strokeWidth = 8.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    labelColor = MaterialTheme.colorScheme.onSurface
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(strings.os.lifeScoreTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (breakdown.overallScore == null) strings.os.lifeScoreNoData else strings.os.lifeScoreExplainer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${breakdown.activePillarCount}/${breakdown.totalPillars} ${strings.os.lifeScoreActivePillars}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            breakdown.pillars.forEach { p ->
                val pLabel = when (p.key) {
                    "TASKS" -> strings.os.lifeScorePillarTasks
                    "GOALS" -> strings.os.lifeScorePillarGoals
                    "HABITS" -> strings.os.lifeScorePillarHabits
                    "STUDY" -> strings.os.lifeScorePillarStudy
                    "FINANCE" -> strings.os.lifeScorePillarFinance
                    else -> p.key
                }
                val barColor = when {
                    p.score == null -> MaterialTheme.colorScheme.outlineVariant
                    p.score >= 75 -> EmeraldSuccess
                    p.score >= 45 -> WarmAmberSecondary
                    else -> CrimsonError
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(pLabel, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(84.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    AnimatedProgressCapsule(
                        progress = ((p.score ?: 0) / 100f).coerceIn(0f, 1f),
                        color = barColor,
                        height = 6.dp,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    Text(
                        text = p.score?.let { "$it%" } ?: "—",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (p.score != null) barColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Weekly Summary & Monthly Report highlight tiles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile(
                title = strings.os.weeklyLifeSummary,
                value = "${intel.completedTasksInRange}/${intel.totalTasksInRange}",
                subtitle = "${String.format(Locale.US, "%.0f", intel.taskCompletionRatePct)}% ${strings.os.completionRateLabel}",
                icon = Icons.Filled.Assessment,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            KpiTile(
                title = strings.os.mostProductiveWeekLabel,
                value = intel.mostProductiveWeekLabel.ifBlank { "—" },
                subtitle = "${intel.mostProductiveWeekCount} done",
                icon = Icons.Filled.EmojiEvents,
                accentColor = EmeraldSuccess,
                modifier = Modifier.weight(1f)
            )
        }

        // Monthly Life Report + Month-over-Month comparison
        SectionCard {
            Text(strings.os.monthlyLifeReport, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(strings.os.monthOverMonthTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            ComparisonMetricRow(
                label = strings.incomeLabel,
                currentVal = "${String.format(Locale.US, "%.0f", intel.thisMonthIncome)} $cur",
                prevVal = "${String.format(Locale.US, "%.0f", intel.prevMonthIncome)} $cur",
                deltaPct = intel.incomeMoMChangePct,
                positiveIsGood = true
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 6.dp))
            ComparisonMetricRow(
                label = strings.expenseLabel,
                currentVal = "${String.format(Locale.US, "%.0f", intel.thisMonthExpense)} $cur",
                prevVal = "${String.format(Locale.US, "%.0f", intel.prevMonthExpense)} $cur",
                deltaPct = intel.expenseMoMChangePct,
                positiveIsGood = false
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 6.dp))
            ComparisonMetricRow(
                label = strings.navTasks,
                currentVal = "${intel.thisMonthCompletedTasks}",
                prevVal = "${intel.prevMonthCompletedTasks}",
                deltaPct = if (intel.prevMonthCompletedTasks > 0) {
                    ((intel.thisMonthCompletedTasks - intel.prevMonthCompletedTasks).toDouble() / intel.prevMonthCompletedTasks) * 100.0
                } else null,
                positiveIsGood = true
            )
        }

        // Productivity Weekly Trend
        if (intel.weeklyTrend.isNotEmpty()) {
            val maxItems = intel.weeklyTrend.maxOfOrNull { it.completedTasks + it.completedRevisions }?.coerceAtLeast(1) ?: 1
            SectionCard {
                Text(strings.os.weeklyLifeSummary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (intel.weeklyTrend.size >= 2) {
                    SmoothTrendChart(
                        values = intel.weeklyTrend.map { (it.completedTasks + it.completedRevisions).toDouble() },
                        lineColor = MaterialTheme.colorScheme.primary,
                        valueFormatter = { String.format(Locale.US, "%.0f", it) }
                    )
                    Spacer(Modifier.height(10.dp))
                }
                intel.weeklyTrend.forEach { bucket ->
                    val score = bucket.completedTasks + bucket.completedRevisions
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(bucket.weekLabel, style = MaterialTheme.typography.bodySmall)
                        Text("${bucket.completedTasks} • ${bucket.completedRevisions}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    AnimatedProgressCapsule(
                        progress = (score.toFloat() / maxItems.toFloat()).coerceIn(0f, 1f),
                        color = MaterialTheme.colorScheme.primary,
                        height = 6.dp
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        // Top Spending Categories (Donut Chart)
        if (intel.topSpendingCategories.isNotEmpty()) {
            val slicePalette = listOf(
                CoralAccent,
                WarmAmberSecondary,
                Color(0xFF2563EB),
                Color(0xFF7C3AED),
                EmeraldSuccess,
                CrimsonError
            )
            val slices = intel.topSpendingCategories.take(6).mapIndexed { idx, cat ->
                DonutSlice(
                    label = cat.category,
                    value = cat.amount,
                    color = slicePalette[idx % slicePalette.size]
                )
            }
            val totalCats = intel.topSpendingCategories.sumOf { it.amount }
            SectionCard {
                Text(strings.os.spendingBreakdownTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${intel.startDateIso} → ${intel.endDateIso}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                CategoryDonutChart(
                    slices = slices,
                    centerLabel = cur,
                    centerValue = String.format(Locale.US, "%,.0f", totalCats)
                )
            }
        }

        // Study Consistency & Fitness Progress
        SectionCard {
            Text("${strings.trackerRevisionTitle} & ${strings.trackerFitnessTitle}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.os.studyConsistencyLabel, style = MaterialTheme.typography.bodyMedium)
                Text("${intel.studyActiveDays}d • ${String.format(Locale.US, "%.1f", intel.revisionHoursCompleted)}h (${String.format(Locale.US, "%.0f", intel.revisionCompletionRatePct)}%)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(strings.currentWeight, style = MaterialTheme.typography.bodyMedium)
                val weightText = intel.latestWeightKg?.let { w ->
                    val d = intel.weightDeltaKg?.let { delta ->
                        val sign = if (delta >= 0) "+" else ""
                        " ($sign${String.format(Locale.US, "%.1f", delta)} kg)"
                    }.orEmpty()
                    "${String.format(Locale.US, "%.1f kg", w)}$d"
                } ?: "—"
                Text(weightText, style = MaterialTheme.typography.labelLarge)
            }
        }

        // Falling Behind Goals Alert
        if (intel.fallingBehindGoals.isNotEmpty()) {
            SectionCard(containerColor = CrimsonError.copy(alpha = 0.08f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = CrimsonError)
                    Text(strings.os.fallingBehindLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CrimsonError)
                }
                Spacer(Modifier.height(8.dp))
                intel.fallingBehindGoals.forEach { goal ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenGoals)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(goal.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${strings.os.deadlineLabel}: ${goal.deadline}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${(goal.progressRatio * 100f).toInt()}%", style = MaterialTheme.typography.labelLarge, color = CrimsonError)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActivityTimelineSection(
    timeline: List<TimelineEvent>,
    onOpenEvent: (TimelineEvent) -> Unit
) {
    val strings = LocalAppStrings.current
    var moduleFilter by remember { mutableStateOf("ALL") }
    var query by remember { mutableStateOf("") }

    val modules = listOf(
        "ALL" to strings.allFilter,
        "TASKS" to strings.navTasks,
        "FINANCE" to strings.trackerBudgetTitle,
        "FITNESS" to strings.trackerFitnessTitle,
        "STUDY" to strings.trackerRevisionTitle,
        "HABITS" to strings.trackerHabitTitle,
        "GOALS" to strings.os.goalsTitle,
        "MEDIA" to strings.trackerMediaTitle,
        "CUSTOM" to strings.customTrackersSection
    )

    val filtered = remember(timeline, moduleFilter, query) {
        val q = query.trim()
        timeline.filter { ev ->
            val matchMod = moduleFilter == "ALL" || ev.moduleKey == moduleFilter
            val matchQ = q.isBlank() ||
                ev.title.contains(q, ignoreCase = true) ||
                ev.subtitle.contains(q, ignoreCase = true) ||
                ev.badge.contains(q, ignoreCase = true)
            matchMod && matchQ
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(strings.os.universalTimelineTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("timeline_search_input")
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            modules.forEach { (key, label) ->
                FilterChip(
                    selected = moduleFilter == key,
                    onClick = { moduleFilter = key },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("timeline_filter_${key.lowercase()}")
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(strings.emptyStateMessage, icon = Icons.Filled.Timeline)
        } else {
            val grouped = remember(filtered) { filtered.take(80).groupBy { it.date.ifBlank { "—" } } }
            grouped.forEach { (dateKey, events) ->
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(dateKey, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Text("${events.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    events.forEachIndexed { idx, ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEvent(ev) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(ev.accentHex).copy(alpha = 0.14f)
                            ) {
                                Text(
                                    ev.moduleKey,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(ev.accentHex),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (ev.subtitle.isNotBlank()) {
                                    Text(ev.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (ev.badge.isNotBlank()) {
                                Text(ev.badge, style = MaterialTheme.typography.labelSmall, color = Color(ev.accentHex))
                            }
                        }
                        if (idx < events.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonMetricRow(
    label: String,
    currentVal: String,
    prevVal: String,
    deltaPct: Double?,
    positiveIsGood: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text("$currentVal vs $prevVal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (deltaPct != null) {
            val isGood = if (positiveIsGood) deltaPct >= 0 else deltaPct <= 0
            val color = if (isGood) EmeraldSuccess else CrimsonError
            val sign = if (deltaPct >= 0) "+" else ""
            Surface(
                shape = RoundedCornerShape(50),
                color = color.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
            ) {
                Text(
                    "$sign${String.format(Locale.US, "%.0f", deltaPct)}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
