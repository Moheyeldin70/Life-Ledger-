package com.example.domain

import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.data.model.FitnessRecord
import com.example.data.model.Goal
import com.example.data.model.GoalMilestone
import com.example.data.model.GoalProgressLog
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TutoringSession
import com.example.data.prefs.UserSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class RangePreset { SEVEN_DAYS, THIRTY_DAYS, NINETY_DAYS, ONE_YEAR, ALL_TIME, CUSTOM }

data class AnalyticsRangeFilter(
    val preset: RangePreset = RangePreset.THIRTY_DAYS,
    val customStartIso: String = "",
    val customEndIso: String = ""
)

data class WeekBucketStat(
    val weekLabel: String,
    val completedTasks: Int,
    val completedRevisions: Int,
    val expenseTotal: Double
)

data class CategorySpendStat(
    val category: String,
    val amount: Double,
    val sharePercent: Double
)

data class DeadlineAlert(
    val id: String,
    val title: String,
    val kind: String, // TODO, GOAL, REVISION
    val date: String,
    val isOverdue: Boolean,
    val daysRemaining: Int
)

data class TimelineEvent(
    val id: String,
    val date: String,
    val time: String,
    val moduleKey: String, // TASKS, FINANCE, FITNESS, STUDY, HABITS, GOALS, MEDIA, CUSTOM
    val title: String,
    val subtitle: String,
    val badge: String = "",
    val accentHex: Long = 0xFFF97316L,
    val targetTab: String = "HOME",
    val trackerRoute: String = "",
    val targetId: String = ""
)

data class PersonalMilestone(
    val id: String,
    val title: String,
    val subtitle: String,
    val date: String,
    val kind: String // EARNED, GOAL_MILESTONE
)

data class LifeScorePillar(
    val key: String, // TASKS, GOALS, HABITS, STUDY, FINANCE
    val score: Int?, // 0..100 when hasData is true, null when unlogged
    val weight: Int,
    val recordedCount: Int,
    val hasData: Boolean,
    val detailText: String
)

data class LifeScoreBreakdown(
    val overallScore: Int?, // null if no pillars have data yet
    val activePillarCount: Int,
    val totalPillars: Int,
    val pillars: List<LifeScorePillar>
)

enum class InsightSeverity { POSITIVE, INFO, WARNING }

data class SmartInsight(
    val id: String,
    val kind: String, // MOMENTUM, BUDGET, STREAK, GOALS, DEADLINES, STUDY, SAVINGS
    val severity: InsightSeverity,
    val sourceTag: String, // "DATA" or "AI"
    val title: String,
    val detail: String,
    val targetTab: String,
    val trackerRoute: String = ""
)

data class WindowComparison(
    val previousStartIso: String,
    val previousEndIso: String,
    val previousExpense: Double,
    val previousIncome: Double,
    val previousCompletedTasks: Int,
    val expenseChangePct: Double?,
    val incomeChangePct: Double?,
    val taskCompletionDelta: Int
)

data class SpendingAnomaly(
    val category: String,
    val currentAmount: Double,
    val previousAmount: Double,
    val ratioToPrevious: Double
)

data class GoalPaceForecast(
    val goalId: String,
    val goalTitle: String,
    val dailyPace: Double,
    val projectedCompletionIso: String,
    val isOnTrackForDeadline: Boolean?,
    val sampleLogCount: Int
)

data class DashboardIntelligenceSnapshot(
    val startDateIso: String,
    val endDateIso: String,
    val totalIncome: Double,
    val totalExpense: Double,
    val netCashflow: Double,
    val japanConvertedTotal: Double,
    val thisMonthIncome: Double,
    val prevMonthIncome: Double,
    val thisMonthExpense: Double,
    val prevMonthExpense: Double,
    val expenseMoMChangePct: Double?,
    val incomeMoMChangePct: Double?,
    val topSpendingCategories: List<CategorySpendStat>,
    val totalTasksInRange: Int,
    val completedTasksInRange: Int,
    val taskCompletionRatePct: Double,
    val mostProductiveWeekLabel: String,
    val mostProductiveWeekCount: Int,
    val weeklyTrend: List<WeekBucketStat>,
    val thisMonthCompletedTasks: Int,
    val prevMonthCompletedTasks: Int,
    val revisionHoursCompleted: Double,
    val revisionCompletionRatePct: Double,
    val studyActiveDays: Int,
    val completedTutoringCount: Int,
    val tutoringEarnings: Double,
    val latestWeightKg: Double?,
    val latestBmi: Double?,
    val weightDeltaKg: Double?,
    val bodyFatDeltaPct: Double?,
    val fitnessLogsCount: Int,
    val activeGoalsCount: Int,
    val completedGoalsCount: Int,
    val averageGoalProgressPct: Double,
    val fallingBehindGoals: List<Goal>,
    val upcomingDeadlines: List<DeadlineAlert>,
    val personalMilestones: List<PersonalMilestone>,
    val recentActivities: List<TimelineEvent>,
    val savingsRatePct: Double? = null,
    val lifeScoreBreakdown: LifeScoreBreakdown = LifeScoreBreakdown(null, 0, 5, emptyList()),
    val smartInsights: List<SmartInsight> = emptyList(),
    val windowComparison: WindowComparison? = null,
    val spendingAnomalies: List<SpendingAnomaly> = emptyList(),
    val goalPaceForecasts: List<GoalPaceForecast> = emptyList()
)

/**
 * Real, deterministic cross-module analytics engine.
 * Never fabricates statistics; every metric strictly reflects stored records.
 */
