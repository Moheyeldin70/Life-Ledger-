package com.example.ai

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

data class RecordedAudio(
    val bytes: ByteArray,
    val mimeType: String = "audio/mp4",
    val durationMillis: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RecordedAudio) return false
        return mimeType == other.mimeType && durationMillis == other.durationMillis && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + durationMillis.hashCode()
        return result
    }
}

/**
 * Lightweight MPEG-4 / AAC voice recorder writing temporarily to cacheDir.
 * Always deletes the temporary file once audio bytes are read or cancelled.
 */
class VoiceRecorder(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMillis: Long = 0L

    val isRecording: Boolean
        get() = recorder != null

    fun start(): Result<Unit> {
        if (recorder != null) return Result.success(Unit)
        return runCatching {
            val file = File.createTempFile("voice_note_", ".m4a", context.cacheDir)
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(16_000)
            mr.setAudioEncodingBitRate(64_000)
            mr.setAudioChannels(1)
            mr.setMaxDuration(MAX_RECORDING_DURATION_MS)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            outputFile = file
            startedAtMillis = System.currentTimeMillis()
        }.onFailure { err ->
            Log.e(TAG, "Failed to start voice recording", err)
            cleanup()
        }
    }

    fun stopAndRead(): Result<RecordedAudio> {
        val mr = recorder ?: return Result.failure(IllegalStateException("No active recording"))
        val file = outputFile
        val elapsed = (System.currentTimeMillis() - startedAtMillis).coerceAtLeast(0L)
        recorder = null
        outputFile = null
        startedAtMillis = 0L

        return try {
            try {
                mr.stop()
            } catch (e: RuntimeException) {
                // MediaRecorder.stop throws RuntimeException on ultra-short (<300ms) or empty clips
                Log.w(TAG, "Recording stopped with no usable frames", e)
                file?.delete()
                return Result.failure(IllegalStateException("Recording was too short. Please try again.", e))
            } finally {
                runCatching { mr.reset() }
                runCatching { mr.release() }
            }

            if (file == null || !file.exists()) {
                return Result.failure(IllegalStateException("Audio file missing."))
            }
            val bytes = file.readBytes()
            if (bytes.isEmpty()) {
                return Result.failure(IllegalStateException("Recorded audio is empty."))
            }
            if (bytes.size > MAX_INLINE_AUDIO_BYTES) {
                return Result.failure(IllegalArgumentException("Audio clip exceeds the 18 MB limit."))
            }
            Result.success(RecordedAudio(bytes = bytes, mimeType = "audio/mp4", durationMillis = elapsed))
        } catch (e: Exception) {
            Log.e(TAG, "Failed reading recorded audio", e)
            Result.failure(e)
        } finally {
            runCatching { file?.delete() }
        }
    }

    fun cancel() {
        cleanup()
    }

    private fun cleanup() {
        val mr = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        startedAtMillis = 0L
        if (mr != null) {
            runCatching { mr.stop() }
            runCatching { mr.reset() }
            runCatching { mr.release() }
        }
        runCatching { file?.delete() }
    }

    companion object {
        private const val TAG = "VoiceRecorder"
        const val MAX_RECORDING_DURATION_MS = 180_000 // 3 minutes
        const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024 // < 20 MB Gemini inline limit
    }
}
