package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TrashItem
import com.example.data.sync.BackupAndSyncManager
import com.example.data.sync.BackupPreview
import com.example.data.sync.PasswordStrength
import com.example.data.sync.SyncStatusState
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.SectionCard
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AiPrivacySettingsSection(
    state: LifeLedgerUiState,
    onSetAiPermission: (String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val perms = state.settings.aiPermissions
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(strings.os.aiPrivacyTitle, style = MaterialTheme.typography.titleMedium)
                Text(strings.os.aiPrivacySubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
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
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(
                    checked = checked,
                    onCheckedChange = { onSetAiPermission(key, it) },
                    modifier = Modifier.testTag("settings_ai_perm_${key.lowercase()}")
                )
            }
        }
    }
}

@Composable
internal fun DataManagementAndTrashSection(
    state: LifeLedgerUiState,
    onSetAutoBackupEnabled: (Boolean) -> Unit,
    onCreateAutoBackupNow: () -> Unit,
    onRestoreAutoBackup: (String) -> Unit,
    onBuildEncryptedBackup: suspend (String) -> Result<String>,
    onImportEncryptedBackup: (String, String) -> Unit,
    onImportCsv: (String) -> Unit,
    onRunIntegrityCheck: () -> Unit,
    onRepairIntegrityIssues: () -> Unit,
    onRestoreTrashItem: (TrashItem) -> Unit,
    onDeleteTrashItem: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onRetrySyncQueue: () -> Unit = {},
    onPreviewEncryptedBackup: suspend (String, String) -> Result<Pair<String, BackupPreview>> = { _, _ -> Result.failure(IllegalStateException("Unavailable")) },
    onPreviewAutoBackup: suspend (String) -> Result<Pair<String, BackupPreview>> = { Result.failure(IllegalStateException("Unavailable")) },
    onImportJsonSelective: (String, Set<String>?) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEncryptExportPasswordDialog by remember { mutableStateOf(false) }
    var pendingEncryptedExportPassword by remember { mutableStateOf("") }
    var pendingImportEncryptedText by remember { mutableStateOf<String?>(null) }
    var showTrashDialog by remember { mutableStateOf(false) }
    var backupActionError by remember { mutableStateOf<String?>(null) }
    var restorePreviewPair by remember { mutableStateOf<Pair<String, BackupPreview>?>(null) }
    var selectedRestoreSections by remember { mutableStateOf<Set<String>>(emptySet()) }

    val exportEncryptedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pw = pendingEncryptedExportPassword
        pendingEncryptedExportPassword = ""
        if (uri != null && pw.isNotBlank()) {
            scope.launch {
                onBuildEncryptedBackup(pw)
                    .onSuccess { encText ->
                        runCatching {
                            context.contentResolver.openOutputStream(uri)?.use { it.write(encText.toByteArray()) }
                                ?: error("Could not open destination file")
                        }.onSuccess {
                            backupActionError = null
                        }.onFailure { err ->
                            backupActionError = err.localizedMessage ?: "Failed to write encrypted backup file."
                        }
                    }
                    .onFailure { err ->
                        backupActionError = err.localizedMessage ?: "Failed to encrypt backup."
                    }
            }
        }
    }

    val importEncryptedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    backupActionError = null
                    pendingImportEncryptedText = text
                }
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!csv.isNullOrBlank()) {
                    onImportCsv(csv)
                }
            }
        }
    }

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(strings.os.dataManagementSection, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))

        val health = state.syncHealth
        if (health.pendingCount > 0 || health.status == SyncStatusState.ERROR || health.status == SyncStatusState.PARTIAL_FAILURE) {
            val tone = if (health.status == SyncStatusState.ERROR) CrimsonError else WarmAmberSecondary
            Surface(
                color = tone.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("sync_health_banner")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (health.pendingCount > 0) "${health.pendingCount} cloud update(s) queued" else "Cloud sync needs attention",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tone
                        )
                        health.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(onClick = onRetrySyncQueue, modifier = Modifier.testTag("sync_health_retry_button")) {
                        Text("Retry")
                    }
                }
            }
        }

        backupActionError?.let { err ->
            Surface(
                color = CrimsonError.copy(alpha = 0.12f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonError,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.os.autoBackupToggleLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = state.settings.autoBackupEnabled,
                onCheckedChange = onSetAutoBackupEnabled,
                modifier = Modifier.testTag("switch_auto_backup")
            )
        }

        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onCreateAutoBackupNow,
                modifier = Modifier.fillMaxWidth().testTag("create_auto_backup_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.os.createBackupNowButton)
            }

            if (state.autoBackups.isNotEmpty()) {
                Text(strings.os.autoBackupsTitle, style = MaterialTheme.typography.labelLarge)
                state.autoBackups.take(5).forEach { meta ->
                    val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(meta.createdAtMillis))
                    val kb = (meta.sizeBytes / 1024L).coerceAtLeast(1L)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ts, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${kb} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    onPreviewAutoBackup(meta.fileName)
                                        .onSuccess { pair ->
                                            selectedRestoreSections = pair.second.entityCounts.keys +
                                                if (pair.second.hasUiCustomization) setOf("uiCustomization") else emptySet()
                                            restorePreviewPair = pair
                                            backupActionError = null
                                        }
                                        .onFailure {
                                            onRestoreAutoBackup(meta.fileName)
                                        }
                                }
                            }) {
                                Text(strings.os.restoreButton)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showEncryptExportPasswordDialog = true },
                    modifier = Modifier.weight(1f).testTag("export_encrypted_button")
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.os.encryptedBackupButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { importEncryptedLauncher.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f).testTag("import_encrypted_button")
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.os.restoreEncryptedButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            OutlinedButton(
                onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/*", "*/*")) },
                modifier = Modifier.fillMaxWidth().testTag("import_csv_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.os.importCsvButton)
            }

            OutlinedButton(
                onClick = onRunIntegrityCheck,
                modifier = Modifier.fillMaxWidth().testTag("run_integrity_check_button")
            ) {
                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.os.integrityCheckButton)
            }

            state.integrityReport?.let { report ->
                Surface(
                    color = (if (report.totalIssueCount == 0) EmeraldSuccess else WarmAmberSecondary).copy(alpha = 0.12f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (report.totalIssueCount == 0) strings.os.noIntegrityIssues
                            else "${strings.os.integrityReportTitle}: ${report.duplicateCount} dup • ${report.orphanCount} orphan • ${report.invalidDateItems.size} date",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (report.totalIssueCount == 0) EmeraldSuccess else WarmAmberSecondary
                        )
                        if (report.totalIssueCount > 0) {
                            Button(
                                onClick = onRepairIntegrityIssues,
                                modifier = Modifier.fillMaxWidth().testTag("repair_integrity_button")
                            ) {
                                Text(strings.os.fixIssuesButton)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showTrashDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("open_trash_button")
            ) {
                Icon(Icons.Filled.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("${strings.os.trashTitle} (${state.trashItems.size})")
            }
        }
    }

    if (showEncryptExportPasswordDialog) {
        var pw by remember { mutableStateOf("") }
        val validation = remember(pw) { BackupAndSyncManager.validateBackupPassword(pw) }
        val strengthColor = when (validation.strength) {
            PasswordStrength.STRONG -> EmeraldSuccess
            PasswordStrength.FAIR -> WarmAmberSecondary
            PasswordStrength.WEAK, PasswordStrength.TOO_SHORT -> CrimsonError
        }
        val strengthProgress = when (validation.strength) {
            PasswordStrength.TOO_SHORT -> 0.18f
            PasswordStrength.WEAK -> 0.4f
            PasswordStrength.FAIR -> 0.7f
            PasswordStrength.STRONG -> 1f
        }
        AlertDialog(
            onDismissRequest = { showEncryptExportPasswordDialog = false },
            title = { Text(strings.os.encryptedBackupButton) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pw,
                        onValueChange = { pw = it },
                        label = { Text(strings.os.backupPasswordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("encrypt_export_password_input")
                    )
                    if (pw.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { strengthProgress },
                            color = strengthColor,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = validation.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = strengthColor
                        )
                    } else {
                        Text(
                            text = "AES-256-GCM • Min 8 characters recommended",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = validation.isAcceptable,
                    onClick = {
                        pendingEncryptedExportPassword = pw
                        showEncryptExportPasswordDialog = false
                        backupActionError = null
                        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                        exportEncryptedLauncher.launch("lifeledger-encrypted-$stamp.llenc")
                    }
                ) { Text(strings.saveButton) }
            },
            dismissButton = {
                TextButton(onClick = { showEncryptExportPasswordDialog = false }) { Text(strings.cancelButton) }
            }
        )
    }

    pendingImportEncryptedText?.let { encText ->
        var pw by remember { mutableStateOf("") }
        var isDecrypting by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { pendingImportEncryptedText = null },
            title = { Text(strings.os.restoreEncryptedButton) },
            text = {
                OutlinedTextField(
                    value = pw,
                    onValueChange = { pw = it },
                    label = { Text(strings.os.backupPasswordLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("encrypt_import_password_input")
                )
            },
            confirmButton = {
                TextButton(
                    enabled = pw.length >= 4 && !isDecrypting,
                    onClick = {
                        isDecrypting = true
                        scope.launch {
                            onPreviewEncryptedBackup(encText, pw)
                                .onSuccess { pair ->
                                    selectedRestoreSections = pair.second.entityCounts.keys +
                                        if (pair.second.hasUiCustomization) setOf("uiCustomization") else emptySet()
                                    restorePreviewPair = pair
                                    pendingImportEncryptedText = null
                                    backupActionError = null
                                }
                                .onFailure { err ->
                                    backupActionError = err.localizedMessage ?: "Decryption failed"
                                    onImportEncryptedBackup(encText, pw)
                                    pendingImportEncryptedText = null
                                }
                            isDecrypting = false
                        }
                    }
                ) { Text(strings.os.restoreButton) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportEncryptedText = null }) { Text(strings.cancelButton) }
            }
        )
    }

    restorePreviewPair?.let { (plainJson, preview) ->
        AlertDialog(
            onDismissRequest = { restorePreviewPair = null },
            title = { Text("Restore Preview (v${preview.backupFormatVersion})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${preview.totalRecords} records • ${preview.totalDuplicates} matching local IDs" +
                            if (preview.isEncrypted) " • Encrypted" else "",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(preview.entityCounts.entries.toList(), key = { it.key }) { (section, count) ->
                            val dups = preview.duplicateCounts[section] ?: 0
                            val checked = section in selectedRestoreSections
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedRestoreSections = if (isChecked) {
                                            selectedRestoreSections + section
                                        } else {
                                            selectedRestoreSections - section
                                        }
                                    }
                                )
                                Text(
                                    text = "$section ($count)" + if (dups > 0) " • $dups dup" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (preview.hasUiCustomization) {
                            item {
                                val checked = "uiCustomization" in selectedRestoreSections
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedRestoreSections = if (isChecked) {
                                                selectedRestoreSections + "uiCustomization"
                                            } else {
                                                selectedRestoreSections - "uiCustomization"
                                            }
                                        }
                                    )
                                    Text("UI & Theme Preferences", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedRestoreSections.isNotEmpty(),
                    onClick = {
                        onImportJsonSelective(plainJson, selectedRestoreSections)
                        restorePreviewPair = null
                    },
                    modifier = Modifier.testTag("restore_preview_confirm_button")
                ) { Text(strings.os.restoreButton) }
            },
            dismissButton = {
                TextButton(onClick = { restorePreviewPair = null }) { Text(strings.cancelButton) }
            }
        )
    }

    if (showTrashDialog) {
        AlertDialog(
            onDismissRequest = { showTrashDialog = false },
            title = { Text("${strings.os.trashTitle} (${state.trashItems.size})") },
            text = {
                if (state.trashItems.isEmpty()) {
                    Text(strings.emptyStateMessage, style = MaterialTheme.typography.bodyMedium)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.trashItems, key = { it.id }) { item ->
                            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(item.deletedAt))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.entityType} • $ts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { onRestoreTrashItem(item) }) {
                                    Text(strings.os.restoreButton)
                                }
                                IconButton(onClick = { onDeleteTrashItem(item.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteButton, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (state.trashItems.isNotEmpty()) {
                    TextButton(onClick = { onEmptyTrash(); showTrashDialog = false }) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonError)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.os.emptyTrashButton, color = CrimsonError)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showTrashDialog = false }) { Text(strings.cancelButton) }
            }
        )
    }
}