object LifeIntelligenceEngine {

    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun resolveDateWindow(
        filter: AnalyticsRangeFilter,
        todayIso: String
    ): Pair<String, String> {
        val today = parseIso(todayIso) ?: Date()
        val endStr = when (filter.preset) {
            RangePreset.CUSTOM -> filter.customEndIso.takeIf { it.isValidDate() } ?: formatDate(today)
            else -> formatDate(today)
        }
        val startStr = when (filter.preset) {
            RangePreset.SEVEN_DAYS -> shiftIso(endStr, -6)
            RangePreset.THIRTY_DAYS -> shiftIso(endStr, -29)
            RangePreset.NINETY_DAYS -> shiftIso(endStr, -89)
            RangePreset.ONE_YEAR -> shiftIso(endStr, -364)
            RangePreset.ALL_TIME -> "1970-01-01"
            RangePreset.CUSTOM -> filter.customStartIso.takeIf { it.isValidDate() } ?: shiftIso(endStr, -29)
        }
        return if (startStr <= endStr) startStr to endStr else endStr to startStr
    }

    fun buildSnapshot(
        todos: List<TodoItem>,
        plannerBlocks: List<PlannerBlock>,
        cashflow: List<CashflowEntry>,
        japanExpenses: List<JapanExpense>,
        fitnessRecords: List<FitnessRecord>,
        tutoringSessions: List<TutoringSession>,
        revisionBlocks: List<RevisionBlock>,
        habitLogs: List<HabitLog>,
        mediaItems: List<MediaItem>,
        goals: List<Goal>,
        goalMilestones: List<GoalMilestone>,
        goalProgressLogs: List<GoalProgressLog>,
        customTables: List<CustomTrackerTable>,
        customRows: List<CustomTrackerRow>,
        settings: UserSettings,
        currentStreak: Int,
        bestStreak: Int,
        filter: AnalyticsRangeFilter,
        todayIso: String
    ): DashboardIntelligenceSnapshot {
        val (startIso, endIso) = resolveDateWindow(filter, todayIso)
        fun inRange(date: String): Boolean {
            if (filter.preset == RangePreset.ALL_TIME) return true
            if (!date.isValidDate()) return false
            return date in startIso..endIso
        }

        val rangeCashflow = cashflow.filter { inRange(it.date) }
        val totalIncome = rangeCashflow.filter { it.type == "INCOME" }.sumOf { it.amount }
        val totalExpense = rangeCashflow.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val netCashflow = totalIncome - totalExpense
        val japanConvertedTotal = japanExpenses.sumOf { it.totalEgp }

        val topSpendingCategories = rangeCashflow
            .filter { it.type == "EXPENSE" }
            .groupBy { it.category.ifBlank { "General" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { (cat, amt) ->
                CategorySpendStat(
                    category = cat,
                    amount = amt,
                    sharePercent = if (totalExpense > 0.0) (amt / totalExpense) * 100.0 else 0.0
                )
            }

        // Monthly comparison: current calendar month vs previous calendar month
        val thisMonthPrefix = todayIso.take(7) // yyyy-MM
        val prevMonthPrefix = previousMonthPrefix(todayIso)
        val thisMonthCash = cashflow.filter { it.date.startsWith(thisMonthPrefix) }
        val prevMonthCash = cashflow.filter { it.date.startsWith(prevMonthPrefix) }
        val thisMonthIncome = thisMonthCash.filter { it.type == "INCOME" }.sumOf { it.amount }
        val prevMonthIncome = prevMonthCash.filter { it.type == "INCOME" }.sumOf { it.amount }
        val thisMonthExpense = thisMonthCash.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val prevMonthExpense = prevMonthCash.filter { it.type == "EXPENSE" }.sumOf { it.amount }

        val expenseMoM = pctChange(prevMonthExpense, thisMonthExpense)
        val incomeMoM = pctChange(prevMonthIncome, thisMonthIncome)

        // Productivity metrics
        val rangeTodos = todos.filter {
            val d = todoEffectiveDate(it)
            if (d.isBlank()) filter.preset == RangePreset.ALL_TIME else inRange(d)
        }
        val completedTodosInRange = rangeTodos.count { it.isCompleted }
        val taskRate = if (rangeTodos.isEmpty()) 0.0 else (completedTodosInRange * 100.0) / rangeTodos.size

        // Productive week analysis across all completed todos + completed revisions
        val weekBuckets = linkedMapOf<String, MutableList<Int>>() // [tasksDone, revDone]
        val weekSpend = linkedMapOf<String, Double>()
        todos.filter { it.isCompleted }.forEach { t ->
            val d = todoEffectiveDate(t)
            if (d.isValidDate()) {
                val wk = isoWeekLabel(d)
                val arr = weekBuckets.getOrPut(wk) { mutableListOf(0, 0) }
                arr[0] = arr[0] + 1
            }
        }
        revisionBlocks.filter { it.isCompleted && it.date.isValidDate() }.forEach { r ->
            val wk = isoWeekLabel(r.date)
            val arr = weekBuckets.getOrPut(wk) { mutableListOf(0, 0) }
            arr[1] = arr[1] + 1
        }
        cashflow.filter { it.type == "EXPENSE" && it.date.isValidDate() }.forEach { c ->
            val wk = isoWeekLabel(c.date)
            weekSpend[wk] = (weekSpend[wk] ?: 0.0) + c.amount
        }

        val sortedWeeks = (weekBuckets.keys + weekSpend.keys).distinct().sorted()
        val weeklyTrend = sortedWeeks.takeLast(8).map { wk ->
            val pair = weekBuckets[wk]
            WeekBucketStat(
                weekLabel = wk,
                completedTasks = pair?.getOrNull(0) ?: 0,
                completedRevisions = pair?.getOrNull(1) ?: 0,
                expenseTotal = weekSpend[wk] ?: 0.0
            )
        }
        val bestWeekEntry = weekBuckets.maxByOrNull { (_, v) -> v[0] + v[1] }
        val bestWeekLabel = bestWeekEntry?.key ?: "—"
        val bestWeekCount = bestWeekEntry?.value?.let { it[0] + it[1] } ?: 0

        val thisMonthCompletedTasks = todos.count { it.isCompleted && todoEffectiveDate(it).startsWith(thisMonthPrefix) }
        val prevMonthCompletedTasks = todos.count { it.isCompleted && todoEffectiveDate(it).startsWith(prevMonthPrefix) }

        // Study & tutoring
        val rangeRev = revisionBlocks.filter { inRange(it.date) }
        val revDone = rangeRev.filter { it.isCompleted }
        val revHoursDone = revDone.sumOf { it.durationMinutes } / 60.0
        val revRate = if (rangeRev.isEmpty()) 0.0 else (revDone.size * 100.0) / rangeRev.size
        val studyActiveDays = revDone.map { it.date }.distinct().size
        val completedTutoring = tutoringSessions.filter { !it.isFreeBlock && it.status == "COMPLETED" }
        val tutoringEarnings = completedTutoring.sumOf { it.feeAmount }

        // Fitness metrics
        val sortedFitness = fitnessRecords.sortedBy { it.date }
        val rangeFitness = sortedFitness.filter { inRange(it.date) }
        val latestFit = sortedFitness.lastOrNull()
        val baselineFit = if (rangeFitness.size >= 2) rangeFitness.firstOrNull() else sortedFitness.firstOrNull()
        val weightDelta = if (latestFit != null && baselineFit != null && latestFit.id != baselineFit.id) {
            latestFit.weightKg - baselineFit.weightKg
        } else null
        val fatDelta = if (latestFit != null && baselineFit != null && latestFit.id != baselineFit.id &&
            latestFit.bodyFatPercent > 0.0 && baselineFit.bodyFatPercent > 0.0
        ) {
            latestFit.bodyFatPercent - baselineFit.bodyFatPercent
        } else null

        // Goals & falling behind detection
        val activeGoals = goals.filter { !it.isCompleted }
        val completedGoals = goals.filter { it.isCompleted }
        val avgGoalPct = if (goals.isEmpty()) 0.0 else goals.map { it.progressRatio * 100.0 }.average()
        val fallingBehindGoals = activeGoals.filter { goal ->
            val deadline = goal.deadline
            if (!deadline.isValidDate()) false
            else {
                val daysLeft = daysBetween(todayIso, deadline)
                daysLeft <= 0 || (daysLeft <= 7 && goal.progressRatio < 0.7f) || (daysLeft <= 14 && goal.progressRatio < 0.4f)
            }
        }

        // Upcoming deadlines (overdue or next 14 days)
        val deadlineHorizon = shiftIso(todayIso, 14)
        val alerts = mutableListOf<DeadlineAlert>()
        todos.filter { !it.isCompleted && it.dueDate.isValidDate() && it.dueDate <= deadlineHorizon }
            .forEach { t ->
                val dLeft = daysBetween(todayIso, t.dueDate)
                alerts.add(
                    DeadlineAlert(
                        id = t.id,
                        title = t.title,
                        kind = "TODO",
                        date = t.dueDate,
                        isOverdue = dLeft < 0,
                        daysRemaining = dLeft
                    )
                )
            }
        goals.filter { !it.isCompleted && it.deadline.isValidDate() && it.deadline <= deadlineHorizon }
            .forEach { g ->
                val dLeft = daysBetween(todayIso, g.deadline)
                alerts.add(
                    DeadlineAlert(
                        id = g.id,
                        title = g.title,
                        kind = "GOAL",
                        date = g.deadline,
                        isOverdue = dLeft < 0,
                        daysRemaining = dLeft
                    )
                )
            }
        revisionBlocks.filter { !it.isCompleted && it.date.isValidDate() && it.date <= deadlineHorizon }
            .forEach { r ->
                val dLeft = daysBetween(todayIso, r.date)
                alerts.add(
                    DeadlineAlert(
                        id = r.id,
                        title = "${r.subject}: ${r.topic}".trim(':', ' '),
                        kind = "REVISION",
                        date = r.date,
                        isOverdue = dLeft < 0,
                        daysRemaining = dLeft
                    )
                )
            }
        val upcomingDeadlines = alerts.sortedBy { it.date }.take(12)

        // Personal Milestones (real achievements + completed GoalMilestones)
        val milestones = mutableListOf<PersonalMilestone>()
        val goalTitles = goals.associateBy { it.id }
        goalMilestones.filter { it.isCompleted }.sortedByDescending { it.completedAt ?: it.updatedAt }
            .forEach { gm ->
                val parent = goalTitles[gm.goalId]
                milestones.add(
                    PersonalMilestone(
                        id = gm.id,
                        title = gm.title,
                        subtitle = parent?.title ?: "Goal",
                        date = gm.completedAt?.let { formatDate(Date(it)) } ?: todayIso,
                        kind = "GOAL_MILESTONE"
                    )
                )
            }
        if (bestStreak >= 7) {
            milestones.add(PersonalMilestone("streak_7", "7+ Day Clean Streak", "Best: $bestStreak days", todayIso, "EARNED"))
        }
        if (bestStreak >= 30) {
            milestones.add(PersonalMilestone("streak_30", "30+ Day Discipline Milestone", "Best: $bestStreak days", todayIso, "EARNED"))
        }
        if (todos.count { it.isCompleted } >= 10) {
            milestones.add(PersonalMilestone("tasks_10", "10+ Tasks Completed", "Total: ${todos.count { it.isCompleted }}", todayIso, "EARNED"))
        }
        if (completedGoals.isNotEmpty()) {
            milestones.add(PersonalMilestone("goal_done", "${completedGoals.size} Goal(s) Achieved", completedGoals.first().title, todayIso, "EARNED"))
        }
        if (mediaItems.count { it.status == "COMPLETED" } >= 5) {
            milestones.add(PersonalMilestone("media_5", "5+ Media Completed", "Archive: ${mediaItems.count { it.status == "COMPLETED" }}", todayIso, "EARNED"))
        }

        val timeline = buildUniversalTimeline(
            todos = todos,
            plannerBlocks = plannerBlocks,
            cashflow = cashflow,
            japanExpenses = japanExpenses,
            fitnessRecords = fitnessRecords,
            revisionBlocks = revisionBlocks,
            habitLogs = habitLogs,
            mediaItems = mediaItems,
            goals = goals,
            goalMilestones = goalMilestones,
            goalProgressLogs = goalProgressLogs,
            customTables = customTables,
            customRows = customRows,
            defaultCurrency = settings.defaultCurrency,
            habitDiscreteMode = settings.habitDiscreteMode
        )

        val savingsRate = if (totalIncome > 0.0) {
            ((totalIncome - totalExpense) / totalIncome) * 100.0
        } else null

        val rangeHabits = habitLogs.filter { inRange(it.date) }
        val lifeScore = computeLifeScore(
            totalTasks = rangeTodos.size,
            completedTasks = completedTodosInRange,
            goalsCount = goals.size,
            avgGoalPct = avgGoalPct,
            habitLogs = rangeHabits,
            totalRevisions = rangeRev.size,
            completedRevisions = revDone.size,
            totalIncome = totalIncome,
            totalExpense = totalExpense
        )

        val smartInsights = computeSmartInsights(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            thisMonthIncome = thisMonthIncome,
            thisMonthExpense = thisMonthExpense,
            prevMonthExpense = prevMonthExpense,
            expenseMoM = expenseMoM,
            thisMonthCompletedTasks = thisMonthCompletedTasks,
            prevMonthCompletedTasks = prevMonthCompletedTasks,
            currentStreak = currentStreak,
            fallingBehindGoals = fallingBehindGoals,
            upcomingDeadlines = upcomingDeadlines,
            revisionHoursCompleted = revHoursDone,
            studyActiveDays = studyActiveDays,
            savingsRatePct = savingsRate,
            currency = settings.defaultCurrency.ifBlank { "EGP" }
        )

        val windowComparison = if (filter.preset != RangePreset.ALL_TIME) {
            val windowDays = (daysBetween(startIso, endIso) + 1).coerceAtLeast(1)
            val prevEnd = shiftIso(startIso, -1)
            val prevStart = shiftIso(prevEnd, -(windowDays - 1))
            val prevCash = cashflow.filter { it.date.isValidDate() && it.date in prevStart..prevEnd }
            val prevExp = prevCash.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val prevInc = prevCash.filter { it.type == "INCOME" }.sumOf { it.amount }
            val prevDoneTasks = todos.count { t ->
                t.isCompleted && todoEffectiveDate(t).let { it.isValidDate() && it in prevStart..prevEnd }
            }
            WindowComparison(
                previousStartIso = prevStart,
                previousEndIso = prevEnd,
                previousExpense = prevExp,
                previousIncome = prevInc,
                previousCompletedTasks = prevDoneTasks,
                expenseChangePct = pctChange(prevExp, totalExpense),
                incomeChangePct = pctChange(prevInc, totalIncome),
                taskCompletionDelta = completedTodosInRange - prevDoneTasks
            )
        } else null

        val spendingAnomalies = if (windowComparison != null) {
            val prevCatSpend = cashflow
                .filter { it.type == "EXPENSE" && it.date.isValidDate() && it.date in windowComparison.previousStartIso..windowComparison.previousEndIso }
                .groupBy { it.category.ifBlank { "General" } }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
            val currCatSpend = rangeCashflow
                .filter { it.type == "EXPENSE" }
                .groupBy { it.category.ifBlank { "General" } }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
            detectSpendingAnomalies(currCatSpend, prevCatSpend)
        } else emptyList()

        val goalForecasts = computeGoalPaceForecasts(activeGoals, goalProgressLogs, todayIso)

        return DashboardIntelligenceSnapshot(
            startDateIso = startIso,
            endDateIso = endIso,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netCashflow = netCashflow,
            japanConvertedTotal = japanConvertedTotal,
            thisMonthIncome = thisMonthIncome,
            prevMonthIncome = prevMonthIncome,
            thisMonthExpense = thisMonthExpense,
            prevMonthExpense = prevMonthExpense,
            expenseMoMChangePct = expenseMoM,
            incomeMoMChangePct = incomeMoM,
            topSpendingCategories = topSpendingCategories,
            totalTasksInRange = rangeTodos.size,
            completedTasksInRange = completedTodosInRange,
            taskCompletionRatePct = taskRate,
            mostProductiveWeekLabel = bestWeekLabel,
            mostProductiveWeekCount = bestWeekCount,
            weeklyTrend = weeklyTrend,
            thisMonthCompletedTasks = thisMonthCompletedTasks,
            prevMonthCompletedTasks = prevMonthCompletedTasks,
            revisionHoursCompleted = revHoursDone,
            revisionCompletionRatePct = revRate,
            studyActiveDays = studyActiveDays,
            completedTutoringCount = completedTutoring.size,
            tutoringEarnings = tutoringEarnings,
            latestWeightKg = latestFit?.weightKg,
            latestBmi = latestFit?.bmi?.takeIf { it > 0.0 },
            weightDeltaKg = weightDelta,
            bodyFatDeltaPct = fatDelta,
            fitnessLogsCount = rangeFitness.size,
            activeGoalsCount = activeGoals.size,
            completedGoalsCount = completedGoals.size,
            averageGoalProgressPct = avgGoalPct,
            fallingBehindGoals = fallingBehindGoals,
            upcomingDeadlines = upcomingDeadlines,
            personalMilestones = milestones,
            recentActivities = timeline.take(15),
            savingsRatePct = savingsRate,
            lifeScoreBreakdown = lifeScore,
            smartInsights = smartInsights,
            windowComparison = windowComparison,
            spendingAnomalies = spendingAnomalies,
            goalPaceForecasts = goalForecasts
        )
    }

    /**
     * Detects spending categories where current window spend exceeds 1.6x the equivalent
     * previous window baseline (only when baseline > 0 to avoid fabricating spikes).
     */
    fun detectSpendingAnomalies(
        currentByCategory: Map<String, Double>,
        previousByCategory: Map<String, Double>,
        thresholdRatio: Double = 1.6
    ): List<SpendingAnomaly> = currentByCategory.entries.mapNotNull { (cat, cur) ->
        val prev = previousByCategory[cat] ?: 0.0
        if (prev <= 0.0 || cur <= 0.0) return@mapNotNull null
        val ratio = cur / prev
        if (ratio >= thresholdRatio) {
            SpendingAnomaly(cat, cur, prev, ratio)
        } else null
    }.sortedByDescending { it.ratioToPrevious }

    /**
     * Deterministic goal completion pace forecast.
     * Emits a forecast ONLY when at least 2 logs span >= 1 day with positive net progress.
     */
    fun computeGoalPaceForecasts(
        activeGoals: List<Goal>,
        progressLogs: List<GoalProgressLog>,
        todayIso: String
    ): List<GoalPaceForecast> {
        val logsByGoal = progressLogs.groupBy { it.goalId }
        return activeGoals.mapNotNull { goal ->
            val remaining = goal.targetValue - goal.currentValue
            if (remaining <= 0.0 || goal.targetValue <= 0.0) return@mapNotNull null
            val validLogs = logsByGoal[goal.id].orEmpty()
                .filter { it.date.isValidDate() }
                .sortedBy { it.date }
            if (validLogs.size < 2) return@mapNotNull null
            val spanDays = daysBetween(validLogs.first().date, validLogs.last().date)
            if (spanDays < 1) return@mapNotNull null
            val gained = validLogs.sumOf { it.valueDelta }
            if (gained <= 0.0) return@mapNotNull null
            val dailyPace = gained / spanDays.toDouble()
            val daysNeeded = kotlin.math.ceil(remaining / dailyPace).toInt().coerceIn(1, 3650)
            val projectedIso = shiftIso(todayIso, daysNeeded)
            val onTrack = if (goal.deadline.isValidDate()) projectedIso <= goal.deadline else null
            GoalPaceForecast(
                goalId = goal.id,
                goalTitle = goal.title,
                dailyPace = dailyPace,
                projectedCompletionIso = projectedIso,
                isOnTrackForDeadline = onTrack,
                sampleLogCount = validLogs.size
            )
        }
    }

    /**
     * Transparent, non-punitive Life Score.
     * Only pillars with recorded user data contribute to the weighted average.
     * Returns overallScore = null if zero pillars have data yet.
     */
    fun computeLifeScore(
        totalTasks: Int,
        completedTasks: Int,
        goalsCount: Int,
        avgGoalPct: Double,
        habitLogs: List<HabitLog>,
        totalRevisions: Int,
        completedRevisions: Int,
        totalIncome: Double,
        totalExpense: Double,
        enabledPillars: Set<String> = setOf("TASKS", "GOALS", "HABITS", "STUDY", "FINANCE"),
        customWeights: Map<String, Int> = emptyMap()
    ): LifeScoreBreakdown {
        val tasksHasData = totalTasks > 0
        val tasksScore = if (tasksHasData) {
            ((completedTasks.toDouble() / totalTasks) * 100.0).toInt().coerceIn(0, 100)
        } else null

        val goalsHasData = goalsCount > 0
        val goalsScore = if (goalsHasData) {
            avgGoalPct.toInt().coerceIn(0, 100)
        } else null

        val habitsHasData = habitLogs.isNotEmpty()
        val habitsClean = habitLogs.count { it.status == "CLEAN" }
        val habitsScore = if (habitsHasData) {
            ((habitsClean.toDouble() / habitLogs.size) * 100.0).toInt().coerceIn(0, 100)
        } else null

        val studyHasData = totalRevisions > 0
        val studyScore = if (studyHasData) {
            ((completedRevisions.toDouble() / totalRevisions) * 100.0).toInt().coerceIn(0, 100)
        } else null

        val financeHasData = totalIncome > 0.0 || totalExpense > 0.0
        val financeScore = if (financeHasData) {
            if (totalIncome > 0.0) {
                val savingsRatio = (totalIncome - totalExpense) / totalIncome
                when {
                    savingsRatio >= 0.25 -> 100
                    savingsRatio >= 0.0 -> (55.0 + (savingsRatio / 0.25) * 45.0).toInt()
                    else -> (55.0 + savingsRatio * 55.0).toInt()
                }.coerceIn(0, 100)
            } else {
                // Expense-only logged; score neutrally at 60 without fabricating income
                60
            }
        } else null

        val pillars = listOf(
            LifeScorePillar(
                key = "TASKS",
                score = tasksScore,
                weight = (customWeights["TASKS"] ?: 25).coerceIn(1, 100),
                recordedCount = totalTasks,
                hasData = tasksHasData,
                detailText = if (tasksHasData) "$completedTasks/$totalTasks" else "—"
            ),
            LifeScorePillar(
                key = "GOALS",
                score = goalsScore,
                weight = (customWeights["GOALS"] ?: 25).coerceIn(1, 100),
                recordedCount = goalsCount,
                hasData = goalsHasData,
                detailText = if (goalsHasData) "${avgGoalPct.toInt()}%" else "—"
            ),
            LifeScorePillar(
                key = "HABITS",
                score = habitsScore,
                weight = (customWeights["HABITS"] ?: 20).coerceIn(1, 100),
                recordedCount = habitLogs.size,
                hasData = habitsHasData,
                detailText = if (habitsHasData) "$habitsClean/${habitLogs.size}" else "—"
            ),
            LifeScorePillar(
                key = "STUDY",
                score = studyScore,
                weight = (customWeights["STUDY"] ?: 15).coerceIn(1, 100),
                recordedCount = totalRevisions,
                hasData = studyHasData,
                detailText = if (studyHasData) "$completedRevisions/$totalRevisions" else "—"
            ),
            LifeScorePillar(
                key = "FINANCE",
                score = financeScore,
                weight = (customWeights["FINANCE"] ?: 15).coerceIn(1, 100),
                recordedCount = if (financeHasData) 1 else 0,
                hasData = financeHasData,
                detailText = if (financeHasData && totalIncome > 0.0) {
                    "${(((totalIncome - totalExpense) / totalIncome) * 100.0).toInt()}%"
                } else if (financeHasData) "Expense logged" else "—"
            )
        ).filter { it.key in enabledPillars }

        val active = pillars.filter { it.hasData && it.score != null }
        val overall = if (active.isEmpty()) {
            null
        } else {
            val weightSum = active.sumOf { it.weight }.coerceAtLeast(1)
            (active.sumOf { (it.score ?: 0) * it.weight }.toDouble() / weightSum).toInt().coerceIn(0, 100)
        }
        return LifeScoreBreakdown(
            overallScore = overall,
            activePillarCount = active.size,
            totalPillars = pillars.size,
            pillars = pillars
        )
    }

    /**
     * Generates concise, strictly data-grounded insights.
     * Never fabricates metrics or emits alerts when underlying data is absent.
     */
    fun computeSmartInsights(
        totalIncome: Double,
        totalExpense: Double,
        thisMonthIncome: Double,
        thisMonthExpense: Double,
        prevMonthExpense: Double,
        expenseMoM: Double?,
        thisMonthCompletedTasks: Int,
        prevMonthCompletedTasks: Int,
        currentStreak: Int,
        fallingBehindGoals: List<Goal>,
        upcomingDeadlines: List<DeadlineAlert>,
        revisionHoursCompleted: Double,
        studyActiveDays: Int,
        savingsRatePct: Double?,
        currency: String
    ): List<SmartInsight> {
        val insights = mutableListOf<SmartInsight>()

        val overdueCount = upcomingDeadlines.count { it.isOverdue }
        if (overdueCount > 0) {
            insights.add(
                SmartInsight(
                    id = "ins_overdue",
                    kind = "DEADLINES",
                    severity = InsightSeverity.WARNING,
                    sourceTag = "DATA",
                    title = "$overdueCount overdue item(s)",
                    detail = upcomingDeadlines.filter { it.isOverdue }.take(2).joinToString(", ") { it.title },
                    targetTab = "TASKS"
                )
            )
        }

        if (fallingBehindGoals.isNotEmpty()) {
            insights.add(
                SmartInsight(
                    id = "ins_goals_behind",
                    kind = "GOALS",
                    severity = InsightSeverity.WARNING,
                    sourceTag = "DATA",
                    title = "${fallingBehindGoals.size} goal(s) behind pace",
                    detail = fallingBehindGoals.take(2).joinToString(", ") { "${it.title} (${(it.progressRatio * 100f).toInt()}%)" },
                    targetTab = "TRACKERS",
                    trackerRoute = "GOALS"
                )
            )
        }

        if (thisMonthIncome > 0.0 && thisMonthExpense >= thisMonthIncome * 0.85) {
            val pct = ((thisMonthExpense / thisMonthIncome) * 100.0).toInt()
            insights.add(
                SmartInsight(
                    id = "ins_budget_pressure",
                    kind = "BUDGET",
                    severity = if (thisMonthExpense > thisMonthIncome) InsightSeverity.WARNING else InsightSeverity.INFO,
                    sourceTag = "DATA",
                    title = "Spending at $pct% of monthly income",
                    detail = "${String.format(Locale.US, "%,.0f", thisMonthExpense)} / ${String.format(Locale.US, "%,.0f", thisMonthIncome)} $currency",
                    targetTab = "TRACKERS",
                    trackerRoute = "BUDGET"
                )
            )
        } else if (expenseMoM != null && prevMonthExpense > 0.0 && abs(expenseMoM) >= 15.0) {
            val dir = if (expenseMoM > 0) "+" else ""
            insights.add(
                SmartInsight(
                    id = "ins_expense_mom",
                    kind = "BUDGET",
                    severity = if (expenseMoM > 0) InsightSeverity.WARNING else InsightSeverity.POSITIVE,
                    sourceTag = "DATA",
                    title = "Monthly spending $dir${String.format(Locale.US, "%.0f", expenseMoM)}% vs last month",
                    detail = "${String.format(Locale.US, "%,.0f", thisMonthExpense)} vs ${String.format(Locale.US, "%,.0f", prevMonthExpense)} $currency",
                    targetTab = "TRACKERS",
                    trackerRoute = "BUDGET"
                )
            )
        }

        if (savingsRatePct != null && totalIncome > 0.0 && savingsRatePct >= 20.0) {
            insights.add(
                SmartInsight(
                    id = "ins_savings",
                    kind = "SAVINGS",
                    severity = InsightSeverity.POSITIVE,
                    sourceTag = "DATA",
                    title = "${String.format(Locale.US, "%.0f", savingsRatePct)}% savings rate",
                    detail = "+${String.format(Locale.US, "%,.0f", totalIncome - totalExpense)} $currency retained",
                    targetTab = "TRACKERS",
                    trackerRoute = "BUDGET"
                )
            )
        }

        if (thisMonthCompletedTasks > prevMonthCompletedTasks && prevMonthCompletedTasks > 0) {
            val delta = thisMonthCompletedTasks - prevMonthCompletedTasks
            insights.add(
                SmartInsight(
                    id = "ins_momentum",
                    kind = "MOMENTUM",
                    severity = InsightSeverity.POSITIVE,
                    sourceTag = "DATA",
                    title = "Task momentum up (+$delta)",
                    detail = "$thisMonthCompletedTasks completed this month vs $prevMonthCompletedTasks last month",
                    targetTab = "TASKS"
                )
            )
        }

        if (currentStreak >= 3) {
            insights.add(
                SmartInsight(
                    id = "ins_streak",
                    kind = "STREAK",
                    severity = InsightSeverity.POSITIVE,
                    sourceTag = "DATA",
                    title = "${currentStreak}-day consistency streak",
                    detail = "Active recorded streak based on daily habit check-ins",
                    targetTab = "TRACKERS",
                    trackerRoute = "HABIT"
                )
            )
        }

        if (studyActiveDays >= 2 && revisionHoursCompleted > 0.0) {
            insights.add(
                SmartInsight(
                    id = "ins_study",
                    kind = "STUDY",
                    severity = InsightSeverity.INFO,
                    sourceTag = "DATA",
                    title = "${String.format(Locale.US, "%.1f", revisionHoursCompleted)}h studied across ${studyActiveDays}d",
                    detail = "Completed revision blocks in the selected window",
                    targetTab = "TRACKERS",
                    trackerRoute = "REVISION"
                )
            )
        }

        return insights.take(6)
    }

    fun buildUniversalTimeline(
        todos: List<TodoItem>,
        plannerBlocks: List<PlannerBlock>,
        cashflow: List<CashflowEntry>,
        japanExpenses: List<JapanExpense>,
        fitnessRecords: List<FitnessRecord>,
        revisionBlocks: List<RevisionBlock>,
        habitLogs: List<HabitLog>,
        mediaItems: List<MediaItem>,
        goals: List<Goal>,
        goalMilestones: List<GoalMilestone>,
        goalProgressLogs: List<GoalProgressLog>,
        customTables: List<CustomTrackerTable>,
        customRows: List<CustomTrackerRow>,
        defaultCurrency: String = "EGP",
        habitDiscreteMode: Boolean = false
    ): List<TimelineEvent> {
        val events = mutableListOf<TimelineEvent>()

        todos.forEach { t ->
            val d = todoEffectiveDate(t).takeIf { it.isValidDate() } ?: formatDate(Date(t.updatedAt))
            events.add(
                TimelineEvent(
                    id = "todo_${t.id}",
                    date = d,
                    time = "",
                    moduleKey = "TASKS",
                    title = t.title,
                    subtitle = "${t.category} · ${t.priority}",
                    badge = if (t.isCompleted) "DONE" else "OPEN",
                    accentHex = 0xFF0284C7L,
                    targetTab = "TASKS",
                    targetId = t.id
                )
            )
        }

        plannerBlocks.forEach { p ->
            if (p.date.isValidDate()) {
                events.add(
                    TimelineEvent(
                        id = "plan_${p.id}",
                        date = p.date,
                        time = p.startTime,
                        moduleKey = "TASKS",
                        title = p.title,
                        subtitle = "${p.startTime}-${p.endTime} · ${p.subjectOrTag}",
                        badge = p.viewType,
                        accentHex = 0xFF6366F1L,
                        targetTab = "TASKS",
                        targetId = p.id
                    )
                )
            }
        }

        cashflow.forEach { c ->
            if (c.date.isValidDate()) {
                val cur = c.currency.ifBlank { defaultCurrency }
                events.add(
                    TimelineEvent(
                        id = "cash_${c.id}",
                        date = c.date,
                        time = "",
                        moduleKey = "FINANCE",
                        title = c.partyOrItem,
                        subtitle = "${c.category} · ${String.format(Locale.US, "%.2f", c.amount)} $cur",
                        badge = c.type,
                        accentHex = if (c.type == "INCOME") 0xFF059669L else 0xFFF97316L,
                        targetTab = "TRACKERS",
                        trackerRoute = "BUDGET",
                        targetId = c.id
                    )
                )
            }
        }

        japanExpenses.forEach { j ->
            val d = j.dayLabel.takeIf { it.isValidDate() } ?: formatDate(Date(j.updatedAt))
            events.add(
                TimelineEvent(
                    id = "jp_${j.id}",
                    date = d,
                    time = "",
                    moduleKey = "FINANCE",
                    title = j.productName.ifBlank { j.storeName },
                    subtitle = "${j.storeName} · ${j.quantity}x ${j.unitPriceYen} ${j.primaryCurrency}",
                    badge = j.locationScope,
                    accentHex = 0xFFD97706L,
                    targetTab = "TRACKERS",
                    trackerRoute = "JAPAN",
                    targetId = j.id
                )
            )
        }

        fitnessRecords.forEach { f ->
            if (f.date.isValidDate()) {
                val bmiText = if (f.bmi > 0.0) " · BMI ${String.format(Locale.US, "%.1f", f.bmi)}" else ""
                events.add(
                    TimelineEvent(
                        id = "fit_${f.id}",
                        date = f.date,
                        time = "",
                        moduleKey = "FITNESS",
                        title = "${String.format(Locale.US, "%.1f", f.weightKg)} kg$bmiText",
                        subtitle = if (f.bodyFatPercent > 0.0) "Fat ${f.bodyFatPercent}%" else f.notes,
                        badge = "BODY",
                        accentHex = 0xFF0D9488L,
                        targetTab = "TRACKERS",
                        trackerRoute = "FITNESS",
                        targetId = f.id
                    )
                )
            }
        }

        revisionBlocks.forEach { r ->
            if (r.date.isValidDate()) {
                events.add(
                    TimelineEvent(
                        id = "rev_${r.id}",
                        date = r.date,
                        time = "",
                        moduleKey = "STUDY",
                        title = "${r.subject}: ${r.topic}".trim(':', ' '),
                        subtitle = "${r.durationMinutes} min",
                        badge = if (r.isCompleted) "DONE" else "STUDY",
                        accentHex = 0xFF059669L,
                        targetTab = "TRACKERS",
                        trackerRoute = "REVISION",
                        targetId = r.id
                    )
                )
            }
        }

        habitLogs.forEach { h ->
            if (h.date.isValidDate()) {
                events.add(
                    TimelineEvent(
                        id = "hab_${h.date}",
                        date = h.date,
                        time = h.timeStr,
                        moduleKey = "HABITS",
                        title = if (habitDiscreteMode) "Daily Log" else h.status,
                        subtitle = if (habitDiscreteMode) "" else h.habitType.ifBlank { h.reflectionNote },
                        badge = if (habitDiscreteMode) "LOG" else h.status,
                        accentHex = if (h.status == "CLEAN") 0xFF10B981L else 0xFFDC2626L,
                        targetTab = "TRACKERS",
                        trackerRoute = "HABIT",
                        targetId = h.date
                    )
                )
            }
        }

        mediaItems.forEach { m ->
            val d = m.finishDate.takeIf { it.isValidDate() }
                ?: m.startDate.takeIf { it.isValidDate() }
                ?: formatDate(Date(m.updatedAt))
            events.add(
                TimelineEvent(
                    id = "med_${m.id}",
                    date = d,
                    time = "",
                    moduleKey = "MEDIA",
                    title = m.title,
                    subtitle = "${m.mediaType} · ${m.completedEpisodes}/${m.totalEpisodes}",
                    badge = m.status,
                    accentHex = 0xFFE11D48L,
                    targetTab = "TRACKERS",
                    trackerRoute = "MEDIA",
                    targetId = m.id
                )
            )
        }

        val goalsById = goals.associateBy { it.id }
        goals.forEach { g ->
            val d = g.deadline.takeIf { it.isValidDate() } ?: formatDate(Date(g.updatedAt))
            events.add(
                TimelineEvent(
                    id = "goal_${g.id}",
                    date = d,
                    time = "",
                    moduleKey = "GOALS",
                    title = g.title,
                    subtitle = "${String.format(Locale.US, "%.0f", g.progressRatio * 100)}%",
                    badge = if (g.isCompleted) "ACHIEVED" else g.category,
                    accentHex = g.accentColorHex,
                    targetTab = "TRACKERS",
                    trackerRoute = "GOALS",
                    targetId = g.id
                )
            )
        }

        goalProgressLogs.forEach { l ->
            val g = goalsById[l.goalId]
            if (l.date.isValidDate()) {
                events.add(
                    TimelineEvent(
                        id = "glog_${l.id}",
                        date = l.date,
                        time = "",
                        moduleKey = "GOALS",
                        title = g?.title ?: "Goal Progress",
                        subtitle = "+${l.valueDelta} → ${l.totalAfter} ${g?.unit.orEmpty()}".trim(),
                        badge = "PROGRESS",
                        accentHex = g?.accentColorHex ?: 0xFFF97316L,
                        targetTab = "TRACKERS",
                        trackerRoute = "GOALS",
                        targetId = l.goalId
                    )
                )
            }
        }

        goalMilestones.filter { it.isCompleted }.forEach { gm ->
            val g = goalsById[gm.goalId]
            val d = gm.completedAt?.let { formatDate(Date(it)) } ?: formatDate(Date(gm.updatedAt))
            events.add(
                TimelineEvent(
                    id = "gms_${gm.id}",
                    date = d,
                    time = "",
                    moduleKey = "GOALS",
                    title = gm.title,
                    subtitle = g?.title ?: "Milestone",
                    badge = "MILESTONE",
                    accentHex = 0xFFF59E0BL,
                    targetTab = "TRACKERS",
                    trackerRoute = "GOALS",
                    targetId = gm.goalId
                )
            )
        }

        val tablesById = customTables.associateBy { it.id }
        customRows.forEach { r ->
            val table = tablesById[r.tableId]
            val d = r.dateOrGroup.takeIf { it.isValidDate() } ?: formatDate(Date(r.updatedAt))
            events.add(
                TimelineEvent(
                    id = "crow_${r.id}",
                    date = d,
                    time = "",
                    moduleKey = "CUSTOM",
                    title = table?.title ?: "Tracker Entry",
                    subtitle = r.dateOrGroup.ifBlank { r.notes.ifBlank { r.numericValue.toString() } },
                    badge = "RECORD",
                    accentHex = table?.accentColorHex ?: 0xFF164E63L,
                    targetTab = "TRACKERS",
                    trackerRoute = "CUSTOM",
                    targetId = r.tableId
                )
            )
        }

        return events.sortedWith(compareByDescending<TimelineEvent> { it.date }.thenByDescending { it.time })
    }

    private fun todoEffectiveDate(t: TodoItem): String {
        if (t.dueDate.isValidDate()) return t.dueDate
        if (t.completedAt != null) return formatDate(Date(t.completedAt))
        return ""
    }

    private fun pctChange(prev: Double, current: Double): Double? {
        if (abs(prev) < 1e-9 && abs(current) < 1e-9) return 0.0
        if (abs(prev) < 1e-9) return null
        return ((current - prev) / prev) * 100.0
    }

    private fun previousMonthPrefix(todayIso: String): String {
        val d = parseIso(todayIso) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = d
            add(Calendar.MONTH, -1)
        }
        return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
    }

    private fun isoWeekLabel(dateIso: String): String {
        val d = parseIso(dateIso) ?: return dateIso
        val cal = Calendar.getInstance(Locale.US).apply {
            minimalDaysInFirstWeek = 4
            firstDayOfWeek = Calendar.MONDAY
            time = d
        }
        val year = cal.get(Calendar.YEAR)
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    private fun shiftIso(baseIso: String, deltaDays: Int): String {
        val d = parseIso(baseIso) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = d
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return formatDate(cal.time)
    }

    private fun daysBetween(fromIso: String, toIso: String): Int {
        val a = parseIso(fromIso)?.time ?: return 0
        val b = parseIso(toIso)?.time ?: return 0
        return ((b - a) / 86_400_000L).toInt()
    }

    private fun parseIso(s: String): Date? = runCatching {
        if (!s.isValidDate()) null else isoFormat.parse(s)
    }.getOrNull()

    private fun formatDate(d: Date): String = isoFormat.format(d)

    private fun String.isValidDate(): Boolean = matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
}
