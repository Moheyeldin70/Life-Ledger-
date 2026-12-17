package com.example.data.local

import com.example.data.model.BudgetRule
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.data.model.JapanExpense
import com.example.data.model.RevisionBlock
import com.example.data.model.TutoringSession
import com.example.data.prefs.AppLanguage
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CustomColumnSpec(
    val key: String,
    val label: String,
    val type: String = "TEXT" // TEXT, NUMBER, DATE, CHECK, SELECT
)

data class TrackerTemplateSpec(
    val key: String,
    val titleEn: String,
    val titleAr: String,
    val titleJa: String,
    val descEn: String,
    val descAr: String,
    val descJa: String,
    val defaultViewMode: String,
    val accentColorHex: Long,
    val columns: List<CustomColumnSpec>,
    val sampleRows: List<Map<String, String>> = emptyList()
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> titleAr
        AppLanguage.JA -> titleJa
        AppLanguage.EN -> titleEn
    }

    fun localizedDesc(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> descAr
        AppLanguage.JA -> descJa
        AppLanguage.EN -> descEn
    }
}

/**
 * Provides optional empty-state starter templates ONLY when explicitly requested by the user.
 * No sample or pre-filled data is ever inserted automatically on app launch.
 */
object SeedDataProvider {

    fun encodeColumnsJson(columns: List<CustomColumnSpec>): String {
        val arr = JSONArray()
        columns.forEach { col ->
            arr.put(JSONObject().apply {
                put("key", col.key)
                put("label", col.label)
                put("type", col.type)
            })
        }
        return arr.toString()
    }

