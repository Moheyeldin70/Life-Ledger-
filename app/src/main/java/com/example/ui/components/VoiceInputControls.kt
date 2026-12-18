package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.LifeLedgerAiService
import com.example.ai.VoiceRecorder
import com.example.data.prefs.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.CrimsonError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

sealed interface VoiceInputUiState {
    data object Idle : VoiceInputUiState
    data class Recording(val elapsedSeconds: Int) : VoiceInputUiState
    data class Transcribing(val partialText: String = "") : VoiceInputUiState
    data class Error(val message: String) : VoiceInputUiState
}

/**
 * Self-contained voice capture state controller backed by [VoiceRecorder] and Gemini
 * audio transcription via [LifeLedgerAiService]. Automatically handles runtime RECORD_AUDIO
 * permission, live timer updates, streaming transcript callbacks, and safe resource cleanup.
 */
@Composable
fun rememberVoiceInputController(
    language: AppLanguage,
    onTranscriptUpdate: (text: String, isFinal: Boolean) -> Unit,
    onError: (String) -> Unit = {}
): VoiceInputController {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val recorder = remember(context) { VoiceRecorder(context.applicationContext) }
    val aiService = remember { LifeLedgerAiService() }

    var uiState by remember { mutableStateOf<VoiceInputUiState>(VoiceInputUiState.Idle) }
    var timerJob by remember { mutableStateOf<Job?>(null) }
    var transcribeJob by remember { mutableStateOf<Job?>(null) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun startRecordingInternal() {
        val result = recorder.start()
        if (result.isFailure) {
            val msg = result.exceptionOrNull()?.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to start microphone."
            uiState = VoiceInputUiState.Error(msg)
            onError(msg)
            return
        }
        elapsedSeconds = 0
        uiState = VoiceInputUiState.Recording(0)
        stopTimer()
        timerJob = scope.launch {
            while (recorder.isRecording) {
                delay(1000L)
                elapsedSeconds += 1
                uiState = VoiceInputUiState.Recording(elapsedSeconds)
                if (elapsedSeconds >= 179) {
                    // Auto-stop just before MediaRecorder's 3-minute max duration
                    break
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecordingInternal()
        } else {
            uiState = VoiceInputUiState.Error(strings.os.voicePermissionDenied)
            onError(strings.os.voicePermissionDenied)
        }
    }

    fun startOrRequestPermission() {
        if (uiState is VoiceInputUiState.Recording || uiState is VoiceInputUiState.Transcribing) return
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startRecordingInternal()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun cancel() {
        stopTimer()
        transcribeJob?.cancel()
        transcribeJob = null
        recorder.cancel()
        uiState = VoiceInputUiState.Idle
    }

    fun stopAndTranscribe() {
        if (!recorder.isRecording) return
        stopTimer()
        val readRes = recorder.stopAndRead()
        val recorded = readRes.getOrElse { err ->
            val msg = err.localizedMessage?.takeIf { it.isNotBlank() } ?: strings.os.voiceEmptyTranscript
            uiState = VoiceInputUiState.Error(msg)
            onError(msg)
            return
        }

        uiState = VoiceInputUiState.Transcribing()
        transcribeJob?.cancel()
        transcribeJob = scope.launch {
            var latest = ""
            try {
                aiService.streamTranscribeAudio(
                    audioBytes = recorded.bytes,
                    mimeType = recorded.mimeType,
                    language = language
                ).collect { partial ->
                    latest = partial.trim()
                    uiState = VoiceInputUiState.Transcribing(latest)
                    if (latest.isNotEmpty()) {
                        onTranscriptUpdate(latest, false)
                    }
                }
                if (latest.isBlank()) {
                    uiState = VoiceInputUiState.Error(strings.os.voiceEmptyTranscript)
                    onError(strings.os.voiceEmptyTranscript)
                } else {
                    onTranscriptUpdate(latest, true)
                    uiState = VoiceInputUiState.Idle
                }
            } catch (ce: CancellationException) {
                uiState = VoiceInputUiState.Idle
                throw ce
            } catch (t: Throwable) {
                val msg = t.localizedMessage?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
                uiState = VoiceInputUiState.Error(msg)
                onError(msg)
            }
        }
    }

    fun clearError() {
        if (uiState is VoiceInputUiState.Error) {
            uiState = VoiceInputUiState.Idle
        }
    }

    // Auto-finish if timer reached the 179s safeguard limit
    LaunchedEffect(elapsedSeconds, uiState) {
        if (uiState is VoiceInputUiState.Recording && elapsedSeconds >= 179) {
            stopAndTranscribe()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopTimer()
            transcribeJob?.cancel()
            recorder.cancel()
        }
    }

    return remember(uiState) {
        VoiceInputController(
            state = uiState,
            onToggle = {
                when (uiState) {
                    is VoiceInputUiState.Recording -> stopAndTranscribe()
                    is VoiceInputUiState.Transcribing -> Unit
                    else -> startOrRequestPermission()
                }
            },
            onCancel = ::cancel,
            onStopAndTranscribe = ::stopAndTranscribe,
            onClearError = ::clearError
        )
    }
}

data class VoiceInputController(
    val state: VoiceInputUiState,
    val onToggle: () -> Unit,
    val onCancel: () -> Unit,
    val onStopAndTranscribe: () -> Unit,
    val onClearError: () -> Unit
)

@Composable
fun VoiceMicIconButton(
    controller: VoiceInputController,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    testTag: String = "voice_mic_button"
) {
    val strings = LocalAppStrings.current
    val isRecording = controller.state is VoiceInputUiState.Recording
    val isTranscribing = controller.state is VoiceInputUiState.Transcribing

    FilledTonalIconButton(
        onClick = controller.onToggle,
        enabled = enabled && !isTranscribing,
        colors = if (isRecording) {
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = CrimsonError.copy(alpha = 0.18f),
                contentColor = CrimsonError
            )
        } else {
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        },
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        when {
            isTranscribing -> CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            isRecording -> Icon(
                imageVector = Icons.Filled.Stop,
                contentDescription = strings.os.voiceStopButton
            )
            else -> Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = strings.os.voiceStartButton
            )
        }
    }
}

@Composable
fun VoiceStatusBanner(
    controller: VoiceInputController,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    when (val st = controller.state) {
        is VoiceInputUiState.Idle -> Unit
        is VoiceInputUiState.Recording -> {
            val pulse = rememberInfiniteTransition(label = "rec_pulse")
            val dotAlpha by pulse.animateFloat(
                initialValue = 1f,
                targetValue = 0.25f,
                animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
                label = "dot_alpha"
            )
            val mm = st.elapsedSeconds / 60
            val ss = st.elapsedSeconds % 60
            val timerLabel = String.format(Locale.US, "%02d:%02d", mm, ss)
            Surface(
                color = CrimsonError.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                modifier = modifier.fillMaxWidth().testTag("voice_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .alpha(dotAlpha)
                                .background(CrimsonError, CircleShape)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.os.voiceRecordingLabel}  $timerLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CrimsonError
                        )
                    }
                    IconButton(
                        onClick = controller.onCancel,
                        modifier = Modifier.testTag("voice_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.os.voiceCancelButton,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = controller.onStopAndTranscribe,
                        modifier = Modifier.testTag("voice_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = strings.os.voiceStopButton,
                            tint = CrimsonError
                        )
                    }
                }
            }
        }
        is VoiceInputUiState.Transcribing -> {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = modifier.fillMaxWidth().testTag("voice_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.os.voiceTranscribingLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        is VoiceInputUiState.Error -> {
            Surface(
                color = CrimsonError.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.45f)),
                modifier = modifier.fillMaxWidth().testTag("voice_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = st.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonError,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    IconButton(onClick = controller.onClearError) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.cancelButton,
                            tint = CrimsonError
                        )
                    }
                }
            }
        }
    }
}
