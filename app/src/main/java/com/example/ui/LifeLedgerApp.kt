package com.example.ui

import android.app.Application
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogleAccount
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.NavbarPosition
import com.example.data.prefs.StartTab
import com.example.data.prefs.UserSettings
import com.example.data.prefs.UserSettingsRepository
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.components.GlobalQuickAddSheet
import com.example.ui.components.GlobalSearchSheet
import com.example.ui.components.LocalConfirmBeforeDelete
import com.example.ui.components.LocalUiDensity
import com.example.ui.components.UnifiedCalendarSheet
import com.example.ui.screens.AiScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProductivityScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.screens.trackers.TrackerRoute
import com.example.ui.screens.trackers.TrackersHubScreen
import com.example.ui.theme.LifeLedgerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab { HOME, AI, TASKS, TRACKERS, REPORTS, SETTINGS }

private data class NavItemSpec(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun LifeLedgerApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsRepo = remember(context) { UserSettingsRepository(context.applicationContext) }
    val rootSettings by settingsRepo.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var splashAnimationFinished by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    // Opening launch animation + silent auto sign-in attempt on cold start (skipped when user chose offline mode)
    LaunchedEffect(Unit) {
        delay(200)
        val initialSettings = withContext(Dispatchers.IO) {
            runCatching { settingsRepo.settings.first() }.getOrDefault(UserSettings())
        }
        if (!initialSettings.skippedAuthOffline && Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
        delay(850)
        splashAnimationFinished = true
    }

    val strings = remember(rootSettings.language) { stringsFor(rootSettings.language) }
    val layoutDirection = if (rootSettings.language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
        LocalUiDensity provides rootSettings.uiDensity,
        LocalConfirmBeforeDelete provides rootSettings.confirmBeforeDelete
    ) {
        LifeLedgerTheme(
            themeMode = rootSettings.themeMode,
            language = rootSettings.language,
            accentPalette = rootSettings.accentPalette,
            cornerStyle = rootSettings.cornerStyle
        ) {
            val activeUser = currentUser
            val hasWorkspaceAccess = activeUser != null || rootSettings.skippedAuthOffline
            val showWorkspace = hasWorkspaceAccess && splashAnimationFinished

            val triggerGoogleSignIn: () -> Unit = {
                authErrorMessage = null
                isSigningIn = true
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isSigningIn = false
                        splashAnimationFinished = true
                    },
                    onAuthError = { msg ->
                        isSigningIn = false
                        authErrorMessage = msg
                    },
                    scope = scope,
                    onAuthCancelled = {
                        isSigningIn = false
                    }
                )
            }

            AnimatedContent(
                targetState = showWorkspace,
                transitionSpec = {
                    (fadeIn(tween(450)) + scaleIn(initialScale = 0.97f, animationSpec = tween(450)))
                        .togetherWith(fadeOut(tween(300)))
                },
                label = "authGateTransition"
            ) { unlocked ->
                if (!unlocked || !hasWorkspaceAccess) {
                    WelcomeAuthScreen(
                        currentLanguage = rootSettings.language,
                        isAuthenticatedPendingTransition = activeUser != null,
                        isSigningIn = isSigningIn,
                        authErrorMessage = authErrorMessage,
                        onSelectLanguage = { lang ->
                            scope.launch { settingsRepo.setLanguage(lang) }
                        },
                        onSignInGoogle = triggerGoogleSignIn,
                        onSkipSignIn = {
                            scope.launch {
                                settingsRepo.setSkippedAuthOffline(true)
                                splashAnimationFinished = true
                            }
                        }
                    )
                } else {
                    val sessionKey = activeUser?.uid ?: "offline"
                    key(sessionKey) {
                        val databaseId = remember(context) {
                            context.applicationContext.getString(R.string.firestore_database_id)
                        }
                        val viewModel: LifeLedgerViewModel = viewModel(
                            key = sessionKey,
                            factory = LifeLedgerViewModel.provideFactory(
                                databaseId = databaseId,
                                currentUserId = activeUser?.uid.orEmpty(),
                                userEmail = activeUser?.email.orEmpty(),
                                userDisplayName = activeUser?.displayName.orEmpty()
                            )
                        )
                        MainWorkspaceScreen(
                            viewModel = viewModel,
                            initialStartTab = rootSettings.startTab,
                            onConnectGoogle = triggerGoogleSignIn,
                            onSignOut = {
                                signOutGoogleAccount(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onBeforeSignOut = { viewModel.prepareSignOutTeardown() },
                                    onSignOutComplete = {
                                        authErrorMessage = null
                                        isSigningIn = false
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspaceScreen(
    viewModel: LifeLedgerViewModel,
    initialStartTab: StartTab,
    onConnectGoogle: () -> Unit,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val aiBriefState by viewModel.aiBriefState.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current

    var currentTab by remember(state.settings.activeUserUid) {
        mutableStateOf(
            when (initialStartTab) {
                StartTab.HOME -> AppTab.HOME
                StartTab.AI -> AppTab.AI
                StartTab.TASKS -> AppTab.TASKS
                StartTab.TRACKERS -> AppTab.TRACKERS
                StartTab.REPORTS -> AppTab.REPORTS
            }
        )
    }
    var activeTracker by remember { mutableStateOf(TrackerRoute.HUB) }
    var selectedCustomTableId by remember { mutableStateOf<String?>(null) }
    var pendingAiPrompt by remember { mutableStateOf("") }
    var quickAddTask by remember { mutableStateOf(false) }
    var quickAddExpense by remember { mutableStateOf(false) }
    var quickAddFitness by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showGlobalQuickAdd by remember { mutableStateOf(false) }
    var showUnifiedCalendar by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.undoEvent.collect { undo ->
            val res = snackbarHostState.showSnackbar(
                message = "${strings.deletedNotice}: ${undo.message}",
                actionLabel = strings.undoLabel,
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.executeUndo(undo)
            }
        }
    }

    val customTabNames = state.settings.navTabNames()
    val navSpecsByKey = mapOf(
        "HOME" to NavItemSpec(AppTab.HOME, customTabNames["HOME"] ?: strings.navHome, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        "AI" to NavItemSpec(AppTab.AI, customTabNames["AI"] ?: strings.navAi, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
        "TASKS" to NavItemSpec(AppTab.TASKS, customTabNames["TASKS"] ?: strings.navTasks, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
        "TRACKERS" to NavItemSpec(AppTab.TRACKERS, customTabNames["TRACKERS"] ?: strings.navTrackers, Icons.Filled.GridView, Icons.Outlined.GridView),
        "REPORTS" to NavItemSpec(AppTab.REPORTS, customTabNames["REPORTS"] ?: strings.navReports, Icons.Filled.Assessment, Icons.Outlined.Assessment),
        "SETTINGS" to NavItemSpec(AppTab.SETTINGS, customTabNames["SETTINGS"] ?: strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings)
    )
    val navItems = state.settings.orderedNavTabs().mapNotNull { navSpecsByKey[it] }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val effectiveNavPosition = when (state.settings.navbarPosition) {
            NavbarPosition.AUTO -> if (isWide) NavbarPosition.LEFT else NavbarPosition.BOTTOM
            else -> state.settings.navbarPosition
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        title = { Text(strings.appTitle) },
                        actions = {
                            IconButton(
                                onClick = { showUnifiedCalendar = true },
                                modifier = Modifier.testTag("topbar_unified_calendar")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = strings.os.viewCalendar
                                )
                            }
                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier.testTag("topbar_global_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = strings.os.globalSearchTitle
                                )
                            }
                            IconButton(
                                onClick = { showGlobalQuickAdd = true },
                                modifier = Modifier.testTag("topbar_quick_add")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = strings.os.quickAddTitle
                                )
                            }
                            if (state.settings.showTopBarLangToggle) {
                                var langMenuExpanded by remember { mutableStateOf(false) }
                                Box {
                                    TextButton(
                                        onClick = { langMenuExpanded = true },
                                        modifier = Modifier.testTag("topbar_language_toggle")
                                    ) {
                                        Text(state.settings.language.code.uppercase())
                                    }
                                    DropdownMenu(
                                        expanded = langMenuExpanded,
                                        onDismissRequest = { langMenuExpanded = false }
                                    ) {
                                        AppLanguage.entries.forEach { lang ->
                                            DropdownMenuItem(
                                                text = { Text("${lang.nativeLabel} (${lang.code.uppercase()})") },
                                                trailingIcon = if (state.settings.language == lang) {
                                                    { Icon(Icons.Filled.Check, contentDescription = null) }
                                                } else null,
                                                onClick = {
                                                    viewModel.setLanguage(lang)
                                                    langMenuExpanded = false
                                                },
                                                modifier = Modifier.testTag("topbar_lang_${lang.code}")
                                            )
                                        }
                                    }
                                }
                            }
                            if (state.settings.showTopBarThemeToggle) {
                                IconButton(
                                    onClick = {
                                        val nextTheme = if (state.settings.themeMode == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
                                        viewModel.setThemeMode(nextTheme)
                                    },
                                    modifier = Modifier.testTag("topbar_theme_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (state.settings.themeMode == AppThemeMode.DARK) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                        contentDescription = strings.themeLabel
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    if (effectiveNavPosition == NavbarPosition.TOP) {
                        val selectedIndex = navItems.indexOfFirst { it.tab == currentTab }.coerceAtLeast(0)
                        if (isWide) {
                            PrimaryTabRow(selectedTabIndex = selectedIndex) {
                                navItems.forEach { item ->
                                    val selected = currentTab == item.tab
                                    Tab(
                                        selected = selected,
                                        onClick = {
                                            currentTab = item.tab
                                            if (item.tab != AppTab.TRACKERS) activeTracker = TrackerRoute.HUB
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        text = { Text(item.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                    )
                                }
                            }
                        } else {
                            PrimaryScrollableTabRow(
                                selectedTabIndex = selectedIndex,
                                edgePadding = 8.dp
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentTab == item.tab
                                    Tab(
                                        selected = selected,
                                        onClick = {
                                            currentTab = item.tab
                                            if (item.tab != AppTab.TRACKERS) activeTracker = TrackerRoute.HUB
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        text = { Text(item.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (effectiveNavPosition == NavbarPosition.BOTTOM) {
                    NavigationBar {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentTab = item.tab
                                    if (item.tab != AppTab.TRACKERS) activeTracker = TrackerRoute.HUB
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val currentLayoutDir = LocalLayoutDirection.current
            val railRowLayoutDir = if (effectiveNavPosition == NavbarPosition.LEFT || effectiveNavPosition == NavbarPosition.RIGHT) {
                LayoutDirection.Ltr
            } else {
                currentLayoutDir
            }

            CompositionLocalProvider(LocalLayoutDirection provides railRowLayoutDir) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (effectiveNavPosition == NavbarPosition.LEFT) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            navItems.forEach { item ->
                                val selected = currentTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = item.tab
                                        if (item.tab != AppTab.TRACKERS) activeTracker = TrackerRoute.HUB
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides currentLayoutDir) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(modifier = Modifier.widthIn(max = 980.dp).fillMaxSize()) {
                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = {
                                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220)))
                                            .togetherWith(fadeOut(tween(150)))
                                    },
                                    label = "mainTabTransition"
                                ) { activeTab ->
                                when (activeTab) {
                                    AppTab.HOME -> DashboardScreen(
                                        state = state,
                                        aiBriefState = aiBriefState,
                                        isWideScreen = isWide,
                                        onAutoLoadAiBrief = viewModel::ensureInitialAiBrief,
                                        onRefreshAiBrief = viewModel::generateAiBrief,
                                        onOpenAiTab = { currentTab = AppTab.AI },
                                        onQuickAddTask = {
                                            quickAddTask = true
                                            currentTab = AppTab.TASKS
                                        },
                                        onQuickAddExpense = {
                                            quickAddExpense = true
                                            activeTracker = TrackerRoute.BUDGET
                                            currentTab = AppTab.TRACKERS
                                        },
                                        onQuickLogFitness = {
                                            quickAddFitness = true
                                            activeTracker = TrackerRoute.FITNESS
                                            currentTab = AppTab.TRACKERS
                                        },
                                        onQuickCheckInHabit = { viewModel.markCleanToday("") },
                                        onNavigateReports = { currentTab = AppTab.REPORTS },
                                         onOpenTracker = { route ->
                                            when (route) {
                                                "tasks" -> currentTab = AppTab.TASKS
                                                "goals" -> { activeTracker = TrackerRoute.GOALS; currentTab = AppTab.TRACKERS }
                                                "japan" -> { activeTracker = TrackerRoute.JAPAN; currentTab = AppTab.TRACKERS }
                                                "budget" -> { activeTracker = TrackerRoute.BUDGET; currentTab = AppTab.TRACKERS }
                                                "fitness" -> { activeTracker = TrackerRoute.FITNESS; currentTab = AppTab.TRACKERS }
                                                "revision" -> { activeTracker = TrackerRoute.REVISION; currentTab = AppTab.TRACKERS }
                                                "habit" -> { activeTracker = TrackerRoute.HABIT; currentTab = AppTab.TRACKERS }
                                                "tutoring" -> { activeTracker = TrackerRoute.TUTORING; currentTab = AppTab.TRACKERS }
                                                "media" -> { activeTracker = TrackerRoute.MEDIA; currentTab = AppTab.TRACKERS }
                                            }
                                        },
                                        onOpenPinnedItem = { pin ->
                                            if (pin.kind == "AI_PROMPT" && pin.targetId.isNotBlank()) {
                                                pendingAiPrompt = pin.targetId
                                                currentTab = AppTab.AI
                                            } else {
                                                val targetTab = AppTab.entries.firstOrNull { it.name == pin.targetTab } ?: AppTab.HOME
                                                currentTab = targetTab
                                                if (targetTab == AppTab.TRACKERS) {
                                                    val route = TrackerRoute.entries.firstOrNull { it.name == pin.trackerRoute } ?: TrackerRoute.HUB
                                                    if (route == TrackerRoute.CUSTOM) {
                                                        selectedCustomTableId = pin.targetId.ifBlank { selectedCustomTableId }
                                                    }
                                                    activeTracker = route
                                                }
                                            }
                                        },
                                        onTogglePin = viewModel::togglePin,
                                        onMovePinnedItem = viewModel::movePinnedItem,
                                        onRenamePinnedItem = viewModel::renamePinnedItem,
                                        onToggleTodo = viewModel::toggleTodo,
                                        onTogglePlannerBlock = viewModel::togglePlannerBlock,
                                        onToggleRevision = viewModel::toggleRevisionBlock,
                                        onOpenTimelineTarget = { ev ->
                                            val targetTab = AppTab.entries.firstOrNull { it.name == ev.targetTab } ?: AppTab.HOME
                                            currentTab = targetTab
                                            if (targetTab == AppTab.TRACKERS) {
                                                val route = TrackerRoute.entries.firstOrNull { it.name == ev.trackerRoute } ?: TrackerRoute.HUB
                                                if (route == TrackerRoute.CUSTOM && ev.targetId.isNotBlank()) {
                                                    selectedCustomTableId = ev.targetId
                                                }
                                                activeTracker = route
                                            }
                                        },
                                        onUpdateRangeFilter = viewModel::setRangeFilter,
                                        onUpdateShowHero = viewModel::setShowDashboardHero,
                                        onUpdateShowPinned = viewModel::setShowDashboardPinned,
                                        onUpdateShowAiBrief = viewModel::setShowDashboardAiBrief,
                                        onUpdateShowQuickActions = viewModel::setShowDashboardQuickActions,
                                        onUpdateShowKpis = viewModel::setShowDashboardKpis,
                                        onUpdateShowCashflow = viewModel::setShowDashboardCashflowChart,
                                        onUpdateShowGoals = viewModel::setShowDashboardGoals,
                                        onUpdateShowDeadlines = viewModel::setShowDashboardDeadlines,
                                        onUpdateShowMilestones = viewModel::setShowDashboardMilestones,
                                        onUpdateShowTodaysTasks = viewModel::setShowDashboardTodaysTasks,
                                        onUpdateShowTodaysStudy = viewModel::setShowDashboardTodaysStudy,
                                        onUpdateShowRecentActivity = viewModel::setShowDashboardRecentActivity,
                                        onUpdateHomeLayoutPreset = viewModel::setHomeLayoutPreset,
                                        onMoveHomeSection = viewModel::moveHomeSection,
                                        onRenameHomeSection = viewModel::renameHomeSection,
                                        onUpdateKpiColumns = viewModel::setDashboardKpiColumns,
                                        onUpdateHomeTagline = viewModel::setDashboardGreetingTagline,
                                        onResetHomeCustomization = viewModel::resetHomeCustomization
                                    )

                                    AppTab.AI -> AiScreen(
                                        state = state,
                                        chatState = aiChatState,
                                        initialPromptText = pendingAiPrompt,
                                        onConsumedInitialPrompt = { pendingAiPrompt = "" },
                                        onSendMessage = viewModel::sendAiChatMessage,
                                        onToggleIncludeContext = viewModel::setAiIncludeWorkspaceContext,
                                        onClearChat = viewModel::clearAiChat,
                                        onRetryLastPrompt = viewModel::retryLastAiChatPrompt,
                                        onSavePrompt = viewModel::saveAiPrompt,
                                        onRenamePrompt = viewModel::renameAiPrompt,
                                        onDeletePrompt = viewModel::deleteAiPrompt,
                                        onTogglePin = viewModel::togglePin,
                                        onSetAiPermission = viewModel::setAiModulePermission,
                                        onApproveProposal = viewModel::approveAiProposal,
                                        onDismissProposal = viewModel::dismissAiProposal
                                    )

                                    AppTab.TASKS -> ProductivityScreen(
                                        state = state,
                                        openAddTodoDialogInitially = quickAddTask,
                                        onConsumedInitialDialog = { quickAddTask = false },
                                        onUpsertTodo = viewModel::upsertTodo,
                                        onToggleTodo = viewModel::toggleTodo,
                                        onToggleTodoSubtask = viewModel::toggleTodoSubtask,
                                        onDuplicateTodo = viewModel::duplicateTodo,
                                        onMoveTodoOrder = viewModel::moveTodoOrder,
                                        onClearCompletedTodos = viewModel::clearCompletedTodos,
                                        onDeleteTodo = viewModel::deleteTodo,
                                        onUpsertPlannerBlock = viewModel::upsertPlannerBlock,
                                        onTogglePlannerBlock = viewModel::togglePlannerBlock,
                                        onDuplicatePlannerBlock = viewModel::duplicatePlannerBlock,
                                        onMovePlannerOrder = viewModel::movePlannerOrder,
                                        onClearCompletedPlannerBlocks = viewModel::clearCompletedPlannerBlocks,
                                        onDeletePlannerBlock = viewModel::deletePlannerBlock,
                                        onTogglePin = viewModel::togglePin,
                                        onSetTodoSortMode = viewModel::setTodoSortMode,
                                        onSetTodoGroupMode = viewModel::setTodoGroupMode,
                                        onSetTodoViewStyle = viewModel::setTodoViewStyle,
                                        onSetTodoShowCompleted = viewModel::setTodoShowCompleted,
                                        onSetPlannerSortMode = viewModel::setPlannerSortMode,
                                        onSetPlannerViewStyle = viewModel::setPlannerViewStyle,
                                        onSetPlannerShowCompleted = viewModel::setPlannerShowCompleted,
                                        onAddTodoCategory = viewModel::addTodoCategory,
                                        onRenameTodoCategory = viewModel::renameTodoCategory,
                                        onDeleteTodoCategory = viewModel::deleteTodoCategory,
                                        onMoveTodoCategory = viewModel::moveTodoCategory,
                                        onAddPlannerTag = viewModel::addPlannerTag,
                                        onRenamePlannerTag = viewModel::renamePlannerTag,
                                        onDeletePlannerTag = viewModel::deletePlannerTag,
                                        onAddPlannerViewType = viewModel::addPlannerViewType,
                                        onRenamePlannerViewType = viewModel::renamePlannerViewType,
                                        onDeletePlannerViewType = viewModel::deletePlannerViewType,
                                        onResetProductivityCustomization = viewModel::resetProductivityCustomization
                                    )

                                    AppTab.TRACKERS -> TrackersHubScreen(
                                        state = state,
                                        activeTracker = activeTracker,
                                        selectedCustomTableId = selectedCustomTableId,
                                        openAddExpenseInitially = quickAddExpense,
                                        openAddFitnessInitially = quickAddFitness,
                                        onConsumedQuickDialog = {
                                            quickAddExpense = false
                                            quickAddFitness = false
                                        },
                                        onSelectTracker = {
                                            activeTracker = it
                                            if (it != TrackerRoute.CUSTOM) selectedCustomTableId = null
                                        },
                                        onSelectCustomTable = { tableId ->
                                            selectedCustomTableId = tableId
                                            activeTracker = TrackerRoute.CUSTOM
                                        },
                                        viewModel = viewModel
                                    )

                                    AppTab.REPORTS -> ReportsScreen(
                                        state = state,
                                        onGenerateReport = viewModel::generatePdfReport,
                                        onDeleteReport = viewModel::deleteGeneratedReport,
                                        onTogglePin = viewModel::togglePin,
                                        onRenameReport = viewModel::renameReport
                                    )

                                    AppTab.SETTINGS -> SettingsScreen(
                                        state = state,
                                        onUpdateUserName = viewModel::setUserName,
                                        onUpdateLanguage = viewModel::setLanguage,
                                        onUpdateTheme = viewModel::setThemeMode,
                                        onUpdateAccentPalette = viewModel::setAccentPalette,
                                        onUpdateNavbarPosition = viewModel::setNavbarPosition,
                                        onUpdateUiDensity = viewModel::setUiDensity,
                                        onUpdateCornerStyle = viewModel::setCornerStyle,
                                        onUpdateStartTab = viewModel::setStartTab,
                                        onUpdateShowTopBarLangToggle = viewModel::setShowTopBarLangToggle,
                                        onUpdateShowTopBarThemeToggle = viewModel::setShowTopBarThemeToggle,
                                        onUpdateShowDashboardHero = viewModel::setShowDashboardHero,
                                        onUpdateShowDashboardPinned = viewModel::setShowDashboardPinned,
                                        onUpdateShowDashboardAiBrief = viewModel::setShowDashboardAiBrief,
                                        onUpdateShowDashboardQuickActions = viewModel::setShowDashboardQuickActions,
                                        onUpdateShowDashboardKpis = viewModel::setShowDashboardKpis,
                                        onUpdateShowDashboardCashflowChart = viewModel::setShowDashboardCashflowChart,
                                        onUpdateShowDashboardGoals = viewModel::setShowDashboardGoals,
                                        onUpdateShowDashboardDeadlines = viewModel::setShowDashboardDeadlines,
                                        onUpdateShowDashboardMilestones = viewModel::setShowDashboardMilestones,
                                        onUpdateShowDashboardTodaysTasks = viewModel::setShowDashboardTodaysTasks,
                                        onUpdateShowDashboardTodaysStudy = viewModel::setShowDashboardTodaysStudy,
                                        onUpdateShowDashboardRecentActivity = viewModel::setShowDashboardRecentActivity,
                                        onUpdateHomeLayoutPreset = viewModel::setHomeLayoutPreset,
                                        onUpdateDashboardKpiColumns = viewModel::setDashboardKpiColumns,
                                        onUpdateDashboardTagline = viewModel::setDashboardGreetingTagline,
                                        onMoveNavTab = viewModel::moveNavTab,
                                        onRenameNavTab = viewModel::renameNavTab,
                                        onResetOrganization = viewModel::resetOrganizationCustomization,
                                        onResetAppearance = viewModel::resetCustomizationToDefaults,
                                        onUpdateHabitPin = viewModel::setHabitPinCode,
                                        onUpdateHabitDiscreteMode = viewModel::setHabitDiscreteMode,
                                        onUpdateDefaultCurrency = viewModel::setDefaultCurrency,
                                        onUpdateYenToEgpRate = viewModel::setYenToEgpRate,
                                        onUpdateTargetWeightKg = viewModel::setTargetWeightKg,
                                        onUpdateWeekStartDay = viewModel::setWeekStartDay,
                                        onUpdateDefaultRevisionMinutes = viewModel::setDefaultRevisionMinutes,
                                        onUpdateDefaultReportPeriod = viewModel::setDefaultReportPeriod,
                                        onUpdateDefaultReportMode = viewModel::setDefaultReportMode,
                                        onUpdateConfirmBeforeDelete = viewModel::setConfirmBeforeDelete,
                                        onRestoreHiddenTrackers = viewModel::restoreHiddenBuiltinTrackers,
                                        onConnectGoogle = onConnectGoogle,
                                        onSignOutGoogle = onSignOut,
                                        onSyncNow = viewModel::syncNow,
                                        onBuildJsonExport = viewModel::buildJsonExport,
                                        onBuildCsvExport = viewModel::buildCsvExport,
                                        onImportJson = viewModel::importJsonBackup,
                                        onSetAiPermission = viewModel::setAiModulePermission,
                                        onSetAutoBackupEnabled = viewModel::setAutoBackupEnabled,
                                        onCreateAutoBackupNow = { viewModel.createAutoBackupNow("manual") },
                                        onRestoreAutoBackup = viewModel::restoreAutoBackup,
                                        onBuildEncryptedBackup = viewModel::buildEncryptedBackup,
                                        onImportEncryptedBackup = viewModel::importEncryptedBackup,
                                        onImportCsv = viewModel::importCsvRecords,
                                        onRunIntegrityCheck = viewModel::runIntegrityCheck,
                                        onRepairIntegrityIssues = viewModel::repairIntegrityIssues,
                                        onRestoreTrashItem = viewModel::restoreTrashItem,
                                        onDeleteTrashItem = viewModel::permanentlyDeleteTrashItem,
                                        onEmptyTrash = viewModel::emptyTrash,
                                        onRetrySyncQueue = viewModel::retrySyncQueue,
                                        onPreviewEncryptedBackup = viewModel::previewEncryptedBackup,
                                        onPreviewAutoBackup = viewModel::previewAutoBackup,
                                        onImportJsonSelective = viewModel::importJsonBackupSelective
                                    )
                                }
                                }
                            }
                        }
                    }

                    if (effectiveNavPosition == NavbarPosition.RIGHT) {
                        Spacer(Modifier.width(4.dp))
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            navItems.forEach { item ->
                                val selected = currentTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = item.tab
                                        if (item.tab != AppTab.TRACKERS) activeTracker = TrackerRoute.HUB
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showGlobalSearch) {
            GlobalSearchSheet(
                state = state,
                onDismiss = { showGlobalSearch = false },
                onSelectResult = { res ->
                    val targetTab = AppTab.entries.firstOrNull { it.name == res.targetTab } ?: AppTab.HOME
                    currentTab = targetTab
                    if (targetTab == AppTab.TRACKERS) {
                        val route = TrackerRoute.entries.firstOrNull { it.name == res.trackerRoute } ?: TrackerRoute.HUB
                        if (route == TrackerRoute.CUSTOM && res.targetId.isNotBlank()) {
                            selectedCustomTableId = res.targetId
                        }
                        activeTracker = route
                    }
                }
            )
        }

        if (showGlobalQuickAdd) {
            GlobalQuickAddSheet(
                onDismiss = { showGlobalQuickAdd = false },
                onAddTask = {
                    quickAddTask = true
                    currentTab = AppTab.TASKS
                },
                onAddExpense = {
                    quickAddExpense = true
                    activeTracker = TrackerRoute.BUDGET
                    currentTab = AppTab.TRACKERS
                },
                onOpenGoals = {
                    activeTracker = TrackerRoute.GOALS
                    currentTab = AppTab.TRACKERS
                },
                onLogFitness = {
                    quickAddFitness = true
                    activeTracker = TrackerRoute.FITNESS
                    currentTab = AppTab.TRACKERS
                },
                onOpenRevision = {
                    activeTracker = TrackerRoute.REVISION
                    currentTab = AppTab.TRACKERS
                },
                onCheckInHabit = {
                    viewModel.markCleanToday("")
                },
                onOpenVoiceAi = {
                    currentTab = AppTab.AI
                },
                onOpenTrackersHub = {
                    activeTracker = TrackerRoute.HUB
                    currentTab = AppTab.TRACKERS
                }
            )
        }

        if (showUnifiedCalendar) {
            UnifiedCalendarSheet(
                state = state,
                onDismiss = { showUnifiedCalendar = false },
                onNavigateEvent = { ev ->
                    val targetTab = AppTab.entries.firstOrNull { it.name == ev.targetTab } ?: AppTab.HOME
                    currentTab = targetTab
                    if (targetTab == AppTab.TRACKERS) {
                        activeTracker = TrackerRoute.entries.firstOrNull { it.name == ev.trackerRoute } ?: TrackerRoute.HUB
                    }
                }
            )
        }
    }
}
