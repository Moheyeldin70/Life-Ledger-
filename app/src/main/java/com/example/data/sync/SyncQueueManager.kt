package com.example.data.sync

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.min

enum class SyncStatusState {
    OFFLINE,
    IDLE,
    SYNCING,
    SYNCED,
    PARTIAL_FAILURE,
    ERROR
}

data class SyncHealthSummary(
    val status: SyncStatusState = SyncStatusState.IDLE,
    val pendingCount: Int = 0,
    val failedCount: Int = 0,
    val lastSyncMillis: Long = 0L,
    val lastError: String? = null
)

data class PendingSyncOp(
    val id: String = UUID.randomUUID().toString(),
    val collection: String,
    val docId: String,
    val opType: String, // "UPSERT" or "DELETE"
    val attempts: Int = 0,
    val nextRetryAtMillis: Long = 0L,
    val lastError: String? = null,
    val enqueuedAtMillis: Long = System.currentTimeMillis()
)

data class SyncBatchResult(
    val succeeded: Int,
    val failed: Int,
    val firstError: String? = null,
    val syncedAtMillis: Long = System.currentTimeMillis()
)

/**
 * File-backed persistent offline sync retry queue with exponential backoff.
 * Ensures failed cloud writes are never silently dropped and prevents remote
 * snapshot reconciliation from deleting local records that still have pending
 * local upserts awaiting retry.
 */
