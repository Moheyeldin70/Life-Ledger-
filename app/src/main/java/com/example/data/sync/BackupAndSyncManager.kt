package com.example.data.sync

import android.content.Context
import android.util.Base64
import com.example.data.local.LifeLedgerDao
import com.example.data.model.CashflowEntry
import com.example.data.model.FitnessRecord
import com.example.data.model.HabitLog
import com.example.data.model.JapanExpense
import com.example.data.model.MediaItem
import com.example.data.model.RevisionBlock
import com.example.data.model.TodoItem
import com.example.data.model.TutoringSession
import com.example.data.prefs.UserSettings
import com.example.ui.components.InputSanitizers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class MergeStats(
    val insertedOrUpdated: Int,
    val keptNewerLocal: Int,
    val syncedAtMillis: Long
)

data class AutoBackupMeta(
    val fileName: String,
    val createdAtMillis: Long,
    val sizeBytes: Long
)

data class CsvImportResult(
    val importedCount: Int,
    val skippedInvalidCount: Int
)

data class DataIntegrityReport(
    val duplicateTodoIds: List<String> = emptyList(),
    val duplicateCashflowIds: List<String> = emptyList(),
    val duplicateJapanIds: List<String> = emptyList(),
    val duplicateFitnessIds: List<String> = emptyList(),
    val duplicateRevisionIds: List<String> = emptyList(),
    val duplicateMediaIds: List<String> = emptyList(),
    val duplicateGoalIds: List<String> = emptyList(),
    val orphanCustomRowIds: List<String> = emptyList(),
    val orphanMilestoneIds: List<String> = emptyList(),
    val orphanGoalLogIds: List<String> = emptyList(),
    val invalidDateItems: List<String> = emptyList()
) {
    val duplicateCount: Int
        get() = duplicateTodoIds.size + duplicateCashflowIds.size + duplicateJapanIds.size +
            duplicateFitnessIds.size + duplicateRevisionIds.size + duplicateMediaIds.size +
            duplicateGoalIds.size

    val orphanCount: Int
        get() = orphanCustomRowIds.size + orphanMilestoneIds.size + orphanGoalLogIds.size

    val totalIssueCount: Int
        get() = duplicateCount + orphanCount + invalidDateItems.size
}

