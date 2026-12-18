package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiActionProposal
import com.example.ai.AiChatMessage
import com.example.data.model.PinnedItem
import com.example.data.model.SavedAiPrompt
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.LifeLedgerViewModel
import com.example.ui.components.PinToggleIconButton
import com.example.ui.components.RenameItemDialog
import com.example.ui.components.SectionCard
import com.example.ui.components.VoiceInputUiState
import com.example.ui.components.VoiceMicIconButton
import com.example.ui.components.VoiceStatusBanner
import com.example.ui.components.rememberVoiceInputController
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiScreen(
    state: LifeLedgerUiState,
    chatState: LifeLedgerViewModel.AiChatUiState,
    initialPromptText: String = "",
    onConsumedInitialPrompt: () -> Unit = {},
    onSendMessage: (String) -> Unit,
    onToggleIncludeContext: (Boolean) -> Unit,
    onClearChat: () -> Unit,
    onRetryLastPrompt: () -> Unit,
    onSavePrompt: (String, String) -> Unit = { _, _ -> },
    onRenamePrompt: (String, String) -> Unit = { _, _ -> },
    onDeletePrompt: (String) -> Unit = {},
    onTogglePin: (PinnedItem) -> Unit = {},
    onSetAiPermission: (String, Boolean) -> Unit = { _, _ -> },
    onApproveProposal: (AiActionProposal) -> Unit = {},
    onDismissProposal: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var promptInput by rememberSaveable { mutableStateOf("") }
    var voiceBaseText by remember { mutableStateOf("") }
    var renamingPrompt by remember { mutableStateOf<SavedAiPrompt?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val voiceController = rememberVoiceInputController(
        language = state.settings.language,
        onTranscriptUpdate = { transcript, _ ->
            promptInput = if (voiceBaseText.isBlank()) {
                transcript
            } else {
                "$voiceBaseText $transcript"
            }
        }
    )

    val savedPrompts = remember(state.settings.savedAiPromptsJson) {
        state.settings.savedAiPrompts()
    }
    val pinnedKeys = remember(state.settings.pinnedItemsJson) {
        state.settings.pinnedItems().map { it.key }.toSet()
    }

    LaunchedEffect(initialPromptText) {
        if (initialPromptText.isNotBlank()) {
            promptInput = initialPromptText
            onConsumedInitialPrompt()
        }
    }

    LaunchedEffect(chatState.messages.size, chatState.messages.lastOrNull()?.text?.length) {
        if (chatState.messages.isNotEmpty()) {
            listState.animateScrollToItem(chatState.messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Context Toggle + Privacy Button
        SectionCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp).size(22.dp)
                        )
                    }
                    Column {
                        Text(strings.aiAssistantTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(strings.aiAssistantSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.testTag("ai_privacy_button")
                ) {
                    Icon(Icons.Outlined.PrivacyTip, contentDescription = strings.os.aiPrivacyTitle)
                }
                if (chatState.messages.isNotEmpty()) {
                    TextButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("ai_clear_chat_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.aiClearChatButton)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.aiIncludeContextLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                )
                Switch(
                    checked = chatState.includeWorkspaceContext,
                    onCheckedChange = onToggleIncludeContext,
                    modifier = Modifier.testTag("ai_include_context_switch")
                )
            }
        }

        // Messages List or Suggested & Saved Prompts
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (chatState.messages.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (savedPrompts.isNotEmpty()) {
                        item {
                            SectionCard {
                                Text(
                                    text = strings.savedPromptsTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(8.dp))
                                savedPrompts.forEach { saved ->
                                    val pinKey = "ai_prompt:${saved.id}"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(enabled = !chatState.isStreaming) {
                                                    onSendMessage(saved.prompt)
                                                }
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Text(
                                                saved.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (saved.prompt != saved.title) {
                                                Text(
                                                    saved.prompt,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            enabled = !chatState.isStreaming,
                                            onClick = { onSendMessage(saved.prompt) }
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = strings.aiSendButton, modifier = Modifier.size(18.dp))
                                        }
                                        PinToggleIconButton(
                                            isPinned = pinKey in pinnedKeys,
                                            onToggle = {
                                                onTogglePin(
                                                    PinnedItem(
                                                        key = pinKey,
                                                        kind = "AI_PROMPT",
                                                        targetTab = "AI",
                                                        targetId = saved.prompt,
                                                        title = saved.title,
                                                        subtitle = saved.prompt
                                                    )
                                                )
                                            },
                                            testTag = "pin_ai_prompt_${saved.id}"
                                        )
                                        IconButton(onClick = { renamingPrompt = saved }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeletePrompt(saved.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionCard {
                            Text(
                                text = strings.quickActions,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    strings.os.aiQuickPromptProductiveWeek to "ai_quick_productive_week",
                                    strings.os.aiQuickPromptMonthSpend to "ai_quick_month_spend",
                                    strings.os.aiQuickPromptCompareMonths to "ai_quick_compare_months",
                                    strings.os.aiQuickPromptGoalsBehind to "ai_quick_goals_behind",
                                    strings.aiQuickPromptDayPlan to "ai_quick_day",
                                    strings.aiQuickPromptBudget to "ai_quick_budget",
                                    strings.aiQuickPromptStudy to "ai_quick_study",
                                    strings.aiQuickPromptHabit to "ai_quick_habit"
                                ).forEach { (promptText, tag) ->
                                    AssistChip(
                                        onClick = { onSendMessage(promptText) },
                                        enabled = !chatState.isStreaming,
                                        leadingIcon = {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(promptText) },
                                        modifier = Modifier.testTag(tag)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "${strings.pendingTasks}: ${state.todos.count { !it.isCompleted }} • ${strings.os.activeGoalsLabel}: ${state.intelligenceSnapshot.activeGoalsCount} • ${strings.habitStreak}: ${state.currentStreak}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(chatState.messages, key = { it.id }) { msg ->
                        AiMessageBubble(
                            message = msg,
                            isStreamingThis = chatState.isStreaming && !msg.isUser && msg.id == chatState.messages.lastOrNull()?.id,
                            onSaveUserPrompt = if (msg.isUser) {
                                { onSavePrompt(msg.text.take(36), msg.text) }
                            } else null,
                            savePromptLabel = strings.savePromptLabel
                        )
                    }
                }
            }
        }

        // User-Approved Pending Action Proposals (AI never silently modifies data)
        if (chatState.pendingProposals.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chatState.pendingProposals.forEach { proposal ->
                    SectionCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.testTag("ai_proposal_card_${proposal.id}")
                    ) {
                        Text(
                            text = "${strings.os.aiProposalTitle}: ${proposal.actionType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (proposal.summary.isNotBlank() && proposal.summary != proposal.title) {
                            Text(proposal.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApproveProposal(proposal) },
                                modifier = Modifier.testTag("approve_proposal_${proposal.id}")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.os.aiApproveAction)
                            }
                            OutlinedButton(
                                onClick = { onDismissProposal(proposal.id) },
                                modifier = Modifier.testTag("dismiss_proposal_${proposal.id}")
                            ) {
                                Text(strings.os.aiDismissAction)
                            }
                        }
                    }
                }
            }
        }

        // Transparent Error Banner + Retry
        if (!chatState.errorMessage.isNullOrBlank()) {
            Surface(
                color = CrimsonError.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = chatState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonError,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    if (chatState.lastFailedPrompt != null) {
                        OutlinedButton(
                            onClick = onRetryLastPrompt,
                            modifier = Modifier.testTag("ai_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.aiRetryButton)
                        }
                    }
                }
            }
        }

        // Live Voice Recording / Transcribing / Error Banner
        VoiceStatusBanner(controller = voiceController)

        // Composer Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                placeholder = { Text(strings.aiPromptHint) },
                maxLines = 4,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )
            if (promptInput.isNotBlank()) {
                IconButton(
                    onClick = {
                        val cleaned = promptInput.trim()
                        if (cleaned.isNotEmpty()) {
                            onSavePrompt(cleaned.take(36), cleaned)
                        }
                    },
                    modifier = Modifier.testTag("ai_save_prompt_button")
                ) {
                    Icon(Icons.Outlined.BookmarkAdd, contentDescription = strings.savePromptLabel)
                }
            }
            VoiceMicIconButton(
                controller = voiceController.copy(
                    onToggle = {
                        if (voiceController.state !is VoiceInputUiState.Recording &&
                            voiceController.state !is VoiceInputUiState.Transcribing
                        ) {
                            voiceBaseText = promptInput.trim()
                        }
                        voiceController.onToggle()
                    }
                ),
                enabled = !chatState.isStreaming,
                testTag = "ai_voice_mic_button"
            )
            FilledIconButton(
                onClick = {
                    val toSend = promptInput.trim()
                    if (toSend.isNotEmpty()) {
                        promptInput = ""
                        voiceBaseText = ""
                        onSendMessage(toSend)
                    }
                },
                enabled = promptInput.isNotBlank() &&
                    !chatState.isStreaming &&
                    voiceController.state !is VoiceInputUiState.Recording &&
                    voiceController.state !is VoiceInputUiState.Transcribing,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_send_button")
            ) {
                if (chatState.isStreaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.aiSendButton)
                }
            }
        }
    }

    if (showPrivacyDialog) {
        val perms = state.settings.aiPermissions
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.os.aiPrivacyTitle) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(strings.os.aiPrivacySubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(
                        Triple("TASKS", strings.os.aiAllowTasks, perms.allowTasks),
                        Triple("FINANCE", strings.os.aiAllowFinance, perms.allowFinance),
                        Triple("FITNESS", strings.os.aiAllowFitness, perms.allowFitness),
                        Triple("STUDY", strings.os.aiAllowStudy, perms.allowStudy),
                        Triple("HABITS", strings.os.aiAllowHabits, perms.allowHabits),
                        Triple("GOALS", strings.os.aiAllowGoals, perms.allowGoals),
                        Triple("TRACKERS", strings.os.aiAllowTrackers, perms.allowTrackers)
                    ).forEach { (key, label, checked) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = checked,
                                onCheckedChange = { onSetAiPermission(key, it) },
                                modifier = Modifier.testTag("ai_privacy_switch_${key.lowercase()}")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text(strings.saveButton) }
            }
        )
    }

    renamingPrompt?.let { target ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = target.title,
            onDismiss = { renamingPrompt = null },
            onConfirm = { newTitle ->
                onRenamePrompt(target.id, newTitle)
                renamingPrompt = null
            }
        )
    }
}

@Composable
private fun AiMessageBubble(
    message: AiChatMessage,
    isStreamingThis: Boolean,
    onSaveUserPrompt: (() -> Unit)? = null,
    savePromptLabel: String = ""
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (message.isUser && onSaveUserPrompt != null) {
            IconButton(onClick = onSaveUserPrompt) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdd,
                    contentDescription = savePromptLabel,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Surface(
            color = if (message.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            contentColor = if (message.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.medium,
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.widthIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (message.text.isBlank() && isStreamingThis) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("...", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    SelectionContainer {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
