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
import com.example.data.local.SeedDataProvider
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
    val bestStreak: Int,
    val defaultCurrency: String = "EGP",
    val habitDiscreteMode: Boolean = false,
    val customTrackerTables: List<CustomTrackerTable> = emptyList(),
    val customTrackerRows: List<CustomTrackerRow> = emptyList()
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

    internal data class ReportPlan(
        val reportCode: String,
        val periodLabel: String,
        val modeLabel: String,
        val coveredRange: String,
        val issueTs: String,
        val nowMillis: Long,
        val displayUser: String,
        val summaryPreview: String,
        val sections: List<PdfSection>
    )

    internal fun buildReportPlan(
        snapshot: ReportInputSnapshot,
        nowMillis: Long = System.currentTimeMillis()
    ): ReportPlan {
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

        val displayUser = snapshot.userName.ifBlank { snapshot.strings.appTitle }
        val cur = snapshot.defaultCurrency.ifBlank { "EGP" }
        val customRowsByTable = snapshot.customTrackerRows.groupBy { it.tableId }

        // Executive KPI Callout Grid
        val kpiTitle = when (snapshot.language) {
            AppLanguage.AR -> "ملخص المؤشرات الرئيسية"
            AppLanguage.JA -> "主要指標サマリー"
            AppLanguage.FR -> "Résumé des indicateurs clés"
            AppLanguage.ES -> "Resumen de indicadores clave"
            AppLanguage.DE -> "Wichtigste Kennzahlen"
            AppLanguage.TR -> "Temel Gösterge Özeti"
            AppLanguage.ZH -> "核心指标摘要"
            AppLanguage.EN -> "Executive KPI Summary"
        }
        val streakText = when (snapshot.language) {
            AppLanguage.AR -> "${snapshot.currentStreak} يوم (الأفضل ${snapshot.bestStreak})"
            AppLanguage.JA -> "${snapshot.currentStreak}日 (最高 ${snapshot.bestStreak}日)"
            AppLanguage.ZH -> "${snapshot.currentStreak}天 (最佳 ${snapshot.bestStreak}天)"
            else -> "${snapshot.currentStreak}d (Best ${snapshot.bestStreak}d)"
        }
        sections.add(
            PdfSection.KpiGrid(
                title = kpiTitle,
                cards = listOf(
                    snapshot.strings.netBalance to String.format(Locale.US, "%.0f %s", netBalance, cur),
                    snapshot.strings.pendingTasks to "$completedTodos / ${periodTodos.size}",
                    snapshot.strings.habitStreak to streakText,
                    snapshot.strings.revisionProgress to "$revDone / $revTotal",
                    snapshot.strings.currentWeight to (latestFitness?.let { String.format(Locale.US, "%.1f kg (BMI %.1f)", it.weightKg, it.bmi) } ?: "—"),
                    snapshot.strings.japanTotal to String.format(Locale.US, "%.0f ¥ (%.0f %s)", japanTotalYen, japanTotalEgp, cur)
                )
            )
        )

        if (snapshot.mode == ReportMode.BRIEF) {
            val cashflowLine = "${snapshot.strings.incomeLabel}: ${String.format(Locale.US, "%.0f %s", totalIncome, cur)} | ${snapshot.strings.expenseLabel}: ${String.format(Locale.US, "%.0f %s", totalExpense, cur)} | ${snapshot.strings.remainingLabel}: ${String.format(Locale.US, "%.0f %s", netBalance, cur)}"
            val openTodos = periodTodos.count { !it.isCompleted }
            val activeClasses = snapshot.tutoringSessions.count { !it.isFreeBlock }
            val freeWindows = snapshot.tutoringSessions.count { it.isFreeBlock }
            val mediaDone = snapshot.mediaItems.count { it.status == "COMPLETED" }
            val mediaWatching = snapshot.mediaItems.count { it.status == "WATCHING" }
            val highlightLines = when (snapshot.language) {
                AppLanguage.AR -> mutableListOf(
                    cashflowLine,
                    "${snapshot.strings.todaysTasks}: $completedTodos مكتملة، $openTodos قيد التنفيذ",
                    "${snapshot.strings.trackerRevisionTitle}: إنجاز $revDone من $revTotal جلسة",
                    "${snapshot.strings.trackerHabitTitle}: سلسلة ${snapshot.currentStreak} يوم ($cleanDaysInPeriod سجل نظيف في الفترة)",
                    "${snapshot.strings.trackerTutoringTitle}: $activeClasses حصص نشطة، $freeWindows فترات فراغ",
                    "${snapshot.strings.trackerMediaTitle}: $mediaDone مكتمل، $mediaWatching قيد المتابعة"
                )
                AppLanguage.JA -> mutableListOf(
                    cashflowLine,
                    "${snapshot.strings.todaysTasks}: 完了 $completedTodos 件、未完了 $openTodos 件",
                    "${snapshot.strings.trackerRevisionTitle}: $revDone / $revTotal 枠完了",
                    "${snapshot.strings.trackerHabitTitle}: 継続 ${snapshot.currentStreak} 日 (期間内達成 $cleanDaysInPeriod 件)",
                    "${snapshot.strings.trackerTutoringTitle}: 授業 $activeClasses 件、空き枠 $freeWindows 件",
                    "${snapshot.strings.trackerMediaTitle}: 完了 $mediaDone 件、視聴中 $mediaWatching 件"
                )
                AppLanguage.ZH -> mutableListOf(
                    cashflowLine,
                    "${snapshot.strings.todaysTasks}: 已完成 $completedTodos 项，待办 $openTodos 项",
                    "${snapshot.strings.trackerRevisionTitle}: 已完成 $revDone / $revTotal 节",
                    "${snapshot.strings.trackerHabitTitle}: 连续 ${snapshot.currentStreak} 天（本周期 $cleanDaysInPeriod 次打卡）",
                    "${snapshot.strings.trackerTutoringTitle}: $activeClasses 节课程，$freeWindows 个空闲时段",
                    "${snapshot.strings.trackerMediaTitle}: 已完成 $mediaDone 部，进行中 $mediaWatching 部"
                )
                else -> mutableListOf(
                    cashflowLine,
                    "${snapshot.strings.todaysTasks}: $completedTodos/${periodTodos.size}",
                    "${snapshot.strings.trackerRevisionTitle}: $revDone / $revTotal",
                    "${snapshot.strings.trackerHabitTitle}: ${snapshot.currentStreak} ($cleanDaysInPeriod)",
                    "${snapshot.strings.trackerTutoringTitle}: $activeClasses / $freeWindows",
                    "${snapshot.strings.trackerMediaTitle}: $mediaDone / $mediaWatching"
                )
            }
            if (snapshot.customTrackerTables.isNotEmpty()) {
                val totalCustomRows = snapshot.customTrackerRows.size
                val customSummary = when (snapshot.language) {
                    AppLanguage.AR -> "${snapshot.strings.customTrackersSection}: ${snapshot.customTrackerTables.size} جداول ($totalCustomRows صف)"
                    AppLanguage.JA -> "${snapshot.strings.customTrackersSection}: ${snapshot.customTrackerTables.size} 表 ($totalCustomRows 行)"
                    AppLanguage.ZH -> "${snapshot.strings.customTrackersSection}: ${snapshot.customTrackerTables.size} 张表 ($totalCustomRows 行)"
                    else -> "${snapshot.strings.customTrackersSection}: ${snapshot.customTrackerTables.size} ($totalCustomRows)"
                }
                highlightLines.add(customSummary)
            }
            sections.add(
                PdfSection.BulletCard(
                    title = when (snapshot.language) {
                        AppLanguage.AR -> "أبرز الملاحظات التنفيذية"
                        AppLanguage.JA -> "エグゼクティブハイライト"
                        AppLanguage.ZH -> "核心摘要亮点"
                        AppLanguage.FR -> "Points clés"
                        AppLanguage.ES -> "Aspectos clave"
                        AppLanguage.DE -> "Wichtige Punkte"
                        AppLanguage.TR -> "Öne Çıkanlar"
                        AppLanguage.EN -> "Executive Highlights"
                    },
                    lines = highlightLines
                )
            )
            val topOpen = periodTodos.filter { !it.isCompleted }.take(6)
            if (topOpen.isNotEmpty()) {
                sections.add(
                    PdfSection.TableSection(
                        title = when (snapshot.language) {
                            AppLanguage.AR -> "أهم المهام القادمة"
                            AppLanguage.JA -> "優先課題リスト"
                            AppLanguage.ZH -> "优先待办任务"
                            AppLanguage.FR -> "Tâches prioritaires"
                            AppLanguage.ES -> "Tareas prioritarias"
                            AppLanguage.DE -> "Prioritäre Aufgaben"
                            AppLanguage.TR -> "Öncelikli Görevler"
                            AppLanguage.EN -> "Top Priority Open Tasks"
                        },
                        headers = when (snapshot.language) {
                            AppLanguage.AR -> listOf("المهمة", "التصنيف", "الأولوية", "التاريخ")
                            AppLanguage.JA -> listOf("課題名", "分類", "優先度", "期限")
                            AppLanguage.ZH -> listOf("任务", "分类", "优先级", "截止")
                            AppLanguage.FR -> listOf("Titre", "Catégorie", "Priorité", "Échéance")
                            AppLanguage.ES -> listOf("Título", "Categoría", "Prioridad", "Fecha")
                            AppLanguage.DE -> listOf("Titel", "Kategorie", "Priorität", "Fällig")
                            AppLanguage.TR -> listOf("Başlık", "Kategori", "Öncelik", "Tarih")
                            AppLanguage.EN -> listOf("Title", "Category", "Priority", "Due")
                        },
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
                    title = "${snapshot.strings.budgetSplitterTitle} (${snapshot.strings.incomeLabel}: ${String.format(Locale.US, "%.0f %s", totalIncome, cur)})",
                    headers = listOf("Allocation Rule", "Share %", "Allocated ($cur)"),
                    rows = snapshot.budgetRules.map { rule ->
                        val allocated = totalIncome * (rule.percentage / 100.0)
                        listOf(rule.name, String.format(Locale.US, "%.1f%%", rule.percentage), String.format(Locale.US, "%.2f %s", allocated, rule.currency.ifBlank { cur }))
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.cashflowLedgerTitle,
                    headers = listOf("Date", "Type", "Party / Item", "Category", "Amount"),
                    rows = periodCashflow.map {
                        listOf(it.date, it.type, it.partyOrItem, it.category, String.format(Locale.US, "%.2f %s", it.amount, it.currency.ifBlank { cur }))
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = "${snapshot.strings.trackerJapanTitle} (Japan ${String.format(Locale.US, "%.0f", japanInJapanYen)} | Egypt ${String.format(Locale.US, "%.0f", japanInEgyptYen)})",
                    headers = listOf("Day", "Store", "Item", "Qty", "Unit", "Total", "Scope"),
                    rows = snapshot.japanExpenses.map {
                        listOf(
                            it.dayLabel.ifBlank { "-" },
                            it.storeName.ifBlank { "-" },
                            it.productName,
                            it.quantity.toString(),
                            String.format(Locale.US, "%.0f %s", it.unitPriceYen, it.primaryCurrency.ifBlank { "JPY" }),
                            String.format(Locale.US, "%.0f %s", it.totalEgp, it.secondaryCurrency.ifBlank { cur }),
                            it.locationScope
                        )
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
                    headers = listOf("Day", "Time", "Student / Block", "Subject", "Fee / Status"),
                    rows = snapshot.tutoringSessions.map { s ->
                        val dayName = snapshot.strings.dayNamesShort.getOrElse(s.dayOfWeek) { "D${s.dayOfWeek}" }
                        val feeOrStatus = if (s.isFreeBlock) "FREE" else if (s.feeAmount > 0) "${s.status} (${String.format(Locale.US, "%.0f", s.feeAmount)} ${s.currency.ifBlank { cur }})" else s.status
                        listOf(dayName, "${s.startTime}-${s.endTime}", s.studentName, s.subject, feeOrStatus)
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.trackerRevisionTitle,
                    headers = listOf("Day / Date", "Subject", "Topic", "Minutes", "Done"),
                    rows = periodRevision.map { r ->
                        val whenLabel = listOf(r.dayLabel, r.date).filter { it.isNotBlank() }.joinToString(" ")
                        listOf(whenLabel.ifBlank { "-" }, r.subject, r.topic, "${r.durationMinutes}m", if (r.isCompleted) "Yes" else "No")
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = "${snapshot.strings.trackerHabitTitle} (Streak: ${snapshot.currentStreak}d / Best: ${snapshot.bestStreak}d)",
                    headers = listOf("Date", "Time", "Status", "Type", "Note"),
                    rows = periodHabit.take(30).map { h ->
                        val statusText = if (snapshot.habitDiscreteMode) {
                            if (h.status == "CLEAN") "Target Met" else "Reset"
                        } else h.status
                        val typeText = if (snapshot.habitDiscreteMode) {
                            if (h.habitType.isBlank()) "-" else "Private"
                        } else h.habitType.ifBlank { "-" }
                        listOf(h.date, h.timeStr.ifBlank { "-" }, statusText, typeText, h.reflectionNote.ifBlank { "-" })
                    }
                )
            )

            sections.add(
                PdfSection.TableSection(
                    title = snapshot.strings.trackerMediaTitle,
                    headers = listOf("Title", "Type", "Status", "Progress", "Dates", "Rating"),
                    rows = snapshot.mediaItems.map { m ->
                        val dateSpan = listOf(m.startDate, m.finishDate).filter { it.isNotBlank() }.joinToString(" -> ").ifBlank { "-" }
                        listOf(m.title, m.mediaType, m.status, "${m.completedEpisodes}/${m.totalEpisodes}", dateSpan, if (m.rating > 0) "${m.rating}/10" else "-")
                    }
                )
            )

            snapshot.customTrackerTables.forEach { table ->
                val cols = SeedDataProvider.parseColumnsJson(table.columnsJson)
                val rows = customRowsByTable[table.id].orEmpty()
                if (cols.isNotEmpty()) {
                    sections.add(
                        PdfSection.TableSection(
                            title = table.title,
                            headers = cols.map { it.label }.take(6),
                            rows = rows.map { row ->
                                val map = SeedDataProvider.parseCellsJson(row.cellsJson)
                                cols.take(6).map { c -> map[c.key].orEmpty().ifBlank { "-" } }
                            }
                        )
                    )
                }
            }
        }
        val summaryPreview = "${snapshot.strings.incomeLabel}: ${String.format(Locale.US, "%.0f %s", totalIncome, cur)} | ${snapshot.strings.expenseLabel}: ${String.format(Locale.US, "%.0f %s", totalExpense, cur)} | ${snapshot.strings.todaysTasks}: $completedTodos/${periodTodos.size} | ${snapshot.strings.habitStreak}: ${snapshot.currentStreak}"
        return ReportPlan(
            reportCode = reportCode,
            periodLabel = periodLabel,
            modeLabel = modeLabel,
            coveredRange = coveredRange,
            issueTs = issueTs,
            nowMillis = nowMillis,
            displayUser = displayUser,
            summaryPreview = summaryPreview,
            sections = sections
        )
    }

    suspend fun generate(snapshot: ReportInputSnapshot): GeneratedReport = withContext(Dispatchers.IO) {
        val plan = buildReportPlan(snapshot)

        // Render pages to PdfDocument
        val pdfDocument = PdfDocument()
        renderPages(
            pdfDocument = pdfDocument,
            snapshot = snapshot,
            reportCode = plan.reportCode,
            periodLabel = plan.periodLabel,
            modeLabel = plan.modeLabel,
            coveredRange = plan.coveredRange,
            issueTs = plan.issueTs,
            sections = plan.sections
        )

        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "${plan.reportCode}.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        GeneratedReport(
            reportCode = plan.reportCode,
            title = "${plan.periodLabel} — ${plan.modeLabel}",
            periodType = snapshot.period.name,
            reportMode = snapshot.mode.name,
            coveredDateRange = plan.coveredRange,
            generatedAtMillis = plan.nowMillis,
            userName = plan.displayUser,
            filePath = file.absolutePath,
            summaryPreview = plan.summaryPreview
        )
    }

    internal sealed class PdfSection {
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
                        val bulletText = "• $line"
                        val layout = StaticLayout.Builder.obtain(bulletText, 0, bulletText.length, bodyPaint, (CONTENT_WIDTH - 16).toInt())
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .build()
                        blocks.add(DrawableBlock.BulletLine(bulletText, layout.height + 6f))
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
                appTitle = snapshot.strings.appTitle,
                userName = snapshot.userName.ifBlank { snapshot.strings.appTitle },
                reportCode = reportCode,
                periodLabel = periodLabel,
                modeLabel = modeLabel,
                coveredRange = coveredRange,
                issueTs = issueTs,
                language = snapshot.language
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
                            drawSingleLineClipped(canvas, h, MARGIN + c * colW + 5f, y + 6f, colW - 10f, whiteText, snapshot.language == AppLanguage.AR)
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
                            drawSingleLineClipped(canvas, cell, MARGIN + c * colW + 5f, y + 6f, colW - 10f, cellPaint, snapshot.language == AppLanguage.AR)
                        }
                    }
                    is DrawableBlock.Spacer -> Unit
                }
                y += block.height
            }

            drawPageFooter(canvas, index + 1, totalPages, reportCode, snapshot.language)
            pdfDocument.finishPage(page)
        }
    }

    private fun drawPageHeader(
        canvas: Canvas,
        appTitle: String,
        userName: String,
        reportCode: String,
        periodLabel: String,
        modeLabel: String,
        coveredRange: String,
        issueTs: String,
        language: AppLanguage
    ) {
        val isRtl = language == AppLanguage.AR
        val bannerRect = RectF(MARGIN, MARGIN, MARGIN + CONTENT_WIDTH, MARGIN + HEADER_HEIGHT)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
        canvas.drawRoundRect(bannerRect, 8f, 8f, bgPaint)

        val accentPaint = Paint().apply { color = Color.parseColor("#D97706") }
        val accentLeft = if (isRtl) MARGIN + CONTENT_WIDTH - 5f else MARGIN
        canvas.drawRect(accentLeft, MARGIN + 10f, accentLeft + 5f, MARGIN + HEADER_HEIGHT - 10f, accentPaint)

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

        val userRow = when (language) {
            AppLanguage.AR -> "المستخدم: $userName   |   رقم التقرير: $reportCode"
            AppLanguage.JA -> "作成者: $userName   |   管理番号: $reportCode"
            AppLanguage.FR -> "Utilisateur : $userName   |   ID : $reportCode"
            AppLanguage.ES -> "Usuario: $userName   |   ID: $reportCode"
            AppLanguage.DE -> "Nutzer: $userName   |   Berichts-ID: $reportCode"
            AppLanguage.TR -> "Kullanıcı: $userName   |   Rapor ID: $reportCode"
            AppLanguage.ZH -> "用户：$userName   |   编号：$reportCode"
            AppLanguage.EN -> "User: $userName   |   Report ID: $reportCode"
        }
        val issuedRow = when (language) {
            AppLanguage.AR -> "تاريخ الإصدار: $issueTs   |   الفترة: $coveredRange"
            AppLanguage.JA -> "発行日時: $issueTs   |   対象期間: $coveredRange"
            AppLanguage.FR -> "Émis le : $issueTs   |   Période : $coveredRange"
            AppLanguage.ES -> "Emitido: $issueTs   |   Período: $coveredRange"
            AppLanguage.DE -> "Erstellt: $issueTs   |   Zeitraum: $coveredRange"
            AppLanguage.TR -> "Tarih: $issueTs   |   Dönem: $coveredRange"
            AppLanguage.ZH -> "生成时间：$issueTs   |   范围：$coveredRange"
            AppLanguage.EN -> "Issued: $issueTs   |   Period Covered: $coveredRange"
        }

        drawRtlAwareText(canvas, "$appTitle — $periodLabel ($modeLabel)", MARGIN + 16f, MARGIN + 12f, CONTENT_WIDTH - 32f, titlePaint, isRtl)
        drawRtlAwareText(canvas, userRow, MARGIN + 16f, MARGIN + 36f, CONTENT_WIDTH - 32f, badgePaint, isRtl)
        drawRtlAwareText(canvas, issuedRow, MARGIN + 16f, MARGIN + 56f, CONTENT_WIDTH - 32f, metaPaint, isRtl)
    }

    private fun drawPageFooter(canvas: Canvas, pageNum: Int, totalPages: Int, reportCode: String, language: AppLanguage) {
        val y = PAGE_HEIGHT - MARGIN - 12f
        val linePaint = Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 0.8f }
        canvas.drawLine(MARGIN, y - 6f, MARGIN + CONTENT_WIDTH, y - 6f, linePaint)

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }
        val leftLabel = when (language) {
            AppLanguage.AR -> "تقرير دفتر الحياة الشخصي • $reportCode"
            AppLanguage.JA -> "生活台帳 個人レポート • $reportCode"
            AppLanguage.ZH -> "生活账本个人报告 • $reportCode"
            else -> "LifeLedger • $reportCode"
        }
        val pageLabel = when (language) {
            AppLanguage.AR -> "صفحة $pageNum من $totalPages"
            AppLanguage.JA -> "$pageNum / $totalPages ページ"
            AppLanguage.ZH -> "第 $pageNum / $totalPages 页"
            else -> "$pageNum / $totalPages"
        }
        canvas.drawText(leftLabel, MARGIN, y + 6f, footerPaint)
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
        paint: TextPaint,
        isRtl: Boolean = false
    ) {
        val hasRtl = isRtl || text.any { ch -> Character.getDirectionality(ch) in listOf(Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC) }
        val align = if (hasRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(10))
            .setAlignment(align)
            .setMaxLines(1)
            .setEllipsize(android.text.TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }
}
