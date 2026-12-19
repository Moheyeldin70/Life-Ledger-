package com.example.ai

import com.example.data.prefs.AiModulePermissions
import com.example.data.prefs.AppLanguage
import com.example.domain.LifeIntelligenceEngine
import com.example.ui.LifeLedgerUiState
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiActionProposal(
    val id: String = UUID.randomUUID().toString(),
    val actionType: String, // ADD_TODO, ADD_CASHFLOW, ADD_GOAL, ADD_FITNESS, ADD_REVISION
    val title: String,
    val summary: String,
    val category: String = "Personal",
    val amount: Double = 0.0,
    val entryType: String = "EXPENSE",
    val date: String = "",
    val targetValue: Double = 100.0,
    val unit: String = "%",
    val weightKg: Double = 0.0,
    val subject: String = "",
    val durationMinutes: Int = 60
)

sealed interface AiBriefUiState {
    data object Idle : AiBriefUiState
    data object Loading : AiBriefUiState
    data class Streaming(val partialText: String) : AiBriefUiState
    data class Success(val text: String, val generatedAtMillis: Long = System.currentTimeMillis()) : AiBriefUiState
    data class Error(val message: String) : AiBriefUiState
}

class LifeLedgerAiService {

    companion object {
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val MAX_INLINE_AUDIO_BYTES = 18 * 1024 * 1024
        private val PROPOSAL_REGEX = Regex("\\[ACTION_PROPOSAL]\\s*([\\[{][\\s\\S]*?[\\]}])\\s*\\[/ACTION_PROPOSAL]")
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")

        fun validateAudioPayload(audioBytes: ByteArray, mimeType: String): Result<Unit> {
            if (audioBytes.isEmpty()) {
                return Result.failure(IllegalArgumentException("Audio recording is empty."))
            }
            if (audioBytes.size > MAX_INLINE_AUDIO_BYTES) {
                return Result.failure(IllegalArgumentException("Audio recording exceeds the 18 MB limit."))
            }
            if (!mimeType.startsWith("audio/")) {
                return Result.failure(IllegalArgumentException("Unsupported audio MIME type: $mimeType"))
            }
            return Result.success(Unit)
        }

        fun buildTranscriptionPrompt(language: AppLanguage): String {
            val langHint = when (language) {
                AppLanguage.EN -> "English (or the exact language spoken in the audio)"
                AppLanguage.AR -> "Arabic (العربية) if Arabic is spoken, otherwise the exact spoken language"
                AppLanguage.JA -> "Japanese using natural Kanji/Kana (never Romaji) if Japanese is spoken, otherwise the exact spoken language"
                AppLanguage.FR -> "French (Français) if French is spoken, otherwise the exact spoken language"
                AppLanguage.ES -> "Spanish (Español) if Spanish is spoken, otherwise the exact spoken language"
                AppLanguage.DE -> "German (Deutsch) if German is spoken, otherwise the exact spoken language"
                AppLanguage.TR -> "Turkish (Türkçe) if Turkish is spoken, otherwise the exact spoken language"
                AppLanguage.ZH -> "Simplified Chinese using Hanzi (never Pinyin) if Chinese is spoken, otherwise the exact spoken language"
            }
            return "Transcribe the spoken words in this audio accurately with natural punctuation. " +
                "Preferred language context: $langHint. " +
                "Return ONLY the transcribed text with no intro, quotes, timestamps, or commentary. " +
                "If the audio contains no intelligible speech, return an empty response."
        }

        fun parseActionProposals(rawText: String): Pair<String, List<AiActionProposal>> {
            val matches = PROPOSAL_REGEX.findAll(rawText).toList()
            if (matches.isEmpty()) return rawText.trim() to emptyList()
            var cleanText = rawText
            val proposals = mutableListOf<AiActionProposal>()
            val seenFingerprints = mutableSetOf<String>()
            matches.forEach { match ->
                cleanText = cleanText.replace(match.value, "")
                AiProposalValidator.parseAndValidateJson(match.groupValues[1]).forEach { valid ->
                    val fp = AiProposalValidator.fingerprint(valid)
                    if (seenFingerprints.add(fp)) proposals.add(valid)
                }
            }
            return cleanText.trim() to proposals
        }

        fun parseActionProposal(rawText: String): Pair<String, AiActionProposal?> {
            val (clean, list) = parseActionProposals(rawText)
            return clean to list.firstOrNull()
        }

        fun formatAiErrorMessage(t: Throwable): String {
            val raw = t.localizedMessage?.takeIf { it.isNotBlank() }
                ?: t.message?.takeIf { it.isNotBlank() }
                ?: t::class.java.simpleName
            val lower = raw.lowercase(Locale.US)
            return when {
                "app check" in lower ->
                    "$raw\nConfirm Firebase setup to refresh App Check tokens, or use the signed release build on a physical device."
                else -> raw
            }
        }
    }

