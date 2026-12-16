package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    version = 1,
    exportSchema = false
)
abstract class LifeLedgerDatabase : RoomDatabase() {
    abstract fun dao(): LifeLedgerDao

    companion object {
        @Volatile
        private var INSTANCE: LifeLedgerDatabase? = null

        fun getInstance(context: Context): LifeLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LifeLedgerDatabase::class.java,
                    "life_ledger.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
