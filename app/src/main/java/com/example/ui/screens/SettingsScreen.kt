package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppThemeMode
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.SectionCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.WarmAmberSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: LifeLedgerUiState,
    onUpdateUserName: (String) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateTheme: (AppThemeMode) -> Unit,
    onUpdateHabitPin: (String) -> Unit,
    onUpdateDefaultCurrency: (String) -> Unit,
    onConnectGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onBuildJsonExport: suspend () -> String,
    onBuildCsvExport: suspend () -> String,
    onImportJson: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var nameInput by remember(state.settings.userName) { mutableStateOf(state.settings.userName) }
    var pinInput by remember(state.settings.habitPinCode) { mutableStateOf(state.settings.habitPinCode) }
    var currencyInput by remember(state.settings.defaultCurrency) { mutableStateOf(state.settings.defaultCurrency) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onBuildJsonExport()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = onBuildCsvExport()
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!text.isNullOrBlank()) {
                    onImportJson(text)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineMedium)
        }

        // Profile, Language & Theme
        item {
            SectionCard {
                Text(strings.profileSection, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        onUpdateUserName(it)
                    },
                    label = { Text(strings.userNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("user_name_input")
                )

                Spacer(Modifier.height(12.dp))
                Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = state.settings.language == lang,
                            onClick = { onUpdateLanguage(lang) },
                            label = { Text(lang.nativeLabel) },
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.themeLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppThemeMode.SYSTEM to strings.themeSystem,
                        AppThemeMode.LIGHT to strings.themeLight,
                        AppThemeMode.DARK to strings.themeDark
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = state.settings.themeMode == mode,
                            onClick = { onUpdateTheme(mode) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        val cleaned = it.filter { ch -> ch.isDigit() }.take(4)
                        pinInput = cleaned
                        if (cleaned.isEmpty() || cleaned.length == 4) {
                            onUpdateHabitPin(cleaned)
                        }
                    },
                    label = { Text(strings.privacyPinLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = currencyInput,
                    onValueChange = {
                        currencyInput = it.take(8)
                        if (currencyInput.isNotBlank()) {
                            onUpdateDefaultCurrency(currencyInput)
                        }
                    },
                    label = { Text(strings.currencyLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("default_currency_input")
                )
            }
        }

        // Google Account Cloud Sync & Backup
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.syncSection, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Surface(
                        color = (if (state.settings.syncStatus == "SYNCED") EmeraldSuccess else WarmAmberSecondary).copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (state.settings.syncStatus == "SYNCED") Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = if (state.settings.syncStatus == "SYNCED") EmeraldSuccess else WarmAmberSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(state.settings.syncStatus, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                if (state.settings.googleAccountEmail.isNotBlank()) {
                    Text(
                        text = listOf(state.settings.googleAccountName, state.settings.googleAccountEmail)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(6.dp))
                }

                if (state.settings.lastSyncTimestamp > 0) {
                    val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(state.settings.lastSyncTimestamp))
                    Text("${strings.lastSyncedLabel}: $ts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                }

                if (!state.syncErrorMessage.isNullOrBlank()) {
                    Text(
                        text = state.syncErrorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmAmberSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                }

                val isConnected = state.settings.activeUserUid.isNotBlank()
                if (!isConnected) {
                    Text(
                        text = strings.offlineModeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.optionalSyncHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onConnectGoogle,
                        modifier = Modifier.fillMaxWidth().testTag("connect_google_sync_button")
                    ) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signInForSyncButton)
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onSignOutGoogle,
                            modifier = Modifier.weight(1f).testTag("google_signout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.signOutButton)
                        }

                        Button(
                            onClick = onSyncNow,
                            enabled = !state.isSyncing,
                            modifier = Modifier.weight(1f).testTag("sync_now_button")
                        ) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(strings.syncNowButton)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            exportJsonLauncher.launch("lifeledger-backup-$stamp.json")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_json_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.exportJsonButton)
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth().testTag("import_json_button")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.importJsonButton)
                    }
                    OutlinedButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                            exportCsvLauncher.launch("lifeledger-export-$stamp.csv")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_csv_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.exportCsvButton)
                    }
                }
            }
        }
    }
}
