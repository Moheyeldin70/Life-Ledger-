package com.example.data.remote

import androidx.annotation.Keep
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
import com.example.data.model.TutoringSession
import com.example.data.prefs.UserSettings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val language: String = "EN",
    val themeMode: String = "SYSTEM",
    val yenToEgpRate: Double = 0.33,
    val targetWeightKg: Double = 70.0,
    val defaultCurrency: String = "EGP",
    val customHabitTypesJson: String = UserSettings.DEFAULT_CUSTOM_HABIT_TYPES_JSON,
    val hiddenBuiltinTrackersJson: String = "[]",
    val navbarPosition: String = "AUTO",
    val accentPalette: String = "OCEAN_TEAL",
    val uiDensity: String = "STANDARD",
    val cornerStyle: String = "ROUNDED",
    val startTab: String = "HOME",
    val showTopBarLangToggle: Boolean = true,
    val showTopBarThemeToggle: Boolean = true,
    val showDashboardQuickActions: Boolean = true,
    val showDashboardKpis: Boolean = true,
    val showDashboardCashflowChart: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val weekStartDay: Int = 0,
    val defaultRevisionMinutes: Int = 60,
    val defaultReportPeriod: String = "WEEK",
    val defaultReportMode: String = "BRIEF",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TodoItemDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "Personal",
    val priority: String = "Medium",
    val dueDate: String = "",
    val completed: Boolean = false,
    val completedAtMillis: Long? = null,
    val subtasksJson: String = "[]",
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = TodoItem(
        id = id,
        title = title,
        category = category,
        priority = priority,
        dueDate = dueDate,
        isCompleted = completed,
        completedAt = completedAtMillis,
        subtasksJson = subtasksJson,
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class PlannerBlockDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val dayOfWeek: Int = 0,
    val startTime: String = "",
    val endTime: String = "",
    val title: String = "",
    val subjectOrTag: String = "General",
    val viewType: String = "Daily",
    val completed: Boolean = false,
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = PlannerBlock(
        id = id,
        date = date,
        dayOfWeek = dayOfWeek,
        startTime = startTime,
        endTime = endTime,
        title = title,
        subjectOrTag = subjectOrTag,
        viewType = viewType,
        isCompleted = completed,
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class JapanExpenseDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayLabel: String = "",
    val storeName: String = "",
    val productName: String = "",
    val quantity: Int = 1,
    val unitPriceYen: Double = 0.0,
    val exchangeRateEgpPerYen: Double = 0.33,
    val locationScope: String = "JAPAN",
    val category: String = "Apparel",
    val primaryCurrency: String = "JPY",
    val secondaryCurrency: String = "EGP",
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = JapanExpense(
        id = id,
        dayLabel = dayLabel,
        storeName = storeName,
        productName = productName,
        quantity = quantity,
        unitPriceYen = unitPriceYen,
        exchangeRateEgpPerYen = exchangeRateEgpPerYen,
        locationScope = locationScope,
        category = category,
        primaryCurrency = primaryCurrency.ifBlank { "JPY" },
        secondaryCurrency = secondaryCurrency.ifBlank { "EGP" },
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class CashflowEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val type: String = "EXPENSE",
    val partyOrItem: String = "",
    val category: String = "General",
    val amount: Double = 0.0,
    val currency: String = "EGP",
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = CashflowEntry(
        id = id,
        date = date,
        type = type,
        partyOrItem = partyOrItem,
        category = category,
        amount = amount,
        currency = currency.ifBlank { "EGP" },
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class BudgetRuleDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val nameAr: String = "",
    val nameJa: String = "",
    val percentage: Double = 0.0,
    val categoryKey: String = "General",
    val colorHex: Long = 0xFF164E63,
    val currency: String = "EGP",
    val sortOrder: Int = 0,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = BudgetRule(
        id = id,
        name = name,
        nameAr = nameAr,
        nameJa = nameJa,
        percentage = percentage,
        categoryKey = categoryKey,
        colorHex = colorHex,
        currency = currency.ifBlank { "EGP" },
        sortOrder = sortOrder,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class FitnessRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val heightCm: Double = 0.0,
    val weightKg: Double = 0.0,
    val bodyType: String = "",
    val bodyFatPercent: Double = 0.0,
    val waterPercent: Double = 0.0,
    val musclePercent: Double = 0.0,
    val boneDensityKg: Double = 0.0,
    val visceralFat: Double = 0.0,
    val bmrKcal: Int = 0,
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = FitnessRecord(
        id = id,
        date = date,
        heightCm = heightCm,
        weightKg = weightKg,
        bodyType = bodyType,
        bodyFatPercent = bodyFatPercent,
        waterPercent = waterPercent,
        musclePercent = musclePercent,
        boneDensityKg = boneDensityKg,
        visceralFat = visceralFat,
        bmrKcal = bmrKcal,
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class TutoringSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: Int = 0,
    val startTime: String = "",
    val endTime: String = "",
    val studentName: String = "",
    val subject: String = "",
    val freeBlock: Boolean = false,
    val status: String = "UPCOMING",
    val feeAmount: Double = 0.0,
    val currency: String = "EGP",
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = TutoringSession(
        id = id,
        dayOfWeek = dayOfWeek,
        startTime = startTime,
        endTime = endTime,
        studentName = studentName,
        subject = subject,
        isFreeBlock = freeBlock,
        status = status,
        feeAmount = feeAmount,
        currency = currency.ifBlank { "EGP" },
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class RevisionBlockDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val dayLabel: String = "",
    val subject: String = "",
    val topic: String = "",
    val durationMinutes: Int = 60,
    val completed: Boolean = false,
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = RevisionBlock(
        id = id,
        date = date,
        dayLabel = dayLabel,
        subject = subject,
        topic = topic,
        durationMinutes = durationMinutes,
        isCompleted = completed,
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class HabitLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val status: String = "CLEAN",
    val timeStr: String = "",
    val habitType: String = "",
    val sourceOrWebsite: String = "",
    val reflectionNote: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = HabitLog(
        date = date.ifBlank { id },
        status = status,
        timeStr = timeStr,
        habitType = habitType,
        sourceOrWebsite = sourceOrWebsite,
        reflectionNote = reflectionNote,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class MediaItemDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mediaType: String = "Anime",
    val status: String = "COMPLETED",
    val completedEpisodes: Int = 0,
    val totalEpisodes: Int = 0,
    val rating: Int = 0,
    val startDate: String = "",
    val finishDate: String = "",
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = MediaItem(
        id = id,
        title = title,
        mediaType = mediaType,
        status = status,
        completedEpisodes = completedEpisodes,
        totalEpisodes = totalEpisodes,
        rating = rating,
        startDate = startDate,
        finishDate = finishDate,
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class CustomTrackerTableDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val templateKey: String = "CUSTOM",
    val viewMode: String = "CARDS",
    val columnsJson: String = "[]",
    val accentColorHex: Long = 0xFF164E63,
    val sortOrder: Int = 0,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = CustomTrackerTable(
        id = id,
        title = title,
        description = description,
        templateKey = templateKey,
        viewMode = viewMode,
        columnsJson = columnsJson,
        accentColorHex = accentColorHex,
        sortOrder = sortOrder,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class CustomTrackerRowDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tableId: String = "",
    val sortOrder: Int = 0,
    val dateOrGroup: String = "",
    val cellsJson: String = "{}",
    val numericValue: Double = 0.0,
    val checked: Boolean = false,
    val notes: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = CustomTrackerRow(
        id = id,
        tableId = tableId,
        sortOrder = sortOrder,
        dateOrGroup = dateOrGroup,
        cellsJson = cellsJson,
        numericValue = numericValue,
        checked = checked,
        notes = notes,
        updatedAt = updatedAtMillis
    )
}

@Suppress("UNCHECKED_CAST")
internal fun TodoItem.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "title" to title.trim().take(300),
    "category" to category.trim().take(60),
    "priority" to if (priority in listOf("High", "Medium", "Low")) priority else "Medium",
    "dueDate" to dueDate.trim().take(32),
    "completed" to isCompleted,
    "completedAtMillis" to completedAt?.coerceAtLeast(0L),
    "subtasksJson" to subtasksJson.take(8000),
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
).filterValues { it != null } as Map<String, Any>

internal fun TodoItem.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun PlannerBlock.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "date" to date.trim().take(32),
    "dayOfWeek" to dayOfWeek.coerceIn(0, 6),
    "startTime" to startTime.trim().take(16),
    "endTime" to endTime.trim().take(16),
    "title" to title.trim().take(300),
    "subjectOrTag" to subjectOrTag.trim().take(80),
    "viewType" to if (viewType in listOf("Daily", "Weekly", "Exam")) viewType else "Daily",
    "completed" to isCompleted,
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun PlannerBlock.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun JapanExpense.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "dayLabel" to dayLabel.trim().take(64),
    "storeName" to storeName.trim().take(120),
    "productName" to productName.trim().take(200),
    "quantity" to quantity.coerceIn(1, 10000),
    "unitPriceYen" to unitPriceYen.coerceIn(0.0, 100000000.0),
    "exchangeRateEgpPerYen" to exchangeRateEgpPerYen.coerceIn(0.0001, 10000.0),
    "locationScope" to locationScope.trim().ifBlank { "JAPAN" }.take(40),
    "category" to category.trim().take(80),
    "primaryCurrency" to primaryCurrency.trim().ifBlank { "JPY" }.take(24),
    "secondaryCurrency" to secondaryCurrency.trim().ifBlank { "EGP" }.take(24),
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun JapanExpense.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun CashflowEntry.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "date" to date.trim().take(32),
    "type" to if (type in listOf("INCOME", "EXPENSE")) type else "EXPENSE",
    "partyOrItem" to partyOrItem.trim().take(200),
    "category" to category.trim().take(80),
    "amount" to amount.coerceIn(0.0, 1000000000.0),
    "currency" to currency.trim().ifBlank { "EGP" }.take(24),
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun CashflowEntry.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun BudgetRule.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "name" to name.trim().take(120),
    "nameAr" to nameAr.trim().take(120),
    "nameJa" to nameJa.trim().take(120),
    "percentage" to percentage.coerceIn(0.0, 1000.0),
    "categoryKey" to categoryKey.trim().take(80),
    "colorHex" to colorHex,
    "currency" to currency.trim().ifBlank { "EGP" }.take(24),
    "sortOrder" to sortOrder.coerceIn(0, 1000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun BudgetRule.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun FitnessRecord.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "date" to date.trim().take(32),
    "heightCm" to heightCm.coerceIn(0.0, 300.0),
    "weightKg" to weightKg.coerceIn(0.0, 500.0),
    "bodyType" to bodyType.trim().take(80),
    "bodyFatPercent" to bodyFatPercent.coerceIn(0.0, 80.0),
    "waterPercent" to waterPercent.coerceIn(0.0, 90.0),
    "musclePercent" to musclePercent.coerceIn(0.0, 80.0),
    "boneDensityKg" to boneDensityKg.coerceIn(0.0, 15.0),
    "visceralFat" to visceralFat.coerceIn(0.0, 60.0),
    "bmrKcal" to bmrKcal.coerceIn(0, 10000),
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun FitnessRecord.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun TutoringSession.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "dayOfWeek" to dayOfWeek.coerceIn(0, 6),
    "startTime" to startTime.trim().take(16),
    "endTime" to endTime.trim().take(16),
    "studentName" to studentName.trim().take(160),
    "subject" to subject.trim().take(80),
    "freeBlock" to isFreeBlock,
    "status" to if (status in listOf("UPCOMING", "COMPLETED", "CANCELLED")) status else "UPCOMING",
    "feeAmount" to feeAmount.coerceIn(0.0, 1000000.0),
    "currency" to currency.trim().ifBlank { "EGP" }.take(24),
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun TutoringSession.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun RevisionBlock.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "date" to date.trim().take(32),
    "dayLabel" to dayLabel.trim().take(64),
    "subject" to subject.trim().take(80),
    "topic" to topic.trim().take(300),
    "durationMinutes" to durationMinutes.coerceIn(0, 1440),
    "completed" to isCompleted,
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun RevisionBlock.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun HabitLog.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "date" to date.trim().take(32),
    "status" to if (status in listOf("CLEAN", "RELAPSE")) status else "CLEAN",
    "timeStr" to timeStr.trim().take(32),
    "habitType" to habitType.trim().take(120),
    "sourceOrWebsite" to sourceOrWebsite.trim().take(200),
    "reflectionNote" to reflectionNote.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun HabitLog.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun MediaItem.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "title" to title.trim().take(200),
    "mediaType" to mediaType.trim().take(60),
    "status" to if (status in listOf("COMPLETED", "WATCHING", "PLANNED")) status else "COMPLETED",
    "completedEpisodes" to completedEpisodes.coerceIn(0, 100000),
    "totalEpisodes" to totalEpisodes.coerceIn(0, 100000),
    "rating" to rating.coerceIn(0, 10),
    "startDate" to startDate.trim().take(40),
    "finishDate" to finishDate.trim().take(40),
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun MediaItem.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun CustomTrackerTable.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "title" to title.trim().take(160),
    "description" to description.take(500),
    "templateKey" to templateKey.trim().take(64),
    "viewMode" to if (viewMode in listOf("CARDS", "TABLE", "GRID", "SCHEDULE", "CHART", "KANBAN", "CALENDAR", "GALLERY")) viewMode else "CARDS",
    "columnsJson" to columnsJson.take(16000),
    "accentColorHex" to accentColorHex,
    "sortOrder" to sortOrder.coerceIn(0, 10000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun CustomTrackerTable.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun CustomTrackerRow.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "tableId" to tableId.trim().take(128),
    "sortOrder" to sortOrder.coerceIn(0, 100000),
    "dateOrGroup" to dateOrGroup.trim().take(120),
    "cellsJson" to cellsJson.take(20000),
    "numericValue" to numericValue,
    "checked" to checked,
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun CustomTrackerRow.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

@Keep
@IgnoreExtraProperties
data class GoalDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Personal",
    val targetValue: Double = 100.0,
    val currentValue: Double = 0.0,
    val unit: String = "%",
    val deadline: String = "",
    val linkedTodoCategory: String = "",
    val linkedTrackerId: String = "",
    val completed: Boolean = false,
    val accentColorHex: Long = 0xFFF97316,
    val sortOrder: Int = 0,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = Goal(
        id = id,
        title = title,
        description = description,
        category = category,
        targetValue = targetValue,
        currentValue = currentValue,
        unit = unit,
        deadline = deadline,
        linkedTodoCategory = linkedTodoCategory,
        linkedTrackerId = linkedTrackerId,
        isCompleted = completed,
        accentColorHex = accentColorHex,
        sortOrder = sortOrder,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class GoalMilestoneDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goalId: String = "",
    val title: String = "",
    val targetThreshold: Double = 0.0,
    val completed: Boolean = false,
    val completedAtMillis: Long? = null,
    val sortOrder: Int = 0,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = GoalMilestone(
        id = id,
        goalId = goalId,
        title = title,
        targetThreshold = targetThreshold,
        isCompleted = completed,
        completedAt = completedAtMillis,
        sortOrder = sortOrder,
        updatedAt = updatedAtMillis
    )
}

@Keep
@IgnoreExtraProperties
data class GoalProgressLogDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goalId: String = "",
    val date: String = "",
    val valueDelta: Double = 0.0,
    val totalAfter: Double = 0.0,
    val note: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = GoalProgressLog(
        id = id,
        goalId = goalId,
        date = date,
        valueDelta = valueDelta,
        totalAfter = totalAfter,
        note = note,
        updatedAt = updatedAtMillis
    )
}

internal fun Goal.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "title" to title.trim().take(200),
    "description" to description.take(1000),
    "category" to category.trim().take(60),
    "targetValue" to targetValue.coerceIn(0.0, 1000000000.0),
    "currentValue" to currentValue.coerceIn(0.0, 1000000000.0),
    "unit" to unit.trim().take(32),
    "deadline" to deadline.trim().take(32),
    "linkedTodoCategory" to linkedTodoCategory.trim().take(60),
    "linkedTrackerId" to linkedTrackerId.trim().take(128),
    "completed" to isCompleted,
    "accentColorHex" to accentColorHex,
    "sortOrder" to sortOrder.coerceIn(0, 10000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun Goal.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

@Suppress("UNCHECKED_CAST")
internal fun GoalMilestone.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "goalId" to goalId.trim().take(128),
    "title" to title.trim().take(200),
    "targetThreshold" to targetThreshold.coerceIn(0.0, 1000000000.0),
    "completed" to isCompleted,
    "completedAtMillis" to completedAt?.coerceAtLeast(0L),
    "sortOrder" to sortOrder.coerceIn(0, 10000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
).filterValues { it != null } as Map<String, Any>

internal fun GoalMilestone.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

internal fun GoalProgressLog.toFirestoreUpdateMap(): Map<String, Any> = mapOf(
    "goalId" to goalId.trim().take(128),
    "date" to date.trim().take(32),
    "valueDelta" to valueDelta.coerceIn(-1000000000.0, 1000000000.0),
    "totalAfter" to totalAfter.coerceIn(0.0, 1000000000.0),
    "note" to note.take(1000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun GoalProgressLog.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )

