package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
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
import com.example.data.prefs.AppLanguage
import com.example.i18n.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod { DAY, WEEK, MONTH, YEAR }
enum class ReportMode { BRIEF, DETAILED }

data class ReportInputSnapshot(
    val userName: String,
    val language: AppLanguage,
    val strings: AppStrings,
    val period: ReportPeriod,
    val mode: ReportMode,
    val referenceDate: String, // yyyy-MM-dd
    val todos: List<TodoItem>,
    val plannerBlocks: List<PlannerBlock>,
    val japanExpenses: List<JapanExpense>,
    val cashflowEntries: List<CashflowEntry>,
    val budgetRules: List<BudgetRule>,
    val fitnessRecords: List<FitnessRecord>,
    val tutoringSessions: List<TutoringSession>,
    val revisionBlocks: List<RevisionBlock>,
    val habitLogs: List<HabitLog>,
    val mediaItems: List<MediaItem>,
    val currentStreak: Int,
    val bestStreak: Int
)

class PdfReportGenerator(private val context: Context) {

    companion object {
        private const val PAGE_WIDTH = 595   // A4 points
        private const val PAGE_HEIGHT = 842
        private const val MARGIN = 36f
        private const val HEADER_HEIGHT = 86f
        private const val FOOTER_HEIGHT = 32f
        private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)
    }

    fun computeDateRange(period: ReportPeriod, refDateStr: String): Pair<String, String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = runCatching { fmt.parse(refDateStr) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply { time = parsed }
        return when (period) {
            ReportPeriod.DAY -> {
                val d = fmt.format(cal.time)
                d to d
            }
            ReportPeriod.WEEK -> {
                val startCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) }
                fmt.format(startCal.time) to fmt.format(cal.time)
            }
            ReportPeriod.MONTH -> {
                val startCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                val endCal = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                }
                fmt.format(startCal.time) to fmt.format(endCal.time)
            }
            ReportPeriod.YEAR -> {
                val y = cal.get(Calendar.YEAR)
                "$y-01-01" to "$y-12-31"
            }
        }
    }

    suspend fun generate(snapshot: ReportInputSnapshot): GeneratedReport = withContext(Dispatchers.IO) {
        val nowMillis = System.currentTimeMillis()
        val issueTs = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(nowMillis))
        val codeTs = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMillis))
        val reportCode = "RPT-$codeTs"

        val (startDate, endDate) = computeDateRange(snapshot.period, snapshot.referenceDate)
        val coveredRange = "$startDate .. $endDate"

        val isRtl = snapshot.language == AppLanguage.AR
        val periodLabel = when (snapshot.period) {
            ReportPeriod.DAY -> snapshot.strings.reportPeriodDay
            ReportPeriod.WEEK -> snapshot.strings.reportPeriodWeek
            ReportPeriod.MONTH -> snapshot.strings.reportPeriodMonth
            ReportPeriod.YEAR -> snapshot.strings.reportPeriodYear
        }
        val modeLabel = when (snapshot.mode) {
            ReportMode.BRIEF -> snapshot.strings.reportModeBrief
            ReportMode.DETAILED -> snapshot.strings.reportModeDetailed
        }

        // Filter time-bounded entries
        val periodTodos = snapshot.todos.filter { it.dueDate.isBlank() || it.dueDate in startDate..endDate }
        val completedTodos = periodTodos.count { it.isCompleted }
        val periodCashflow = snapshot.cashflowEntries.filter { it.date in startDate..endDate }
        val totalIncome = periodCashflow.filter { it.type == "INCOME" }.sumOf { it.amount }
        val totalExpense = periodCashflow.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val netBalance = totalIncome - totalExpense
        val japanTotalYen = snapshot.japanExpenses.sumOf { it.totalYen }
        val japanInJapanYen = snapshot.japanExpenses.filter { it.locationScope == "JAPAN" }.sumOf { it.totalYen }
        val japanInEgyptYen = snapshot.japanExpenses.filter { it.locationScope == "EGYPT" }.sumOf { it.totalYen }
        val japanTotalEgp = snapshot.japanExpenses.sumOf { it.totalEgp }

        val periodFitness = snapshot.fitnessRecords.filter { it.date in startDate..endDate }
            .ifEmpty { snapshot.fitnessRecords.take(2) }
        val latestFitness = periodFitness.firstOrNull()
        val prevFitness = periodFitness.drop(1).firstOrNull()

        val periodRevision = snapshot.revisionBlocks.filter { it.date in startDate..endDate }
            .ifEmpty { snapshot.revisionBlocks }
        val revDone = periodRevision.count { it.isCompleted }
        val revTotal = periodRevision.size

        val periodHabit = snapshot.habitLogs.filter { it.date in startDate..endDate }
        val cleanDaysInPeriod = periodHabit.count { it.status == "CLEAN" }

        // Build structured sections to paginate cleanly
        val sections = mutableListOf<PdfSection>()

        // Executive KPI Callout Grid
        sections.add(
            PdfSection.KpiGrid(
                title = if (isRtl) "ملخص المؤشرات الرئيسية" else if (snapshot.language == AppLanguage.JA) "主要指標サマリー" else "Executive KPI Summary",
                cards = listOf(
                    snapshot.strings.netBalance to String.format(Locale.US, "%.0f EGP", netBalance),
                    snapshot.strings.pendingTasks to "$completedTodos / ${periodTodos.size}",
                    snapshot.strings.habitStreak to "${snapshot.currentStreak}d (Best ${snapshot.bestStreak}d)",
                    snapshot.strings.revisionProgress to "$revDone / $revTotal",
                    snapshot.strings.currentWeight to (latestFitness?.let { String.format(Locale.US, "%.1f kg (BMI %.1f)", it.weightKg, it.bmi) } ?: "—"),
                    snapshot.strings.japanTotal to String.format(Locale.US, "¥%.0f (%.0f EGP)", japanTotalYen, japanTotalEgp)
                )
            )
        )

        if (snapshot.mode == ReportMode.BRIEF) {
            sections.add(
                PdfSection.BulletCard(
                    title = if (isRtl) "أبرز الملاحظات التنفيذية" else if (snapshot.language == AppLanguage.JA) "エグゼクティブハイライト" else "Executive Highlights",
                    lines = listOf(
                        "${snapshot.strings.incomeLabel}: ${String.format(Locale.US, "%.0f", totalIncome)} | ${snapshot.strings.expenseLabel}: ${String.format(Locale.US, "%.0f", totalExpense)} | ${snapshot.strings.remainingLabel}: ${String.format(Locale.US, "%.0f", netBalance)}",
                        "${snapshot.strings.todaysTasks}: $completedTodos completed, ${periodTodos.count { !it.isCompleted }} pending",
                        "${snapshot.strings.trackerRevisionTitle}: $revDone of $revTotal blocks completed",
                        "${snapshot.strings.trackerHabitTitle}: ${snapshot.currentStreak} clean streak ($cleanDaysInPeriod logs in period)",
                        "${snapshot.strings.trackerTutoringTitle}: ${snapshot.tutoringSessions.count { !it.isFreeBlock }} active classes, ${snapshot.tutoringSessions.count { it.isFreeBlock }} free windows",
                        "${snapshot.strings.trackerMediaTitle}: ${snapshot.mediaItems.count { it.status == "COMPLETED" }} completed, ${snapshot.mediaItems.count { it.status == "WATCHING" }} in progress"
                    )
                )
            )
            val topOpen = periodTodos.filter { !it.isCompleted }.take(6)
            if (topOpen.isNotEmpty()) {
                sections.add(
                    PdfSection.TableSection(
                        title = if (isRtl) "أهم المهام القادمة" else if (snapshot.language == AppLanguage.JA) "優先課題リスト" else "Top Priority Open Tasks",
                        headers = listOf("Title", "Category", "Priority", "Due"),
                        rows = topOpen.map { listOf(it.title, it.category, it.priority, it.dueDate.ifBlank { "-" }) }
                    )
                )
            }
        } else {
            // DETAILED MODE — all tracked domains
            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.todoManager,
                    headers = listOf("Task", "Category", "Priority", "Due", "Status"),
                    rows = periodTodos.ifEmpty { snapshot.todos }.map {
                        listOf(it.title, it.category, it.priority, it.dueDate.ifBlank { "-" }, if (it.isCompleted) "Done" else "Open")
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = "${snapshot.strings.budgetSplitterTitle} (Income: ${String.format(Locale.US, "%.0f EGP", totalIncome)})",
                    headers = listOf("Allocation Rule", "Share %", "Allocated Amount (EGP)"),
                    rows = snapshot.budgetRules.map { rule ->
                        val allocated = totalIncome * (rule.percentage / 100.0)
                        listOf(rule.name, String.format(Locale.US, "%.1f%%", rule.percentage), String.format(Locale.US, "%.2f", allocated))
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.cashflowLedgerTitle,
                    headers = listOf("Date", "Type", "Party / Item", "Category", "Amount"),
                    rows = periodCashflow.map {
                        listOf(it.date, it.type, it.partyOrItem, it.category, String.format(Locale.US, "%.2f", it.amount))
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = "${snapshot.strings.trackerJapanTitle} (Japan ¥${String.format(Locale.US, "%.0f", japanInJapanYen)} | Egypt ¥${String.format(Locale.US, "%.0f", japanInEgyptYen)})",
                    headers = listOf("Day", "Store", "Item", "Qty", "Unit ¥", "Total ¥", "Scope"),
                    rows = snapshot.japanExpenses.map {
                        listOf(it.dayLabel, it.storeName, it.productName, it.quantity.toString(), String.format(Locale.US, "%.0f", it.unitPriceYen), String.format(Locale.US, "%.0f", it.totalYen), it.locationScope)
                    }
                )
            )

            val fitRows = periodFitness.map { f ->
                val weightDelta = if (prevFitness != null && f.id == latestFitness?.id) {
                    val diff = f.weightKg - prevFitness.weightKg
                    String.format(Locale.US, " (%+.1f)", diff)
                } else ""
                listOf(
                    f.date,
                    String.format(Locale.US, "%.1f kg%s", f.weightKg, weightDelta),
                    String.format(Locale.US, "%.1f", f.bmi),
                    String.format(Locale.US, "%.1f%%", f.bodyFatPercent),
                    String.format(Locale.US, "%.1f%%", f.musclePercent),
                    String.format(Locale.US, "%.1f%%", f.waterPercent),
                    "${f.bmrKcal} kcal"
                )
            }
            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.trackerFitnessTitle,
                    headers = listOf("Date", "Weight", "BMI", "Fat %", "Muscle %", "Water %", "BMR"),
                    rows = fitRows
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.trackerTutoringTitle,
                    headers = listOf("Day", "Time", "Student / Block", "Subject", "Status"),
                    rows = snapshot.tutoringSessions.map { s ->
                        val dayName = snapshot.strings.dayNamesShort.getOrElse(s.dayOfWeek) { "D${s.dayOfWeek}" }
                        listOf(dayName, "${s.startTime}-${s.endTime}", s.studentName, s.subject, if (s.isFreeBlock) "FREE" else s.status)
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.trackerRevisionTitle,
                    headers = listOf("Date", "Subject", "Topic", "Minutes", "Done"),
                    rows = periodRevision.map { r ->
                        listOf(r.date, r.subject, r.topic, "${r.durationMinutes}m", if (r.isCompleted) "Yes" else "No")
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = "${snapshot.strings.trackerHabitTitle} (Streak: ${snapshot.currentStreak}d / Best: ${snapshot.bestStreak}d)",
                    headers = listOf("Date", "Status", "Reflection"),
                    rows = periodHabit.take(20).map { h ->
                        listOf(h.date, h.status, h.reflectionNote.ifBlank { "-" })
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.trackerMediaTitle,
                    headers = listOf("Title", "Type", "Status", "Progress", "Rating"),
                    rows = snapshot.mediaItems.map { m ->
                        listOf(m.title, m.mediaType, m.status, "${m.completedEpisodes}/${m.totalEpisodes}", "${m.rating}/10")
                    }
                )
            )
        }

        // Render pages to PdfDocument
        val pdfDocument = PdfDocument()
        val pagesBuffer = renderPages(
            pdfDocument = pdfDocument,
            snapshot = snapshot,
            reportCode = reportCode,
            periodLabel = periodLabel,
            modeLabel = modeLabel,
            coveredRange = coveredRange,
            issueTs = issueTs,
            sections = sections
        )
        // We already wrote pages directly into pdfDocument with page numbers stamped after pass-1 count:
        // Wait — to display exact "Page X of Y", we measure & assign page buckets first, then draw each page!
        // `renderPages` handles 2-pass layout cleanly!
        pagesBuffer.let { /* drawn inside renderPages */ }

        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "$reportCode.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        GeneratedReport(
            reportCode = reportCode,
            title = "$periodLabel — $modeLabel",
            periodType = snapshot.period.name,
            reportMode = snapshot.mode.name,
            coveredDateRange = coveredRange,
            generatedAtMillis = nowMillis,
            userName = snapshot.userName,
            filePath = file.absolutePath,
            summaryPreview = "Income: ${String.format(Locale.US, "%.0f", totalIncome)} | Expense: ${String.format(Locale.US, "%.0f", totalExpense)} | Tasks: $completedTodos/${periodTodos.size} | Streak: ${snapshot.currentStreak}d"
        )
    }

    private sealed class PdfSection {
        data class KpiGrid(val title: String, val cards: List<Pair<String, String>>) : PdfSection()
        data class BulletCard(val title: String, val lines: List<String>) : PdfSection()
        data class TableSection(val title: String, val headers: List<String>, val rows: List<List<String>>) : PdfSection()
    }

    private sealed class DrawableBlock(val height: Float) {
        class SectionHeading(val text: String) : DrawableBlock(26f)
        class KpiRow(val pairs: List<Pair<String, String>>) : DrawableBlock(54f)
        class BulletLine(val text: String, val measuredHeight: Float) : DrawableBlock(measuredHeight)
        class TableHeader(val headers: List<String>) : DrawableBlock(24f)
        class TableRow(val cells: List<String>, val isAlt: Boolean) : DrawableBlock(22f)
        class Spacer(h: Float) : DrawableBlock(h)
    }

    private fun renderPages(
        pdfDocument: PdfDocument,
        snapshot: ReportInputSnapshot,
        reportCode: String,
        periodLabel: String,
        modeLabel: String,
        coveredRange: String,
        issueTs: String,
        sections: List<PdfSection>
    ) {
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            textSize = 9.5f
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#164E63")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val kpiTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4B5563")
            textSize = 8.5f
        }
        val kpiValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // 1. Flatten sections into discrete DrawableBlocks
        val blocks = mutableListOf<DrawableBlock>()
        for (section in sections) {
            when (section) {
                is PdfSection.KpiGrid -> {
                    blocks.add(DrawableBlock.SectionHeading(section.title))
                    section.cards.chunked(2).forEach { pairRow ->
                        blocks.add(DrawableBlock.KpiRow(pairRow))
                    }
                    blocks.add(DrawableBlock.Spacer(10f))
                }
                is PdfSection.BulletCard -> {
                    blocks.add(DrawableBlock.SectionHeading(section.title))
                    section.lines.forEach { line ->
                        val layout = StaticLayout.Builder.obtain("• $line", 0, line.length + 2, bodyPaint, (CONTENT_WIDTH - 16).toInt())
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .build()
                        blocks.add(DrawableBlock.BulletLine("• $line", layout.height + 6f))
                    }
                    blocks.add(DrawableBlock.Spacer(10f))
                }
                is PdfSection.TableSection -> {
                    blocks.add(DrawableBlock.SectionHeading(section.title))
                    blocks.add(DrawableBlock.TableHeader(section.headers))
                    if (section.rows.isEmpty()) {
                        blocks.add(DrawableBlock.TableRow(listOf("—") + List(maxOf(0, section.headers.size - 1)) { "" }, false))
                    } else {
                        section.rows.forEachIndexed { idx, row ->
                            blocks.add(DrawableBlock.TableRow(row, idx % 2 == 1))
                        }
                    }
                    blocks.add(DrawableBlock.Spacer(12f))
                }
            }
        }

        // 2. Paginate blocks into pages
        val usableTop = MARGIN + HEADER_HEIGHT + 10f
        val usableBottom = PAGE_HEIGHT - MARGIN - FOOTER_HEIGHT
        val pages = mutableListOf<MutableList<DrawableBlock>>()
        var currentPageBlocks = mutableListOf<DrawableBlock>()
        var yCursor = usableTop

        for (block in blocks) {
            if (yCursor + block.height > usableBottom && currentPageBlocks.isNotEmpty()) {
                pages.add(currentPageBlocks)
                currentPageBlocks = mutableListOf()
                yCursor = usableTop
            }
            currentPageBlocks.add(block)
            yCursor += block.height
        }
        if (currentPageBlocks.isNotEmpty() || pages.isEmpty()) {
            pages.add(currentPageBlocks)
        }

        val totalPages = pages.size

        // 3. Draw each page
        pages.forEachIndexed { index, pageBlocks ->
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            drawPageHeader(
                canvas = canvas,
                userName = snapshot.userName,
                reportCode = reportCode,
                periodLabel = periodLabel,
                modeLabel = modeLabel,
                coveredRange = coveredRange,
                issueTs = issueTs,
                isRtl = snapshot.language == AppLanguage.AR
            )

            var y = usableTop
            for (block in pageBlocks) {
                when (block) {
                    is DrawableBlock.SectionHeading -> {
                        drawRtlAwareText(canvas, block.text, MARGIN, y + 4f, CONTENT_WIDTH, headingPaint, snapshot.language == AppLanguage.AR)
                        val linePaint = Paint().apply {
                            color = Color.parseColor("#CBD5E1")
                            strokeWidth = 1f
                        }
                        canvas.drawLine(MARGIN, y + 21f, MARGIN + CONTENT_WIDTH, y + 21f, linePaint)
                    }
                    is DrawableBlock.KpiRow -> {
                        val gap = 10f
                        val cardW = (CONTENT_WIDTH - gap) / 2f
                        block.pairs.forEachIndexed { col, (label, value) ->
                            val left = MARGIN + col * (cardW + gap)
                            val rect = RectF(left, y, left + cardW, y + 46f)
                            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
                            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                style = Paint.Style.STROKE
                                color = Color.parseColor("#CBD5E1")
                                strokeWidth = 1f
                            }
                            canvas.drawRoundRect(rect, 6f, 6f, bgPaint)
                            canvas.drawRoundRect(rect, 6f, 6f, strokePaint)
                            drawRtlAwareText(canvas, label, left + 10f, y + 7f, cardW - 20f, kpiTitlePaint, snapshot.language == AppLanguage.AR)
                            drawRtlAwareText(canvas, value, left + 10f, y + 22f, cardW - 20f, kpiValuePaint, false)
                        }
                    }
                    is DrawableBlock.BulletLine -> {
                        drawRtlAwareText(canvas, block.text, MARGIN + 6f, y + 2f, CONTENT_WIDTH - 12f, bodyPaint, snapshot.language == AppLanguage.AR)
                    }
                    is DrawableBlock.TableHeader -> {
                        val headerBg = Paint().apply { color = Color.parseColor("#164E63") }
                        canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + block.height, headerBg)
                        val colW = CONTENT_WIDTH / block.headers.size.coerceAtLeast(1)
                        val whiteText = TextPaint(bodyPaint).apply {
                            color = Color.WHITE
                            textSize = 8.5f
                            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        }
                        block.headers.forEachIndexed { c, h ->
                            drawSingleLineClipped(canvas, h, MARGIN + c * colW + 5f, y + 6f, colW - 10f, whiteText)
                        }
                    }
                    is DrawableBlock.TableRow -> {
                        if (block.isAlt) {
                            val altBg = Paint().apply { color = Color.parseColor("#F8FAFC") }
                            canvas.drawRect(MARGIN, y, MARGIN + CONTENT_WIDTH, y + block.height, altBg)
                        }
                        val borderPaint = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.6f }
                        canvas.drawLine(MARGIN, y + block.height, MARGIN + CONTENT_WIDTH, y + block.height, borderPaint)
                        val colW = CONTENT_WIDTH / block.cells.size.coerceAtLeast(1)
                        val cellPaint = TextPaint(bodyPaint).apply { textSize = 8.5f }
                        block.cells.forEachIndexed { c, cell ->
                            drawSingleLineClipped(canvas, cell, MARGIN + c * colW + 5f, y + 6f, colW - 10f, cellPaint)
                        }
                    }
                    is DrawableBlock.Spacer -> Unit
                }
                y += block.height
            }

            drawPageFooter(canvas, index + 1, totalPages, reportCode)
            pdfDocument.finishPage(page)
        }
    }

    private fun drawPageHeader(
        canvas: Canvas,
        userName: String,
        reportCode: String,
        periodLabel: String,
        modeLabel: String,
        coveredRange: String,
        issueTs: String,
        isRtl: Boolean
    ) {
        val bannerRect = RectF(MARGIN, MARGIN, MARGIN + CONTENT_WIDTH, MARGIN + HEADER_HEIGHT)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        canvas.drawRoundRect(bannerRect, 8f, 8f, bgPaint)

        val accentPaint = Paint().apply { color = Color.parseColor("#D97706") }
        canvas.drawRect(MARGIN, MARGIN + 10f, MARGIN + 5f, MARGIN + HEADER_HEIGHT - 10f, accentPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 9.2f
        }
        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        drawRtlAwareText(canvas, "LifeLedger — $periodLabel ($modeLabel)", MARGIN + 16f, MARGIN + 12f, CONTENT_WIDTH - 32f, titlePaint, isRtl)
        drawRtlAwareText(canvas, "User: $userName   |   Report ID: $reportCode", MARGIN + 16f, MARGIN + 36f, CONTENT_WIDTH - 32f, badgePaint, false)
        drawRtlAwareText(canvas, "Issued: $issueTs   |   Period Covered: $coveredRange", MARGIN + 16f, MARGIN + 56f, CONTENT_WIDTH - 32f, metaPaint, false)
    }

    private fun drawPageFooter(canvas: Canvas, pageNum: Int, totalPages: Int, reportCode: String) {
        val y = PAGE_HEIGHT - MARGIN - 12f
        val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.8f }
        canvas.drawLine(MARGIN, y - 6f, MARGIN + CONTENT_WIDTH, y - 6f, linePaint)

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }
        canvas.drawText("LifeLedger Personal Report • $reportCode", MARGIN, y + 6f, footerPaint)
        val pageLabel = "Page $pageNum of $totalPages"
        val w = footerPaint.measureText(pageLabel)
        canvas.drawText(pageLabel, MARGIN + CONTENT_WIDTH - w, y + 6f, footerPaint)
    }

    private fun drawRtlAwareText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        paint: TextPaint,
        isRtl: Boolean
    ) {
        val align = if (isRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(10))
            .setAlignment(align)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun drawSingleLineClipped(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Float,
        paint: TextPaint
    ) {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(10))
            .setMaxLines(1)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
