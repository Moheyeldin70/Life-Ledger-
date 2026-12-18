package com.example.data.sync

import com.example.data.local.LifeLedgerDao
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.CustomTrackerRow
import com.example.data.model.CustomTrackerTable
import com.example.data.model.FitnessRecord
import com.example.data.model.Goal
import com.example.data.model.GoalMilestone
import com.example.data.model.GoalProgressLog
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TrashItem
import com.example.data.model.TutoringSession
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lossless serialization & deserialization of deleted entities for Trash & Recovery.
 * Preserves parent-child relationships (CustomTrackerTable + rows, Goal + milestones + logs).
 */
object TrashCodec {

    const val TYPE_TODO = "TODO"
    const val TYPE_PLANNER = "PLANNER"
    const val TYPE_JAPAN = "JAPAN"
    const val TYPE_CASHFLOW = "CASHFLOW"
    const val TYPE_BUDGET_RULE = "BUDGET_RULE"
    const val TYPE_FITNESS = "FITNESS"
    const val TYPE_TUTORING = "TUTORING"
    const val TYPE_REVISION = "REVISION"
    const val TYPE_HABIT = "HABIT"
    const val TYPE_MEDIA = "MEDIA"
    const val TYPE_CUSTOM_TABLE = "CUSTOM_TABLE"
    const val TYPE_CUSTOM_ROW = "CUSTOM_ROW"
    const val TYPE_GOAL = "GOAL"

    fun wrapTodo(item: TodoItem): TrashItem = TrashItem(
        entityType = TYPE_TODO,
        entityId = item.id,
        title = item.title.ifBlank { "Task" },
        payloadJson = todoToJson(item).toString()
    )

    fun wrapPlanner(item: PlannerBlock): TrashItem = TrashItem(
        entityType = TYPE_PLANNER,
        entityId = item.id,
        title = item.title.ifBlank { "${item.date} ${item.startTime}" },
        payloadJson = plannerToJson(item).toString()
    )

    fun wrapJapan(item: JapanExpense): TrashItem = TrashItem(
        entityType = TYPE_JAPAN,
        entityId = item.id,
        title = item.productName.ifBlank { item.storeName.ifBlank { "Expense" } },
        payloadJson = japanToJson(item).toString()
    )

    fun wrapCashflow(item: CashflowEntry): TrashItem = TrashItem(
        entityType = TYPE_CASHFLOW,
        entityId = item.id,
        title = item.partyOrItem.ifBlank { "${item.type} ${item.amount}" },
        payloadJson = cashflowToJson(item).toString()
    )

    fun wrapBudgetRule(item: BudgetRule): TrashItem = TrashItem(
        entityType = TYPE_BUDGET_RULE,
        entityId = item.id,
        title = item.name,
        payloadJson = budgetRuleToJson(item).toString()
    )

    fun wrapFitness(item: FitnessRecord): TrashItem = TrashItem(
        entityType = TYPE_FITNESS,
        entityId = item.id,
        title = "${item.date} · ${item.weightKg} kg",
        payloadJson = fitnessToJson(item).toString()
    )

    fun wrapTutoring(item: TutoringSession): TrashItem = TrashItem(
        entityType = TYPE_TUTORING,
        entityId = item.id,
        title = item.studentName.ifBlank { item.subject.ifBlank { "${item.startTime}-${item.endTime}" } },
        payloadJson = tutoringToJson(item).toString()
    )

    fun wrapRevision(item: RevisionBlock): TrashItem = TrashItem(
        entityType = TYPE_REVISION,
        entityId = item.id,
        title = "${item.subject}: ${item.topic}".trim(':', ' '),
        payloadJson = revisionToJson(item).toString()
    )

    fun wrapHabit(item: HabitLog): TrashItem = TrashItem(
        entityType = TYPE_HABIT,
        entityId = item.date,
        title = "${item.date} · ${item.status}",
        payloadJson = habitToJson(item).toString()
    )

    fun wrapMedia(item: MediaItem): TrashItem = TrashItem(
        entityType = TYPE_MEDIA,
        entityId = item.id,
        title = item.title,
        payloadJson = mediaToJson(item).toString()
    )

    fun wrapCustomRow(item: CustomTrackerRow, tableTitle: String = ""): TrashItem = TrashItem(
        entityType = TYPE_CUSTOM_ROW,
        entityId = item.id,
        title = item.dateOrGroup.ifBlank { tableTitle.ifBlank { "Tracker Row" } },
        payloadJson = customRowToJson(item).toString()
    )

