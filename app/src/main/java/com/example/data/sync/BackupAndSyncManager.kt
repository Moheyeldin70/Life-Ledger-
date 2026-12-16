package com.example.data.sync

import android.content.Context
import android.content.ContextWrapper
import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.data.local.LifeLedgerDao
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
import com.example.data.prefs.UserSettings
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GoogleSignInResult(
    val email: String,
    val displayName: String
)

data class MergeStats(
    val insertedOrUpdated: Int,
    val keptNewerLocal: Int,
    val syncedAtMillis: Long
)

class BackupAndSyncManager(
    private val context: Context,
    private val dao: LifeLedgerDao
) {
    private fun Context?.findActivity(): Activity? {
        var current = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    suspend fun signInWithGoogle(activityContext: Context, clientId: String): Result<GoogleSignInResult> {
        if (clientId.isBlank()) {
            return Result.failure(IllegalStateException("CLIENT_ID_MISSING"))
        }
        val activity = activityContext.findActivity()
            ?: return Result.failure(IllegalStateException("Activity context unavailable"))

        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleOption = GetSignInWithGoogleOption.Builder(clientId.trim()).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val response = credentialManager.getCredential(activity, request)
            val googleCred = GoogleIdTokenCredential.createFrom(response.credential.data)
            Result.success(
                GoogleSignInResult(
                    email = googleCred.id,
                    displayName = googleCred.displayName ?: googleCred.id
                )
            )
        } catch (e: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Sign-in cancelled"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportAllToJson(settings: UserSettings): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("exportedAtIso", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
        root.put("userName", settings.userName)
        root.put("accountEmail", settings.googleAccountEmail)

        root.put("todos", JSONArray().apply {
            dao.getAllTodosOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("category", t.category)
                    put("priority", t.priority)
                    put("dueDate", t.dueDate)
                    put("isCompleted", t.isCompleted)
                    put("completedAt", t.completedAt ?: JSONObject.NULL)
                    put("subtasksJson", t.subtasksJson)
                    put("notes", t.notes)
                    put("updatedAt", t.updatedAt)
                })
            }
        })

        root.put("plannerBlocks", JSONArray().apply {
            dao.getAllPlannerBlocksOnce().forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("date", p.date)
                    put("dayOfWeek", p.dayOfWeek)
                    put("startTime", p.startTime)
                    put("endTime", p.endTime)
                    put("title", p.title)
                    put("subjectOrTag", p.subjectOrTag)
                    put("viewType", p.viewType)
                    put("isCompleted", p.isCompleted)
                    put("notes", p.notes)
                    put("updatedAt", p.updatedAt)
                })
            }
        })

        root.put("japanExpenses", JSONArray().apply {
            dao.getAllJapanExpensesOnce().forEach { j ->
                put(JSONObject().apply {
                    put("id", j.id)
                    put("dayLabel", j.dayLabel)
                    put("storeName", j.storeName)
                    put("productName", j.productName)
                    put("quantity", j.quantity)
                    put("unitPriceYen", j.unitPriceYen)
                    put("exchangeRateEgpPerYen", j.exchangeRateEgpPerYen)
                    put("locationScope", j.locationScope)
                    put("category", j.category)
                    put("notes", j.notes)
                    put("updatedAt", j.updatedAt)
                })
            }
        })

        root.put("cashflowEntries", JSONArray().apply {
            dao.getAllCashflowOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("date", c.date)
                    put("type", c.type)
                    put("partyOrItem", c.partyOrItem)
                    put("category", c.category)
                    put("amount", c.amount)
                    put("notes", c.notes)
                    put("updatedAt", c.updatedAt)
                })
            }
        })

        root.put("budgetRules", JSONArray().apply {
            dao.getAllBudgetRulesOnce().forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("nameAr", b.nameAr)
                    put("nameJa", b.nameJa)
                    put("percentage", b.percentage)
                    put("categoryKey", b.categoryKey)
                    put("colorHex", b.colorHex)
                    put("sortOrder", b.sortOrder)
                    put("updatedAt", b.updatedAt)
                })
            }
        })

        root.put("fitnessRecords", JSONArray().apply {
            dao.getAllFitnessRecordsOnce().forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("date", f.date)
                    put("heightCm", f.heightCm)
                    put("weightKg", f.weightKg)
                    put("bodyType", f.bodyType)
                    put("bodyFatPercent", f.bodyFatPercent)
                    put("waterPercent", f.waterPercent)
                    put("musclePercent", f.musclePercent)
                    put("boneDensityKg", f.boneDensityKg)
                    put("visceralFat", f.visceralFat)
                    put("bmrKcal", f.bmrKcal)
                    put("notes", f.notes)
                    put("updatedAt", f.updatedAt)
                })
            }
        })

        root.put("tutoringSessions", JSONArray().apply {
            dao.getAllTutoringSessionsOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("dayOfWeek", t.dayOfWeek)
                    put("startTime", t.startTime)
                    put("endTime", t.endTime)
                    put("studentName", t.studentName)
                    put("subject", t.subject)
                    put("isFreeBlock", t.isFreeBlock)
                    put("status", t.status)
                    put("feeAmount", t.feeAmount)
                    put("notes", t.notes)
                    put("updatedAt", t.updatedAt)
                })
            }
        })

        root.put("revisionBlocks", JSONArray().apply {
            dao.getAllRevisionBlocksOnce().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("date", r.date)
                    put("dayLabel", r.dayLabel)
                    put("subject", r.subject)
                    put("topic", r.topic)
                    put("durationMinutes", r.durationMinutes)
                    put("isCompleted", r.isCompleted)
                    put("notes", r.notes)
                    put("updatedAt", r.updatedAt)
                })
            }
        })

        root.put("habitLogs", JSONArray().apply {
            dao.getAllHabitLogsOnce().forEach { h ->
                put(JSONObject().apply {
                    put("date", h.date)
                    put("status", h.status)
                    put("reflectionNote", h.reflectionNote)
                    put("updatedAt", h.updatedAt)
                })
            }
        })

        root.put("mediaItems", JSONArray().apply {
            dao.getAllMediaItemsOnce().forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("mediaType", m.mediaType)
                    put("status", m.status)
                    put("completedEpisodes", m.completedEpisodes)
                    put("totalEpisodes", m.totalEpisodes)
                    put("rating", m.rating)
                    put("notes", m.notes)
                    put("updatedAt", m.updatedAt)
                })
            }
        })

        root.toString(2)
    }

    /**
     * Conflict-safe timestamp merge: for every record ID (or date key for habit_logs),
     * keeps whichever version has the newer `updatedAt` timestamp.
     */
    suspend fun importAndMergeJson(jsonContent: String): Result<MergeStats> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonContent)
            var updated = 0
            var keptLocal = 0

            fun <T> mergeList(
                arrayKey: String,
                existingMap: Map<String, Pair<Long, T>>,
                parse: (JSONObject) -> Pair<String, Pair<Long, T>>
            ): List<T> {
                val arr = root.optJSONArray(arrayKey) ?: return emptyList()
                val toUpsert = mutableListOf<T>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val (id, incoming) = parse(obj)
                    val local = existingMap[id]
                    if (local == null || incoming.first >= local.first) {
                        toUpsert.add(incoming.second)
                        updated++
                    } else {
                        keptLocal++
                    }
                }
                return toUpsert
            }

            val todoMap = dao.getAllTodosOnce().associate { it.id to (it.updatedAt to it) }
            val mergedTodos = mergeList("todos", todoMap) { o ->
                val item = TodoItem(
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
                item.id to (item.updatedAt to item)
            }
            if (mergedTodos.isNotEmpty()) dao.upsertTodos(mergedTodos)

            val plannerMap = dao.getAllPlannerBlocksOnce().associate { it.id to (it.updatedAt to it) }
            val mergedPlanner = mergeList("plannerBlocks", plannerMap) { o ->
                val item = PlannerBlock(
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
                item.id to (item.updatedAt to item)
            }
            if (mergedPlanner.isNotEmpty()) dao.upsertPlannerBlocks(mergedPlanner)

            val japanMap = dao.getAllJapanExpensesOnce().associate { it.id to (it.updatedAt to it) }
            val mergedJapan = mergeList("japanExpenses", japanMap) { o ->
                val item = JapanExpense(
                    id = o.getString("id"),
                    dayLabel = o.optString("dayLabel", "Day 1"),
                    storeName = o.optString("storeName", ""),
                    productName = o.optString("productName", ""),
                    quantity = o.optInt("quantity", 1),
                    unitPriceYen = o.optDouble("unitPriceYen", 0.0),
                    exchangeRateEgpPerYen = o.optDouble("exchangeRateEgpPerYen", 0.33),
                    locationScope = o.optString("locationScope", "JAPAN"),
                    category = o.optString("category", "General"),
                    notes = o.optString("notes", ""),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
                item.id to (item.updatedAt to item)
            }
            if (mergedJapan.isNotEmpty()) dao.upsertJapanExpenses(mergedJapan)

            val cfMap = dao.getAllCashflowOnce().associate { it.id to (it.updatedAt to it) }
            val mergedCf = mergeList("cashflowEntries", cfMap) { o ->
                val item = CashflowEntry(
                    id = o.getString("id"),
                    date = o.getString("date"),
                    type = o.getString("type"),
                    partyOrItem = o.getString("partyOrItem"),
                    category = o.optString("category", "General"),
                    amount = o.getDouble("amount"),
                    notes = o.optString("notes", ""),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
                item.id to (item.updatedAt to item)
            }
            if (mergedCf.isNotEmpty()) dao.upsertCashflowEntries(mergedCf)

            val rulesMap = dao.getAllBudgetRulesOnce().associate { it.id to (it.updatedAt to it) }
            val mergedRules = mergeList("budgetRules", rulesMap) { o ->
                val item = BudgetRule(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    nameAr = o.optString("nameAr", ""),
                    nameJa = o.optString("nameJa", ""),
                    percentage = o.getDouble("percentage"),
                    categoryKey = o.optString("categoryKey", "General"),
                    colorHex = o.optLong("colorHex", 0xFF164E63),
                    sortOrder = o.optInt("sortOrder", 0),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
                item.id to (item.updatedAt to item)
            }
            if (mergedRules.isNotEmpty()) dao.upsertBudgetRules(mergedRules)

            val fitMap = dao.getAllFitnessRecordsOnce().associate { it.id to (it.updatedAt to it) }
            val mergedFit = mergeList("fitnessRecords", fitMap) { o ->
                val item = FitnessRecord(
                    id = o.getString("id"),
                    date = o.getString("date"),
                    heightCm = o.optDouble("heightCm", 175.0),
                    weightKg = o.getDouble("weightKg"),
                    bodyType = o.optString("bodyType", "Balanced"),
                    bodyFatPercent = o.optDouble("bodyFatPercent", 18.0),
                    waterPercent = o.optDouble("waterPercent", 58.0),
                    musclePercent = o.optDouble("musclePercent", 40.0),
                    boneDensityKg = o.optDouble("boneDensityKg", 3.0),
                    visceralFat = o.optDouble("visceralFat", 6.0),
                    bmrKcal = o.optInt("bmrKcal", 1700),
                    notes = o.optString("notes", ""),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
                item.id to (item.updatedAt to item)
            }
            if (mergedFit.isNotEmpty()) dao.upsertFitnessRecords(mergedFit)

            val tutMap = dao.getAllTutoringSessionsOnce().associate { it.id to (it.updatedAt to it) }
            val mergedTut = mergeList("tutoringSessions", tutMap) { o ->
                val item = TutoringSession(
                    id = o.getString("id"),
                    dayOfWeek = o.optInt("dayOfWeek", 0),
                    startTime = o.optString("startTime", "16:00"),
                    endTime = o.optString("endTime", "17:00"),
                    studentName = o.getString("studentName"),
                    subject = o.optString("subject", "General"),
                    isFreeBlock = o.optBoolean("isFreeBlock", false),
                    status = o.optString("status", "UPCOMING"),
                    feeAmount = o.optDouble("feeAmount", 0.0),
                    notes = o.optString("notes", ""),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
                item.id to (item.updatedAt to item)
            }
            if (mergedTut.isNotEmpty()) dao.upsertTutoringSessions(mergedTut)

            val revMap = dao.getAllRevisionBlocksOnce().associate { it.id to (it.updatedAt to it) }
            val mergedRev = mergeList("revisionBlocks", revMap) { o ->
                val item = RevisionBlock(
                    id = o.getString("id"),
                    date = o.getString("date"),
                    dayLabel = o.optString("dayLabel", "Day 1"),
                    subject = o.optString("subject", "Mathematics"),
                    topic = o.optString("topic", ""),
                    durationMinutes = o.optInt("durationMinutes", 60),
                    isCompleted = o.optBoolean("isCompleted", false),
                    notes = o.optString("notes", ""),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
                item.id to (item.updatedAt to item)
            }
            if (mergedRev.isNotEmpty()) dao.upsertRevisionBlocks(mergedRev)

            val habMap = dao.getAllHabitLogsOnce().associate { it.date to (it.updatedAt to it) }
            val mergedHab = mergeList("habitLogs", habMap) { o ->
                val item = HabitLog(
                    date = o.getString("date"),
                    status = o.getString("status"),
                    reflectionNote = o.optString("reflectionNote", ""),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
                item.date to (item.updatedAt to item)
            }
            if (mergedHab.isNotEmpty()) dao.upsertHabitLogs(mergedHab)

            val medMap = dao.getAllMediaItemsOnce().associate { it.id to (it.updatedAt to it) }
            val mergedMed = mergeList("mediaItems", medMap) { o ->
                val item = MediaItem(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    mediaType = o.optString("mediaType", "Anime"),
                    status = o.optString("status", "COMPLETED"),
                    completedEpisodes = o.optInt("completedEpisodes", 0),
                    totalEpisodes = o.optInt("totalEpisodes", 12),
                    rating = o.optInt("rating", 8),
                    notes = o.optString("notes", ""),
                    updatedAt = o.optLong("updatedAt", 0L)
                )
                item.id to (item.updatedAt to item)
            }
            if (mergedMed.isNotEmpty()) dao.upsertMediaItems(mergedMed)

            Result.success(MergeStats(updated, keptLocal, System.currentTimeMillis()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Performs a local cloud-vault snapshot sync (merging with any prior account vault file)
     * so offline-first edits are conflict-safely preserved and timestamped.
     */
    suspend fun syncAccountSnapshot(settings: UserSettings): Result<MergeStats> = withContext(Dispatchers.IO) {
        try {
            val syncDir = File(context.filesDir, "cloud_sync").apply { mkdirs() }
            val key = settings.googleAccountEmail.ifBlank { "local_vault" }.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val vaultFile = File(syncDir, "$key.json")

            var mergeStats = MergeStats(0, 0, System.currentTimeMillis())
            if (vaultFile.exists()) {
                val priorJson = vaultFile.readText()
                val merged = importAndMergeJson(priorJson)
                if (merged.isSuccess) {
                    mergeStats = merged.getOrThrow()
                }
            }
            val latestSnapshot = exportAllToJson(settings)
            vaultFile.writeText(latestSnapshot)
            Result.success(mergeStats.copy(syncedAtMillis = System.currentTimeMillis()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportAllToCsvBundle(): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""

        sb.appendLine("# SECTION: TODOS")
        sb.appendLine("id,title,category,priority,dueDate,isCompleted,notes")
        dao.getAllTodosOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.title)},${esc(it.category)},${esc(it.priority)},${esc(it.dueDate)},${it.isCompleted},${esc(it.notes)}")
        }

        sb.appendLine("\n# SECTION: CASHFLOW")
        sb.appendLine("id,date,type,partyOrItem,category,amount,notes")
        dao.getAllCashflowOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.date)},${esc(it.type)},${esc(it.partyOrItem)},${esc(it.category)},${it.amount},${esc(it.notes)}")
        }

        sb.appendLine("\n# SECTION: JAPAN_EXPENSES")
        sb.appendLine("id,dayLabel,storeName,productName,quantity,unitPriceYen,totalYen,totalEgp,locationScope")
        dao.getAllJapanExpensesOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.dayLabel)},${esc(it.storeName)},${esc(it.productName)},${it.quantity},${it.unitPriceYen},${it.totalYen},${it.totalEgp},${esc(it.locationScope)}")
        }

        sb.appendLine("\n# SECTION: FITNESS")
        sb.appendLine("id,date,heightCm,weightKg,bmi,bodyFatPercent,waterPercent,musclePercent,boneDensityKg,visceralFat,bmrKcal")
        dao.getAllFitnessRecordsOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.date)},${it.heightCm},${it.weightKg},${String.format(Locale.US, "%.1f", it.bmi)},${it.bodyFatPercent},${it.waterPercent},${it.musclePercent},${it.boneDensityKg},${it.visceralFat},${it.bmrKcal}")
        }

        sb.appendLine("\n# SECTION: TUTORING")
        sb.appendLine("id,dayOfWeek,startTime,endTime,studentName,subject,isFreeBlock,status,feeAmount")
        dao.getAllTutoringSessionsOnce().forEach {
            sb.appendLine("${esc(it.id)},${it.dayOfWeek},${esc(it.startTime)},${esc(it.endTime)},${esc(it.studentName)},${esc(it.subject)},${it.isFreeBlock},${esc(it.status)},${it.feeAmount}")
        }

        sb.appendLine("\n# SECTION: REVISION")
        sb.appendLine("id,date,dayLabel,subject,topic,durationMinutes,isCompleted")
        dao.getAllRevisionBlocksOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.date)},${esc(it.dayLabel)},${esc(it.subject)},${esc(it.topic)},${it.durationMinutes},${it.isCompleted}")
        }

        sb.appendLine("\n# SECTION: HABIT_LOGS")
        sb.appendLine("date,status,reflectionNote")
        dao.getAllHabitLogsOnce().forEach {
            sb.appendLine("${esc(it.date)},${esc(it.status)},${esc(it.reflectionNote)}")
        }

        sb.appendLine("\n# SECTION: MEDIA")
        sb.appendLine("id,title,mediaType,status,completedEpisodes,totalEpisodes,rating,notes")
        dao.getAllMediaItemsOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.title)},${esc(it.mediaType)},${esc(it.status)},${it.completedEpisodes},${it.totalEpisodes},${it.rating},${esc(it.notes)}")
        }
        sb.toString()
    }
}
