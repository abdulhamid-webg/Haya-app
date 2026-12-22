package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.AppContainer
import com.example.domain.model.FocusSessionMode
import com.example.domain.model.FocusSessionStatus
import com.example.ui.screens.appmanager.AppManagerScreen
import com.example.ui.screens.apps.AppsDiscoveryScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.detox.DigitalDetoxScreen
import com.example.ui.screens.deviceowner.DeviceOwnerScreen
import com.example.ui.screens.dhikr.DhikrCounterScreen
import com.example.ui.screens.focus.FocusHubScreen
import com.example.ui.screens.focus.FocusModeScreen
import com.example.ui.screens.focus.StrictFocusModeScreen
import com.example.ui.screens.focus.formatCountdown
import com.example.ui.screens.hadith.HadithScreen
import com.example.ui.screens.history.RestrictionHistoryScreen
import com.example.ui.screens.intervention.InterventionScreen
import com.example.ui.screens.limits.AppTimeLimitsScreen
import com.example.ui.screens.onboarding.OnboardingWizardScreen
import com.example.ui.screens.quran.QuranReaderScreen
import com.example.ui.screens.quran.QuranScreen
import com.example.ui.screens.reconnect.ShizukuReconnectScreen
import com.example.ui.screens.reminders.RemindersScreen
import com.example.ui.screens.salah.SalahTimesScreen
import com.example.ui.screens.schedules.ScheduledRestrictionsScreen
import com.example.ui.screens.selfprotection.SelfProtectionScreen
import com.example.ui.screens.settings.AboutHayaScreen
import com.example.ui.screens.settings.AppInfoScreen
import com.example.ui.screens.settings.BackupRestoreScreen
import com.example.ui.screens.settings.PermissionsOverviewScreen
import com.example.ui.screens.settings.PrivacyScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.ShizukuStatusDetailScreen
import com.example.ui.screens.settings.ThemeSettingsScreen
import com.example.ui.screens.stats.StatisticsScreen
import com.example.ui.screens.usage.UsageAccessScreen
import com.example.ui.viewmodel.AppGateState
import com.example.ui.viewmodel.AppsViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.OnboardingViewModel
import com.example.ui.viewmodel.Phase2ViewModel
import com.example.ui.viewmodel.Phase3ViewModel

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelTabs = listOf(
    TopLevelTab(
        route = HayaDestination.DASHBOARD,
        labelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    TopLevelTab(
        route = HayaDestination.QURAN,
        labelRes = R.string.nav_quran,
        selectedIcon = Icons.Rounded.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook
    ),
    TopLevelTab(
        route = HayaDestination.FOCUS_HUB,
        labelRes = R.string.nav_focus,
        selectedIcon = Icons.Rounded.SelfImprovement,
        unselectedIcon = Icons.Outlined.SelfImprovement
    ),
    TopLevelTab(
        route = HayaDestination.STATS,
        labelRes = R.string.nav_stats,
        selectedIcon = Icons.Rounded.BarChart,
        unselectedIcon = Icons.Outlined.BarChart
    ),
    TopLevelTab(
        route = HayaDestination.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

@Composable
fun HayaNavHost(
    container: AppContainer,
    mainViewModel: MainViewModel
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val phase2ViewModel: Phase2ViewModel = viewModel(factory = Phase2ViewModel.factory(container))
    val phase2State by phase2ViewModel.uiState.collectAsStateWithLifecycle()
    val phase3ViewModel: Phase3ViewModel = viewModel(factory = Phase3ViewModel.factory(container))
    val phase3State by phase3ViewModel.uiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh live Shizuku, Usage Access, Device Owner & enforcement state whenever returning to Haya
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mainViewModel.refreshAllStatuses()
                phase2ViewModel.refreshAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.actionMessage) {
        val message = uiState.actionMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            mainViewModel.clearMessage()
        }
    }

    LaunchedEffect(phase2State.statusBanner) {
        val banner = phase2State.statusBanner
        if (!banner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(banner)
            phase2ViewModel.clearBanner()
        }
    }

    LaunchedEffect(phase3State.bannerMessage) {
        val banner = phase3State.bannerMessage
        if (!banner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(banner)
            phase3ViewModel.clearBanner()
        }
    }

    if (uiState.gateState == AppGateState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val startDestination = when (uiState.gateState) {
        AppGateState.OnboardingRequired -> HayaDestination.ONBOARDING
        AppGateState.ReconnectRequired -> HayaDestination.RECONNECT
        AppGateState.Ready -> HayaDestination.DASHBOARD
        AppGateState.Loading -> HayaDestination.ONBOARDING
    }

    // Enforce onboarding/Shizuku gate ONLY when Device Owner is NOT active.
    LaunchedEffect(uiState.gateState, currentRoute) {
        if (currentRoute == null) return@LaunchedEffect
        val isSettingsOrInfoRoute = currentRoute.startsWith("settings") ||
            currentRoute == HayaDestination.USAGE_ACCESS

        when (uiState.gateState) {
            AppGateState.OnboardingRequired -> {
                if (currentRoute != HayaDestination.ONBOARDING && !isSettingsOrInfoRoute) {
                    navController.navigate(HayaDestination.ONBOARDING) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            AppGateState.ReconnectRequired -> {
                if (currentRoute != HayaDestination.RECONNECT && !isSettingsOrInfoRoute) {
                    navController.navigate(HayaDestination.RECONNECT) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            AppGateState.Ready -> {
                if (currentRoute == HayaDestination.ONBOARDING || currentRoute == HayaDestination.RECONNECT) {
                    navController.navigate(HayaDestination.DASHBOARD) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            AppGateState.Loading -> Unit
        }
    }

    val showChrome = uiState.gateState == AppGateState.Ready &&
        topLevelTabs.any { it.route == currentRoute }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding())
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.weight(1f)
                ) {
                    // Phase 1 routes
                    composable(HayaDestination.ONBOARDING) {
                        val onboardingViewModel: OnboardingViewModel = viewModel(
                            factory = OnboardingViewModel.factory(container)
                        )
                        OnboardingWizardScreen(
                            viewModel = onboardingViewModel,
                            onOnboardingComplete = {
                                mainViewModel.refreshAllStatuses()
                                navController.navigate(HayaDestination.DASHBOARD) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(HayaDestination.RECONNECT) {
                        ShizukuReconnectScreen(
                            state = uiState.shizukuState,
                            onRefresh = mainViewModel::refreshShizukuStatus,
                            onOpenShizuku = mainViewModel::openShizukuApp,
                            onOpenWebsite = mainViewModel::openShizukuWebsite,
                            onOpenDeveloperOptions = mainViewModel::openDeveloperOptions,
                            onRequestPermission = mainViewModel::requestShizukuAuthorization,
                            onOpenSettings = { navController.navigate(HayaDestination.SETTINGS) }
                        )
                    }

                    // Top-level Tab 1: Home Dashboard
                    composable(HayaDestination.DASHBOARD) {
                        val activeLabel = phase2State.activeFocusSession?.let {
                            "${it.name} · ${formatCountdown(phase2State.activeRemainingMillis)} left"
                        }
                        val todayFocusMins = phase2State.recentFocusSessions
                            .filter { it.status == FocusSessionStatus.COMPLETED.name && it.endTimeMillis >= System.currentTimeMillis() - 86_400_000L }
                            .sumOf { it.durationMinutes }
                        val enabledLimits = phase2State.timeLimits.filter { it.isEnabled }
                        val limitsOkRatio = if (enabledLimits.isEmpty()) 1f else {
                            enabledLimits.count { !it.isLimitSuspended }.toFloat() / enabledLimits.size.toFloat()
                        }

                        DashboardScreen(
                            uiState = uiState,
                            phase3State = phase3State,
                            activeFocusLabel = activeLabel,
                            deviceOwnerActive = phase2State.deviceOwnerState.isDeviceOwnerActive,
                            suspendedCount = phase2State.activeSuspendedCount,
                            scheduleCount = phase2State.schedules.count { it.isEnabled } + phase3State.salahFocusSchedules.count { it.isEnabled },
                            completedFocusMinutesToday = todayFocusMins,
                            limitsOkRatio = limitsOkRatio,
                            onOpenUsageAccess = { navController.navigate(HayaDestination.USAGE_ACCESS) },
                            onOpenApps = { navController.navigate(HayaDestination.APPS) },
                            onOpenShizukuStatus = { navController.navigate(HayaDestination.SETTINGS_SHIZUKU) },
                            onOpenFocusMode = { navController.navigate(HayaDestination.FOCUS_MODE) },
                            onOpenAppLimits = { navController.navigate(HayaDestination.APP_TIME_LIMITS) },
                            onOpenAppManager = { navController.navigate(HayaDestination.APP_MANAGER) },
                            onOpenSchedules = { navController.navigate(HayaDestination.SCHEDULES) },
                            onOpenDeviceOwner = { navController.navigate(HayaDestination.DEVICE_OWNER) },
                            onOpenSalahTimes = { navController.navigate(HayaDestination.SALAH_TIMES) },
                            onOpenQuran = { navigateTab(HayaDestination.QURAN) },
                            onOpenDhikr = { navController.navigate(HayaDestination.DHIKR) },
                            onOpenHadith = { navController.navigate(HayaDestination.HADITH) },
                            onOpenDetox = { navController.navigate(HayaDestination.DIGITAL_DETOX) },
                            onOpenReminders = { navController.navigate(HayaDestination.REMINDERS) },
                            contentPadding = innerPadding
                        )
                    }

                    // Top-level Tab 2: Qur'an
                    composable(HayaDestination.QURAN) {
                        QuranScreen(
                            uiState = phase3State,
                            onRefreshSurahs = phase3ViewModel::refreshSurahList,
                            onDownloadSurah = phase3ViewModel::downloadSurah,
                            onOpenSurah = { num -> navController.navigate(HayaDestination.quranReaderRoute(num)) },
                            onSetDailyGoal = phase3ViewModel::setDailyQuranGoal,
                            onLogPagesToday = { pages -> phase3ViewModel.logQuranPages(pages, addMode = true) },
                            onDeleteBookmark = phase3ViewModel::deleteBookmark,
                            contentPadding = innerPadding
                        )
                    }

                    composable(
                        route = HayaDestination.QURAN_READER,
                        arguments = listOf(navArgument("surahNumber") { type = NavType.IntType })
                    ) { entry ->
                        val surahNum = entry.arguments?.getInt("surahNumber") ?: 1
                        val surah = phase3State.surahs.firstOrNull { it.number == surahNum }
                        QuranReaderScreen(
                            surah = surah,
                            surahNumber = surahNum,
                            ayahsFlow = phase3ViewModel.observeAyahsForSurah(surahNum),
                            arabicFontScaleSp = phase3State.preferences.arabicFontScaleSp,
                            isLoading = phase3State.isLoadingQuran,
                            onDownload = phase3ViewModel::downloadSurah,
                            onBookmark = { s, a -> phase3ViewModel.addBookmark(s, a) },
                            onSaveLastPosition = phase3ViewModel::saveLastReadingPosition,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // Top-level Tab 3: Focus Hub
                    composable(HayaDestination.FOCUS_HUB) {
                        FocusHubScreen(
                            phase2State = phase2State,
                            salahScheduleCount = phase3State.salahFocusSchedules.count { it.isEnabled },
                            onOpenFocusMode = { navController.navigate(HayaDestination.FOCUS_MODE) },
                            onOpenStrictFocus = { navController.navigate(HayaDestination.STRICT_FOCUS_MODE) },
                            onOpenDigitalDetox = { navController.navigate(HayaDestination.DIGITAL_DETOX) },
                            onOpenSalahAutomation = { navController.navigate(HayaDestination.SALAH_TIMES) },
                            onOpenSchedules = { navController.navigate(HayaDestination.SCHEDULES) },
                            onOpenAppLimits = { navController.navigate(HayaDestination.APP_TIME_LIMITS) },
                            onOpenAppManager = { navController.navigate(HayaDestination.APP_MANAGER) },
                            onOpenAppsDiscovery = { navController.navigate(HayaDestination.APPS) },
                            contentPadding = innerPadding
                        )
                    }

                    // Top-level Tab 4: Statistics
                    composable(HayaDestination.STATS) {
                        StatisticsScreen(
                            mainState = uiState,
                            phase2State = phase2State,
                            phase3State = phase3State,
                            onUpdateDisciplinePrefs = phase3ViewModel::updateDisciplineScoreSettings,
                            onOpenUsageAccess = { navController.navigate(HayaDestination.USAGE_ACCESS) },
                            contentPadding = innerPadding
                        )
                    }

                    // Top-level Tab 5: Settings
                    composable(HayaDestination.SETTINGS) {
                        val showBackButton = uiState.gateState != AppGateState.Ready
                        SettingsScreen(
                            uiState = uiState,
                            deviceOwnerActive = phase2State.deviceOwnerState.isDeviceOwnerActive,
                            uninstallProtected = phase2State.deviceOwnerState.isUninstallBlocked,
                            onBack = if (showBackButton) ({ navController.popBackStack() }) else null,
                            onOpenShizukuStatus = { navController.navigate(HayaDestination.SETTINGS_SHIZUKU) },
                            onOpenDeviceOwner = { navController.navigate(HayaDestination.DEVICE_OWNER) },
                            onOpenSelfProtection = { navController.navigate(HayaDestination.SELF_PROTECTION) },
                            onOpenRestrictionHistory = { navController.navigate(HayaDestination.RESTRICTION_HISTORY) },
                            onOpenUsageAccess = { navController.navigate(HayaDestination.USAGE_ACCESS) },
                            onOpenPermissions = { navController.navigate(HayaDestination.SETTINGS_PERMISSIONS) },
                            onOpenAppInfo = { navController.navigate(HayaDestination.SETTINGS_APP_INFO) },
                            onOpenTheme = { navController.navigate(HayaDestination.SETTINGS_THEME) },
                            onOpenPrivacy = { navController.navigate(HayaDestination.SETTINGS_PRIVACY) },
                            onOpenAbout = { navController.navigate(HayaDestination.SETTINGS_ABOUT) },
                            onOpenSalahSettings = { navController.navigate(HayaDestination.SALAH_TIMES) },
                            onOpenReminders = { navController.navigate(HayaDestination.REMINDERS) },
                            onOpenBackupRestore = { navController.navigate(HayaDestination.BACKUP_RESTORE) },
                            onResetOnboarding = mainViewModel::resetOnboarding,
                            contentPadding = if (showChrome) innerPadding else PaddingValues(
                                top = innerPadding.calculateTopPadding(),
                                bottom = innerPadding.calculateBottomPadding()
                            )
                        )
                    }

                    // Secondary Islamic & Detox routes
                    composable(HayaDestination.SALAH_TIMES) {
                        SalahTimesScreen(
                            uiState = phase3State,
                            installedApps = phase2State.installedApps,
                            onUpdateLocation = phase3ViewModel::setLocation,
                            onUpdateCalculation = phase3ViewModel::setPrayerCalculation,
                            onToggleAutoScheduling = phase3ViewModel::setAutoSalahScheduling,
                            onSaveSalahSchedule = phase3ViewModel::saveSalahSchedule,
                            onToggleSalahSchedule = phase3ViewModel::toggleSalahSchedule,
                            onDeleteSalahSchedule = phase3ViewModel::deleteSalahSchedule,
                            onShowBanner = phase3ViewModel::showBanner,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.HADITH) {
                        HadithScreen(
                            uiState = phase3State,
                            onToggleFavorite = phase3ViewModel::toggleHadithFavorite,
                            onToggleOffline = phase3ViewModel::toggleHadithOffline,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.DHIKR) {
                        DhikrCounterScreen(
                            uiState = phase3State,
                            onToggleVibration = { enabled -> phase3ViewModel.updateGeneralSettings(vibrationEnabled = enabled) },
                            onSaveSession = phase3ViewModel::saveDhikrSession,
                            onAddCustomDhikr = phase3ViewModel::addCustomDhikr,
                            onSetDailyGoal = phase3ViewModel::setDailyDhikrGoal,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.REMINDERS) {
                        RemindersScreen(
                            uiState = phase3State,
                            onToggleEnabled = phase3ViewModel::toggleReminderEnabled,
                            onToggleFavorite = phase3ViewModel::toggleReminderFavorite,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.DIGITAL_DETOX) {
                        DigitalDetoxScreen(
                            phase2State = phase2State,
                            detoxSessions = phase3State.detoxSessions,
                            onStartDetox = { title, preset, mins, apps ->
                                phase2ViewModel.startFocusSession(title, FocusSessionMode.NORMAL, mins, apps)
                                phase3ViewModel.recordDetoxSession(title, preset, mins, apps.joinToString(",") { it.first })
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.BACKUP_RESTORE) {
                        BackupRestoreScreen(
                            onExportJson = { phase3ViewModel.exportBackupJson() },
                            onImportJson = phase3ViewModel::importBackupJson,
                            onShowBanner = phase3ViewModel::showBanner,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // Apps Discovery & Usage Access
                    composable(HayaDestination.APPS) {
                        val appsViewModel: AppsViewModel = viewModel(
                            factory = AppsViewModel.factory(container)
                        )
                        AppsDiscoveryScreen(
                            viewModel = appsViewModel,
                            contentPadding = innerPadding
                        )
                    }

                    composable(HayaDestination.USAGE_ACCESS) {
                        UsageAccessScreen(
                            usageSummary = uiState.usageSummary,
                            onOpenSettings = mainViewModel::openUsageAccessSettings,
                            onRefresh = mainViewModel::refreshUsageAccess,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    // Settings Detail routes
                    composable(HayaDestination.SETTINGS_SHIZUKU) {
                        ShizukuStatusDetailScreen(
                            state = uiState.shizukuState,
                            onRefresh = mainViewModel::refreshShizukuStatus,
                            onRequestPermission = mainViewModel::requestShizukuAuthorization,
                            onOpenShizuku = mainViewModel::openShizukuApp,
                            onOpenWebsite = mainViewModel::openShizukuWebsite,
                            onOpenDeveloperOptions = mainViewModel::openDeveloperOptions,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.SETTINGS_PERMISSIONS) {
                        PermissionsOverviewScreen(
                            shizukuState = uiState.shizukuState,
                            usageSummary = uiState.usageSummary,
                            onOpenShizukuStatus = { navController.navigate(HayaDestination.SETTINGS_SHIZUKU) },
                            onOpenUsageAccess = { navController.navigate(HayaDestination.USAGE_ACCESS) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.SETTINGS_APP_INFO) {
                        AppInfoScreen(
                            discoveredAppsCount = uiState.discoveredAppsCount,
                            selectedAppsCount = uiState.selectedAppsCount,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.SETTINGS_THEME) {
                        ThemeSettingsScreen(
                            selectedTheme = uiState.preferences.themeMode,
                            onSelectTheme = mainViewModel::setThemeMode,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.SETTINGS_PRIVACY) {
                        PrivacyScreen(onBack = { navController.popBackStack() })
                    }

                    composable(HayaDestination.SETTINGS_ABOUT) {
                        AboutHayaScreen(onBack = { navController.popBackStack() })
                    }

                    // Phase 2 routes
                    composable(HayaDestination.DEVICE_OWNER) {
                        DeviceOwnerScreen(
                            state = phase2State.deviceOwnerState,
                            removalCooldown = phase2State.removalCooldownState,
                            adbCommand = phase2ViewModel.adbProvisioningCommand,
                            qrGuideJson = phase2ViewModel.qrProvisioningGuideJson,
                            onRefresh = phase2ViewModel::refreshDeviceOwner,
                            onRequestRemovalCooldown = phase2ViewModel::requestDeviceOwnerRemoval,
                            onCancelRemovalCooldown = phase2ViewModel::cancelDeviceOwnerRemoval,
                            onReleaseDeviceOwner = phase2ViewModel::releaseDeviceOwner,
                            onOpenSelfProtection = { navController.navigate(HayaDestination.SELF_PROTECTION) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.SELF_PROTECTION) {
                        SelfProtectionScreen(
                            deviceOwnerState = phase2State.deviceOwnerState,
                            protectionStatus = phase2State.selfProtectionStatus,
                            persisted = phase2State.selfProtectionEntity,
                            onToggleProtection = phase2ViewModel::setSelfUninstallProtection,
                            onOpenDeviceOwner = { navController.navigate(HayaDestination.DEVICE_OWNER) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.APP_MANAGER) {
                        AppManagerScreen(
                            uiState = phase2State,
                            onSuspendApps = phase2ViewModel::suspendSelectedApps,
                            onRestoreAll = phase2ViewModel::restoreAllSuspended,
                            onOpenDeviceOwner = { navController.navigate(HayaDestination.DEVICE_OWNER) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.APP_TIME_LIMITS) {
                        AppTimeLimitsScreen(
                            uiState = phase2State,
                            onSaveLimit = phase2ViewModel::saveAppTimeLimit,
                            onDeleteLimit = phase2ViewModel::removeAppTimeLimit,
                            onOpenUsageAccess = { navController.navigate(HayaDestination.USAGE_ACCESS) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.FOCUS_MODE) {
                        FocusModeScreen(
                            uiState = phase2State,
                            onStartSession = phase2ViewModel::startFocusSession,
                            onCancelSession = phase2ViewModel::cancelActiveFocusSession,
                            onOpenStrictMode = { navController.navigate(HayaDestination.STRICT_FOCUS_MODE) },
                            onOpenIntervention = { navController.navigate(HayaDestination.INTERVENTION) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.STRICT_FOCUS_MODE) {
                        StrictFocusModeScreen(
                            uiState = phase2State,
                            onStartStrictSession = phase2ViewModel::startFocusSession,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.SCHEDULES) {
                        ScheduledRestrictionsScreen(
                            uiState = phase2State,
                            onSaveSchedule = phase2ViewModel::saveSchedule,
                            onToggleSchedule = phase2ViewModel::toggleSchedule,
                            onDeleteSchedule = phase2ViewModel::deleteSchedule,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.RESTRICTION_HISTORY) {
                        RestrictionHistoryScreen(
                            entries = phase2State.history,
                            onClearHistory = phase2ViewModel::clearHistory,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(HayaDestination.INTERVENTION) {
                        val active = phase2State.activeFocusSession
                        InterventionScreen(
                            reason = when {
                                active?.strictLockActive == true -> "Strict Focus Mode"
                                active != null -> "Focus Mode"
                                else -> "Digital Discipline Reminder"
                            },
                            remainingText = if (active != null) {
                                formatCountdown(phase2State.activeRemainingMillis)
                            } else {
                                "No active timer"
                            },
                            sessionStatusText = active?.name ?: "Ready",
                            onReturnHome = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
