package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TrashItem
import com.example.data.sync.BackupPreview
import com.example.data.prefs.AccentPalette
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.CornerStyle
import com.example.data.prefs.HomeLayoutPreset
import com.example.data.prefs.NavbarPosition
import com.example.data.prefs.StartTab
import com.example.data.prefs.UiDensity
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import com.example.ui.components.CurrencySelectorField
import com.example.ui.components.InputSanitizers
import com.example.ui.components.MoveUpDownButtons
import com.example.ui.components.RenameItemDialog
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
    onUpdateAccentPalette: (AccentPalette) -> Unit,
    onUpdateNavbarPosition: (NavbarPosition) -> Unit,
    onUpdateUiDensity: (UiDensity) -> Unit,
    onUpdateCornerStyle: (CornerStyle) -> Unit,
    onUpdateStartTab: (StartTab) -> Unit,
    onUpdateShowTopBarLangToggle: (Boolean) -> Unit,
    onUpdateShowTopBarThemeToggle: (Boolean) -> Unit,
    onUpdateShowDashboardHero: (Boolean) -> Unit,
    onUpdateShowDashboardPinned: (Boolean) -> Unit = {},
    onUpdateShowDashboardAiBrief: (Boolean) -> Unit,
    onUpdateShowDashboardQuickActions: (Boolean) -> Unit,
    onUpdateShowDashboardKpis: (Boolean) -> Unit,
    onUpdateShowDashboardCashflowChart: (Boolean) -> Unit,
    onUpdateShowDashboardGoals: (Boolean) -> Unit = {},
    onUpdateShowDashboardDeadlines: (Boolean) -> Unit = {},
    onUpdateShowDashboardMilestones: (Boolean) -> Unit = {},
    onUpdateShowDashboardTodaysTasks: (Boolean) -> Unit,
    onUpdateShowDashboardTodaysStudy: (Boolean) -> Unit,
    onUpdateShowDashboardRecentActivity: (Boolean) -> Unit = {},
    onUpdateHomeLayoutPreset: (HomeLayoutPreset) -> Unit,
    onUpdateDashboardKpiColumns: (Int) -> Unit,
    onUpdateDashboardTagline: (String) -> Unit,
    onMoveNavTab: (String, Int) -> Unit = { _, _ -> },
    onRenameNavTab: (String, String) -> Unit = { _, _ -> },
    onResetOrganization: () -> Unit = {},
    onResetAppearance: () -> Unit,
    onUpdateHabitPin: (String) -> Unit,
    onUpdateHabitDiscreteMode: (Boolean) -> Unit,
    onUpdateDefaultCurrency: (String) -> Unit,
    onUpdateYenToEgpRate: (Double) -> Unit,
    onUpdateTargetWeightKg: (Double) -> Unit,
    onUpdateWeekStartDay: (Int) -> Unit,
    onUpdateDefaultRevisionMinutes: (Int) -> Unit,
    onUpdateDefaultReportPeriod: (String) -> Unit,
    onUpdateDefaultReportMode: (String) -> Unit,
    onUpdateConfirmBeforeDelete: (Boolean) -> Unit,
    onRestoreHiddenTrackers: () -> Unit,
    onConnectGoogle: () -> Unit,
    onSignOutGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onBuildJsonExport: suspend () -> String,
    onBuildCsvExport: suspend () -> String,
    onImportJson: (String) -> Unit,
    onSetAiPermission: (String, Boolean) -> Unit = { _, _ -> },
    onSetAutoBackupEnabled: (Boolean) -> Unit = {},
    onCreateAutoBackupNow: () -> Unit = {},
    onRestoreAutoBackup: (String) -> Unit = {},
    onBuildEncryptedBackup: suspend (String) -> Result<String> = { Result.failure(IllegalStateException("Unavailable")) },
    onImportEncryptedBackup: (String, String) -> Unit = { _, _ -> },
    onImportCsv: (String) -> Unit = {},
    onRunIntegrityCheck: () -> Unit = {},
    onRepairIntegrityIssues: () -> Unit = {},
    onRestoreTrashItem: (TrashItem) -> Unit = {},
    onDeleteTrashItem: (String) -> Unit = {},
    onEmptyTrash: () -> Unit = {},
    onRetrySyncQueue: () -> Unit = {},
    onPreviewEncryptedBackup: suspend (String, String) -> Result<Pair<String, BackupPreview>> = { _, _ -> Result.failure(IllegalStateException("Unavailable")) },
    onPreviewAutoBackup: suspend (String) -> Result<Pair<String, BackupPreview>> = { Result.failure(IllegalStateException("Unavailable")) },
    onImportJsonSelective: (String, Set<String>?) -> Unit = { _, _ -> }
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var renamingNavTab by remember { mutableStateOf<Pair<String, String>?>(null) }

    var nameInput by remember(state.settings.userName) { mutableStateOf(state.settings.userName) }
    var taglineInput by remember(state.settings.dashboardGreetingTagline) { mutableStateOf(state.settings.dashboardGreetingTagline) }
    var pinInput by remember(state.settings.habitPinCode) { mutableStateOf(state.settings.habitPinCode) }
    var currencyInput by remember(state.settings.defaultCurrency) { mutableStateOf(state.settings.defaultCurrency) }
    var yenRateInput by remember(state.settings.yenToEgpRate) { mutableStateOf(state.settings.yenToEgpRate.toString()) }
    var targetWeightInput by remember(state.settings.targetWeightKg) { mutableStateOf(state.settings.targetWeightKg.toString()) }
    var revMinutesInput by remember(state.settings.defaultRevisionMinutes) { mutableStateOf(state.settings.defaultRevisionMinutes.toString()) }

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

        // 1. Profile & Languages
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = state.settings.language == lang,
                            onClick = { onUpdateLanguage(lang) },
                            label = { Text(lang.nativeLabel) },
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }
            }
        }

        // 2. Layout & Appearance Customization (Navbar Position, Palette, Density, Corners, Visibility)
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(strings.customizationSection, style = MaterialTheme.typography.titleMedium)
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
                Text(strings.accentPaletteLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPalette.entries.forEach { palette ->
                        val selected = state.settings.accentPalette == palette
                        Surface(
                            shape = CircleShape,
                            color = Color(palette.swatchHex),
                            border = BorderStroke(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { onUpdateAccentPalette(palette) }
                                .testTag("palette_chip_${palette.name.lowercase()}")
                        ) {
                            if (selected) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = palette.name,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.navbarPositionLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        NavbarPosition.AUTO to strings.navPosAuto,
                        NavbarPosition.BOTTOM to strings.navPosBottom,
                        NavbarPosition.TOP to strings.navPosTop,
                        NavbarPosition.LEFT to strings.navPosLeft,
                        NavbarPosition.RIGHT to strings.navPosRight
                    ).forEach { (pos, label) ->
                        FilterChip(
                            selected = state.settings.navbarPosition == pos,
                            onClick = { onUpdateNavbarPosition(pos) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("navbar_pos_${pos.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.uiDensityLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        UiDensity.COMPACT to strings.densityCompact,
                        UiDensity.STANDARD to strings.densityStandard,
                        UiDensity.SPACIOUS to strings.densitySpacious
                    ).forEach { (density, label) ->
                        FilterChip(
                            selected = state.settings.uiDensity == density,
                            onClick = { onUpdateUiDensity(density) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("density_chip_${density.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.cornerStyleLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        CornerStyle.SHARP to strings.cornerSharp,
                        CornerStyle.ROUNDED to strings.cornerRounded,
                        CornerStyle.PILL to strings.cornerPill
                    ).forEach { (style, label) ->
                        FilterChip(
                            selected = state.settings.cornerStyle == style,
                            onClick = { onUpdateCornerStyle(style) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("corner_chip_${style.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.startTabLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        StartTab.HOME to strings.navHome,
                        StartTab.AI to strings.navAi,
                        StartTab.TASKS to strings.navTasks,
                        StartTab.TRACKERS to strings.navTrackers,
                        StartTab.REPORTS to strings.navReports
                    ).forEach { (tab, label) ->
                        FilterChip(
                            selected = state.settings.startTab == tab,
                            onClick = { onUpdateStartTab(tab) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("start_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.homeLayoutPresetLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        HomeLayoutPreset.BALANCED to strings.homePresetBalanced,
                        HomeLayoutPreset.FOCUS_FIRST to strings.homePresetFocus,
                        HomeLayoutPreset.FINANCE_FIRST to strings.homePresetFinance,
                        HomeLayoutPreset.COMPACT to strings.homePresetCompact
                    ).forEach { (preset, label) ->
                        FilterChip(
                            selected = state.settings.homeLayoutPreset == preset,
                            onClick = { onUpdateHomeLayoutPreset(preset) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("settings_home_preset_${preset.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.homeKpiColumnsLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to strings.navPosAuto, 1 to "1", 2 to "2", 3 to "3").forEach { (cols, label) ->
                        FilterChip(
                            selected = state.settings.dashboardKpiColumns == cols,
                            onClick = { onUpdateDashboardKpiColumns(cols) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("settings_kpi_cols_$cols")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = taglineInput,
                    onValueChange = {
                        taglineInput = it.take(80)
                        onUpdateDashboardTagline(taglineInput)
                    },
                    label = { Text(strings.homeTaglineLabel) },
                    placeholder = { Text(strings.homeTaglinePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_home_tagline_input")
                )

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Spacer(Modifier.height(6.dp))

                SettingsSwitchRow(
                    label = strings.showTopBarLangLabel,
                    checked = state.settings.showTopBarLangToggle,
                    onCheckedChange = onUpdateShowTopBarLangToggle,
                    testTag = "switch_topbar_lang"
                )
                SettingsSwitchRow(
                    label = strings.showTopBarThemeLabel,
                    checked = state.settings.showTopBarThemeToggle,
                    onCheckedChange = onUpdateShowTopBarThemeToggle,
                    testTag = "switch_topbar_theme"
                )
                SettingsSwitchRow(
                    label = strings.showDashHeroLabel,
                    checked = state.settings.showDashboardHero,
                    onCheckedChange = onUpdateShowDashboardHero,
                    testTag = "switch_dash_hero"
                )
                SettingsSwitchRow(
                    label = strings.showDashPinnedLabel,
                    checked = state.settings.showDashboardPinned,
                    onCheckedChange = onUpdateShowDashboardPinned,
                    testTag = "switch_dash_pinned"
                )
                SettingsSwitchRow(
                    label = strings.showDashAiBriefLabel,
                    checked = state.settings.showDashboardAiBrief,
                    onCheckedChange = onUpdateShowDashboardAiBrief,
                    testTag = "switch_dash_ai_brief"
                )
                SettingsSwitchRow(
                    label = strings.showDashQuickActionsLabel,
                    checked = state.settings.showDashboardQuickActions,
                    onCheckedChange = onUpdateShowDashboardQuickActions,
                    testTag = "switch_dash_quick"
                )
                SettingsSwitchRow(
                    label = strings.showDashKpisLabel,
                    checked = state.settings.showDashboardKpis,
                    onCheckedChange = onUpdateShowDashboardKpis,
                    testTag = "switch_dash_kpis"
                )
                SettingsSwitchRow(
                    label = strings.showDashCashflowLabel,
                    checked = state.settings.showDashboardCashflowChart,
                    onCheckedChange = onUpdateShowDashboardCashflowChart,
                    testTag = "switch_dash_cashflow"
                )
                SettingsSwitchRow(
                    label = strings.os.goalsTitle,
                    checked = state.settings.showDashboardGoals,
                    onCheckedChange = onUpdateShowDashboardGoals,
                    testTag = "switch_dash_goals"
                )
                SettingsSwitchRow(
                    label = strings.os.upcomingDeadlinesTitle,
                    checked = state.settings.showDashboardDeadlines,
                    onCheckedChange = onUpdateShowDashboardDeadlines,
                    testTag = "switch_dash_deadlines"
                )
                SettingsSwitchRow(
                    label = strings.os.personalMilestonesTitle,
                    checked = state.settings.showDashboardMilestones,
                    onCheckedChange = onUpdateShowDashboardMilestones,
                    testTag = "switch_dash_milestones"
                )
                SettingsSwitchRow(
                    label = strings.showDashTodaysTasksLabel,
                    checked = state.settings.showDashboardTodaysTasks,
                    onCheckedChange = onUpdateShowDashboardTodaysTasks,
                    testTag = "switch_dash_tasks"
                )
                SettingsSwitchRow(
                    label = strings.showDashTodaysStudyLabel,
                    checked = state.settings.showDashboardTodaysStudy,
                    onCheckedChange = onUpdateShowDashboardTodaysStudy,
                    testTag = "switch_dash_study"
                )
                SettingsSwitchRow(
                    label = strings.os.recentActivityTitle,
                    checked = state.settings.showDashboardRecentActivity,
                    onCheckedChange = onUpdateShowDashboardRecentActivity,
                    testTag = "switch_dash_recent_activity"
                )

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Spacer(Modifier.height(10.dp))

                Text(strings.customizeTabsSection, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                val orderedTabs = state.settings.orderedNavTabs()
                val customTabNames = state.settings.navTabNames()
                orderedTabs.forEachIndexed { idx, tabKey ->
                    val defaultTabLabel = when (tabKey) {
                        "HOME" -> strings.navHome
                        "AI" -> strings.navAi
                        "TASKS" -> strings.navTasks
                        "TRACKERS" -> strings.navTrackers
                        "REPORTS" -> strings.navReports
                        else -> strings.navSettings
                    }
                    val displayTabLabel = customTabNames[tabKey] ?: defaultTabLabel
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayTabLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 4.dp)
                        )
                        MoveUpDownButtons(
                            canMoveUp = idx > 0,
                            canMoveDown = idx < orderedTabs.lastIndex,
                            onMoveUp = { onMoveNavTab(tabKey, -1) },
                            onMoveDown = { onMoveNavTab(tabKey, 1) }
                        )
                        IconButton(
                            onClick = { renamingNavTab = tabKey to displayTabLabel },
                            modifier = Modifier.testTag("rename_tab_${tabKey.lowercase()}")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = strings.renameLabel, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onResetOrganization,
                    modifier = Modifier.fillMaxWidth().testTag("reset_organization_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.resetOrderButton)
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onResetAppearance,
                    modifier = Modifier.fillMaxWidth().testTag("reset_appearance_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.resetAppearanceButton)
                }
            }
        }

        // 3. Trackers & Workflow Defaults
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(strings.workflowSettingsSection, style = MaterialTheme.typography.titleMedium)
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencySelectorField(
                        value = currencyInput,
                        onValueChange = {
                            currencyInput = it
                            onUpdateDefaultCurrency(it)
                        },
                        label = strings.currencyLabel,
                        modifier = Modifier.weight(1f),
                        testTag = "default_currency_select"
                    )
                    OutlinedTextField(
                        value = yenRateInput,
                        onValueChange = { raw ->
                            val clean = InputSanitizers.filterDecimalInput(raw, maxLength = 10)
                            yenRateInput = clean
                            clean.toDoubleOrNull()?.takeIf { it > 0.0 }?.let(onUpdateYenToEgpRate)
                        },
                        label = { Text("${strings.exchangeRateLabel} (¥)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("yen_rate_input")
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetWeightInput,
                        onValueChange = { raw ->
                            val clean = InputSanitizers.filterDecimalInput(raw, maxLength = 6)
                            targetWeightInput = clean
                            clean.toDoubleOrNull()?.takeIf { it > 0.0 }?.let(onUpdateTargetWeightKg)
                        },
                        label = { Text(strings.targetWeightLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("target_weight_input")
                    )
                    OutlinedTextField(
                        value = revMinutesInput,
                        onValueChange = { raw ->
                            val clean = InputSanitizers.filterIntInput(raw, maxLength = 3)
                            revMinutesInput = clean
                            clean.toIntOrNull()?.takeIf { it in 5..720 }?.let(onUpdateDefaultRevisionMinutes)
                        },
                        label = { Text(strings.defaultRevisionMinutesLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("default_rev_minutes_input")
                    )
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.weekStartDayLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    strings.dayNamesShort.forEachIndexed { idx, dayName ->
                        FilterChip(
                            selected = state.settings.weekStartDay == idx,
                            onClick = { onUpdateWeekStartDay(idx) },
                            label = { Text(dayName) },
                            modifier = Modifier.testTag("week_start_day_$idx")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(strings.defaultReportPeriodLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "DAY" to strings.reportPeriodDay,
                        "WEEK" to strings.reportPeriodWeek,
                        "MONTH" to strings.reportPeriodMonth,
                        "YEAR" to strings.reportPeriodYear
                    ).forEach { (periodKey, label) ->
                        FilterChip(
                            selected = state.settings.defaultReportPeriod == periodKey,
                            onClick = { onUpdateDefaultReportPeriod(periodKey) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("default_report_period_${periodKey.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(strings.defaultReportModeLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "BRIEF" to strings.reportModeBrief,
                        "DETAILED" to strings.reportModeDetailed
                    ).forEach { (modeKey, label) ->
                        FilterChip(
                            selected = state.settings.defaultReportMode == modeKey,
                            onClick = { onUpdateDefaultReportMode(modeKey) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("default_report_mode_${modeKey.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Spacer(Modifier.height(6.dp))

                SettingsSwitchRow(
                    label = strings.confirmBeforeDeleteLabel,
                    checked = state.settings.confirmBeforeDelete,
                    onCheckedChange = onUpdateConfirmBeforeDelete,
                    testTag = "switch_confirm_delete"
                )
                SettingsSwitchRow(
                    label = strings.discreteModeLabel,
                    checked = state.settings.habitDiscreteMode,
                    onCheckedChange = onUpdateHabitDiscreteMode,
                    testTag = "switch_habit_discrete"
                )

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        val cleaned = InputSanitizers.filterIntInput(it, maxLength = 4)
                        pinInput = cleaned
                        if (cleaned.isEmpty() || cleaned.length == 4) {
                            onUpdateHabitPin(cleaned)
                        }
                    },
                    label = { Text(strings.privacyPinLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("habit_pin_input")
                )

                if (state.settings.hiddenBuiltinTrackers().isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRestoreHiddenTrackers,
                        modifier = Modifier.fillMaxWidth().testTag("settings_restore_hidden_trackers")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.restoreHiddenTrackers)
                    }
                }
            }
        }

        // 4. Google Account Cloud Sync & Backup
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

        // 5. AI Module Privacy Controls
        item {
            AiPrivacySettingsSection(
                state = state,
                onSetAiPermission = onSetAiPermission
            )
        }

        // 6. Data Management, Auto Backups, Encrypted Backups, CSV Import, Integrity & Trash
        item {
            DataManagementAndTrashSection(
                state = state,
                onSetAutoBackupEnabled = onSetAutoBackupEnabled,
                onCreateAutoBackupNow = onCreateAutoBackupNow,
                onRestoreAutoBackup = onRestoreAutoBackup,
                onBuildEncryptedBackup = onBuildEncryptedBackup,
                onImportEncryptedBackup = onImportEncryptedBackup,
                onImportCsv = onImportCsv,
                onRunIntegrityCheck = onRunIntegrityCheck,
                onRepairIntegrityIssues = onRepairIntegrityIssues,
                onRestoreTrashItem = onRestoreTrashItem,
                onDeleteTrashItem = onDeleteTrashItem,
                onEmptyTrash = onEmptyTrash,
                onRetrySyncQueue = onRetrySyncQueue,
                onPreviewEncryptedBackup = onPreviewEncryptedBackup,
                onPreviewAutoBackup = onPreviewAutoBackup,
                onImportJsonSelective = onImportJsonSelective
            )
        }
    }

    renamingNavTab?.let { (tabKey, currentLabel) ->
        RenameItemDialog(
            title = strings.renameLabel,
            initialValue = currentLabel,
            onDismiss = { renamingNavTab = null },
            onConfirm = { newName ->
                onRenameNavTab(tabKey, newName)
                renamingNavTab = null
            }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Normal,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
