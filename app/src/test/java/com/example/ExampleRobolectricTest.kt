package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CustomColumnSpec
import com.example.data.local.LifeLedgerDatabase
import com.example.data.local.SeedDataProvider
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TutoringSession
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.UserSettings
import com.example.data.sync.BackupAndSyncManager
import com.example.i18n.stringsFor
import com.example.pdf.PdfReportGenerator
import com.example.pdf.ReportInputSnapshot
import com.example.pdf.ReportMode
import com.example.pdf.ReportPeriod
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `custom tracker column and cell json roundtrip and templates`() {
        val cols = listOf(
            CustomColumnSpec("item", "Item", "TEXT"),
            CustomColumnSpec("amount", "Amount", "NUMBER"),
            CustomColumnSpec("date", "Date", "DATE")
        )
        val encodedCols = SeedDataProvider.encodeColumnsJson(cols)
        val decodedCols = SeedDataProvider.parseColumnsJson(encodedCols)
        assertEquals(cols, decodedCols)

        val cells = mapOf("item" to "Notebook", "amount" to "120", "date" to "2026-12-17")
        val encodedCells = SeedDataProvider.encodeCellsJson(cells)
        val decodedCells = SeedDataProvider.parseCellsJson(encodedCells)
        assertEquals(cells, decodedCells)

        val templates = SeedDataProvider.getCustomTrackerTemplates(AppLanguage.AR)
        assertEquals(9, templates.size)
        assertTrue(templates.any { it.key == "REVISION_CRAM" })
        assertTrue(templates.any { it.key == "IMPULSE_LOG" })
        assertTrue(templates.any { it.key == "ENTERTAINMENT_MATRIX" })
    }

    @Test
    fun `userSettings json helpers encode decode and deduplicate types`() {
        val encoded = UserSettings.encodeJsonStringList(
            listOf("Hentai", "Regular Porn", "Masturbation", "Custom Focus", "Hentai")
        )
        val parsed = UserSettings.parseJsonStringList(encoded)
        assertEquals(listOf("Hentai", "Regular Porn", "Masturbation", "Custom Focus"), parsed)
    }

    @Test
    fun `room v3 custom tracker crud and backup export import merge`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LifeLedgerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val cols = SeedDataProvider.encodeColumnsJson(
                listOf(CustomColumnSpec("task", "Task", "TEXT"), CustomColumnSpec("hours", "Hours", "NUMBER"))
            )
            val table = CustomTrackerTable(
                id = "tbl-1",
                title = "Deep Work Log",
                description = "Daily deep work",
                templateKey = "BLANK",
                viewMode = "TABLE",
                columnsJson = cols
            )
            dao.upsertCustomTrackerTable(table)
            dao.upsertCustomTrackerRow(
                CustomTrackerRow(
                    id = "row-1",
                    tableId = "tbl-1",
                    sortOrder = 0,
                    dateOrGroup = "2026-12-17",
                    cellsJson = SeedDataProvider.encodeCellsJson(mapOf("task" to "Physics Review", "hours" to "2.5")),
                    numericValue = 2.5,
                    checked = true
                )
            )
            dao.upsertHabitLog(
                HabitLog(
                    date = "2026-12-17",
                    timeStr = "13:15",
                    status = "RELAPSE",
                    habitType = "Masturbation",
                    sourceOrWebsite = "journal"
                )
            )

            assertEquals(1, dao.getAllCustomTrackerTablesOnce().size)
            assertEquals(1, dao.getAllCustomTrackerRowsOnce().size)
            assertEquals("Masturbation", dao.getAllHabitLogsOnce().first().habitType)

            val backup = BackupAndSyncManager(context, dao)
            val json = backup.exportAllToJson(
                UserSettings(userName = "Test User", defaultCurrency = "USD")
            )
            assertTrue(json.contains("\"schemaVersion\": 4") || json.contains("\"schemaVersion\":4"))
            assertTrue(json.contains("Deep Work Log"))
            assertTrue(json.contains("Masturbation"))

            dao.clearCustomTrackerRows()
            dao.clearCustomTrackerTables()
            dao.clearHabitLogs()
            assertEquals(0, dao.getAllCustomTrackerTablesOnce().size)

            val mergeStats = backup.importAndMergeJson(json).getOrThrow()
            assertTrue(mergeStats.insertedOrUpdated >= 3)
            assertEquals(1, dao.getAllCustomTrackerTablesOnce().size)
            assertEquals(1, dao.getAllCustomTrackerRowsOnce().size)
            assertEquals("Masturbation", dao.getAllHabitLogsOnce().first().habitType)
        } finally {
            db.close()
        }
    }

    @Test
    fun `pdfReportGenerator builds brief and detailed plans with ranges custom trackers and discrete masking`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val generator = PdfReportGenerator(context)

        assertEquals("2026-12-17" to "2026-12-17", generator.computeDateRange(ReportPeriod.DAY, "2026-12-17"))
        assertEquals("2026-12-11" to "2026-12-17", generator.computeDateRange(ReportPeriod.WEEK, "2026-12-17"))
        assertEquals("2026-12-01" to "2026-12-31", generator.computeDateRange(ReportPeriod.MONTH, "2026-12-17"))
        assertEquals("2026-01-01" to "2026-12-31", generator.computeDateRange(ReportPeriod.YEAR, "2026-12-17"))

        val customCols = SeedDataProvider.encodeColumnsJson(
            listOf(CustomColumnSpec("topic", "Topic", "TEXT"), CustomColumnSpec("done", "Done", "TEXT"))
        )
        val table = CustomTrackerTable(id = "ct-1", title = "Custom Study Log", columnsJson = customCols)
        val row = CustomTrackerRow(
            id = "cr-1",
            tableId = "ct-1",
            cellsJson = SeedDataProvider.encodeCellsJson(mapOf("topic" to "Optics", "done" to "Yes"))
        )

        val arStrings = stringsFor(AppLanguage.AR)
        val snapshot = ReportInputSnapshot(
            userName = "أحمد",
            language = AppLanguage.AR,
            strings = arStrings,
            period = ReportPeriod.WEEK,
            mode = ReportMode.DETAILED,
            referenceDate = "2026-12-17",
            todos = listOf(TodoItem(id = "t1", title = "Finish Lab", dueDate = "2026-12-17")),
            plannerBlocks = emptyList(),
            japanExpenses = listOf(JapanExpense(id = "j1", dayLabel = "D1", storeName = "Store", productName = "Jacket", quantity = 1, unitPriceYen = 5000.0, primaryCurrency = "JPY", secondaryCurrency = "USD")),
            cashflowEntries = listOf(CashflowEntry(id = "c1", date = "2026-12-17", type = "INCOME", partyOrItem = "Freelance", amount = 1200.0, currency = "USD")),
            budgetRules = listOf(BudgetRule(id = "b1", name = "Savings", percentage = 45.0, categoryKey = "Savings", currency = "USD")),
            fitnessRecords = emptyList(),
            tutoringSessions = listOf(TutoringSession(id = "tu1", dayOfWeek = 0, startTime = "18:00", endTime = "19:00", studentName = "Ziad", subject = "Math", feeAmount = 150.0, currency = "USD")),
            revisionBlocks = listOf(RevisionBlock(id = "r1", date = "2026-12-17", dayLabel = "الخميس", subject = "Physics", topic = "Waves", durationMinutes = 90)),
            habitLogs = listOf(HabitLog(date = "2026-12-17", timeStr = "10:00", status = "CLEAN", habitType = "Hentai")),
            mediaItems = listOf(MediaItem(id = "m1", title = "Test Book", mediaType = "Books", status = "WATCHING", startDate = "2026-12-01", finishDate = "")),
            currentStreak = 5,
            bestStreak = 12,
            defaultCurrency = "USD",
            habitDiscreteMode = true,
            customTrackerTables = listOf(table),
            customTrackerRows = listOf(row)
        )

        val detailedPlan = generator.buildReportPlan(snapshot, nowMillis = 1_766_000_000_000L)
        assertEquals("أحمد", detailedPlan.displayUser)
        assertEquals("2026-12-11 .. 2026-12-17", detailedPlan.coveredRange)
        assertTrue(detailedPlan.reportCode.startsWith("RPT-"))
        assertTrue(detailedPlan.summaryPreview.contains("USD"))
        assertTrue(detailedPlan.sections.size >= 11) // KPI + 9 built-in tables + 1 custom table
        val habitSection = detailedPlan.sections.filterIsInstance<PdfReportGenerator.PdfSection.TableSection>()
            .first { it.title.contains(arStrings.trackerHabitTitle) }
        assertEquals("Private", habitSection.rows.first()[3]) // discrete mode masks habitType

        val briefPlan = generator.buildReportPlan(
            snapshot.copy(language = AppLanguage.JA, strings = stringsFor(AppLanguage.JA), period = ReportPeriod.YEAR, mode = ReportMode.BRIEF),
            nowMillis = 1_766_000_000_000L
        )
        assertEquals("2026-01-01 .. 2026-12-31", briefPlan.coveredRange)
        assertTrue(briefPlan.sections.any { it is PdfReportGenerator.PdfSection.BulletCard })
    }

    @Test
    fun `organizationCodec pinning subtasks saved prompts and string maps roundtrip cleanly`() {
        val pin1 = com.example.data.model.PinnedItem(
            key = "todo:t1",
            kind = "TODO",
            targetTab = "TASKS",
            targetId = "t1",
            title = "Study Physics"
        )
        val pin2 = com.example.data.model.PinnedItem(
            key = "tracker:budget",
            kind = "TRACKER_HUB",
            targetTab = "TRACKERS",
            trackerRoute = "BUDGET",
            title = "Budget"
        )
        val (json1, added1) = com.example.data.model.OrganizationCodec.togglePinnedItem("[]", pin1)
        assertTrue(added1)
        val (json2, added2) = com.example.data.model.OrganizationCodec.togglePinnedItem(json1, pin2)
        assertTrue(added2)
        assertEquals(listOf("tracker:budget", "todo:t1"), com.example.data.model.OrganizationCodec.parsePinnedItems(json2).map { it.key })

        val movedJson = com.example.data.model.OrganizationCodec.movePinnedItem(json2, "todo:t1", -1)
        assertEquals(listOf("todo:t1", "tracker:budget"), com.example.data.model.OrganizationCodec.parsePinnedItems(movedJson).map { it.key })

        val renamedJson = com.example.data.model.OrganizationCodec.renamePinnedItem(movedJson, "todo:t1", "Renamed Physics")
        assertEquals("Renamed Physics", com.example.data.model.OrganizationCodec.parsePinnedItems(renamedJson).first().title)

        val (unpinnedJson, stillPinned) = com.example.data.model.OrganizationCodec.togglePinnedItem(renamedJson, pin1)
        assertTrue(!stillPinned)
        assertEquals(1, com.example.data.model.OrganizationCodec.parsePinnedItems(unpinnedJson).size)

        val subtasks = listOf(
            com.example.data.model.TodoSubtask("s1", "Read chapter 3", done = false),
            com.example.data.model.TodoSubtask("s2", "Solve 10 problems", done = true)
        )
        val subJson = com.example.data.model.OrganizationCodec.encodeSubtasksJson(subtasks)
        assertEquals(subtasks, com.example.data.model.OrganizationCodec.parseSubtasksJson(subJson))

        val prompts = listOf(
            com.example.data.model.SavedAiPrompt("p1", "Morning Plan", "Summarize my top tasks today")
        )
        val promptsJson = com.example.data.model.OrganizationCodec.encodeSavedAiPrompts(prompts)
        assertEquals(prompts, com.example.data.model.OrganizationCodec.parseSavedAiPrompts(promptsJson))

        val nameMap = mapOf("HOME" to "Overview", "AI" to "Coach")
        val mapJson = com.example.data.model.OrganizationCodec.encodeStringMap(nameMap)
        assertEquals(nameMap, com.example.data.model.OrganizationCodec.parseStringMap(mapJson))
    }

    @Test
    fun `room migration 3 to 4 preserves existing v3 data and enables goals and trash`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v3_v4_test.db"
        context.deleteDatabase(dbName)

        // Create authentic SQLite v3 schema manually and seed existing rows
        val helper = android.database.sqlite.SQLiteOpenHelper::class.java
        val rawDb = object : android.database.sqlite.SQLiteOpenHelper(context, dbName, null, 3) {
            override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
                db.execSQL("CREATE TABLE todo_items (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, category TEXT NOT NULL, priority TEXT NOT NULL, dueDate TEXT NOT NULL, isCompleted INTEGER NOT NULL, completedAt INTEGER, subtasksJson TEXT NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE planner_blocks (id TEXT NOT NULL PRIMARY KEY, date TEXT NOT NULL, dayOfWeek INTEGER NOT NULL, startTime TEXT NOT NULL, endTime TEXT NOT NULL, title TEXT NOT NULL, subjectOrTag TEXT NOT NULL, viewType TEXT NOT NULL, isCompleted INTEGER NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE japan_expenses (id TEXT NOT NULL PRIMARY KEY, dayLabel TEXT NOT NULL, storeName TEXT NOT NULL, productName TEXT NOT NULL, quantity INTEGER NOT NULL, unitPriceYen REAL NOT NULL, exchangeRateEgpPerYen REAL NOT NULL, locationScope TEXT NOT NULL, category TEXT NOT NULL, primaryCurrency TEXT NOT NULL, secondaryCurrency TEXT NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE cashflow_entries (id TEXT NOT NULL PRIMARY KEY, date TEXT NOT NULL, type TEXT NOT NULL, partyOrItem TEXT NOT NULL, category TEXT NOT NULL, amount REAL NOT NULL, currency TEXT NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE budget_rules (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, nameAr TEXT NOT NULL, nameJa TEXT NOT NULL, percentage REAL NOT NULL, categoryKey TEXT NOT NULL, colorHex INTEGER NOT NULL, currency TEXT NOT NULL, sortOrder INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE fitness_records (id TEXT NOT NULL PRIMARY KEY, date TEXT NOT NULL, heightCm REAL NOT NULL, weightKg REAL NOT NULL, bodyType TEXT NOT NULL, bodyFatPercent REAL NOT NULL, waterPercent REAL NOT NULL, musclePercent REAL NOT NULL, boneDensityKg REAL NOT NULL, visceralFat REAL NOT NULL, bmrKcal INTEGER NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE tutoring_sessions (id TEXT NOT NULL PRIMARY KEY, dayOfWeek INTEGER NOT NULL, startTime TEXT NOT NULL, endTime TEXT NOT NULL, studentName TEXT NOT NULL, subject TEXT NOT NULL, isFreeBlock INTEGER NOT NULL, status TEXT NOT NULL, feeAmount REAL NOT NULL, currency TEXT NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE revision_blocks (id TEXT NOT NULL PRIMARY KEY, date TEXT NOT NULL, dayLabel TEXT NOT NULL, subject TEXT NOT NULL, topic TEXT NOT NULL, durationMinutes INTEGER NOT NULL, isCompleted INTEGER NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE habit_logs (date TEXT NOT NULL PRIMARY KEY, status TEXT NOT NULL, timeStr TEXT NOT NULL, habitType TEXT NOT NULL, sourceOrWebsite TEXT NOT NULL, reflectionNote TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE media_items (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, mediaType TEXT NOT NULL, status TEXT NOT NULL, completedEpisodes INTEGER NOT NULL, totalEpisodes INTEGER NOT NULL, rating INTEGER NOT NULL, startDate TEXT NOT NULL, finishDate TEXT NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE generated_reports (id TEXT NOT NULL PRIMARY KEY, reportCode TEXT NOT NULL, title TEXT NOT NULL, periodType TEXT NOT NULL, reportMode TEXT NOT NULL, coveredDateRange TEXT NOT NULL, generatedAtMillis INTEGER NOT NULL, userName TEXT NOT NULL, filePath TEXT NOT NULL, summaryPreview TEXT NOT NULL)")
                db.execSQL("CREATE TABLE custom_tracker_tables (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, templateKey TEXT NOT NULL, viewMode TEXT NOT NULL, columnsJson TEXT NOT NULL, accentColorHex INTEGER NOT NULL, sortOrder INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE custom_tracker_rows (id TEXT NOT NULL PRIMARY KEY, tableId TEXT NOT NULL, sortOrder INTEGER NOT NULL, dateOrGroup TEXT NOT NULL, cellsJson TEXT NOT NULL, numericValue REAL NOT NULL, checked INTEGER NOT NULL, notes TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                db.execSQL("INSERT INTO todo_items VALUES ('v3-t1', 'Preserve Me', 'Work', 'High', '2026-12-17', 0, NULL, '[]', 'n', 1000)")
            }
            override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }
        rawDb.writableDatabase.close()
        rawDb.close()
        assertTrue(helper != null)

        val migratedDb = Room.databaseBuilder(context, LifeLedgerDatabase::class.java, dbName)
            .addMigrations(LifeLedgerDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = migratedDb.dao()
            val todos = dao.getAllTodosOnce()
            assertEquals(1, todos.size)
            assertEquals("Preserve Me", todos.first().title)

            val goal = com.example.data.model.Goal(id = "g-migrated", title = "Ship OS", targetValue = 10.0, currentValue = 4.0)
            dao.upsertGoal(goal)
            assertEquals(1, dao.getAllGoalsOnce().size)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `goals milestones logs and trashCodec soft delete restore cleanly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LifeLedgerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.dao()
            val goal = com.example.data.model.Goal(id = "goal-1", title = "Master Japanese", targetValue = 100.0, currentValue = 35.0, unit = "hrs")
            val ms = com.example.data.model.GoalMilestone(id = "ms-1", goalId = "goal-1", title = "N4 Grammar", targetThreshold = 40.0)
            val log = com.example.data.model.GoalProgressLog(id = "log-1", goalId = "goal-1", date = "2026-12-17", valueDelta = 5.0, totalAfter = 35.0)
            dao.upsertGoal(goal)
            dao.upsertGoalMilestone(ms)
            dao.upsertGoalProgressLog(log)

            val trash = com.example.data.sync.TrashCodec.wrapGoal(goal, listOf(ms), listOf(log))
            dao.upsertTrashItem(trash)
            dao.deleteMilestonesForGoal("goal-1")
            dao.deleteProgressLogsForGoal("goal-1")
            dao.deleteGoal("goal-1")
            assertEquals(0, dao.getAllGoalsOnce().size)
            assertEquals(1, dao.getAllTrashItemsOnce().size)

            val restored = com.example.data.sync.TrashCodec.restoreTrashItem(trash, dao)
            assertTrue(restored)
            assertEquals(1, dao.getAllGoalsOnce().size)
            assertEquals(1, dao.getAllGoalMilestonesOnce().size)
            assertEquals(1, dao.getAllGoalProgressLogsOnce().size)
            assertEquals(0, dao.getAllTrashItemsOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `encrypted backup auto backup csv import and integrity scanner work end to end`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db1 = Room.inMemoryDatabaseBuilder(context, LifeLedgerDatabase::class.java).allowMainThreadQueries().build()
        val db2 = Room.inMemoryDatabaseBuilder(context, LifeLedgerDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao1 = db1.dao()
            dao1.upsertTodo(TodoItem(id = "td-dup-1", title = "Buy Milk", dueDate = "2026-12-17", category = "Home", updatedAt = 100L))
            dao1.upsertTodo(TodoItem(id = "td-dup-2", title = "Buy Milk", dueDate = "2026-12-17", category = "Home", updatedAt = 200L))
            dao1.upsertCustomTrackerRow(CustomTrackerRow(id = "orphan-row", tableId = "missing-table"))

            val mgr1 = BackupAndSyncManager(context, dao1)
            val integrity = mgr1.runDataIntegrityCheck()
            assertEquals(1, integrity.duplicateTodoIds.size)
            assertEquals("td-dup-1", integrity.duplicateTodoIds.first())
            assertEquals(1, integrity.orphanCustomRowIds.size)

            val fixed = mgr1.repairIntegrityIssues(integrity)
            assertEquals(2, fixed)
            assertEquals(0, mgr1.runDataIntegrityCheck().totalIssueCount)

            val autoMeta = mgr1.createAutoBackup(UserSettings(userName = "Tester"), reason = "qa").getOrThrow()
            assertTrue(mgr1.listAutoBackups().any { it.fileName == autoMeta.fileName })

            val encrypted = mgr1.exportEncryptedBackup(UserSettings(userName = "Tester"), "MySecret#2026").getOrThrow()
            assertTrue(!encrypted.contains("Buy Milk"))

            val mgr2 = BackupAndSyncManager(context, db2.dao())
            val wrongPwResult = mgr2.importEncryptedBackup(encrypted, "WrongPass")
            assertTrue(wrongPwResult.isFailure)

            val okResult = mgr2.importEncryptedBackup(encrypted, "MySecret#2026")
            assertTrue(okResult.isSuccess)
            assertEquals(1, db2.dao().getAllTodosOnce().size)
            assertEquals("Buy Milk", db2.dao().getAllTodosOnce().first().title)

            val csvBundle = mgr1.exportAllToCsvBundle()
            val db3 = Room.inMemoryDatabaseBuilder(context, LifeLedgerDatabase::class.java).allowMainThreadQueries().build()
            try {
                val csvRes = BackupAndSyncManager(context, db3.dao()).importCsvRecords(csvBundle).getOrThrow()
                assertTrue(csvRes.importedCount >= 1)
                assertEquals("Buy Milk", db3.dao().getAllTodosOnce().first().title)
            } finally {
                db3.close()
            }
        } finally {
            db1.close()
            db2.close()
        }
    }

    @Test
    fun `formulaEngine evaluates arithmetic functions relations and cycle guard`() {
        val cols = listOf(
            CustomColumnSpec("qty", "Qty", "NUMBER"),
            CustomColumnSpec("price", "Price", "NUMBER"),
            CustomColumnSpec("done", "Done", "CHECK"),
            CustomColumnSpec("links", "Links", "RELATION"),
            CustomColumnSpec("total", "Total", "FORMULA", formula = "qty * price"),
            CustomColumnSpec("loopA", "LoopA", "FORMULA", formula = "loopB + 1"),
            CustomColumnSpec("loopB", "LoopB", "FORMULA", formula = "loopA + 1")
        )
        val relatedRow1 = CustomTrackerRow(
            id = "rel-1",
            tableId = "t-other",
            cellsJson = SeedDataProvider.encodeCellsJson(mapOf("cost" to "40")),
            numericValue = 40.0
        )
        val relatedRow2 = CustomTrackerRow(
            id = "rel-2",
            tableId = "t-other",
            cellsJson = SeedDataProvider.encodeCellsJson(mapOf("cost" to "60")),
            numericValue = 60.0
        )
        val allRows = mapOf("rel-1" to relatedRow1, "rel-2" to relatedRow2)
        val rowCells = mapOf(
            "qty" to "3",
            "price" to "25.5",
            "done" to "true",
            "links" to "[\"rel-1\",\"rel-2\"]"
        )

        assertEquals(76.5, com.example.data.local.FormulaEngine.evaluateRowFormula("{qty} * {price}", rowCells, cols, allRows)!!, 0.001)
        assertEquals(30.0, com.example.data.local.FormulaEngine.evaluateRowFormula("PCT(3, 10)", rowCells, cols, allRows)!!, 0.001)
        assertEquals(10.0, com.example.data.local.FormulaEngine.evaluateRowFormula("IF(done == 1, 10, 0)", rowCells, cols, allRows)!!, 0.001)
        assertEquals(6.0, com.example.data.local.FormulaEngine.evaluateRowFormula("ROUND(AVG(4, 6, 8), 1)", rowCells, cols, allRows)!!, 0.001)
        assertEquals(2.0, com.example.data.local.FormulaEngine.evaluateRowFormula("REL_COUNT(links)", rowCells, cols, allRows)!!, 0.001)
        assertEquals(100.0, com.example.data.local.FormulaEngine.evaluateRowFormula("REL_SUM(links, cost)", rowCells, cols, allRows)!!, 0.001)
        assertEquals(86.5, com.example.data.local.FormulaEngine.evaluateRowFormula("total + 10", rowCells, cols, allRows)!!, 0.001)

        val computed = com.example.data.local.FormulaEngine.computeRowCalculatedValues(rowCells, cols, allRows)
        assertEquals(76.5, computed["total"]!!, 0.001)
        assertTrue(computed.containsKey("loopA"))
    }

    @Test
    fun `aiService parses proposals and enforces module privacy permissions`() {
        val rawReply = "Sure, I prepared a task for you.\n" +
            "[ACTION_PROPOSAL]{\"actionType\":\"ADD_TODO\",\"title\":\"Pay electricity bill\",\"category\":\"Home\",\"date\":\"2026-12-18\"}[/ACTION_PROPOSAL]"
        val (cleanText, proposal) = com.example.ai.LifeLedgerAiService.parseActionProposal(rawReply)
        assertEquals("Sure, I prepared a task for you.", cleanText)
        assertEquals("ADD_TODO", proposal?.actionType)
        assertEquals("Pay electricity bill", proposal?.title)
        assertEquals("2026-12-18", proposal?.date)

        val invalidRaw = "Hello [ACTION_PROPOSAL]{\"actionType\":\"DELETE_ALL\"}[/ACTION_PROPOSAL]"
        val (_, invalidProp) = com.example.ai.LifeLedgerAiService.parseActionProposal(invalidRaw)
        assertTrue(invalidProp == null)

        val uiState = com.example.ui.LifeLedgerUiState(
            settings = UserSettings(
                defaultCurrency = "USD",
                aiPermissions = com.example.data.prefs.AiModulePermissions(
                    allowTasks = true,
                    allowFinance = false,
                    allowHabits = false
                )
            ),
            todos = listOf(TodoItem(id = "t1", title = "Study Optics")),
            cashflowEntries = listOf(CashflowEntry(id = "c1", date = "2026-12-17", type = "EXPENSE", partyOrItem = "Secret Expense", amount = 999.0))
        )
        val summary = com.example.ai.LifeLedgerAiService().buildWorkspaceContextSummary(uiState)
        assertTrue(summary.contains("Study Optics"))
        assertTrue(!summary.contains("Secret Expense"))
        assertTrue(summary.contains("Finance: [Access disabled"))
        assertTrue(summary.contains("Habits: [Access disabled"))
    }
}
