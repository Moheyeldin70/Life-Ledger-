package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "todo_items")
data class TodoItem(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "Personal", // Study, Finance, Teaching, Health, Travel, Personal
    val priority: String = "Medium",   // High, Medium, Low
    val dueDate: String = "",          // yyyy-MM-dd
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val subtasksJson: String = "[]",   // JSON array of {title, done}
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "planner_blocks")
data class PlannerBlock(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val date: String,                  // yyyy-MM-dd
    val dayOfWeek: Int = 0,            // 0=Sat .. 6=Fri or ISO
    val startTime: String,             // HH:mm
    val endTime: String,               // HH:mm
    val title: String,
    val subjectOrTag: String = "General",
    val viewType: String = "Daily",    // Daily, Weekly, Exam
    val isCompleted: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "japan_expenses")
data class JapanExpense(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dayLabel: String,              // e.g. Day 1, 2026-10-12
    val storeName: String,
    val productName: String,
    val quantity: Int = 1,
    val unitPriceYen: Double = 0.0,
    val exchangeRateEgpPerYen: Double = 0.33,
    val locationScope: String = "JAPAN", // JAPAN or EGYPT / Custom scope
    val category: String = "Apparel",
    val primaryCurrency: String = "JPY",
    val secondaryCurrency: String = "EGP",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalYen: Double get() = quantity * unitPriceYen
    val totalEgp: Double get() = totalYen * exchangeRateEgpPerYen
}

@Entity(tableName = "cashflow_entries")
data class CashflowEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val date: String,                  // yyyy-MM-dd
    val type: String,                  // INCOME or EXPENSE
    val partyOrItem: String,
    val category: String = "General",
    val amount: Double,
    val currency: String = "EGP",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "budget_rules")
data class BudgetRule(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val nameAr: String = "",
    val nameJa: String = "",
    val percentage: Double,
    val categoryKey: String,
    val colorHex: Long = 0xFF164E63,
    val currency: String = "EGP",
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "fitness_records")
data class FitnessRecord(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val date: String,                  // yyyy-MM-dd
    val heightCm: Double = 0.0,
    val weightKg: Double,
    val bodyType: String = "",
    val bodyFatPercent: Double = 0.0,
    val waterPercent: Double = 0.0,
    val musclePercent: Double = 0.0,
    val boneDensityKg: Double = 0.0,
    val visceralFat: Double = 0.0,
    val bmrKcal: Int = 0,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val bmi: Double
        get() {
            val hMeters = heightCm / 100.0
            return if (hMeters > 0.0) weightKg / (hMeters * hMeters) else 0.0
        }
}

@Entity(tableName = "tutoring_sessions")
data class TutoringSession(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dayOfWeek: Int,                // 0=Saturday .. 6=Friday
    val startTime: String,             // HH:mm
    val endTime: String,               // HH:mm
    val studentName: String,
    val subject: String = "",
    val isFreeBlock: Boolean = false,
    val status: String = "UPCOMING",   // UPCOMING, COMPLETED, CANCELLED
    val feeAmount: Double = 0.0,
    val currency: String = "EGP",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "revision_blocks")
data class RevisionBlock(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val date: String,                  // yyyy-MM-dd
    val dayLabel: String,
    val subject: String,
    val topic: String,
    val durationMinutes: Int = 60,
    val isCompleted: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_logs")
data class HabitLog(
    @PrimaryKey val date: String,      // yyyy-MM-dd
    val status: String,                // CLEAN or RELAPSE
    val timeStr: String = "",          // optional HH:mm
    val habitType: String = "",        // e.g. Hentai, Regular Porn, Masturbation, custom
    val sourceOrWebsite: String = "",  // optional source/website
    val reflectionNote: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "media_items")
data class MediaItem(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val mediaType: String = "Anime",
    val status: String = "COMPLETED",  // COMPLETED, WATCHING, PLANNED
    val completedEpisodes: Int = 0,
    val totalEpisodes: Int = 0,
    val rating: Int = 0,               // 0..10 (0 = unrated)
    val startDate: String = "",
    val finishDate: String = "",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "generated_reports")
data class GeneratedReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val reportCode: String,            // e.g. RPT-20261216-01
    val title: String,
    val periodType: String,            // DAY, WEEK, MONTH, YEAR
    val reportMode: String,            // BRIEF, DETAILED
    val coveredDateRange: String,
    val generatedAtMillis: Long,
    val userName: String,
    val filePath: String,
    val summaryPreview: String = ""
)

@Entity(tableName = "custom_tracker_tables")
data class CustomTrackerTable(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val templateKey: String = "CUSTOM",
    val viewMode: String = "CARDS",    // CARDS, TABLE, GRID, SCHEDULE, CHART
    val columnsJson: String = "[]",    // JSON array of {key, label, type}
    val accentColorHex: Long = 0xFF164E63,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_tracker_rows")
data class CustomTrackerRow(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val tableId: String,
    val sortOrder: Int = 0,
    val dateOrGroup: String = "",
    val cellsJson: String = "{}",      // JSON object of columnKey -> string value
    val numericValue: Double = 0.0,
    val checked: Boolean = false,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val category: String = "Personal",
    val targetValue: Double = 100.0,
    val currentValue: Double = 0.0,
    val unit: String = "%",
    val deadline: String = "",           // yyyy-MM-dd
    val linkedTodoCategory: String = "",
    val linkedTrackerId: String = "",
    val isCompleted: Boolean = false,
    val accentColorHex: Long = 0xFFF97316,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val progressRatio: Float
        get() = if (targetValue <= 0.0) {
            if (isCompleted) 1f else 0f
        } else {
            (currentValue / targetValue).toFloat().coerceIn(0f, 1f)
        }
}

@Entity(tableName = "goal_milestones")
data class GoalMilestone(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val title: String,
    val targetThreshold: Double = 0.0,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "goal_progress_logs")
data class GoalProgressLog(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val date: String,                  // yyyy-MM-dd
    val valueDelta: Double = 0.0,
    val totalAfter: Double = 0.0,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trash_items")
data class TrashItem(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val entityType: String,            // TODO, PLANNER, JAPAN, CASHFLOW, BUDGET_RULE, FITNESS, TUTORING, REVISION, HABIT, MEDIA, CUSTOM_TABLE, CUSTOM_ROW, GOAL
    val entityId: String,
    val title: String,
    val payloadJson: String,
    val deletedAt: Long = System.currentTimeMillis()
)