    fun wrapCustomTable(table: CustomTrackerTable, rows: List<CustomTrackerRow>): TrashItem {
        val payload = JSONObject().apply {
            put("table", customTableToJson(table))
            put("rows", JSONArray().apply { rows.forEach { put(customRowToJson(it)) } })
        }
        return TrashItem(
            entityType = TYPE_CUSTOM_TABLE,
            entityId = table.id,
            title = table.title,
            payloadJson = payload.toString()
        )
    }

    fun wrapGoal(
        goal: Goal,
        milestones: List<GoalMilestone>,
        logs: List<GoalProgressLog>
    ): TrashItem {
        val payload = JSONObject().apply {
            put("goal", goalToJson(goal))
            put("milestones", JSONArray().apply { milestones.forEach { put(milestoneToJson(it)) } })
            put("logs", JSONArray().apply { logs.forEach { put(goalLogToJson(it)) } })
        }
        return TrashItem(
            entityType = TYPE_GOAL,
            entityId = goal.id,
            title = goal.title,
            payloadJson = payload.toString()
        )
    }

    suspend fun restoreTrashItem(trash: TrashItem, dao: LifeLedgerDao): Boolean {
        return runCatching {
            val now = System.currentTimeMillis()
            val obj = JSONObject(trash.payloadJson)
            when (trash.entityType) {
                TYPE_TODO -> dao.upsertTodo(todoFromJson(obj).copy(updatedAt = now))
                TYPE_PLANNER -> dao.upsertPlannerBlock(plannerFromJson(obj).copy(updatedAt = now))
                TYPE_JAPAN -> dao.upsertJapanExpense(japanFromJson(obj).copy(updatedAt = now))
                TYPE_CASHFLOW -> dao.upsertCashflowEntry(cashflowFromJson(obj).copy(updatedAt = now))
                TYPE_BUDGET_RULE -> dao.upsertBudgetRule(budgetRuleFromJson(obj).copy(updatedAt = now))
                TYPE_FITNESS -> dao.upsertFitnessRecord(fitnessFromJson(obj).copy(updatedAt = now))
                TYPE_TUTORING -> dao.upsertTutoringSession(tutoringFromJson(obj).copy(updatedAt = now))
                TYPE_REVISION -> dao.upsertRevisionBlock(revisionFromJson(obj).copy(updatedAt = now))
                TYPE_HABIT -> dao.upsertHabitLog(habitFromJson(obj).copy(updatedAt = now))
                TYPE_MEDIA -> dao.upsertMediaItem(mediaFromJson(obj).copy(updatedAt = now))
                TYPE_CUSTOM_ROW -> dao.upsertCustomTrackerRow(customRowFromJson(obj).copy(updatedAt = now))
                TYPE_CUSTOM_TABLE -> {
                    val tableObj = obj.getJSONObject("table")
                    dao.upsertCustomTrackerTable(customTableFromJson(tableObj).copy(updatedAt = now))
                    val rowsArr = obj.optJSONArray("rows") ?: JSONArray()
                    val rows = buildList {
                        for (i in 0 until rowsArr.length()) {
                            add(customRowFromJson(rowsArr.getJSONObject(i)).copy(updatedAt = now))
                        }
                    }
                    if (rows.isNotEmpty()) dao.upsertCustomTrackerRows(rows)
                }
                TYPE_GOAL -> {
                    val goalObj = obj.getJSONObject("goal")
                    dao.upsertGoal(goalFromJson(goalObj).copy(updatedAt = now))
                    val msArr = obj.optJSONArray("milestones") ?: JSONArray()
                    val milestones = buildList {
                        for (i in 0 until msArr.length()) {
                            add(milestoneFromJson(msArr.getJSONObject(i)).copy(updatedAt = now))
                        }
                    }
                    if (milestones.isNotEmpty()) dao.upsertGoalMilestones(milestones)
                    val logArr = obj.optJSONArray("logs") ?: JSONArray()
                    val logs = buildList {
                        for (i in 0 until logArr.length()) {
                            add(goalLogFromJson(logArr.getJSONObject(i)).copy(updatedAt = now))
                        }
                    }
                    if (logs.isNotEmpty()) dao.upsertGoalProgressLogs(logs)
                }
                else -> return@runCatching false
            }
            dao.deleteTrashItem(trash.id)
            true
        }.getOrDefault(false)
    }

    fun todoToJson(t: TodoItem) = JSONObject().apply {
        put("id", t.id); put("title", t.title); put("category", t.category)
        put("priority", t.priority); put("dueDate", t.dueDate); put("isCompleted", t.isCompleted)
        put("completedAt", t.completedAt ?: JSONObject.NULL)
        put("subtasksJson", t.subtasksJson); put("notes", t.notes); put("updatedAt", t.updatedAt)
    }