    private val systemPrompt: Content by lazy {
        content {
            text(
                "You are LifeLedger's personal intelligence assistant across productivity, finance, goals, study, fitness, and habits. " +
                    "Be concise, practical, accurate, and transparent. Base every answer strictly on the provided metrics; never fabricate statistics or state numbers for hidden/denied modules. " +
                    "Always respond in the exact language requested by the user's workspace settings (never Romaji for Japanese, never Pinyin for Chinese). " +
                    "If the user asks to log, add, or create a record (a task, expense/income, goal, weight entry, or study revision block), NEVER claim it is already saved; instead include ONE valid JSON proposal at the very end wrapped inside [ACTION_PROPOSAL]...[/ACTION_PROPOSAL] with fields: " +
                    "actionType (ADD_TODO|ADD_CASHFLOW|ADD_GOAL|ADD_FITNESS|ADD_REVISION), title, summary, category, amount, entryType (INCOME|EXPENSE), date (yyyy-MM-dd), targetValue, unit, weightKg, subject, durationMinutes."
            )
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.5f
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = systemPrompt
        )
    }

    private val transcriptionSystemPrompt: Content by lazy {
        content {
            text(
                "You are a precise speech-to-text transcription engine. " +
                    "Output only the exact words spoken with clean punctuation. " +
                    "Do not answer questions, do not add explanations, and do not wrap output in quotes or markdown."
            )
        }
    }