    fun parseColumnsJson(json: String): List<CustomColumnSpec> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = o.optString("key").ifBlank { "col_$i" }
                    val label = o.optString("label").ifBlank { key }
                    val type = o.optString("type", "TEXT")
                    add(CustomColumnSpec(key, label, type))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeCellsJson(cells: Map<String, String>): String {
        val obj = JSONObject()
        cells.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    fun parseCellsJson(json: String): Map<String, String> {
        return runCatching {
            val obj = JSONObject(json)
            val map = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun createStarterBudgetSplitRules(currency: String = "EGP"): List<BudgetRule> = listOf(
        BudgetRule(UUID.randomUUID().toString(), "Personal Expense", "المصروف الشخصي", "個人支出", 30.0, "Personal", 0xFF0284C7, currency, 0),
        BudgetRule(UUID.randomUUID().toString(), "Savings", "الادخار", "貯蓄", 30.0, "Savings", 0xFF059669, currency, 1),
        BudgetRule(UUID.randomUUID().toString(), "Commitments & Debts", "الالتزامات والديون", "固定費・返済", 30.0, "Commitments", 0xFFD97706, currency, 2),
        BudgetRule(UUID.randomUUID().toString(), "Sadaqah / Charity", "الصدقة", "寄付・慈善", 10.0, "Charity", 0xFF7C3AED, currency, 3)
    )

    fun createJapanPackingTemplateRows(
        primaryCurrency: String = "JPY",
        secondaryCurrency: String = "EGP",
        rate: Double = 0.33
    ): List<JapanExpense> = listOf(
        "Heattech (T-shirt)",
        "Heattech (Trousers)",
        "Heattech (Socks)",
        "Pufftech Jacket",
        "Heattech Ultra Stretch Jeans",
        "Umbrella",
        "Face Mask",
        "Folding Fan"
    ).map { item ->
        JapanExpense(
            dayLabel = "",
            storeName = "",
            productName = item,
            quantity = 1,
            unitPriceYen = 0.0,
            exchangeRateEgpPerYen = rate,
            locationScope = "JAPAN",
            category = "Apparel",
            primaryCurrency = primaryCurrency,
            secondaryCurrency = secondaryCurrency
        )
    }

    fun createWeeklyTutoringTemplate(currency: String = "EGP"): List<TutoringSession> =
        (0..6).map { dayIdx ->
            TutoringSession(
                dayOfWeek = dayIdx,
                startTime = "06:00",
                endTime = "10:00",
                studentName = "",
                subject = "",
                isFreeBlock = true,
                status = "UPCOMING",
                feeAmount = 0.0,
                currency = currency
            )
        }

    fun createRevisionCramTemplate(todayIso: String): List<RevisionBlock> = listOf(
        RevisionBlock(date = todayIso, dayLabel = "Day 1", subject = "Mathematics", topic = "", durationMinutes = 90),
        RevisionBlock(date = todayIso, dayLabel = "Day 2", subject = "Physics", topic = "", durationMinutes = 90),
        RevisionBlock(date = todayIso, dayLabel = "Day 3", subject = "Chemistry", topic = "", durationMinutes = 90),
        RevisionBlock(date = todayIso, dayLabel = "Day 4", subject = "English", topic = "", durationMinutes = 60)
    )

    fun getCustomTrackerTemplates(lang: AppLanguage): List<TrackerTemplateSpec> = listOf(
        TrackerTemplateSpec(
            key = "BLANK",
            titleEn = "Blank Custom Table",
            titleAr = "جدول مخصص فارغ",
            titleJa = "空のカスタム表",
            descEn = "Start with flexible Item, Date, Value, and Status columns you can rename or expand.",
            descAr = "ابدأ بأعمدة مرنة (العنصر، التاريخ، القيمة، الحالة) قابلة للتعديل والإضافة.",
            descJa = "項目・日付・数値・状態から自由に列を追加・編集できる表です。",
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF164E63,
            columns = listOf(
                CustomColumnSpec("item", if (lang == AppLanguage.AR) "العنصر" else if (lang == AppLanguage.JA) "項目" else "Item", "TEXT"),
                CustomColumnSpec("date", if (lang == AppLanguage.AR) "التاريخ" else if (lang == AppLanguage.JA) "日付" else "Date", "DATE"),
                CustomColumnSpec("value", if (lang == AppLanguage.AR) "القيمة" else if (lang == AppLanguage.JA) "数値" else "Value", "NUMBER"),
                CustomColumnSpec("notes", if (lang == AppLanguage.AR) "ملاحظات" else if (lang == AppLanguage.JA) "メモ" else "Notes", "TEXT")
            )
        ),
        TrackerTemplateSpec(
            key = "JAPAN_EXPENSES",
            titleEn = "Trip & Dual-Currency Sheet",
            titleAr = "جدول مصاريف السفر (مصاريف اليابان)",
            titleJa = "旅行・外貨支出表",
            descEn = "Day, Store, Product, Quantity, Price & Scope inspired by the travel sheet.",
            descAr = "اليوم، المتجر، المنتج، الكمية، السعر والنطاق مستوحى من جدول مصاريف اليابان.",
            descJa = "日・店舗・商品・数量・価格・地域を管理する旅行シート。",
            defaultViewMode = "TABLE",
            accentColorHex = 0xFFD97706,
            columns = listOf(
                CustomColumnSpec("day", if (lang == AppLanguage.AR) "اليوم" else "Day", "TEXT"),
                CustomColumnSpec("store", if (lang == AppLanguage.AR) "المتجر" else "Store", "TEXT"),
                CustomColumnSpec("product", if (lang == AppLanguage.AR) "المنتج" else "Product", "TEXT"),
                CustomColumnSpec("qty", if (lang == AppLanguage.AR) "الكمية" else "Qty", "NUMBER"),
                CustomColumnSpec("price", if (lang == AppLanguage.AR) "السعر" else "Unit Price", "NUMBER"),
                CustomColumnSpec("scope", if (lang == AppLanguage.AR) "المكان" else "Scope", "TEXT")
            ),
            sampleRows = listOf(
                mapOf("day" to "", "store" to "", "product" to "Heattech (T-shirt)", "qty" to "1", "price" to "0", "scope" to "Japan"),
                mapOf("day" to "", "store" to "", "product" to "Pufftech Jacket", "qty" to "1", "price" to "0", "scope" to "Japan"),
                mapOf("day" to "", "store" to "", "product" to "Umbrella", "qty" to "1", "price" to "0", "scope" to "Japan")
            )
        ),
        TrackerTemplateSpec(
            key = "FITNESS_SHEET",
            titleEn = "Body Composition Log",
            titleAr = "جدول قياسات الجسم (Fitness)",
            titleJa = "体組成ログ",
            descEn = "Date, Height, Weight, Body Fat %, Water %, Muscle %, Visceral Fat, and BMR.",
            descAr = "التاريخ، الطول، الوزن، نسبة الدهون، المياه، العضلات، ومعدل الحرق.",
            descJa = "日付・身長・体重・体脂肪率・水分率・筋肉率・基礎代謝を記録。",
            defaultViewMode = "CHART",
            accentColorHex = 0xFF0D9488,
            columns = listOf(
                CustomColumnSpec("date", if (lang == AppLanguage.AR) "التاريخ" else "Date", "DATE"),
                CustomColumnSpec("weight", if (lang == AppLanguage.AR) "الوزن (كجم)" else "Weight (kg)", "NUMBER"),
                CustomColumnSpec("fat", if (lang == AppLanguage.AR) "الدهون (%)" else "Fat (%)", "NUMBER"),
                CustomColumnSpec("water", if (lang == AppLanguage.AR) "المياه (%)" else "Water (%)", "NUMBER"),
                CustomColumnSpec("muscle", if (lang == AppLanguage.AR) "العضلات (%)" else "Muscle (%)", "NUMBER"),
                CustomColumnSpec("bmr", if (lang == AppLanguage.AR) "الحرق (KCAL)" else "BMR", "NUMBER")
            )
        ),
        TrackerTemplateSpec(
            key = "BUDGET_SPLITTER",
            titleEn = "Monthly Budget Splitter",
            titleAr = "جدول مقسمة المصاريف الشهرية",
            titleJa = "月別予算分配表",
            descEn = "Year, Month, Income, and custom category allocations.",
            descAr = "السنة، الشهر، الدخل، وتقسيم الفئات بنسب مخصصة.",
            descJa = "年・月・収入と各カテゴリの配分額を管理します。",
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF0284C7,
            columns = listOf(
                CustomColumnSpec("year", if (lang == AppLanguage.AR) "السنة" else "Year", "TEXT"),
                CustomColumnSpec("month", if (lang == AppLanguage.AR) "الشهر" else "Month", "TEXT"),
                CustomColumnSpec("income", if (lang == AppLanguage.AR) "الدخل" else "Income", "NUMBER"),
                CustomColumnSpec("personal", if (lang == AppLanguage.AR) "المصروف الشخصي" else "Personal", "NUMBER"),
                CustomColumnSpec("savings", if (lang == AppLanguage.AR) "الادخار" else "Savings", "NUMBER"),
                CustomColumnSpec("charity", if (lang == AppLanguage.AR) "الصدقة" else "Charity", "NUMBER")
            )
        ),
        TrackerTemplateSpec(
            key = "WEEKLY_SCHEDULE",
            titleEn = "Classes & Free-Time Schedule",
            titleAr = "جدول الحصص ووقت الفراغ",
            titleJa = "授業・空き時間表",
            descEn = "Day, Time, Student/Session, and Free-Time slots.",
            descAr = "اليوم، الوقت، الطالب أو الحصة، وأوقات الفراغ الأسبوعية.",
            descJa = "曜日・時間・生徒・空き時間を一覧で管理します。",
            defaultViewMode = "SCHEDULE",
            accentColorHex = 0xFF7C3AED,
            columns = listOf(
                CustomColumnSpec("day", if (lang == AppLanguage.AR) "اليوم" else "Day", "TEXT"),
                CustomColumnSpec("time", if (lang == AppLanguage.AR) "الوقت" else "Time", "TEXT"),
                CustomColumnSpec("student", if (lang == AppLanguage.AR) "الطالب / النشاط" else "Student / Activity", "TEXT"),
                CustomColumnSpec("free", if (lang == AppLanguage.AR) "وقت الفراغ" else "Free Slot", "TEXT")
            )
        ),
        TrackerTemplateSpec(
            key = "REVISION_CRAM",
            titleEn = "Exam Revision Table",
            titleAr = "جدول المراجعة المكثفة (زنقة الكلاب)",
            titleJa = "集中復習計画表",
            descEn = "Day, Date, Subject, and multi-block revision targets.",
            descAr = "اليوم، التاريخ، المادة، ومهام المراجعة المتعددة.",
            descJa = "曜日・日付・科目・復習トピックを管理します。",
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF059669,
            columns = listOf(
                CustomColumnSpec("day", if (lang == AppLanguage.AR) "اليوم" else "Day", "TEXT"),
                CustomColumnSpec("date", if (lang == AppLanguage.AR) "التاريخ" else "Date", "DATE"),
                CustomColumnSpec("subject", if (lang == AppLanguage.AR) "المادة" else "Subject", "TEXT"),
                CustomColumnSpec("topic", if (lang == AppLanguage.AR) "المراجعة" else "Topic", "TEXT"),
                CustomColumnSpec("hours", if (lang == AppLanguage.AR) "الساعات" else "Hours", "NUMBER")
            )
        ),
        TrackerTemplateSpec(
            key = "IMPULSE_LOG",
            titleEn = "Self-Control & Type Log",
            titleAr = "سجل التتبع والأنواع",
            titleJa = "セルフコントロール記録",
            descEn = "Date, Time, Type / Category, Website / Source, and Notes.",
            descAr = "التاريخ، الوقت، النوع، الموقع/المصدر، والملاحظات.",
            descJa = "日付・時刻・種類・サイト・メモを記録します。",
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF475569,
            columns = listOf(
                CustomColumnSpec("date", if (lang == AppLanguage.AR) "التاريخ" else "Date", "DATE"),
                CustomColumnSpec("time", if (lang == AppLanguage.AR) "الوقت" else "Time", "TEXT"),
                CustomColumnSpec("type", if (lang == AppLanguage.AR) "النوع" else "Type", "TEXT"),
                CustomColumnSpec("website", if (lang == AppLanguage.AR) "الموقع / المصدر" else "Website", "TEXT")
            )
        ),
        TrackerTemplateSpec(
            key = "CASHFLOW_LEDGER",
            titleEn = "Periodic Cashflow (In & Out)",
            titleAr = "دفتر الداخل والخارج (الثلث الأخير)",
            titleJa = "収支台帳（入出金）",
            descEn = "Month, Day, Direction (Income/Expense), Source/Item, and Amount.",
            descAr = "الشهر، اليوم، النوع (داخل/خارج)، الجهة، والمبلغ.",
            descJa = "月・日・収支区分・項目・金額を管理します。",
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF0284C7,
            columns = listOf(
                CustomColumnSpec("month", if (lang == AppLanguage.AR) "الشهر" else "Month", "TEXT"),
                CustomColumnSpec("date", if (lang == AppLanguage.AR) "اليوم" else "Day", "TEXT"),
                CustomColumnSpec("direction", if (lang == AppLanguage.AR) "الداخل/الخارج" else "In/Out", "TEXT"),
                CustomColumnSpec("party", if (lang == AppLanguage.AR) "الجهة" else "Source / Item", "TEXT"),
                CustomColumnSpec("amount", if (lang == AppLanguage.AR) "المبلغ" else "Amount", "NUMBER")
            )
        ),
        TrackerTemplateSpec(
            key = "ENTERTAINMENT_MATRIX",
            titleEn = "Entertainment & Books Matrix",
            titleAr = "جدول الترفيه والقراءة",
            titleJa = "メディア・読書一覧",
            descEn = "Category (Anime, Manga, Movies, Books, Stories), Name, Start & Finish Date.",
            descAr = "التصنيف (أنمي، مانجا، أفلام، كتب، روايات)، الاسم، وتاريخ البداية والنهاية.",
            descJa = "カテゴリ・作品名・開始日・完了日を一覧表示します。",
            defaultViewMode = "GRID",
            accentColorHex = 0xFFE11D48,
            columns = listOf(
                CustomColumnSpec("category", if (lang == AppLanguage.AR) "التصنيف" else "Category", "TEXT"),
                CustomColumnSpec("name", if (lang == AppLanguage.AR) "الاسم" else "Name", "TEXT"),
                CustomColumnSpec("start", if (lang == AppLanguage.AR) "تاريخ البداية" else "S-Date", "DATE"),
                CustomColumnSpec("finish", if (lang == AppLanguage.AR) "تاريخ النهاية" else "F-Date", "DATE"),
                CustomColumnSpec("rating", if (lang == AppLanguage.AR) "التقييم" else "Rating", "NUMBER")
            )
        )
    )

    fun instantiateTemplate(
        spec: TrackerTemplateSpec,
        lang: AppLanguage,
        sortOrder: Int
    ): Pair<CustomTrackerTable, List<CustomTrackerRow>> {
        val tableId = UUID.randomUUID().toString()
        val table = CustomTrackerTable(
            id = tableId,
            title = spec.localizedTitle(lang),
            description = spec.localizedDesc(lang),
            templateKey = spec.key,
            viewMode = spec.defaultViewMode,
            columnsJson = encodeColumnsJson(spec.columns),
            accentColorHex = spec.accentColorHex,
            sortOrder = sortOrder
        )
        val rows = spec.sampleRows.mapIndexed { idx, rowCells ->
            val numeric = rowCells.values.firstNotNullOfOrNull { it.toDoubleOrNull() } ?: 0.0
            CustomTrackerRow(
                id = UUID.randomUUID().toString(),
                tableId = tableId,
                sortOrder = idx,
                dateOrGroup = rowCells["day"] ?: rowCells["date"] ?: rowCells["month"] ?: "",
                cellsJson = encodeCellsJson(rowCells),
                numericValue = numeric,
                checked = false
            )
        }
        return table to rows
    }
}
