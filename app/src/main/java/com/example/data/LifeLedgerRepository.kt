package com.example.data

import android.content.Context
import com.example.data.local.LifeLedgerDao
import com.example.data.local.LifeLedgerDatabase
import com.example.data.local.SeedDataProvider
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
import com.example.data.prefs.UserSettingsRepository
import com.example.data.sync.BackupAndSyncManager

class LifeLedgerRepository(context: Context) {
    private val db = LifeLedgerDatabase.getInstance(context)
    val dao: LifeLedgerDao = db.dao()
    val settingsRepo = UserSettingsRepository(context)
    val syncManager = BackupAndSyncManager(context, dao)

    suspend fun ensureSeeded() {
        SeedDataProvider.seedIfEmpty(dao)
    }

    val todos = dao.observeTodos()
    val plannerBlocks = dao.observePlannerBlocks()
    val japanExpenses = dao.observeJapanExpenses()
    val cashflowEntries = dao.observeCashflowEntries()
    val budgetRules = dao.observeBudgetRules()
    val fitnessRecords = dao.observeFitnessRecords()
    val tutoringSessions = dao.observeTutoringSessions()
    val revisionBlocks = dao.observeRevisionBlocks()
    val habitLogs = dao.observeHabitLogs()
    val mediaItems = dao.observeMediaItems()
    val generatedReports = dao.observeGeneratedReports()

    suspend fun upsertTodo(item: TodoItem) = dao.upsertTodo(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteTodo(id: String) = dao.deleteTodo(id)

    suspend fun upsertPlannerBlock(item: PlannerBlock) = dao.upsertPlannerBlock(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deletePlannerBlock(id: String) = dao.deletePlannerBlock(id)

    suspend fun upsertJapanExpense(item: JapanExpense) = dao.upsertJapanExpense(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteJapanExpense(id: String) = dao.deleteJapanExpense(id)

    suspend fun upsertCashflowEntry(item: CashflowEntry) = dao.upsertCashflowEntry(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteCashflowEntry(id: String) = dao.deleteCashflowEntry(id)

    suspend fun upsertBudgetRule(item: BudgetRule) = dao.upsertBudgetRule(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteBudgetRule(id: String) = dao.deleteBudgetRule(id)

    suspend fun upsertFitnessRecord(item: FitnessRecord) = dao.upsertFitnessRecord(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteFitnessRecord(id: String) = dao.deleteFitnessRecord(id)

    suspend fun upsertTutoringSession(item: TutoringSession) = dao.upsertTutoringSession(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteTutoringSession(id: String) = dao.deleteTutoringSession(id)

    suspend fun upsertRevisionBlock(item: RevisionBlock) = dao.upsertRevisionBlock(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteRevisionBlock(id: String) = dao.deleteRevisionBlock(id)

    suspend fun upsertHabitLog(item: HabitLog) = dao.upsertHabitLog(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteHabitLog(date: String) = dao.deleteHabitLog(date)

    suspend fun upsertMediaItem(item: MediaItem) = dao.upsertMediaItem(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteMediaItem(id: String) = dao.deleteMediaItem(id)

    suspend fun upsertReport(item: GeneratedReport) = dao.upsertReport(item)
    suspend fun deleteReport(id: String) = dao.deleteReport(id)
}
