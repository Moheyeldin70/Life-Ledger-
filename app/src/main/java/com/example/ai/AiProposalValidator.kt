package com.example.ai

import com.example.ui.components.InputSanitizers
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

sealed interface ProposalValidationResult {
    data class Valid(val proposal: AiActionProposal) : ProposalValidationResult
    data class Invalid(val reason: String) : ProposalValidationResult
}

/**
 * Strict validator & normalizer for AI-generated action proposals.
 * Validates real calendar dates, finite numerical ranges, required fields,
 * and produces a deterministic fingerprint to prevent duplicate approvals.
 */
object AiProposalValidator {

    val SUPPORTED_ACTIONS = setOf(
        "ADD_TODO",
        "ADD_CASHFLOW",
        "ADD_GOAL",
        "ADD_FITNESS",
        "ADD_REVISION"
    )

    private const val MAX_MONETARY_AMOUNT = 1_000_000_000.0
    private const val MAX_GOAL_TARGET = 1_000_000.0
    private const val MIN_WEIGHT_KG = 20.0
    private const val MAX_WEIGHT_KG = 400.0
    private const val MIN_REVISION_MINUTES = 5
    private const val MAX_REVISION_MINUTES = 720

    fun validate(raw: AiActionProposal): ProposalValidationResult {
        val actionType = raw.actionType.trim().uppercase(Locale.US)
        if (actionType !in SUPPORTED_ACTIONS) {
            return ProposalValidationResult.Invalid("Unsupported action type: $actionType")
        }

        val cleanTitle = raw.title.trim().take(200)
        val cleanSummary = raw.summary.trim().take(1000)
        val cleanCategory = raw.category.trim().ifBlank { "Personal" }.take(60)
        val cleanDate = raw.date.trim()

        if (cleanDate.isNotEmpty() && !InputSanitizers.isValidIsoDate(cleanDate)) {
            return ProposalValidationResult.Invalid("Invalid calendar date: $cleanDate")
        }

        return when (actionType) {
            "ADD_TODO" -> {
                if (cleanTitle.isBlank()) {
                    return ProposalValidationResult.Invalid("Task title is required.")
                }
                ProposalValidationResult.Valid(
                    raw.copy(
                        actionType = actionType,
                        title = cleanTitle,
                        summary = cleanSummary,
                        category = cleanCategory,
                        date = cleanDate
                    )
                )
            }

            "ADD_CASHFLOW" -> {
                if (cleanTitle.isBlank()) {
                    return ProposalValidationResult.Invalid("Cashflow item or party name is required.")
                }
                if (!raw.amount.isFinite() || raw.amount <= 0.0 || raw.amount > MAX_MONETARY_AMOUNT) {
                    return ProposalValidationResult.Invalid("Amount must be between 0.01 and 1,000,000,000.")
                }
                val entryType = raw.entryType.trim().uppercase(Locale.US)
                if (entryType != "INCOME" && entryType != "EXPENSE") {
                    return ProposalValidationResult.Invalid("Entry type must be INCOME or EXPENSE.")
                }
                ProposalValidationResult.Valid(
                    raw.copy(
                        actionType = actionType,
                        title = cleanTitle,
                        summary = cleanSummary,
                        category = cleanCategory.ifBlank { "General" },
                        amount = raw.amount,
                        entryType = entryType,
                        date = cleanDate
                    )
                )
            }

            "ADD_GOAL" -> {
                if (cleanTitle.isBlank()) {
                    return ProposalValidationResult.Invalid("Goal title is required.")
                }
                if (!raw.targetValue.isFinite() || raw.targetValue <= 0.0 || raw.targetValue > MAX_GOAL_TARGET) {
                    return ProposalValidationResult.Invalid("Goal target must be between 0.01 and 1,000,000.")
                }
                ProposalValidationResult.Valid(
                    raw.copy(
                        actionType = actionType,
                        title = cleanTitle,
                        summary = cleanSummary,
                        category = cleanCategory,
                        targetValue = raw.targetValue,
                        unit = raw.unit.trim().ifBlank { "%" }.take(24),
                        date = cleanDate
                    )
                )
            }

            "ADD_FITNESS" -> {
                if (!raw.weightKg.isFinite() || raw.weightKg < MIN_WEIGHT_KG || raw.weightKg > MAX_WEIGHT_KG) {
                    return ProposalValidationResult.Invalid("Weight must be between $MIN_WEIGHT_KG and $MAX_WEIGHT_KG kg.")
                }
                ProposalValidationResult.Valid(
                    raw.copy(
                        actionType = actionType,
                        title = cleanTitle.ifBlank { "Weight Log (${raw.weightKg} kg)" },
                        summary = cleanSummary,
                        weightKg = raw.weightKg,
                        date = cleanDate
                    )
                )
            }

            "ADD_REVISION" -> {
                val cleanSubject = raw.subject.trim().take(80)
                if (cleanTitle.isBlank() && cleanSubject.isBlank()) {
                    return ProposalValidationResult.Invalid("Revision subject or topic is required.")
                }
                if (raw.durationMinutes < MIN_REVISION_MINUTES || raw.durationMinutes > MAX_REVISION_MINUTES) {
                    return ProposalValidationResult.Invalid("Revision duration must be between $MIN_REVISION_MINUTES and $MAX_REVISION_MINUTES minutes.")
                }
                ProposalValidationResult.Valid(
                    raw.copy(
                        actionType = actionType,
                        title = cleanTitle.ifBlank { cleanSubject },
                        subject = cleanSubject.ifBlank { cleanTitle },
                        summary = cleanSummary,
                        durationMinutes = raw.durationMinutes,
                        date = cleanDate
                    )
                )
            }

            else -> ProposalValidationResult.Invalid("Unsupported action type: $actionType")
        }
    }