class BackupAndSyncManager(
    private val context: Context,
    private val dao: LifeLedgerDao
) {

    suspend fun exportAllToJson(settings: UserSettings): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("schemaVersion", 4)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("exportedAtIso", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
        root.put("userName", settings.userName)
        root.put("accountEmail", settings.googleAccountEmail)
        root.put("defaultCurrency", settings.defaultCurrency)

        root.put("todos", JSONArray().apply { dao.getAllTodosOnce().forEach { put(TrashCodec.todoToJson(it)) } })
        root.put("plannerBlocks", JSONArray().apply { dao.getAllPlannerBlocksOnce().forEach { put(TrashCodec.plannerToJson(it)) } })
        root.put("japanExpenses", JSONArray().apply { dao.getAllJapanExpensesOnce().forEach { put(TrashCodec.japanToJson(it)) } })
        root.put("cashflowEntries", JSONArray().apply { dao.getAllCashflowOnce().forEach { put(TrashCodec.cashflowToJson(it)) } })
        root.put("budgetRules", JSONArray().apply { dao.getAllBudgetRulesOnce().forEach { put(TrashCodec.budgetRuleToJson(it)) } })
        root.put("fitnessRecords", JSONArray().apply { dao.getAllFitnessRecordsOnce().forEach { put(TrashCodec.fitnessToJson(it)) } })
        root.put("tutoringSessions", JSONArray().apply { dao.getAllTutoringSessionsOnce().forEach { put(TrashCodec.tutoringToJson(it)) } })
        root.put("revisionBlocks", JSONArray().apply { dao.getAllRevisionBlocksOnce().forEach { put(TrashCodec.revisionToJson(it)) } })
        root.put("habitLogs", JSONArray().apply { dao.getAllHabitLogsOnce().forEach { put(TrashCodec.habitToJson(it)) } })
        root.put("mediaItems", JSONArray().apply { dao.getAllMediaItemsOnce().forEach { put(TrashCodec.mediaToJson(it)) } })
        root.put("customTrackerTables", JSONArray().apply { dao.getAllCustomTrackerTablesOnce().forEach { put(TrashCodec.customTableToJson(it)) } })
        root.put("customTrackerRows", JSONArray().apply { dao.getAllCustomTrackerRowsOnce().forEach { put(TrashCodec.customRowToJson(it)) } })
        root.put("goals", JSONArray().apply { dao.getAllGoalsOnce().forEach { put(TrashCodec.goalToJson(it)) } })
        root.put("goalMilestones", JSONArray().apply { dao.getAllGoalMilestonesOnce().forEach { put(TrashCodec.milestoneToJson(it)) } })
        root.put("goalProgressLogs", JSONArray().apply { dao.getAllGoalProgressLogsOnce().forEach { put(TrashCodec.goalLogToJson(it)) } })
        root.put("trashItems", JSONArray().apply {
            dao.getAllTrashItemsOnce().forEach { tr ->
                put(JSONObject().apply {
                    put("id", tr.id)
                    put("entityType", tr.entityType)
                    put("entityId", tr.entityId)
                    put("title", tr.title)
                    put("payloadJson", tr.payloadJson)
                    put("deletedAt", tr.deletedAt)
                })
            }
        })

        root.put("uiCustomization", JSONObject().apply {
            put("pinnedItemsJson", settings.pinnedItemsJson)
            put("showDashboardPinned", settings.showDashboardPinned)
            put("todoCategoriesJson", settings.todoCategoriesJson)
            put("plannerTagsJson", settings.plannerTagsJson)
            put("plannerViewTypesJson", settings.plannerViewTypesJson)
            put("todoSortMode", settings.todoSortMode.name)
            put("todoGroupMode", settings.todoGroupMode.name)
            put("todoViewStyle", settings.todoViewStyle.name)
            put("todoShowCompleted", settings.todoShowCompleted)
            put("todoCustomOrderJson", settings.todoCustomOrderJson)
            put("plannerSortMode", settings.plannerSortMode.name)
            put("plannerViewStyle", settings.plannerViewStyle.name)
            put("plannerShowCompleted", settings.plannerShowCompleted)
            put("plannerCustomOrderJson", settings.plannerCustomOrderJson)
            put("navTabOrderJson", settings.navTabOrderJson)
            put("navTabNamesJson", settings.navTabNamesJson)
            put("homeSectionOrderJson", settings.homeSectionOrderJson)
            put("homeSectionNamesJson", settings.homeSectionNamesJson)
            put("builtinTrackersOrderJson", settings.builtinTrackersOrderJson)
            put("builtinTrackersNamesJson", settings.builtinTrackersNamesJson)
            put("reportCustomTitlesJson", settings.reportCustomTitlesJson)
            put("savedAiPromptsJson", settings.savedAiPromptsJson)
        })

        root.toString(2)
    }

    /**
     * Conflict-safe timestamp merge: for every record ID (or date key for habit_logs),
     * keeps whichever version has the newer `updatedAt` timestamp.
     */
    suspend fun importAndMergeJson(
        jsonContent: String,
        onRestoreUiCustomization: (suspend (JSONObject) -> Unit)? = null
    ): Result<MergeStats> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(jsonContent)
            // Reject encrypted envelope if someone passed it directly to plain JSON merge
            if (root.optBoolean("encrypted", false) && root.has("ciphertext")) {
                return@withContext Result.failure(IllegalArgumentException("Encrypted backup requires password decryption"))
            }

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
            mergeList("todos", todoMap) { o ->
                val item = TrashCodec.todoFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertTodos(it) }

            val plannerMap = dao.getAllPlannerBlocksOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("plannerBlocks", plannerMap) { o ->
                val item = TrashCodec.plannerFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertPlannerBlocks(it) }

            val japanMap = dao.getAllJapanExpensesOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("japanExpenses", japanMap) { o ->
                val item = TrashCodec.japanFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertJapanExpenses(it) }

            val cfMap = dao.getAllCashflowOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("cashflowEntries", cfMap) { o ->
                val item = TrashCodec.cashflowFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertCashflowEntries(it) }

            val rulesMap = dao.getAllBudgetRulesOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("budgetRules", rulesMap) { o ->
                val item = TrashCodec.budgetRuleFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertBudgetRules(it) }

            val fitMap = dao.getAllFitnessRecordsOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("fitnessRecords", fitMap) { o ->
                val item = TrashCodec.fitnessFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertFitnessRecords(it) }

            val tutMap = dao.getAllTutoringSessionsOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("tutoringSessions", tutMap) { o ->
                val item = TrashCodec.tutoringFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertTutoringSessions(it) }

            val revMap = dao.getAllRevisionBlocksOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("revisionBlocks", revMap) { o ->
                val item = TrashCodec.revisionFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertRevisionBlocks(it) }

            val habMap = dao.getAllHabitLogsOnce().associate { it.date to (it.updatedAt to it) }
            mergeList("habitLogs", habMap) { o ->
                val item = TrashCodec.habitFromJson(o)
                item.date to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertHabitLogs(it) }

            val medMap = dao.getAllMediaItemsOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("mediaItems", medMap) { o ->
                val item = TrashCodec.mediaFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertMediaItems(it) }

            val customTableMap = dao.getAllCustomTrackerTablesOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("customTrackerTables", customTableMap) { o ->
                val item = TrashCodec.customTableFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertCustomTrackerTables(it) }

            val customRowMap = dao.getAllCustomTrackerRowsOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("customTrackerRows", customRowMap) { o ->
                val item = TrashCodec.customRowFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertCustomTrackerRows(it) }

            val goalMap = dao.getAllGoalsOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("goals", goalMap) { o ->
                val item = TrashCodec.goalFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertGoals(it) }

            val msMap = dao.getAllGoalMilestonesOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("goalMilestones", msMap) { o ->
                val item = TrashCodec.milestoneFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertGoalMilestones(it) }

            val logMap = dao.getAllGoalProgressLogsOnce().associate { it.id to (it.updatedAt to it) }
            mergeList("goalProgressLogs", logMap) { o ->
                val item = TrashCodec.goalLogFromJson(o)
                item.id to (item.updatedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertGoalProgressLogs(it) }

            val trashMap = dao.getAllTrashItemsOnce().associate { it.id to (it.deletedAt to it) }
            mergeList("trashItems", trashMap) { o ->
                val item = com.example.data.model.TrashItem(
                    id = o.getString("id"),
                    entityType = o.getString("entityType"),
                    entityId = o.getString("entityId"),
                    title = o.optString("title", ""),
                    payloadJson = o.getString("payloadJson"),
                    deletedAt = o.optLong("deletedAt", 0L)
                )
                item.id to (item.deletedAt to item)
            }.takeIf { it.isNotEmpty() }?.let { dao.upsertTrashItems(it) }

            val uiCustomization = root.optJSONObject("uiCustomization")
            if (uiCustomization != null && onRestoreUiCustomization != null) {
                onRestoreUiCustomization.invoke(uiCustomization)
            }

            Result.success(MergeStats(updated, keptLocal, System.currentTimeMillis()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Encrypted Backups (AES-256-GCM + PBKDF2WithHmacSHA256) ---

    suspend fun exportEncryptedBackup(settings: UserSettings, password: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (password.length < 4) {
                return@withContext Result.failure(IllegalArgumentException("Password must be at least 4 characters"))
            }
            val plainJson = exportAllToJson(settings)
            val random = SecureRandom()
            val salt = ByteArray(16).also { random.nextBytes(it) }
            val iv = ByteArray(12).also { random.nextBytes(it) }
            val keySpec = deriveAesKey(password, salt, PBKDF2_ITERATIONS)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
            val encryptedBytes = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

            val envelope = JSONObject().apply {
                put("format", "LIFELEDGER_ENCRYPTED_BACKUP")
                put("version", 1)
                put("encrypted", true)
                put("kdf", "PBKDF2WithHmacSHA256")
                put("iterations", PBKDF2_ITERATIONS)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                put("ciphertext", Base64.encodeToString(encryptedBytes, Base64.NO_WRAP))
                put("createdAt", System.currentTimeMillis())
            }
            Result.success(envelope.toString(2))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importEncryptedBackup(
        encryptedContent: String,
        password: String,
        onRestoreUiCustomization: (suspend (JSONObject) -> Unit)? = null
    ): Result<MergeStats> = withContext(Dispatchers.IO) {
        try {
            val env = JSONObject(encryptedContent)
            if (!env.optBoolean("encrypted", false)) {
                return@withContext importAndMergeJson(encryptedContent, onRestoreUiCustomization)
            }
            val iterations = env.optInt("iterations", PBKDF2_ITERATIONS).coerceIn(10_000, 500_000)
            val salt = Base64.decode(env.getString("salt"), Base64.DEFAULT)
            val iv = Base64.decode(env.getString("iv"), Base64.DEFAULT)
            val ciphertext = Base64.decode(env.getString("ciphertext"), Base64.DEFAULT)

            val keySpec = deriveAesKey(password, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
            val decryptedBytes = cipher.doFinal(ciphertext)
            val plainJson = String(decryptedBytes, Charsets.UTF_8)
            importAndMergeJson(plainJson, onRestoreUiCustomization)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Decryption failed: invalid password or corrupted backup", e))
        }
    }

    private fun deriveAesKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        val secret = factory.generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }

    // --- Automatic Local Backups ---

    private fun autoBackupDir(): File = File(context.filesDir, "auto_backups").apply { mkdirs() }

    suspend fun createAutoBackup(settings: UserSettings, reason: String = "auto"): Result<AutoBackupMeta> = withContext(Dispatchers.IO) {
        try {
            val dir = autoBackupDir()
            val now = System.currentTimeMillis()
            val safeReason = reason.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(16).ifBlank { "auto" }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(now))
            val file = File(dir, "backup_${stamp}_$safeReason.json")
            val json = exportAllToJson(settings)
            file.writeText(json)

            // Retain latest 12 auto-backups
            val sorted = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
            sorted.drop(12).forEach { it.delete() }

            Result.success(AutoBackupMeta(file.name, file.lastModified(), file.length()))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun listAutoBackups(): List<AutoBackupMeta> = withContext(Dispatchers.IO) {
        autoBackupDir()
            .listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?.map { AutoBackupMeta(it.name, it.lastModified(), it.length()) }
            ?: emptyList()
    }

    suspend fun restoreAutoBackup(
        fileName: String,
        onRestoreUiCustomization: (suspend (JSONObject) -> Unit)? = null
    ): Result<MergeStats> = withContext(Dispatchers.IO) {
        val file = File(autoBackupDir(), fileName)
        if (!file.exists()) return@withContext Result.failure(IllegalArgumentException("Backup file not found"))
        importAndMergeJson(file.readText(), onRestoreUiCustomization)
    }

    // --- Cloud Sync Snapshot ---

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

    // --- CSV Export & Import ---

    suspend fun exportAllToCsvBundle(): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        fun esc(s: String): String = "\"${s.replace("\"", "\"\"")}\""

        sb.appendLine("# SECTION: TODOS")
        sb.appendLine("id,title,category,priority,dueDate,isCompleted,notes")
        dao.getAllTodosOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.title)},${esc(it.category)},${esc(it.priority)},${esc(it.dueDate)},${it.isCompleted},${esc(it.notes)}")
        }

        sb.appendLine("\n# SECTION: CASHFLOW")
        sb.appendLine("id,date,type,partyOrItem,category,amount,currency,notes")
        dao.getAllCashflowOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.date)},${esc(it.type)},${esc(it.partyOrItem)},${esc(it.category)},${it.amount},${esc(it.currency)},${esc(it.notes)}")
        }

        sb.appendLine("\n# SECTION: JAPAN_EXPENSES")
        sb.appendLine("id,dayLabel,storeName,productName,quantity,unitPrice,totalPrimary,totalSecondary,primaryCurrency,secondaryCurrency,locationScope")
        dao.getAllJapanExpensesOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.dayLabel)},${esc(it.storeName)},${esc(it.productName)},${it.quantity},${it.unitPriceYen},${it.totalYen},${it.totalEgp},${esc(it.primaryCurrency)},${esc(it.secondaryCurrency)},${esc(it.locationScope)}")
        }

        sb.appendLine("\n# SECTION: FITNESS")
        sb.appendLine("id,date,heightCm,weightKg,bmi,bodyFatPercent,waterPercent,musclePercent,boneDensityKg,visceralFat,bmrKcal")
        dao.getAllFitnessRecordsOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.date)},${it.heightCm},${it.weightKg},${String.format(Locale.US, "%.1f", it.bmi)},${it.bodyFatPercent},${it.waterPercent},${it.musclePercent},${it.boneDensityKg},${it.visceralFat},${it.bmrKcal}")
        }

        sb.appendLine("\n# SECTION: TUTORING")
        sb.appendLine("id,dayOfWeek,startTime,endTime,studentName,subject,isFreeBlock,status,feeAmount,currency")
        dao.getAllTutoringSessionsOnce().forEach {
            sb.appendLine("${esc(it.id)},${it.dayOfWeek},${esc(it.startTime)},${esc(it.endTime)},${esc(it.studentName)},${esc(it.subject)},${it.isFreeBlock},${esc(it.status)},${it.feeAmount},${esc(it.currency)}")
        }

        sb.appendLine("\n# SECTION: REVISION")
        sb.appendLine("id,date,dayLabel,subject,topic,durationMinutes,isCompleted")
        dao.getAllRevisionBlocksOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.date)},${esc(it.dayLabel)},${esc(it.subject)},${esc(it.topic)},${it.durationMinutes},${it.isCompleted}")
        }

        sb.appendLine("\n# SECTION: HABIT_LOGS")
        sb.appendLine("date,status,timeStr,habitType,sourceOrWebsite,reflectionNote")
        dao.getAllHabitLogsOnce().forEach {
            sb.appendLine("${esc(it.date)},${esc(it.status)},${esc(it.timeStr)},${esc(it.habitType)},${esc(it.sourceOrWebsite)},${esc(it.reflectionNote)}")
        }

        sb.appendLine("\n# SECTION: MEDIA")
        sb.appendLine("id,title,mediaType,status,completedEpisodes,totalEpisodes,rating,startDate,finishDate,notes")
        dao.getAllMediaItemsOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.title)},${esc(it.mediaType)},${esc(it.status)},${it.completedEpisodes},${it.totalEpisodes},${it.rating},${esc(it.startDate)},${esc(it.finishDate)},${esc(it.notes)}")
        }

        sb.appendLine("\n# SECTION: GOALS")
        sb.appendLine("id,title,category,currentValue,targetValue,unit,deadline,isCompleted")
        dao.getAllGoalsOnce().forEach {
            sb.appendLine("${esc(it.id)},${esc(it.title)},${esc(it.category)},${it.currentValue},${it.targetValue},${esc(it.unit)},${esc(it.deadline)},${it.isCompleted}")
        }

        sb.appendLine("\n# SECTION: CUSTOM_TRACKERS")
        sb.appendLine("tableId,tableTitle,rowId,dateOrGroup,cellsJson,numericValue,checked,notes")
        val tableNames = dao.getAllCustomTrackerTablesOnce().associate { it.id to it.title }
        dao.getAllCustomTrackerRowsOnce().forEach {
            sb.appendLine("${esc(it.tableId)},${esc(tableNames[it.tableId] ?: "")},${esc(it.id)},${esc(it.dateOrGroup)},${esc(it.cellsJson)},${it.numericValue},${it.checked},${esc(it.notes)}")
        }
        sb.toString()
    }

    suspend fun importCsvRecords(csvContent: String): Result<CsvImportResult> = withContext(Dispatchers.IO) {
        try {
            val lines = csvContent.lines()
            var currentSection = ""
            var headers: List<String> = emptyList()
            var imported = 0
            var skipped = 0
            val now = System.currentTimeMillis()

            val todos = mutableListOf<TodoItem>()
            val cashflows = mutableListOf<CashflowEntry>()
            val japans = mutableListOf<JapanExpense>()
            val fitness = mutableListOf<FitnessRecord>()
            val tutoring = mutableListOf<TutoringSession>()
            val revisions = mutableListOf<RevisionBlock>()
            val habits = mutableListOf<HabitLog>()
            val media = mutableListOf<MediaItem>()

            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isBlank()) continue
                if (line.startsWith("# SECTION:")) {
                    currentSection = line.removePrefix("# SECTION:").trim().uppercase(Locale.US)
                    headers = emptyList()
                    continue
                }
                val cols = parseCsvLine(line)
                if (headers.isEmpty()) {
                    headers = cols.map { it.trim().lowercase(Locale.US) }
                    if (currentSection.isBlank()) {
                        currentSection = inferSectionFromHeaders(headers)
                    }
                    continue
                }
                fun col(name: String, idxFallback: Int = -1): String {
                    val idx = headers.indexOf(name.lowercase(Locale.US))
                    val useIdx = if (idx >= 0) idx else idxFallback
                    return cols.getOrElse(useIdx) { "" }.trim()
                }
                when (currentSection) {
                    "TODOS" -> {
                        val title = col("title", 1)
                        if (title.isBlank()) { skipped++; continue }
                        val due = col("duedate", 4)
                        if (due.isNotBlank() && !InputSanitizers.isValidIsoDate(due)) { skipped++; continue }
                        todos.add(
                            TodoItem(
                                id = col("id", 0).ifBlank { java.util.UUID.randomUUID().toString() },
                                title = title,
                                category = col("category", 2).ifBlank { "Personal" },
                                priority = col("priority", 3).ifBlank { "Medium" },
                                dueDate = due,
                                isCompleted = col("iscompleted", 5).equals("true", true),
                                notes = col("notes", 6),
                                updatedAt = now
                            )
                        )
                        imported++
                    }
                    "CASHFLOW" -> {
                        val date = col("date", 1)
                        val amount = col("amount", 5).toDoubleOrNull()
                        val party = col("partyoritem", 3)
                        if (!InputSanitizers.isValidIsoDate(date) || amount == null || party.isBlank()) {
                            skipped++; continue
                        }
                        cashflows.add(
                            CashflowEntry(
                                id = col("id", 0).ifBlank { java.util.UUID.randomUUID().toString() },
                                date = date,
                                type = col("type", 2).uppercase(Locale.US).takeIf { it == "INCOME" || it == "EXPENSE" } ?: "EXPENSE",
                                partyOrItem = party,
                                category = col("category", 4).ifBlank { "General" },
                                amount = amount,
                                currency = col("currency", 6).ifBlank { "EGP" },
                                notes = col("notes", 7),
                                updatedAt = now
                            )
                        )
                        imported++
                    }
                    "JAPAN_EXPENSES" -> {
                        val product = col("productname", 3)
                        val price = col("unitprice", 5).toDoubleOrNull() ?: col("unitpriceyen", 5).toDoubleOrNull()
                        if (product.isBlank() || price == null) { skipped++; continue }
                        japans.add(
                            JapanExpense(
                                id = col("id", 0).ifBlank { java.util.UUID.randomUUID().toString() },
                                dayLabel = col("daylabel", 1).ifBlank { "Day 1" },
                                storeName = col("storename", 2),
                                productName = product,
                                quantity = (col("quantity", 4).toIntOrNull() ?: 1).coerceAtLeast(1),
                                unitPriceYen = price,
                                primaryCurrency = col("primarycurrency", 8).ifBlank { "JPY" },
                                secondaryCurrency = col("secondarycurrency", 9).ifBlank { "EGP" },
                                locationScope = col("locationscope", 10).ifBlank { "JAPAN" },
                                updatedAt = now
                            )
                        )
                        imported++
                    }
                    "FITNESS" -> {
                        val date = col("date", 1)
                        val weight = col("weightkg", 3).toDoubleOrNull()
                        if (!InputSanitizers.isValidIsoDate(date) || weight == null || weight <= 0.0) {
                            skipped++; continue
                        }
                        fitness.add(
                            FitnessRecord(
                                id = col("id", 0).ifBlank { java.util.UUID.randomUUID().toString() },
                                date = date,
                                heightCm = col("heightcm", 2).toDoubleOrNull() ?: 0.0,
                                weightKg = weight,
                                bodyFatPercent = col("bodyfatpercent", 5).toDoubleOrNull() ?: 0.0,
                                waterPercent = col("waterpercent", 6).toDoubleOrNull() ?: 0.0,
                                musclePercent = col("musclepercent", 7).toDoubleOrNull() ?: 0.0,
                                boneDensityKg = col("bonedensitykg", 8).toDoubleOrNull() ?: 0.0,
                                visceralFat = col("visceralfat", 9).toDoubleOrNull() ?: 0.0,
                                bmrKcal = col("bmrkcal", 10).toIntOrNull() ?: 0,
                                updatedAt = now
                            )
                        )
                        imported++
                    }
                    "TUTORING" -> {
                        val start = col("starttime", 2)
                        val end = col("endtime", 3)
                        if (start.isBlank() || end.isBlank()) { skipped++; continue }
                        tutoring.add(
                            TutoringSession(
                                id = col("id", 0).ifBlank { java.util.UUID.randomUUID().toString() },
                                dayOfWeek = (col("dayofweek", 1).toIntOrNull() ?: 0).coerceIn(0, 6),
                                startTime = start,
                                endTime = end,
                                studentName = col("studentname", 4),
                                subject = col("subject", 5),
                                isFreeBlock = col("isfreeblock", 6).equals("true", true),
                                status = col("status", 7).ifBlank { "UPCOMING" },
                                feeAmount = col("feeamount", 8).toDoubleOrNull() ?: 0.0,
                                currency = col("currency", 9).ifBlank { "EGP" },
                                updatedAt = now
                            )
                        )
                        imported++
                    }
                    "REVISION" -> {
                        val date = col("date", 1)
                        val subject = col("subject", 3)
                        if (!InputSanitizers.isValidIsoDate(date) || subject.isBlank()) { skipped++; continue }
                        revisions.add(
                            RevisionBlock(
                                id = col("id", 0).ifBlank { java.util.UUID.randomUUID().toString() },
                                date = date,
                                dayLabel = col("daylabel", 2),
                                subject = subject,
                                topic = col("topic", 4),
                                durationMinutes = (col("durationminutes", 5).toIntOrNull() ?: 60).coerceAtLeast(1),
                                isCompleted = col("iscompleted", 6).equals("true", true),
                                updatedAt = now
                            )
                        )
                        imported++
                    }
                    "HABIT_LOGS" -> {
                        val date = col("date", 0)
                        val status = col("status", 1).uppercase(Locale.US)
                        if (!InputSanitizers.isValidIsoDate(date) || status !in listOf("CLEAN", "RELAPSE")) {
                            skipped++; continue
                        }
                        habits.add(
                            HabitLog(
                                date = date,
                                status = status,
                                timeStr = col("timestr", 2),
                                habitType = col("habittype", 3),
                                sourceOrWebsite = col("sourceorwebsite", 4),
                                reflectionNote = col("reflectionnote", 5),
                                updatedAt = now
                            )
                        )
                        imported++
                    }
                    "MEDIA" -> {
                        val title = col("title", 1)
                        if (title.isBlank()) { skipped++; continue }
                        media.add(
                            MediaItem(
                                id = col("id", 0).ifBlank { java.util.UUID.randomUUID().toString() },
                                title = title,
                                mediaType = col("mediatype", 2).ifBlank { "Anime" },
                                status = col("status", 3).ifBlank { "COMPLETED" },
                                completedEpisodes = col("completedepisodes", 4).toIntOrNull() ?: 0,
                                totalEpisodes = col("totalepisodes", 5).toIntOrNull() ?: 0,
                                rating = (col("rating", 6).toIntOrNull() ?: 0).coerceIn(0, 10),
                                startDate = col("startdate", 7),
                                finishDate = col("finishdate", 8),
                                notes = col("notes", 9),
                                updatedAt = now
                            )
                        )
                        imported++
                    }
                    else -> skipped++
                }
            }

            if (todos.isNotEmpty()) dao.upsertTodos(todos)
            if (cashflows.isNotEmpty()) dao.upsertCashflowEntries(cashflows)
            if (japans.isNotEmpty()) dao.upsertJapanExpenses(japans)
            if (fitness.isNotEmpty()) dao.upsertFitnessRecords(fitness)
            if (tutoring.isNotEmpty()) dao.upsertTutoringSessions(tutoring)
            if (revisions.isNotEmpty()) dao.upsertRevisionBlocks(revisions)
            if (habits.isNotEmpty()) dao.upsertHabitLogs(habits)
            if (media.isNotEmpty()) dao.upsertMediaItems(media)

            Result.success(CsvImportResult(imported, skipped))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun inferSectionFromHeaders(headers: List<String>): String = when {
        "partyoritem" in headers && "amount" in headers -> "CASHFLOW"
        "weightkg" in headers -> "FITNESS"
        "productname" in headers -> "JAPAN_EXPENSES"
        "subject" in headers && "topic" in headers -> "REVISION"
        "mediatype" in headers -> "MEDIA"
        "habitType".lowercase(Locale.US) in headers || ("status" in headers && "timestr" in headers) -> "HABIT_LOGS"
        "studentname" in headers -> "TUTORING"
        "title" in headers && "priority" in headers -> "TODOS"
        else -> ""
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    current.append('"')
                    i += 2
                    continue
                }
                inQuotes = !inQuotes
            } else if (ch == ',' && !inQuotes) {
                result.add(current.toString())
                current.clear()
            } else {
                current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    // --- Data Integrity & Duplicate Scanner ---

    suspend fun runDataIntegrityCheck(): DataIntegrityReport = withContext(Dispatchers.IO) {
        val todos = dao.getAllTodosOnce().sortedByDescending { it.updatedAt }
        val cashflow = dao.getAllCashflowOnce().sortedByDescending { it.updatedAt }
        val japan = dao.getAllJapanExpensesOnce().sortedByDescending { it.updatedAt }
        val fitness = dao.getAllFitnessRecordsOnce().sortedByDescending { it.updatedAt }
        val revision = dao.getAllRevisionBlocksOnce().sortedByDescending { it.updatedAt }
        val media = dao.getAllMediaItemsOnce().sortedByDescending { it.updatedAt }
        val goals = dao.getAllGoalsOnce().sortedByDescending { it.updatedAt }
        val tables = dao.getAllCustomTrackerTablesOnce().map { it.id }.toSet()
        val rows = dao.getAllCustomTrackerRowsOnce()
        val goalIds = goals.map { it.id }.toSet()
        val milestones = dao.getAllGoalMilestonesOnce()
        val logs = dao.getAllGoalProgressLogsOnce()

        fun <T> findDupIds(items: List<T>, keyFn: (T) -> String, idFn: (T) -> String): List<String> {
            val seen = HashSet<String>()
            val dups = mutableListOf<String>()
            items.forEach { item ->
                val k = keyFn(item).lowercase(Locale.US).trim()
                if (!seen.add(k)) dups.add(idFn(item))
            }
            return dups
        }

        val dupTodos = findDupIds(todos, { "${it.title}|${it.dueDate}|${it.category}" }, { it.id })
        val dupCash = findDupIds(cashflow, { "${it.date}|${it.type}|${it.partyOrItem}|${it.amount}|${it.currency}" }, { it.id })
        val dupJapan = findDupIds(japan, { "${it.dayLabel}|${it.storeName}|${it.productName}|${it.unitPriceYen}|${it.quantity}" }, { it.id })
        val dupFit = findDupIds(fitness, { "${it.date}|${it.weightKg}|${it.bodyFatPercent}" }, { it.id })
        val dupRev = findDupIds(revision, { "${it.date}|${it.subject}|${it.topic}" }, { it.id })
        val dupMed = findDupIds(media, { "${it.title}|${it.mediaType}" }, { it.id })
        val dupGoals = findDupIds(goals, { "${it.title}|${it.category}|${it.deadline}" }, { it.id })

        val orphanRows = rows.filter { it.tableId !in tables }.map { it.id }
        val orphanMs = milestones.filter { it.goalId !in goalIds }.map { it.id }
        val orphanLogs = logs.filter { it.goalId !in goalIds }.map { it.id }

        val badDates = mutableListOf<String>()
        todos.filter { it.dueDate.isNotBlank() && !InputSanitizers.isValidIsoDate(it.dueDate) }
            .forEach { badDates.add("Todo: ${it.title} (${it.dueDate})") }
        cashflow.filter { !InputSanitizers.isValidIsoDate(it.date) }
            .forEach { badDates.add("Cashflow: ${it.partyOrItem} (${it.date})") }
        fitness.filter { !InputSanitizers.isValidIsoDate(it.date) }
            .forEach { badDates.add("Fitness: ${it.date}") }
        goals.filter { it.deadline.isNotBlank() && !InputSanitizers.isValidIsoDate(it.deadline) }
            .forEach { badDates.add("Goal: ${it.title} (${it.deadline})") }

        DataIntegrityReport(
            duplicateTodoIds = dupTodos,
            duplicateCashflowIds = dupCash,
            duplicateJapanIds = dupJapan,
            duplicateFitnessIds = dupFit,
            duplicateRevisionIds = dupRev,
            duplicateMediaIds = dupMed,
            duplicateGoalIds = dupGoals,
            orphanCustomRowIds = orphanRows,
            orphanMilestoneIds = orphanMs,
            orphanGoalLogIds = orphanLogs,
            invalidDateItems = badDates
        )
    }

    suspend fun repairIntegrityIssues(report: DataIntegrityReport): Int = withContext(Dispatchers.IO) {
        var fixed = 0
        report.duplicateTodoIds.forEach { dao.deleteTodo(it); fixed++ }
        report.duplicateCashflowIds.forEach { dao.deleteCashflowEntry(it); fixed++ }
        report.duplicateJapanIds.forEach { dao.deleteJapanExpense(it); fixed++ }
        report.duplicateFitnessIds.forEach { dao.deleteFitnessRecord(it); fixed++ }
        report.duplicateRevisionIds.forEach { dao.deleteRevisionBlock(it); fixed++ }
        report.duplicateMediaIds.forEach { dao.deleteMediaItem(it); fixed++ }
        report.duplicateGoalIds.forEach {
            dao.deleteMilestonesForGoal(it)
            dao.deleteProgressLogsForGoal(it)
            dao.deleteGoal(it)
            fixed++
        }
        report.orphanCustomRowIds.forEach { dao.deleteCustomTrackerRow(it); fixed++ }
        report.orphanMilestoneIds.forEach { dao.deleteGoalMilestone(it); fixed++ }
        report.orphanGoalLogIds.forEach { dao.deleteGoalProgressLog(it); fixed++ }
        fixed
    }

    companion object {
        private const val PBKDF2_ITERATIONS = 65_536
    }
}