class SyncQueueManager(
    private val queueDir: File
) {
    constructor(context: Context) : this(File(context.applicationContext.filesDir, "sync_queue"))

    private val queueFile: File
        get() = File(queueDir, "pending_ops.json")

    private val lock = Any()

    private val _health = MutableStateFlow(SyncHealthSummary())
    val health: StateFlow<SyncHealthSummary> = _health.asStateFlow()

    init {
        synchronized(lock) {
            cleanupStaleTempFiles()
            val ops = readOpsLocked()
            refreshHealthLocked(
                ops = ops,
                status = if (ops.isEmpty()) SyncStatusState.IDLE else SyncStatusState.PARTIAL_FAILURE,
                lastError = ops.firstOrNull { !it.lastError.isNullOrBlank() }?.lastError
            )
        }
    }

    fun getPendingOps(): List<PendingSyncOp> = synchronized(lock) {
        readOpsLocked()
    }

    fun getDueOps(nowMillis: Long = System.currentTimeMillis()): List<PendingSyncOp> = synchronized(lock) {
        readOpsLocked().filter { it.nextRetryAtMillis <= nowMillis }
    }

    fun pendingUpsertIds(collection: String): Set<String> = synchronized(lock) {
        readOpsLocked()
            .asSequence()
            .filter { it.collection == collection && it.opType == OP_UPSERT }
            .map { it.docId }
            .toSet()
    }

    fun pendingDeleteIds(collection: String): Set<String> = synchronized(lock) {
        readOpsLocked()
            .asSequence()
            .filter { it.collection == collection && it.opType == OP_DELETE }
            .map { it.docId }
            .toSet()
    }

    fun enqueue(
        collection: String,
        docId: String,
        opType: String,
        error: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ) = synchronized(lock) {
        val current = readOpsLocked().toMutableList()
        val existingIdx = current.indexOfFirst { it.collection == collection && it.docId == docId }
        val normalizedType = if (opType == OP_DELETE) OP_DELETE else OP_UPSERT
        val attempts = if (existingIdx >= 0) current[existingIdx].attempts + 1 else 1
        val delay = computeBackoffMillis(attempts)
        val updatedOp = PendingSyncOp(
            id = if (existingIdx >= 0) current[existingIdx].id else UUID.randomUUID().toString(),
            collection = collection,
            docId = docId,
            opType = normalizedType,
            attempts = attempts,
            nextRetryAtMillis = nowMillis + delay,
            lastError = error?.take(300),
            enqueuedAtMillis = if (existingIdx >= 0) current[existingIdx].enqueuedAtMillis else nowMillis
        )
        if (existingIdx >= 0) {
            current[existingIdx] = updatedOp
        } else {
            current.add(updatedOp)
        }
        writeOpsLocked(current)
        refreshHealthLocked(
            ops = current,
            status = SyncStatusState.PARTIAL_FAILURE,
            lastError = updatedOp.lastError
        )
    }

    fun markFailure(
        collection: String,
        docId: String,
        error: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) = synchronized(lock) {
        val current = readOpsLocked().toMutableList()
        val idx = current.indexOfFirst { it.collection == collection && it.docId == docId }
        if (idx >= 0) {
            val prev = current[idx]
            val nextAttempts = prev.attempts + 1
            current[idx] = prev.copy(
                attempts = nextAttempts,
                nextRetryAtMillis = nowMillis + computeBackoffMillis(nextAttempts),
                lastError = error?.take(300)
            )
            writeOpsLocked(current)
            refreshHealthLocked(
                ops = current,
                status = if (current.any { it.attempts >= MAX_SOFT_RETRY_WARNING }) {
                    SyncStatusState.ERROR
                } else {
                    SyncStatusState.PARTIAL_FAILURE
                },
                lastError = error?.take(300)
            )
        }
    }

    fun remove(collection: String, docId: String) = synchronized(lock) {
        val current = readOpsLocked()
        val filtered = current.filterNot { it.collection == collection && it.docId == docId }
        if (filtered.size != current.size) {
            writeOpsLocked(filtered)
            refreshHealthLocked(
                ops = filtered,
                status = if (filtered.isEmpty()) SyncStatusState.SYNCED else SyncStatusState.PARTIAL_FAILURE,
                lastError = filtered.firstOrNull { !it.lastError.isNullOrBlank() }?.lastError
            )
        }
    }

    fun clearAll() = synchronized(lock) {
        writeOpsLocked(emptyList())
        refreshHealthLocked(emptyList(), SyncStatusState.IDLE, null)
    }

    fun setStatus(status: SyncStatusState, lastSyncMillis: Long? = null, lastError: String? = null) =
        synchronized(lock) {
            val ops = readOpsLocked()
            _health.value = SyncHealthSummary(
                status = status,
                pendingCount = ops.size,
                failedCount = ops.count { it.attempts > 0 },
                lastSyncMillis = lastSyncMillis ?: _health.value.lastSyncMillis,
                lastError = lastError
            )
        }

    fun recordSuccessfulSync(nowMillis: Long = System.currentTimeMillis()) = synchronized(lock) {
        val ops = readOpsLocked()
        _health.value = SyncHealthSummary(
            status = if (ops.isEmpty()) SyncStatusState.SYNCED else SyncStatusState.PARTIAL_FAILURE,
            pendingCount = ops.size,
            failedCount = ops.count { it.attempts > 0 },
            lastSyncMillis = nowMillis,
            lastError = ops.firstOrNull { !it.lastError.isNullOrBlank() }?.lastError
        )
    }

    fun resetRetryTimersForImmediateFlush() = synchronized(lock) {
        val current = readOpsLocked().map { it.copy(nextRetryAtMillis = 0L) }
        writeOpsLocked(current)
    }

    private fun refreshHealthLocked(
        ops: List<PendingSyncOp>,
        status: SyncStatusState,
        lastError: String?
    ) {
        _health.value = _health.value.copy(
            status = status,
            pendingCount = ops.size,
            failedCount = ops.count { it.attempts > 0 },
            lastError = lastError
        )
    }

    private fun readOpsLocked(): List<PendingSyncOp> {
        val file = queueFile
        if (!file.exists()) return emptyList()
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        PendingSyncOp(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            collection = o.optString("collection"),
                            docId = o.optString("docId"),
                            opType = o.optString("opType", OP_UPSERT),
                            attempts = o.optInt("attempts", 0).coerceAtLeast(0),
                            nextRetryAtMillis = o.optLong("nextRetryAtMillis", 0L),
                            lastError = o.optString("lastError").ifBlank { null },
                            enqueuedAtMillis = o.optLong("enqueuedAtMillis", 0L)
                        )
                    )
                }
            }.filter { it.collection.isNotBlank() && it.docId.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun writeOpsLocked(ops: List<PendingSyncOp>) {
        if (!queueDir.exists()) queueDir.mkdirs()
        val arr = JSONArray()
        ops.forEach { op ->
            arr.put(
                JSONObject()
                    .put("id", op.id)
                    .put("collection", op.collection)
                    .put("docId", op.docId)
                    .put("opType", op.opType)
                    .put("attempts", op.attempts)
                    .put("nextRetryAtMillis", op.nextRetryAtMillis)
                    .put("lastError", op.lastError ?: "")
                    .put("enqueuedAtMillis", op.enqueuedAtMillis)
            )
        }
        val tmp = File(queueDir, "pending_ops.json.tmp")
        tmp.writeText(arr.toString(), Charsets.UTF_8)
        val target = queueFile
        if (target.exists() && !tmp.renameTo(target)) {
            target.writeText(arr.toString(), Charsets.UTF_8)
            tmp.delete()
        } else if (!target.exists()) {
            tmp.renameTo(target)
        }
    }

    private fun cleanupStaleTempFiles() {
        queueDir.listFiles { f -> f.name.endsWith(".tmp") }?.forEach { it.delete() }
    }

    companion object {
        const val OP_UPSERT = "UPSERT"
        const val OP_DELETE = "DELETE"
        const val MAX_BACKOFF_MILLIS = 300_000L
        const val BASE_BACKOFF_MILLIS = 2_000L
        private const val MAX_SOFT_RETRY_WARNING = 5

        fun computeBackoffMillis(attempts: Int): Long {
            val exp = attempts.coerceIn(0, 8)
            return min(MAX_BACKOFF_MILLIS, BASE_BACKOFF_MILLIS * (1L shl exp))
        }
    }
}