    fun parseAndValidateJson(jsonPayload: String): List<AiActionProposal> {
        val trimmed = jsonPayload.trim()
        if (trimmed.isEmpty()) return emptyList()
        val objects = runCatching {
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                buildList {
                    for (i in 0 until arr.length()) {
                        arr.optJSONObject(i)?.let { add(it) }
                    }
                }
            } else {
                listOf(JSONObject(trimmed))
            }
        }.getOrNull() ?: return emptyList()

        return objects.mapNotNull { obj ->
            val candidate = AiActionProposal(
                actionType = obj.optString("actionType", ""),
                title = obj.optString("title", ""),
                summary = obj.optString("summary", ""),
                category = obj.optString("category", "Personal"),
                amount = if (obj.has("amount") && !obj.isNull("amount")) obj.optDouble("amount", Double.NaN) else 0.0,
                entryType = obj.optString("entryType", "EXPENSE"),
                date = obj.optString("date", ""),
                targetValue = if (obj.has("targetValue") && !obj.isNull("targetValue")) obj.optDouble("targetValue", Double.NaN) else 100.0,
                unit = obj.optString("unit", "%"),
                weightKg = if (obj.has("weightKg") && !obj.isNull("weightKg")) obj.optDouble("weightKg", Double.NaN) else 0.0,
                subject = obj.optString("subject", ""),
                durationMinutes = if (obj.has("durationMinutes") && !obj.isNull("durationMinutes")) obj.optInt("durationMinutes", -1) else 60
            )
            when (val res = validate(candidate)) {
                is ProposalValidationResult.Valid -> res.proposal
                is ProposalValidationResult.Invalid -> null
            }
        }
    }

    fun fingerprint(proposal: AiActionProposal): String = buildString {
        append(proposal.actionType.trim().uppercase(Locale.US)).append('|')
        append(proposal.title.trim().lowercase(Locale.US)).append('|')
        append(proposal.date.trim()).append('|')
        append(String.format(Locale.US, "%.2f", proposal.amount)).append('|')
        append(proposal.entryType.trim().uppercase(Locale.US)).append('|')
        append(String.format(Locale.US, "%.2f", proposal.targetValue)).append('|')
        append(String.format(Locale.US, "%.2f", proposal.weightKg)).append('|')
        append(proposal.subject.trim().lowercase(Locale.US)).append('|')
        append(proposal.durationMinutes)
    }
}