    private val primaryTranscriberModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = transcriptionSystemPrompt
        )
    }

    private val fallbackTranscriberModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = transcriptionSystemPrompt
        )
    }

    fun streamTranscribeAudio(
        audioBytes: ByteArray,
        mimeType: String = "audio/mp4",
        language: AppLanguage = AppLanguage.EN
    ): Flow<String> = flow {
        validateAudioPayload(audioBytes, mimeType).getOrThrow()
        val promptContent = content {
            inlineData(audioBytes, mimeType)
            text(buildTranscriptionPrompt(language))
        }
        streamWithFailover(
            primaryBlock = { primaryTranscriberModel.generateContentStream(promptContent) },
            fallbackBlock = { fallbackTranscriberModel.generateContentStream(promptContent) },
            collector = { chunk -> emit(chunk) }
        )
    }

    fun streamDailyBrief(state: LifeLedgerUiState): Flow<String> = flow {
        val langName = languageDirective(state.settings.language)
        val contextSummary = buildWorkspaceContextSummary(state, state.settings.aiPermissions)
        val prompt = buildString {
            appendLine("Generate a crisp, actionable 'Daily Brief' in $langName for the user.")
            appendLine("Include:")
            appendLine("1) Top 2-3 priorities for today (tasks, goals, revision, or tutoring) using only permitted modules.")
            appendLine("2) Quick financial, fitness, or streak pulse if permitted.")
            appendLine("3) One short motivating suggestion grounded in their real numbers.")
            appendLine("Keep it under 160 words. Do not output any [ACTION_PROPOSAL] block for a brief.")
            appendLine()
            appendLine("Workspace Snapshot:")
            appendLine(contextSummary)
        }
        streamWithFailover(
            primaryBlock = { primaryModel.generateContentStream(prompt) },
            fallbackBlock = { fallbackModel.generateContentStream(prompt) },
            collector = { chunk -> emit(chunk) }
        )
    }

    fun streamChatReply(
        history: List<AiChatMessage>,
        userPrompt: String,
        state: LifeLedgerUiState,
        includeWorkspaceContext: Boolean
    ): Flow<String> = flow {
        val langName = languageDirective(state.settings.language)
        // Ensure strict user/model role alternation and start with a user turn
        val filtered = history.filter { it.text.isNotBlank() }.takeLast(12)
        val normalized = mutableListOf<AiChatMessage>()
        filtered.forEach { msg ->
            if (normalized.isEmpty() && !msg.isUser) return@forEach
            val last = normalized.lastOrNull()
            if (last != null && last.isUser == msg.isUser) {
                normalized[normalized.lastIndex] = last.copy(text = "${last.text}\n${msg.text}")
            } else {
                normalized.add(msg)
            }
        }
        // Keep trailing turn as model before sending the new user message
        if (normalized.lastOrNull()?.isUser == true) {
            normalized.removeAt(normalized.lastIndex)
        }
        val pastTurns = normalized.map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }
        val contextualUserMessage = buildString {
            appendLine("[Respond in $langName]")
            if (includeWorkspaceContext) {
                appendLine("[Live Permitted Workspace Metrics]")
                appendLine(buildWorkspaceContextSummary(state, state.settings.aiPermissions))
                appendLine()
            }
            append(userPrompt.trim())
        }

        streamWithFailover(
            primaryBlock = { primaryModel.startChat(history = pastTurns).sendMessageStream(contextualUserMessage) },
            fallbackBlock = { fallbackModel.startChat(history = pastTurns).sendMessageStream(contextualUserMessage) },
            collector = { chunk -> emit(chunk) }
        )
    }

    private suspend fun streamWithFailover(
        primaryBlock: () -> Flow<com.google.firebase.ai.type.GenerateContentResponse>,
        fallbackBlock: () -> Flow<com.google.firebase.ai.type.GenerateContentResponse>,
        collector: suspend (String) -> Unit
    ) {
        val accumulated = StringBuilder()
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryBlock().collect { resp ->
                    val piece = resp.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        collector(accumulated.toString())
                    }
                }
            }
        } catch (t: Throwable) {
            if (t is TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
            } else if (t is CancellationException) {
                throw t
            }
            if (accumulated.isNotEmpty() || !isTransientFailure(t)) throw t

            val fallbackAccumulated = StringBuilder()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackBlock().collect { resp ->
                    val piece = resp.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        fallbackAccumulated.append(piece)
                        collector(fallbackAccumulated.toString())
                    }
                }
            }
        }
    }

    private fun isTransientFailure(t: Throwable): Boolean {
        if (t is TimeoutCancellationException || t is RequestTimeoutException || t is QuotaExceededException) {
            return true
        }
        if (t is ServerException) {
            val msg = t.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            if (TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                msg.contains("unavailable") ||
                msg.contains("overloaded") ||
                msg.contains("high demand") ||
                msg.contains("deadline exceeded") ||
                msg.contains("deadline_exceeded") ||
                msg.contains("resource exhausted") ||
                msg.contains("resource_exhausted") ||
                msg.contains("quota") ||
                msg.contains("rate limit") ||
                msg.contains("too many requests")
            ) {
                return true
            }
        }
        return t.cause?.let { isTransientFailure(it) } ?: false
    }

    fun buildWorkspaceContextSummary(
        state: LifeLedgerUiState,
        permissions: AiModulePermissions = state.settings.aiPermissions
    ): String {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val cur = state.settings.defaultCurrency.ifBlank { "EGP" }
        val userName = state.settings.userName.ifBlank {
            state.settings.googleAccountName.ifBlank { "User" }
        }
        val intel = state.intelligenceSnapshot
        val openTodos = state.todos.filter { !it.isCompleted }
        val doneTodos = state.todos.count { it.isCompleted }
        val todaysTodos = openTodos.filter { it.dueDate.isBlank() || it.dueDate == today }.take(5)

        return buildString {
            appendLine("- Date: $today | User: $userName | Currency: $cur")
            if (permissions.allowTasks) {
                appendLine(
                    "- Tasks & Productivity: ${openTodos.size} open, $doneTodos completed, " +
                        "Most productive week=${intel.mostProductiveWeekLabel} (${intel.mostProductiveWeekCount} completions), " +
                        "This month done=${intel.thisMonthCompletedTasks} vs last month=${intel.prevMonthCompletedTasks}. " +
                        "Open focus: ${todaysTodos.joinToString(", ") { "${it.title} (${it.priority})" }.ifBlank { "none" }}"
                )
            } else {
                appendLine("- Tasks & Productivity: [Access disabled by user privacy setting]")
            }

            if (permissions.allowStudy) {
                val revDone = state.revisionBlocks.count { it.isCompleted }
                val revTotal = state.revisionBlocks.size
                val nextRev = state.revisionBlocks.filter { !it.isCompleted }.take(4)
                appendLine(
                    "- Study & Tutoring: Revision $revDone/$revTotal (${String.format(Locale.US, "%.1f", intel.revisionHoursCompleted)} hrs done, ${intel.studyActiveDays} active days), " +
                        "Tutoring=${state.tutoringSessions.size} sessions (${state.conflictingSessionIds.size} conflicts). " +
                        "Upcoming: ${nextRev.joinToString(", ") { "${it.subject}: ${it.topic} (${it.date})" }.ifBlank { "none" }}"
                )
            } else {
                appendLine("- Study & Tutoring: [Access disabled by user privacy setting]")
            }

            if (permissions.allowFinance) {
                val topCats = intel.topSpendingCategories.take(3).joinToString(", ") {
                    "${it.category}: ${String.format(Locale.US, "%.0f", it.amount)} $cur"
                }.ifBlank { "none" }
                appendLine(
                    "- Finance: This month Income=${String.format(Locale.US, "%.0f", intel.thisMonthIncome)} $cur (prev month ${String.format(Locale.US, "%.0f", intel.prevMonthIncome)}), " +
                        "This month Expenses=${String.format(Locale.US, "%.0f", intel.thisMonthExpense)} $cur (prev month ${String.format(Locale.US, "%.0f", intel.prevMonthExpense)}), " +
                        "Range Net=${String.format(Locale.US, "%.0f", intel.netCashflow)} $cur, Top spend: $topCats, " +
                        "Japan trip=${String.format(Locale.US, "%.0f", state.japanExpenses.sumOf { it.totalYen })} JPY"
                )
            } else {
                appendLine("- Finance: [Access disabled by user privacy setting]")
            }

            if (permissions.allowFitness) {
                val latestFit = state.fitnessRecords.firstOrNull()
                val deltaTxt = intel.weightDeltaKg?.let { " (delta ${String.format(Locale.US, "%+.1f", it)}kg)" } ?: ""
                appendLine(
                    "- Fitness: ${
                        latestFit?.let {
                            "Weight ${it.weightKg}kg$deltaTxt, BMI ${String.format(Locale.US, "%.1f", it.bmi)}, Target ${state.settings.targetWeightKg}kg"
                        } ?: "No fitness logs"
                    }"
                )
            } else {
                appendLine("- Fitness: [Access disabled by user privacy setting]")
            }

            if (permissions.allowHabits) {
                if (state.settings.habitDiscreteMode) {
                    appendLine("- Discipline Streak: ${state.currentStreak} days (best ${state.bestStreak} days) [Discrete privacy mode active]")
                } else {
                    appendLine("- Habit Streak: ${state.currentStreak} days (best ${state.bestStreak} days), total logs=${state.habitLogs.size}")
                }
            } else {
                appendLine("- Habits: [Access disabled by user privacy setting]")
            }

            if (permissions.allowGoals) {
                val behind = intel.fallingBehindGoals.joinToString(", ") {
                    "${it.title} (${String.format(Locale.US, "%.0f", it.progressRatio * 100)}%, due ${it.deadline})"
                }.ifBlank { "none" }
                appendLine(
                    "- Goals: ${intel.activeGoalsCount} active, ${intel.completedGoalsCount} completed, avg=${String.format(Locale.US, "%.0f", intel.averageGoalProgressPct)}%. " +
                        "Falling behind: $behind"
                )
            } else {
                appendLine("- Goals: [Access disabled by user privacy setting]")
            }

            if (permissions.allowTrackers) {
                appendLine("- Media & Trackers: ${state.mediaItems.count { it.status == "COMPLETED" }}/${state.mediaItems.size} media | Custom trackers=${state.customTrackerTables.size} (${state.customTrackerRows.size} rows)")
            } else {
                appendLine("- Media & Trackers: [Access disabled by user privacy setting]")
            }
        }.trim()
    }

    private fun languageDirective(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> "English"
        AppLanguage.AR -> "Arabic (العربية)"
        AppLanguage.JA -> "Japanese using natural Kanji/Kana only (never Romaji)"
        AppLanguage.FR -> "French (Français)"
        AppLanguage.ES -> "Spanish (Español)"
        AppLanguage.DE -> "German (Deutsch)"
        AppLanguage.TR -> "Turkish (Türkçe)"
        AppLanguage.ZH -> "Simplified Chinese using Hanzi only (never Pinyin)"
    }
}
