package com.example.ui.screens.trackers

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.HabitLog
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.SectionCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitTrackerScreen(
    state: LifeLedgerUiState,
    onMarkCleanToday: (String) -> Unit,
    onLogHabitEntry: (String, String, String) -> Unit,
    onDeleteHabitLog: (HabitLog) -> Unit,
    onToggleDiscrete: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    var isPinUnlocked by remember(state.settings.habitPinCode) { mutableStateOf(state.settings.habitPinCode.isBlank()) }
    var pinInput by remember { mutableStateOf("") }
    var showRelapseDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<HabitLog?>(null) }

    if (!isPinUnlocked) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            SectionCard {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                    Text(strings.discreteModeLabel, style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        label = { Text(strings.enterPinPrompt) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (pinInput == state.settings.habitPinCode) {
                                isPinUnlocked = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("unlock_habit_button")
                    ) {
                        Text(strings.unlockWithPin)
                    }
                }
            }
        }
        return
    }

    val discrete = state.settings.habitDiscreteMode
    val byDate = state.habitLogs.associateBy { it.date }
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val last28Days = remember(state.habitLogs) {
        (27 downTo 0).map { offset ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            fmt.format(cal.time)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.discreteModeLabel, style = MaterialTheme.typography.titleSmall)
                    }
                    Switch(checked = discrete, onCheckedChange = onToggleDiscrete)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.currentStreakLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${state.currentStreak}d", style = MaterialTheme.typography.displaySmall, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.bestStreakLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${state.bestStreak}d", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onMarkCleanToday("") },
                        modifier = Modifier.weight(1f).testTag("mark_clean_today_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (discrete) "Focus Day" else strings.cleanDayAction)
                    }
                    OutlinedButton(
                        onClick = { showRelapseDialog = true },
                        modifier = Modifier.weight(1f).testTag("log_reset_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (discrete) "Log Note" else strings.relapseAction)
                    }
                }
            }
        }

        // 28-day visual grid
        item {
            SectionCard {
                Text("28-Day Consistency Grid", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    last28Days.forEach { d ->
                        val log = byDate[d]
                        val cellColor = when (log?.status) {
                            "CLEAN" -> EmeraldSuccess
                            "RELAPSE" -> CrimsonError
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(cellColor.copy(alpha = if (log == null) 0.6f else 0.9f))
                                .clickable {
                                    val next = if (log?.status == "CLEAN") "RELAPSE" else "CLEAN"
                                    onLogHabitEntry(d, next, log?.reflectionNote ?: "")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = d.takeLast(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (log == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
                            )
                        }
                    }
                }
            }
        }

        items(state.habitLogs, key = { it.date }) { log ->
            val isClean = log.status == "CLEAN"
            SectionCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.date, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (discrete) (if (isClean) "Target Met" else "Reset") else log.status,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isClean) EmeraldSuccess else WarmAmberSecondary
                        )
                        if (log.reflectionNote.isNotBlank()) {
                            Text(log.reflectionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { pendingDelete = log }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError)
                    }
                }
            }
        }
    }

    if (showRelapseDialog) {
        var note by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(today) }
        AlertDialog(
            onDismissRequest = { showRelapseDialog = false },
            title = { Text(if (discrete) "Log Reset" else strings.relapseAction) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(strings.notesLabel) }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onLogHabitEntry(date.trim(), "RELAPSE", note.trim())
                    showRelapseDialog = false
                }) { Text(strings.saveButton) }
            },
            dismissButton = { TextButton(onClick = { showRelapseDialog = false }) { Text(strings.cancelButton) } }
        )
    }

    pendingDelete?.let { target ->
        ConfirmDeleteDialog(
            itemName = target.date,
            onConfirm = { onDeleteHabitLog(target); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}
