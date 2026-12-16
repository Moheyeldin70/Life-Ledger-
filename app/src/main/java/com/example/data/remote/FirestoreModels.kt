package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.model.BudgetRule
import com.example.data.model.CashflowEntry
import com.example.data.model.FitnessRecord
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.PlannerBlock
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TutoringSession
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
    val heightCm: Double = 175.0,
    val weightKg: Double = 70.0,
    val bodyType: String = "Balanced",
    val bodyFatPercent: Double = 18.0,
    val waterPercent: Double = 58.0,
    val musclePercent: Double = 40.0,
    val boneDensityKg: Double = 3.0,
    val visceralFat: Double = 6.0,
    val bmrKcal: Int = 1700,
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
    val subject: String = "General",
    val freeBlock: Boolean = false,
    val status: String = "UPCOMING",
    val feeAmount: Double = 0.0,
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
    val reflectionNote: String = "",
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toEntity() = HabitLog(
        date = date.ifBlank { id },
        status = status,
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
    val totalEpisodes: Int = 12,
    val rating: Int = 8,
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
    "exchangeRateEgpPerYen" to exchangeRateEgpPerYen.coerceIn(0.0001, 1000.0),
    "locationScope" to if (locationScope in listOf("JAPAN", "EGYPT")) locationScope else "JAPAN",
    "category" to category.trim().take(80),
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
    "amount" to amount.coerceIn(0.01, 1000000000.0),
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
    "percentage" to percentage.coerceIn(0.0, 100.0),
    "categoryKey" to categoryKey.trim().take(80),
    "colorHex" to colorHex,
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
    "heightCm" to heightCm.coerceIn(50.0, 300.0),
    "weightKg" to weightKg.coerceIn(20.0, 500.0),
    "bodyType" to bodyType.trim().take(80),
    "bodyFatPercent" to bodyFatPercent.coerceIn(1.0, 80.0),
    "waterPercent" to waterPercent.coerceIn(10.0, 90.0),
    "musclePercent" to musclePercent.coerceIn(5.0, 80.0),
    "boneDensityKg" to boneDensityKg.coerceIn(0.5, 15.0),
    "visceralFat" to visceralFat.coerceIn(1.0, 60.0),
    "bmrKcal" to bmrKcal.coerceIn(400, 10000),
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
    "durationMinutes" to durationMinutes.coerceIn(5, 1440),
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
    "totalEpisodes" to totalEpisodes.coerceIn(1, 100000),
    "rating" to rating.coerceIn(0, 10),
    "notes" to notes.take(2000),
    "updatedAtMillis" to updatedAt.coerceAtLeast(0L),
    "updatedAt" to FieldValue.serverTimestamp()
)

internal fun MediaItem.toFirestoreCreateMap(userId: String): Map<String, Any> =
    toFirestoreUpdateMap() + mapOf(
        "userId" to userId,
        "createdAt" to FieldValue.serverTimestamp()
    )
