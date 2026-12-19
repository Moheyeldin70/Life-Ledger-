package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.data.model.FitnessRecord
import com.example.data.model.GeneratedReport
import com.example.data.model.Goal
import com.example.data.model.GoalMilestone
import com.example.data.model.GoalProgressLog
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TrashItem
import com.example.data.model.TutoringSession

@Database(
    entities = [
        TodoItem::class,
        PlannerBlock::class,
        JapanExpense::class,
        CashflowEntry::class,
        BudgetRule::class,
        FitnessRecord::class,
        TutoringSession::class,
        RevisionBlock::class,
        HabitLog::class,
        MediaItem::class,
        GeneratedReport::class,
        CustomTrackerTable::class,
        CustomTrackerRow::class,
        Goal::class,
        GoalMilestone::class,
        GoalProgressLog::class,
        TrashItem::class
    ],
    version = 4,
    exportSchema = true
)
abstract class LifeLedgerDatabase : RoomDatabase() {
    abstract fun dao(): LifeLedgerDao

    companion object {
        @Volatile
        private var INSTANCE: LifeLedgerDatabase? = null

        /**
         * Safe v1 -> v2 migration.
         *
         * Historical note: An earlier release ran `DELETE FROM <table>` across all 11 core tables
         * during v1 -> v2 in order to discard legacy prototype seed rows. That behavior was
         * destructive for any real user records created on schema v1. Because schema v2 did not
         * add, rename, or remove columns relative to v1, v1 -> v2 now safely preserves every
         * existing row, primary key ID, relationship, and timestamp intact.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Verify all v1 core tables remain accessible without modifying or deleting user data.
                listOf(
                    "todo_items",
                    "planner_blocks",
                    "japan_expenses",
                    "cashflow_entries",
                    "budget_rules",
                    "fitness_records",
                    "tutoring_sessions",
                    "revision_blocks",
                    "habit_logs",
                    "media_items",
                    "generated_reports"
                ).forEach { table ->
                    db.query("SELECT COUNT(*) FROM $table").use { cursor ->
                        cursor.moveToFirst()
                    }
                }
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE japan_expenses ADD COLUMN primaryCurrency TEXT NOT NULL DEFAULT 'JPY'")
                db.execSQL("ALTER TABLE japan_expenses ADD COLUMN secondaryCurrency TEXT NOT NULL DEFAULT 'EGP'")
                db.execSQL("ALTER TABLE cashflow_entries ADD COLUMN currency TEXT NOT NULL DEFAULT 'EGP'")
                db.execSQL("ALTER TABLE budget_rules ADD COLUMN currency TEXT NOT NULL DEFAULT 'EGP'")
                db.execSQL("ALTER TABLE tutoring_sessions ADD COLUMN currency TEXT NOT NULL DEFAULT 'EGP'")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN timeStr TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN habitType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN sourceOrWebsite TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_items ADD COLUMN startDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_items ADD COLUMN finishDate TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_tracker_tables (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        templateKey TEXT NOT NULL,
                        viewMode TEXT NOT NULL,
                        columnsJson TEXT NOT NULL,
                        accentColorHex INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_tracker_rows (
                        id TEXT NOT NULL PRIMARY KEY,
                        tableId TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        dateOrGroup TEXT NOT NULL,
                        cellsJson TEXT NOT NULL,
                        numericValue REAL NOT NULL,
                        checked INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goals (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        category TEXT NOT NULL,
                        targetValue REAL NOT NULL,
                        currentValue REAL NOT NULL,
                        unit TEXT NOT NULL,
                        deadline TEXT NOT NULL,
                        linkedTodoCategory TEXT NOT NULL,
                        linkedTrackerId TEXT NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        accentColorHex INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_milestones (
                        id TEXT NOT NULL PRIMARY KEY,
                        goalId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        targetThreshold REAL NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        completedAt INTEGER,
                        sortOrder INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_progress_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        goalId TEXT NOT NULL,
                        date TEXT NOT NULL,
                        valueDelta REAL NOT NULL,
                        totalAfter REAL NOT NULL,
                        note TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trash_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        entityType TEXT NOT NULL,
                        entityId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        deletedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): LifeLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeLedgerDatabase::class.java,
                    "life_ledger.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

