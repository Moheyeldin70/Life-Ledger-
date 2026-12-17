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
            assertTrue(json.contains("\"schemaVersion\": 2") || json.contains("\"schemaVersion\":2"))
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
}