    fun todoFromJson(o: JSONObject) = TodoItem(
        id = o.getString("id"),
        title = o.getString("title"),
        category = o.optString("category", "Personal"),
        priority = o.optString("priority", "Medium"),
        dueDate = o.optString("dueDate", ""),
        isCompleted = o.optBoolean("isCompleted", false),
        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
        subtasksJson = o.optString("subtasksJson", "[]"),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun plannerToJson(p: PlannerBlock) = JSONObject().apply {
        put("id", p.id); put("date", p.date); put("dayOfWeek", p.dayOfWeek)
        put("startTime", p.startTime); put("endTime", p.endTime); put("title", p.title)
        put("subjectOrTag", p.subjectOrTag); put("viewType", p.viewType)
        put("isCompleted", p.isCompleted); put("notes", p.notes); put("updatedAt", p.updatedAt)
    }

    fun plannerFromJson(o: JSONObject) = PlannerBlock(
        id = o.getString("id"),
        date = o.getString("date"),
        dayOfWeek = o.optInt("dayOfWeek", 0),
        startTime = o.optString("startTime", "09:00"),
        endTime = o.optString("endTime", "10:00"),
        title = o.getString("title"),
        subjectOrTag = o.optString("subjectOrTag", "General"),
        viewType = o.optString("viewType", "Daily"),
        isCompleted = o.optBoolean("isCompleted", false),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun japanToJson(j: JapanExpense) = JSONObject().apply {
        put("id", j.id); put("dayLabel", j.dayLabel); put("storeName", j.storeName)
        put("productName", j.productName); put("quantity", j.quantity); put("unitPriceYen", j.unitPriceYen)
        put("exchangeRateEgpPerYen", j.exchangeRateEgpPerYen); put("locationScope", j.locationScope)
        put("category", j.category); put("primaryCurrency", j.primaryCurrency)
        put("secondaryCurrency", j.secondaryCurrency); put("notes", j.notes); put("updatedAt", j.updatedAt)
    }

    fun japanFromJson(o: JSONObject) = JapanExpense(
        id = o.getString("id"),
        dayLabel = o.optString("dayLabel", "Day 1"),
        storeName = o.optString("storeName", ""),
        productName = o.optString("productName", ""),
        quantity = o.optInt("quantity", 1),
        unitPriceYen = o.optDouble("unitPriceYen", 0.0),
        exchangeRateEgpPerYen = o.optDouble("exchangeRateEgpPerYen", 0.33),
        locationScope = o.optString("locationScope", "JAPAN"),
        category = o.optString("category", "General"),
        primaryCurrency = o.optString("primaryCurrency", "JPY"),
        secondaryCurrency = o.optString("secondaryCurrency", "EGP"),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun cashflowToJson(c: CashflowEntry) = JSONObject().apply {
        put("id", c.id); put("date", c.date); put("type", c.type)
        put("partyOrItem", c.partyOrItem); put("category", c.category)
        put("amount", c.amount); put("currency", c.currency); put("notes", c.notes)
        put("updatedAt", c.updatedAt)
    }

    fun cashflowFromJson(o: JSONObject) = CashflowEntry(
        id = o.getString("id"),
        date = o.getString("date"),
        type = o.getString("type"),
        partyOrItem = o.getString("partyOrItem"),
        category = o.optString("category", "General"),
        amount = o.getDouble("amount"),
        currency = o.optString("currency", "EGP"),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun budgetRuleToJson(b: BudgetRule) = JSONObject().apply {
        put("id", b.id); put("name", b.name); put("nameAr", b.nameAr); put("nameJa", b.nameJa)
        put("percentage", b.percentage); put("categoryKey", b.categoryKey); put("colorHex", b.colorHex)
        put("currency", b.currency); put("sortOrder", b.sortOrder); put("updatedAt", b.updatedAt)
    }

    fun budgetRuleFromJson(o: JSONObject) = BudgetRule(
        id = o.getString("id"),
        name = o.getString("name"),
        nameAr = o.optString("nameAr", ""),
        nameJa = o.optString("nameJa", ""),
        percentage = o.getDouble("percentage"),
        categoryKey = o.optString("categoryKey", "General"),
        colorHex = o.optLong("colorHex", 0xFF164E63),
        currency = o.optString("currency", "EGP"),
        sortOrder = o.optInt("sortOrder", 0),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun fitnessToJson(f: FitnessRecord) = JSONObject().apply {
        put("id", f.id); put("date", f.date); put("heightCm", f.heightCm); put("weightKg", f.weightKg)
        put("bodyType", f.bodyType); put("bodyFatPercent", f.bodyFatPercent)
        put("waterPercent", f.waterPercent); put("musclePercent", f.musclePercent)
        put("boneDensityKg", f.boneDensityKg); put("visceralFat", f.visceralFat)
        put("bmrKcal", f.bmrKcal); put("notes", f.notes); put("updatedAt", f.updatedAt)
    }

    fun fitnessFromJson(o: JSONObject) = FitnessRecord(
        id = o.getString("id"),
        date = o.getString("date"),
        heightCm = o.optDouble("heightCm", 0.0),
        weightKg = o.getDouble("weightKg"),
        bodyType = o.optString("bodyType", ""),
        bodyFatPercent = o.optDouble("bodyFatPercent", 0.0),
        waterPercent = o.optDouble("waterPercent", 0.0),
        musclePercent = o.optDouble("musclePercent", 0.0),
        boneDensityKg = o.optDouble("boneDensityKg", 0.0),
        visceralFat = o.optDouble("visceralFat", 0.0),
        bmrKcal = o.optInt("bmrKcal", 0),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun tutoringToJson(t: TutoringSession) = JSONObject().apply {
        put("id", t.id); put("dayOfWeek", t.dayOfWeek); put("startTime", t.startTime)
        put("endTime", t.endTime); put("studentName", t.studentName); put("subject", t.subject)
        put("isFreeBlock", t.isFreeBlock); put("status", t.status); put("feeAmount", t.feeAmount)
        put("currency", t.currency); put("notes", t.notes); put("updatedAt", t.updatedAt)
    }

    fun tutoringFromJson(o: JSONObject) = TutoringSession(
        id = o.getString("id"),
        dayOfWeek = o.optInt("dayOfWeek", 0),
        startTime = o.optString("startTime", "16:00"),
        endTime = o.optString("endTime", "17:00"),
        studentName = o.optString("studentName", ""),
        subject = o.optString("subject", ""),
        isFreeBlock = o.optBoolean("isFreeBlock", false),
        status = o.optString("status", "UPCOMING"),
        feeAmount = o.optDouble("feeAmount", 0.0),
        currency = o.optString("currency", "EGP"),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun revisionToJson(r: RevisionBlock) = JSONObject().apply {
        put("id", r.id); put("date", r.date); put("dayLabel", r.dayLabel); put("subject", r.subject)
        put("topic", r.topic); put("durationMinutes", r.durationMinutes)
        put("isCompleted", r.isCompleted); put("notes", r.notes); put("updatedAt", r.updatedAt)
    }

    fun revisionFromJson(o: JSONObject) = RevisionBlock(
        id = o.getString("id"),
        date = o.getString("date"),
        dayLabel = o.optString("dayLabel", ""),
        subject = o.optString("subject", ""),
        topic = o.optString("topic", ""),
        durationMinutes = o.optInt("durationMinutes", 60),
        isCompleted = o.optBoolean("isCompleted", false),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun habitToJson(h: HabitLog) = JSONObject().apply {
        put("date", h.date); put("status", h.status); put("timeStr", h.timeStr)
        put("habitType", h.habitType); put("sourceOrWebsite", h.sourceOrWebsite)
        put("reflectionNote", h.reflectionNote); put("updatedAt", h.updatedAt)
    }

    fun habitFromJson(o: JSONObject) = HabitLog(
        date = o.getString("date"),
        status = o.getString("status"),
        timeStr = o.optString("timeStr", ""),
        habitType = o.optString("habitType", ""),
        sourceOrWebsite = o.optString("sourceOrWebsite", ""),
        reflectionNote = o.optString("reflectionNote", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun mediaToJson(m: MediaItem) = JSONObject().apply {
        put("id", m.id); put("title", m.title); put("mediaType", m.mediaType)
        put("status", m.status); put("completedEpisodes", m.completedEpisodes)
        put("totalEpisodes", m.totalEpisodes); put("rating", m.rating)
        put("startDate", m.startDate); put("finishDate", m.finishDate)
        put("notes", m.notes); put("updatedAt", m.updatedAt)
    }

    fun mediaFromJson(o: JSONObject) = MediaItem(
        id = o.getString("id"),
        title = o.getString("title"),
        mediaType = o.optString("mediaType", "Anime"),
        status = o.optString("status", "COMPLETED"),
        completedEpisodes = o.optInt("completedEpisodes", 0),
        totalEpisodes = o.optInt("totalEpisodes", 0),
        rating = o.optInt("rating", 0),
        startDate = o.optString("startDate", ""),
        finishDate = o.optString("finishDate", ""),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun customTableToJson(t: CustomTrackerTable) = JSONObject().apply {
        put("id", t.id); put("title", t.title); put("description", t.description)
        put("templateKey", t.templateKey); put("viewMode", t.viewMode)
        put("columnsJson", t.columnsJson); put("accentColorHex", t.accentColorHex)
        put("sortOrder", t.sortOrder); put("updatedAt", t.updatedAt)
    }

    fun customTableFromJson(o: JSONObject) = CustomTrackerTable(
        id = o.getString("id"),
        title = o.getString("title"),
        description = o.optString("description", ""),
        templateKey = o.optString("templateKey", "CUSTOM"),
        viewMode = o.optString("viewMode", "CARDS"),
        columnsJson = o.optString("columnsJson", "[]"),
        accentColorHex = o.optLong("accentColorHex", 0xFF164E63),
        sortOrder = o.optInt("sortOrder", 0),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun customRowToJson(r: CustomTrackerRow) = JSONObject().apply {
        put("id", r.id); put("tableId", r.tableId); put("sortOrder", r.sortOrder)
        put("dateOrGroup", r.dateOrGroup); put("cellsJson", r.cellsJson)
        put("numericValue", r.numericValue); put("checked", r.checked)
        put("notes", r.notes); put("updatedAt", r.updatedAt)
    }

    fun customRowFromJson(o: JSONObject) = CustomTrackerRow(
        id = o.getString("id"),
        tableId = o.getString("tableId"),
        sortOrder = o.optInt("sortOrder", 0),
        dateOrGroup = o.optString("dateOrGroup", ""),
        cellsJson = o.optString("cellsJson", "{}"),
        numericValue = o.optDouble("numericValue", 0.0),
        checked = o.optBoolean("checked", false),
        notes = o.optString("notes", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun goalToJson(g: Goal) = JSONObject().apply {
        put("id", g.id); put("title", g.title); put("description", g.description)
        put("category", g.category); put("targetValue", g.targetValue); put("currentValue", g.currentValue)
        put("unit", g.unit); put("deadline", g.deadline)
        put("linkedTodoCategory", g.linkedTodoCategory); put("linkedTrackerId", g.linkedTrackerId)
        put("isCompleted", g.isCompleted); put("accentColorHex", g.accentColorHex)
        put("sortOrder", g.sortOrder); put("updatedAt", g.updatedAt)
    }

    fun goalFromJson(o: JSONObject) = Goal(
        id = o.getString("id"),
        title = o.getString("title"),
        description = o.optString("description", ""),
        category = o.optString("category", "Personal"),
        targetValue = o.optDouble("targetValue", 100.0),
        currentValue = o.optDouble("currentValue", 0.0),
        unit = o.optString("unit", "%"),
        deadline = o.optString("deadline", ""),
        linkedTodoCategory = o.optString("linkedTodoCategory", ""),
        linkedTrackerId = o.optString("linkedTrackerId", ""),
        isCompleted = o.optBoolean("isCompleted", false),
        accentColorHex = o.optLong("accentColorHex", 0xFFF97316),
        sortOrder = o.optInt("sortOrder", 0),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun milestoneToJson(m: GoalMilestone) = JSONObject().apply {
        put("id", m.id); put("goalId", m.goalId); put("title", m.title)
        put("targetThreshold", m.targetThreshold); put("isCompleted", m.isCompleted)
        put("completedAt", m.completedAt ?: JSONObject.NULL)
        put("sortOrder", m.sortOrder); put("updatedAt", m.updatedAt)
    }

    fun milestoneFromJson(o: JSONObject) = GoalMilestone(
        id = o.getString("id"),
        goalId = o.getString("goalId"),
        title = o.getString("title"),
        targetThreshold = o.optDouble("targetThreshold", 0.0),
        isCompleted = o.optBoolean("isCompleted", false),
        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
        sortOrder = o.optInt("sortOrder", 0),
        updatedAt = o.optLong("updatedAt", 0L)
    )

    fun goalLogToJson(l: GoalProgressLog) = JSONObject().apply {
        put("id", l.id); put("goalId", l.goalId); put("date", l.date)
        put("valueDelta", l.valueDelta); put("totalAfter", l.totalAfter)
        put("note", l.note); put("updatedAt", l.updatedAt)
    }

    fun goalLogFromJson(o: JSONObject) = GoalProgressLog(
        id = o.getString("id"),
        goalId = o.getString("goalId"),
        date = o.optString("date", ""),
        valueDelta = o.optDouble("valueDelta", 0.0),
        totalAfter = o.optDouble("totalAfter", 0.0),
        note = o.optString("note", ""),
        updatedAt = o.optLong("updatedAt", 0L)
    )
}
