package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.data.model.FitnessRecord
import com.example.data.model.GeneratedReport
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TutoringSession
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeLedgerDao {
    // --- Todos ---
    @Query("SELECT * FROM todo_items ORDER BY isCompleted ASC, dueDate ASC, updatedAt DESC")
    fun observeTodos(): Flow<List<TodoItem>>

    @Query("SELECT * FROM todo_items")
    suspend fun getAllTodosOnce(): List<TodoItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodo(item: TodoItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodos(items: List<TodoItem>)

    @Query("DELETE FROM todo_items WHERE id = :id")
    suspend fun deleteTodo(id: String)

    // --- Planner Blocks ---
    @Query("SELECT * FROM planner_blocks ORDER BY date ASC, startTime ASC")
    fun observePlannerBlocks(): Flow<List<PlannerBlock>>

    @Query("SELECT * FROM planner_blocks")
    suspend fun getAllPlannerBlocksOnce(): List<PlannerBlock>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlannerBlock(item: PlannerBlock)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlannerBlocks(items: List<PlannerBlock>)

    @Query("DELETE FROM planner_blocks WHERE id = :id")
    suspend fun deletePlannerBlock(id: String)

    // --- Japan Expenses ---
    @Query("SELECT * FROM japan_expenses ORDER BY dayLabel ASC, updatedAt DESC")
    fun observeJapanExpenses(): Flow<List<JapanExpense>>

    @Query("SELECT * FROM japan_expenses")
    suspend fun getAllJapanExpensesOnce(): List<JapanExpense>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJapanExpense(item: JapanExpense)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJapanExpenses(items: List<JapanExpense>)

    @Query("DELETE FROM japan_expenses WHERE id = :id")
    suspend fun deleteJapanExpense(id: String)

    // --- Cashflow ---
    @Query("SELECT * FROM cashflow_entries ORDER BY date DESC, updatedAt DESC")
    fun observeCashflowEntries(): Flow<List<CashflowEntry>>

    @Query("SELECT * FROM cashflow_entries")
    suspend fun getAllCashflowOnce(): List<CashflowEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashflowEntry(item: CashflowEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashflowEntries(items: List<CashflowEntry>)

    @Query("DELETE FROM cashflow_entries WHERE id = :id")
    suspend fun deleteCashflowEntry(id: String)

    // --- Budget Rules ---
    @Query("SELECT * FROM budget_rules ORDER BY sortOrder ASC")
    fun observeBudgetRules(): Flow<List<BudgetRule>>

    @Query("SELECT * FROM budget_rules")
    suspend fun getAllBudgetRulesOnce(): List<BudgetRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgetRule(item: BudgetRule)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudgetRules(items: List<BudgetRule>)

    @Query("DELETE FROM budget_rules WHERE id = :id")
    suspend fun deleteBudgetRule(id: String)

    // --- Fitness ---
    @Query("SELECT * FROM fitness_records ORDER BY date DESC, updatedAt DESC")
    fun observeFitnessRecords(): Flow<List<FitnessRecord>>

    @Query("SELECT * FROM fitness_records")
    suspend fun getAllFitnessRecordsOnce(): List<FitnessRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFitnessRecord(item: FitnessRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFitnessRecords(items: List<FitnessRecord>)

    @Query("DELETE FROM fitness_records WHERE id = :id")
    suspend fun deleteFitnessRecord(id: String)

    // --- Tutoring ---
    @Query("SELECT * FROM tutoring_sessions ORDER BY dayOfWeek ASC, startTime ASC")
    fun observeTutoringSessions(): Flow<List<TutoringSession>>

    @Query("SELECT * FROM tutoring_sessions")
    suspend fun getAllTutoringSessionsOnce(): List<TutoringSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTutoringSession(item: TutoringSession)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTutoringSessions(items: List<TutoringSession>)

    @Query("DELETE FROM tutoring_sessions WHERE id = :id")
    suspend fun deleteTutoringSession(id: String)

    // --- Revision ---
    @Query("SELECT * FROM revision_blocks ORDER BY date ASC, isCompleted ASC")
    fun observeRevisionBlocks(): Flow<List<RevisionBlock>>

    @Query("SELECT * FROM revision_blocks")
    suspend fun getAllRevisionBlocksOnce(): List<RevisionBlock>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRevisionBlock(item: RevisionBlock)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRevisionBlocks(items: List<RevisionBlock>)

    @Query("DELETE FROM revision_blocks WHERE id = :id")
    suspend fun deleteRevisionBlock(id: String)

    // --- Habit Logs ---
    @Query("SELECT * FROM habit_logs ORDER BY date DESC")
    fun observeHabitLogs(): Flow<List<HabitLog>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllHabitLogsOnce(): List<HabitLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(item: HabitLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLogs(items: List<HabitLog>)

    @Query("DELETE FROM habit_logs WHERE date = :date")
    suspend fun deleteHabitLog(date: String)

    // --- Media ---
    @Query("SELECT * FROM media_items ORDER BY updatedAt DESC")
    fun observeMediaItems(): Flow<List<MediaItem>>

    @Query("SELECT * FROM media_items")
    suspend fun getAllMediaItemsOnce(): List<MediaItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaItem(item: MediaItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaItems(items: List<MediaItem>)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteMediaItem(id: String)

    // --- Generated Reports ---
    @Query("SELECT * FROM generated_reports ORDER BY generatedAtMillis DESC")
    fun observeGeneratedReports(): Flow<List<GeneratedReport>>

    @Query("SELECT * FROM generated_reports")
    suspend fun getAllReportsOnce(): List<GeneratedReport>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(item: GeneratedReport)

    @Query("DELETE FROM generated_reports WHERE id = :id")
    suspend fun deleteReport(id: String)

    // --- Custom Tracker Tables ---
    @Query("SELECT * FROM custom_tracker_tables ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeCustomTrackerTables(): Flow<List<CustomTrackerTable>>

    @Query("SELECT * FROM custom_tracker_tables")
    suspend fun getAllCustomTrackerTablesOnce(): List<CustomTrackerTable>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTrackerTable(item: CustomTrackerTable)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTrackerTables(items: List<CustomTrackerTable>)

    @Query("DELETE FROM custom_tracker_tables WHERE id = :id")
    suspend fun deleteCustomTrackerTable(id: String)

    // --- Custom Tracker Rows ---
    @Query("SELECT * FROM custom_tracker_rows ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeCustomTrackerRows(): Flow<List<CustomTrackerRow>>

    @Query("SELECT * FROM custom_tracker_rows")
    suspend fun getAllCustomTrackerRowsOnce(): List<CustomTrackerRow>

    @Query("SELECT * FROM custom_tracker_rows WHERE tableId = :tableId ORDER BY sortOrder ASC, updatedAt DESC")
    suspend fun getCustomTrackerRowsForTableOnce(tableId: String): List<CustomTrackerRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTrackerRow(item: CustomTrackerRow)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomTrackerRows(items: List<CustomTrackerRow>)

    @Query("DELETE FROM custom_tracker_rows WHERE id = :id")
    suspend fun deleteCustomTrackerRow(id: String)

    @Query("DELETE FROM custom_tracker_rows WHERE tableId = :tableId")
    suspend fun deleteRowsForTable(tableId: String)

    // --- Account Isolation / Sync Cleanup ---
    @Query("DELETE FROM todo_items")
    suspend fun clearTodos()

    @Query("DELETE FROM planner_blocks")
    suspend fun clearPlannerBlocks()

    @Query("DELETE FROM japan_expenses")
    suspend fun clearJapanExpenses()

    @Query("DELETE FROM cashflow_entries")
    suspend fun clearCashflowEntries()

    @Query("DELETE FROM budget_rules")
    suspend fun clearBudgetRules()

    @Query("DELETE FROM fitness_records")
    suspend fun clearFitnessRecords()

    @Query("DELETE FROM tutoring_sessions")
    suspend fun clearTutoringSessions()

    @Query("DELETE FROM revision_blocks")
    suspend fun clearRevisionBlocks()

    @Query("DELETE FROM habit_logs")
    suspend fun clearHabitLogs()

    @Query("DELETE FROM media_items")
    suspend fun clearMediaItems()

    @Query("DELETE FROM generated_reports")
    suspend fun clearGeneratedReports()

    @Query("DELETE FROM custom_tracker_tables")
    suspend fun clearCustomTrackerTables()

    @Query("DELETE FROM custom_tracker_rows")
    suspend fun clearCustomTrackerRows()

    // --- Goals, Milestones & Progress Logs ---
    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, sortOrder ASC, deadline ASC, updatedAt DESC")
    fun observeGoals(): Flow<List<com.example.data.model.Goal>>

    @Query("SELECT * FROM goals")
    suspend fun getAllGoalsOnce(): List<com.example.data.model.Goal>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(item: com.example.data.model.Goal)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoals(items: List<com.example.data.model.Goal>)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: String)

    @Query("DELETE FROM goals")
    suspend fun clearGoals()

    @Query("SELECT * FROM goal_milestones ORDER BY sortOrder ASC, updatedAt ASC")
    fun observeGoalMilestones(): Flow<List<com.example.data.model.GoalMilestone>>

    @Query("SELECT * FROM goal_milestones")
    suspend fun getAllGoalMilestonesOnce(): List<com.example.data.model.GoalMilestone>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoalMilestone(item: com.example.data.model.GoalMilestone)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoalMilestones(items: List<com.example.data.model.GoalMilestone>)

    @Query("DELETE FROM goal_milestones WHERE id = :id")
    suspend fun deleteGoalMilestone(id: String)

    @Query("DELETE FROM goal_milestones WHERE goalId = :goalId")
    suspend fun deleteMilestonesForGoal(goalId: String)

    @Query("DELETE FROM goal_milestones")
    suspend fun clearGoalMilestones()

    @Query("SELECT * FROM goal_progress_logs ORDER BY date DESC, updatedAt DESC")
    fun observeGoalProgressLogs(): Flow<List<com.example.data.model.GoalProgressLog>>

    @Query("SELECT * FROM goal_progress_logs")
    suspend fun getAllGoalProgressLogsOnce(): List<com.example.data.model.GoalProgressLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoalProgressLog(item: com.example.data.model.GoalProgressLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoalProgressLogs(items: List<com.example.data.model.GoalProgressLog>)

    @Query("DELETE FROM goal_progress_logs WHERE goalId = :goalId")
    suspend fun deleteProgressLogsForGoal(goalId: String)

    @Query("DELETE FROM goal_progress_logs WHERE id = :id")
    suspend fun deleteGoalProgressLog(id: String)

    @Query("DELETE FROM goal_progress_logs")
    suspend fun clearGoalProgressLogs()

    // --- Trash & Recovery ---
    @Query("SELECT * FROM trash_items ORDER BY deletedAt DESC")
    fun observeTrashItems(): Flow<List<com.example.data.model.TrashItem>>

    @Query("SELECT * FROM trash_items")
    suspend fun getAllTrashItemsOnce(): List<com.example.data.model.TrashItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrashItem(item: com.example.data.model.TrashItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrashItems(items: List<com.example.data.model.TrashItem>)

    @Query("DELETE FROM trash_items WHERE id = :id")
    suspend fun deleteTrashItem(id: String)

    @Query("DELETE FROM trash_items")
    suspend fun clearTrashItems()
}


