package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.FitnessRecord
import com.example.data.model.GeneratedReport
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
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
        GeneratedReport::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LifeLedgerDatabase : RoomDatabase() {
    abstract fun dao(): LifeLedgerDao

    companion object {
        @Volatile
        private var INSTANCE: LifeLedgerDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Remove any legacy v1 pre-seeded rows so every user starts with a clean empty ledger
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
                    db.execSQL("DELETE FROM $table")
                }
            }
        }

        fun getInstance(context: Context): LifeLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeLedgerDatabase::class.java,
                    "life_ledger.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
