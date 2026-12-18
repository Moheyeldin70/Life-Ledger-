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
    val type: String = "TEXT", // TEXT, NUMBER, DATE, TIME, CHECK, DROPDOWN, MULTI_SELECT, ATTACHMENT, RELATION, FORMULA
    val optionsJson: String = "[]",
    val formula: String = "",
    val relationTableId: String = ""
)

data class AttachmentValue(
    val label: String,
    val uri: String
)

data class SavedTrackerTemplate(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val viewMode: String = "TABLE",
    val accentColorHex: Long = 0xFFF97316L,
    val columns: List<CustomColumnSpec> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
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
    val sampleRows: List<Map<String, String>> = emptyList(),
    val extraTitles: Map<AppLanguage, String> = emptyMap(),
    val extraDescs: Map<AppLanguage, String> = emptyMap()
) {
    fun localizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> titleAr
        AppLanguage.JA -> titleJa
        AppLanguage.EN -> titleEn
        else -> extraTitles[lang] ?: titleEn
    }

    fun localizedDesc(lang: AppLanguage): String = when (lang) {
        AppLanguage.AR -> descAr
        AppLanguage.JA -> descJa
        AppLanguage.EN -> descEn
        else -> extraDescs[lang] ?: descEn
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
                if (col.optionsJson != "[]" && col.optionsJson.isNotBlank()) put("optionsJson", col.optionsJson)
                if (col.formula.isNotBlank()) put("formula", col.formula)
                if (col.relationTableId.isNotBlank()) put("relationTableId", col.relationTableId)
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
                    val optionsJson = o.optString("optionsJson", "[]").ifBlank { "[]" }
                    val formula = o.optString("formula", "")
                    val relationTableId = o.optString("relationTableId", "")
                    add(CustomColumnSpec(key, label, type, optionsJson, formula, relationTableId))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun parseStringListJson(json: String): List<String> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotBlank() && !contains(v)) add(v)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeStringListJson(items: List<String>): String {
        val arr = JSONArray()
        items.map { it.trim() }.filter { it.isNotBlank() }.distinct().forEach { arr.put(it) }
        return arr.toString()
    }

    fun encodeAttachmentValue(value: AttachmentValue): String {
        return JSONObject().apply {
            put("label", value.label)
            put("uri", value.uri)
        }.toString()
    }

    fun parseAttachmentValue(raw: String): AttachmentValue? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("{")) {
            return runCatching {
                val obj = JSONObject(trimmed)
                val uri = obj.optString("uri", "")
                val label = obj.optString("label", uri.substringAfterLast('/'))
                if (uri.isBlank()) null else AttachmentValue(label.ifBlank { "Attachment" }, uri)
            }.getOrNull()
        }
        return AttachmentValue(trimmed.substringAfterLast('/').ifBlank { "Attachment" }, trimmed)
    }

    fun parseSavedTemplates(json: String): List<SavedTrackerTemplate> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val title = o.optString("title").ifBlank { continue }
                    add(
                        SavedTrackerTemplate(
                            id = id,
                            title = title,
                            description = o.optString("description", ""),
                            viewMode = o.optString("viewMode", "TABLE"),
                            accentColorHex = o.optLong("accentColorHex", 0xFFF97316L),
                            columns = parseColumnsJson(o.optString("columnsJson", "[]")),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSavedTemplates(templates: List<SavedTrackerTemplate>): String {
        val arr = JSONArray()
        templates.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("description", t.description)
                put("viewMode", t.viewMode)
                put("accentColorHex", t.accentColorHex)
                put("columnsJson", encodeColumnsJson(t.columns))
                put("createdAt", t.createdAt)
            })
        }
        return arr.toString()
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

    private fun colLabel(
        lang: AppLanguage,
        en: String,
        ar: String,
        ja: String,
        fr: String = en,
        es: String = en,
        de: String = en,
        tr: String = en,
        zh: String = ja
    ): String = when (lang) {
        AppLanguage.AR -> ar
        AppLanguage.JA -> ja
        AppLanguage.FR -> fr
        AppLanguage.ES -> es
        AppLanguage.DE -> de
        AppLanguage.TR -> tr
        AppLanguage.ZH -> zh
        AppLanguage.EN -> en
    }

    fun getCustomTrackerTemplates(lang: AppLanguage): List<TrackerTemplateSpec> = listOf(
        TrackerTemplateSpec(
            key = "BLANK",
            titleEn = "Blank Custom Table",
            titleAr = "جدول مخصص فارغ",
            titleJa = "空のカスタム表",
            descEn = "Start with flexible Item, Date, Value, and Status columns you can rename or expand.",
            descAr = "ابدأ بأعمدة مرنة (العنصر، التاريخ، القيمة، الحالة) قابلة للتعديل والإضافة.",
            descJa = "項目・日付・数値・状態から自由に列を追加・編集できる表です。",
            extraTitles = mapOf(
                AppLanguage.FR to "Tableau personnalisé vierge",
                AppLanguage.ES to "Tabla personalizada en blanco",
                AppLanguage.DE to "Leere benutzerdefinierte Tabelle",
                AppLanguage.TR to "Boş Özel Tablo",
                AppLanguage.ZH to "空白自定义表格"
            ),
            extraDescs = mapOf(
                AppLanguage.FR to "Colonnes flexibles (Élément, Date, Valeur, Notes) modifiables à volonté.",
                AppLanguage.ES to "Columnas flexibles (Elemento, Fecha, Valor, Notas) editables.",
                AppLanguage.DE to "Flexible Spalten (Posten, Datum, Wert, Notizen) frei anpassbar.",
                AppLanguage.TR to "İstediğiniz gibi adlandırabileceğiniz esnek sütunlarla başlayın.",
                AppLanguage.ZH to "包含项目、日期、数值与备注等可自由增改的灵活列。"
            ),
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF164E63,
            columns = listOf(
                CustomColumnSpec("item", colLabel(lang, "Item", "العنصر", "項目", "Élément", "Elemento", "Posten", "Öğe", "项目"), "TEXT"),
                CustomColumnSpec("date", colLabel(lang, "Date", "التاريخ", "日付", "Date", "Fecha", "Datum", "Tarih", "日期"), "DATE"),
                CustomColumnSpec("value", colLabel(lang, "Value", "القيمة", "数値", "Valeur", "Valor", "Wert", "Değer", "数值"), "NUMBER"),
                CustomColumnSpec("notes", colLabel(lang, "Notes", "ملاحظات", "メモ", "Notes", "Notas", "Notizen", "Notlar", "备注"), "TEXT")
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
            extraTitles = mapOf(
                AppLanguage.FR to "Feuille de dépenses de voyage",
                AppLanguage.ES to "Hoja de gastos de viaje",
                AppLanguage.DE to "Reise- & Währungsausgaben",
                AppLanguage.TR to "Seyahat ve Çift Kur Tablosu",
                AppLanguage.ZH to "旅行双币消费表"
            ),
            defaultViewMode = "TABLE",
            accentColorHex = 0xFFD97706,
            columns = listOf(
                CustomColumnSpec("day", colLabel(lang, "Day", "اليوم", "日", "Jour", "Día", "Tag", "Gün", "天数"), "TEXT"),
                CustomColumnSpec("store", colLabel(lang, "Store", "المتجر", "店舗", "Magasin", "Tienda", "Geschäft", "Mağaza", "商店"), "TEXT"),
                CustomColumnSpec("product", colLabel(lang, "Product", "المنتج", "商品", "Produit", "Producto", "Produkt", "Ürün", "商品"), "TEXT"),
                CustomColumnSpec("qty", colLabel(lang, "Qty", "الكمية", "数量", "Qté", "Cant.", "Menge", "Adet", "数量"), "NUMBER"),
                CustomColumnSpec("price", colLabel(lang, "Unit Price", "السعر", "単価", "Prix", "Precio", "Preis", "Fiyat", "单价"), "NUMBER"),
                CustomColumnSpec("scope", colLabel(lang, "Scope", "المكان", "地域", "Lieu", "Lugar", "Ort", "Konum", "地区"), "TEXT")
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
            extraTitles = mapOf(
                AppLanguage.FR to "Journal de composition corporelle",
                AppLanguage.ES to "Registro corporal",
                AppLanguage.DE to "Körperanalyse-Protokoll",
                AppLanguage.TR to "Vücut Analizi Günlüğü",
                AppLanguage.ZH to "体成分记录表"
            ),
            defaultViewMode = "CHART",
            accentColorHex = 0xFF0D9488,
            columns = listOf(
                CustomColumnSpec("date", colLabel(lang, "Date", "التاريخ", "日付", "Date", "Fecha", "Datum", "Tarih", "日期"), "DATE"),
                CustomColumnSpec("weight", colLabel(lang, "Weight (kg)", "الوزن (كجم)", "体重", "Poids", "Peso", "Gewicht", "Kilo", "体重"), "NUMBER"),
                CustomColumnSpec("fat", colLabel(lang, "Fat (%)", "الدهون (%)", "体脂肪率", "Grasse %", "Grasa %", "Fett %", "Yağ %", "体脂率"), "NUMBER"),
                CustomColumnSpec("water", colLabel(lang, "Water (%)", "المياه (%)", "水分率", "Eau %", "Agua %", "Wasser %", "Su %", "水分率"), "NUMBER"),
                CustomColumnSpec("muscle", colLabel(lang, "Muscle (%)", "العضلات (%)", "筋肉率", "Muscle %", "Músculo %", "Muskel %", "Kas %", "肌肉率"), "NUMBER"),
                CustomColumnSpec("bmr", colLabel(lang, "BMR", "الحرق", "基礎代謝", "MB", "TMB", "BMR", "BMH", "基础代谢"), "NUMBER")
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
            extraTitles = mapOf(
                AppLanguage.FR to "Répartiteur budgétaire mensuel",
                AppLanguage.ES to "Divisor mensual de presupuesto",
                AppLanguage.DE to "Monatlicher Budget-Planer",
                AppLanguage.TR to "Aylık Bütçe Dağıtıcısı",
                AppLanguage.ZH to "月度预算分配表"
            ),
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF0284C7,
            columns = listOf(
                CustomColumnSpec("year", colLabel(lang, "Year", "السنة", "年", "Année", "Año", "Jahr", "Yıl", "年份"), "TEXT"),
                CustomColumnSpec("month", colLabel(lang, "Month", "الشهر", "月", "Mois", "Mes", "Monat", "Ay", "月份"), "TEXT"),
                CustomColumnSpec("income", colLabel(lang, "Income", "الدخل", "収入", "Revenus", "Ingresos", "Einnahmen", "Gelir", "收入"), "NUMBER"),
                CustomColumnSpec("personal", colLabel(lang, "Personal", "المصروف الشخصي", "個人", "Personnel", "Personal", "Persönlich", "Kişisel", "个人支出"), "NUMBER"),
                CustomColumnSpec("savings", colLabel(lang, "Savings", "الادخار", "貯蓄", "Épargne", "Ahorro", "Sparen", "Birikim", "储蓄"), "NUMBER"),
                CustomColumnSpec("charity", colLabel(lang, "Charity", "الصدقة", "寄付", "Don", "Caridad", "Spende", "Bağış", "公益"), "NUMBER")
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
            extraTitles = mapOf(
                AppLanguage.FR to "Emploi du temps & créneaux",
                AppLanguage.ES to "Horario de clases y huecos",
                AppLanguage.DE to "Stunden- & Freizeitplan",
                AppLanguage.TR to "Ders ve Boş Zaman Programı",
                AppLanguage.ZH to "课程与空闲时段表"
            ),
            defaultViewMode = "SCHEDULE",
            accentColorHex = 0xFF7C3AED,
            columns = listOf(
                CustomColumnSpec("day", colLabel(lang, "Day", "اليوم", "曜日", "Jour", "Día", "Tag", "Gün", "星期"), "TEXT"),
                CustomColumnSpec("time", colLabel(lang, "Time", "الوقت", "時間", "Heure", "Hora", "Zeit", "Saat", "时间"), "TEXT"),
                CustomColumnSpec("student", colLabel(lang, "Student / Activity", "الطالب / النشاط", "生徒・活動", "Élève / Activité", "Alumno / Actividad", "Schüler", "Öğrenci", "学生/活动"), "TEXT"),
                CustomColumnSpec("free", colLabel(lang, "Free Slot", "وقت الفراغ", "空き枠", "Créneau libre", "Hueco libre", "Freizeit", "Boş Saat", "空闲"), "TEXT")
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
            extraTitles = mapOf(
                AppLanguage.FR to "Tableau de révision d'examen",
                AppLanguage.ES to "Tabla de repaso intensivo",
                AppLanguage.DE to "Prüfungsvorbereitungsplan",
                AppLanguage.TR to "Sınav Tekrar Tablosu",
                AppLanguage.ZH to "冲刺复习计划表"
            ),
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF059669,
            columns = listOf(
                CustomColumnSpec("day", colLabel(lang, "Day", "اليوم", "曜日", "Jour", "Día", "Tag", "Gün", "星期"), "TEXT"),
                CustomColumnSpec("date", colLabel(lang, "Date", "التاريخ", "日付", "Date", "Fecha", "Datum", "Tarih", "日期"), "DATE"),
                CustomColumnSpec("subject", colLabel(lang, "Subject", "المادة", "科目", "Matière", "Materia", "Fach", "Ders", "科目"), "TEXT"),
                CustomColumnSpec("topic", colLabel(lang, "Topic", "المراجعة", "内容", "Sujet", "Tema", "Thema", "Konu", "主题"), "TEXT"),
                CustomColumnSpec("hours", colLabel(lang, "Hours", "الساعات", "時間", "Heures", "Horas", "Stunden", "Saat", "小时"), "NUMBER")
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
            extraTitles = mapOf(
                AppLanguage.FR to "Journal de maîtrise et catégories",
                AppLanguage.ES to "Registro de autocontrol y tipos",
                AppLanguage.DE to "Selbstkontrolle- & Typ-Protokoll",
                AppLanguage.TR to "Öz Denetim ve Tür Günlüğü",
                AppLanguage.ZH to "自律与分类日志"
            ),
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF475569,
            columns = listOf(
                CustomColumnSpec("date", colLabel(lang, "Date", "التاريخ", "日付", "Date", "Fecha", "Datum", "Tarih", "日期"), "DATE"),
                CustomColumnSpec("time", colLabel(lang, "Time", "الوقت", "時刻", "Heure", "Hora", "Zeit", "Saat", "时间"), "TEXT"),
                CustomColumnSpec("type", colLabel(lang, "Type", "النوع", "種類", "Type", "Tipo", "Typ", "Tür", "类型"), "TEXT"),
                CustomColumnSpec("website", colLabel(lang, "Website", "الموقع / المصدر", "サイト", "Site / Source", "Sitio", "Quelle", "Kaynak", "来源"), "TEXT")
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
            extraTitles = mapOf(
                AppLanguage.FR to "Journal des flux (Entrées/Sorties)",
                AppLanguage.ES to "Flujo periódico (Entradas/Salidas)",
                AppLanguage.DE to "Kassenbuch (Ein- & Ausgaben)",
                AppLanguage.TR to "Dönemsel Nakit Akışı",
                AppLanguage.ZH to "周期收支流水账"
            ),
            defaultViewMode = "TABLE",
            accentColorHex = 0xFF0284C7,
            columns = listOf(
                CustomColumnSpec("month", colLabel(lang, "Month", "الشهر", "月", "Mois", "Mes", "Monat", "Ay", "月份"), "TEXT"),
                CustomColumnSpec("date", colLabel(lang, "Day", "اليوم", "日", "Jour", "Día", "Tag", "Gün", "日期"), "TEXT"),
                CustomColumnSpec("direction", colLabel(lang, "In/Out", "الداخل/الخارج", "区分", "Sens", "Tipo", "Richtung", "Yön", "收支"), "TEXT"),
                CustomColumnSpec("party", colLabel(lang, "Source / Item", "الجهة", "項目", "Libellé", "Concepto", "Posten", "Kalem", "项目"), "TEXT"),
                CustomColumnSpec("amount", colLabel(lang, "Amount", "المبلغ", "金額", "Montant", "Monto", "Betrag", "Tutar", "金额"), "NUMBER")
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
            extraTitles = mapOf(
                AppLanguage.FR to "Matrice Médias & Lectures",
                AppLanguage.ES to "Matriz de Entretenimiento y Libros",
                AppLanguage.DE to "Medien- & Büchermatrix",
                AppLanguage.TR to "Medya ve Kitap Matrisi",
                AppLanguage.ZH to "影音与阅读矩阵"
            ),
            defaultViewMode = "GRID",
            accentColorHex = 0xFFE11D48,
            columns = listOf(
                CustomColumnSpec("category", colLabel(lang, "Category", "التصنيف", "分類", "Catégorie", "Categoría", "Kategorie", "Kategori", "分类"), "TEXT"),
                CustomColumnSpec("name", colLabel(lang, "Name", "الاسم", "作品名", "Titre", "Nombre", "Titel", "Ad", "名称"), "TEXT"),
                CustomColumnSpec("start", colLabel(lang, "S-Date", "تاريخ البداية", "開始日", "Début", "Inicio", "Start", "Başlangıç", "开始"), "DATE"),
                CustomColumnSpec("finish", colLabel(lang, "F-Date", "تاريخ النهاية", "完了日", "Fin", "Fin", "Ende", "Bitiş", "完成"), "DATE"),
                CustomColumnSpec("rating", colLabel(lang, "Rating", "التقييم", "評価", "Note", "Nota", "Bewertung", "Puan", "评分"), "NUMBER")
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
