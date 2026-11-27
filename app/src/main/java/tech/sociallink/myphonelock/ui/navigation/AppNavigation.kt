package tech.sociallink.myphonelock.ui.navigation

import android.app.Activity
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import tech.sociallink.myphonelock.ui.screen.ActiveSessionScreen
import tech.sociallink.myphonelock.ui.screen.AppSelectionScreen
import tech.sociallink.myphonelock.ui.screen.CompletionScreen
import tech.sociallink.myphonelock.ui.screen.ConfirmationScreen
import tech.sociallink.myphonelock.ui.screen.DashboardScreen
import tech.sociallink.myphonelock.ui.screen.DurationSelectionScreen
import tech.sociallink.myphonelock.ui.screen.OnboardingScreen
import tech.sociallink.myphonelock.ui.screen.ProvisioningScreen
import tech.sociallink.myphonelock.ui.screen.SettingsScreen
import tech.sociallink.myphonelock.ui.screen.StatisticsScreen
import tech.sociallink.myphonelock.ui.viewmodel.AppSelectionViewModel
import tech.sociallink.myphonelock.ui.viewmodel.MainViewModel
import tech.sociallink.myphonelock.ui.viewmodel.SettingsViewModel
import tech.sociallink.myphonelock.ui.viewmodel.StatsViewModel
import tech.sociallink.myphonelock.util.UsageAccessHelper

object Screen {
    const val ONBOARDING = "onboarding"
    const val PROVISIONING = "provisioning"
    const val DASHBOARD = "dashboard"
    const val APP_SELECTION = "app_selection"
    const val DURATION_SELECTION = "duration_selection"
    const val CONFIRMATION = "confirmation"
    const val ACTIVE_SESSION = "active_session"
    const val COMPLETION = "completion"
    const val STATISTICS = "statistics"
    const val SETTINGS = "settings"
}

@Composable
fun FocusLockNavGraph(
    mainViewModel: MainViewModel,
    appSelectionViewModel: AppSelectionViewModel,
    statsViewModel: StatsViewModel,
    settingsViewModel: SettingsViewModel,
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val activeSession by mainViewModel.activeSession.collectAsState()
    val isDeviceOwner by mainViewModel.isDeviceOwner.collectAsState()
    val selectedLockMode by mainViewModel.selectedLockMode.collectAsState()
    val hasUsageAccess by mainViewModel.hasUsageAccess.collectAsState()
    val selectedDuration by mainViewModel.selectedDurationMinutes.collectAsState()
    val remainingTimeFormatted by mainViewModel.remainingTimeFormatted.collectAsState()
    val sessionProgress by mainViewModel.sessionProgress.collectAsState()

    val apps by appSelectionViewModel.filteredApps.collectAsState()
    val isLoadingApps by appSelectionViewModel.isLoading.collectAsState()
    val searchQuery by appSelectionViewModel.searchQuery.collectAsState()
    val filterType by appSelectionViewModel.filterType.collectAsState()
    val selectedPackages by appSelectionViewModel.selectedPackages.collectAsState()

    val stats by statsViewModel.stats.collectAsState()
    val allSessions by statsViewModel.allSessions.collectAsState()

    val systemInfoAllowed by settingsViewModel.systemInfoAllowed.collectAsState()
    val notificationsAllowed by settingsViewModel.notificationsAllowed.collectAsState()
    val globalActionsAllowed by settingsViewModel.globalActionsAllowed.collectAsState()
    val defaultDurationPref by settingsViewModel.defaultDuration.collectAsState()

    val onRequestUsageAccess = {
        UsageAccessHelper.openUsageAccessSettings(context)
    }

    // Refresh usage access state on composition
    LaunchedEffect(Unit) {
        mainViewModel.checkUsageAccess(context)
    }

    // Automatically synchronize selected packages into MainViewModel
    LaunchedEffect(selectedPackages) {
        mainViewModel.setSelectedPackages(selectedPackages.toList())
    }

    // Direct routing if a session is currently active
    LaunchedEffect(activeSession) {
        val session = activeSession
        if (session != null && !session.isExpired) {
            if (navController.currentDestination?.route != Screen.ACTIVE_SESSION) {
                navController.navigate(Screen.ACTIVE_SESSION) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.DASHBOARD
    ) {
        composable(Screen.ONBOARDING) {
            OnboardingScreen(
                onContinue = {
                    navController.navigate(Screen.PROVISIONING)
                }
            )
        }

        composable(Screen.PROVISIONING) {
            ProvisioningScreen(
                isDeviceOwner = isDeviceOwner,
                onRefreshStatus = { mainViewModel.checkDeviceOwnerStatus() },
                onProceedToDashboard = {
                    navController.navigate(Screen.DASHBOARD) {
                        popUpTo(Screen.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.DASHBOARD) {
            DashboardScreen(
                isDeviceOwner = isDeviceOwner,
                hasUsageAccess = hasUsageAccess,
                selectedLockMode = selectedLockMode,
                activeSession = activeSession,
                remainingTimeFormatted = remainingTimeFormatted,
                durationMinutes = selectedDuration,
                selectedPackagesCount = selectedPackages.size,
                onLockModeSelected = { mainViewModel.setSelectedLockMode(it) },
                onRequestUsageAccess = onRequestUsageAccess,
                onNavigateToProvisioning = { navController.navigate(Screen.PROVISIONING) },
                onNavigateToAppSelection = { navController.navigate(Screen.APP_SELECTION) },
                onNavigateToDurationSelection = { navController.navigate(Screen.DURATION_SELECTION) },
                onNavigateToConfirmation = { navController.navigate(Screen.CONFIRMATION) },
                onNavigateToActiveSession = { navController.navigate(Screen.ACTIVE_SESSION) },
                onNavigateToStats = { navController.navigate(Screen.STATISTICS) },
                onNavigateToSettings = { navController.navigate(Screen.SETTINGS) }
            )
        }

        composable(Screen.APP_SELECTION) {
            AppSelectionScreen(
                isLoading = isLoadingApps,
                apps = apps,
                searchQuery = searchQuery,
                filterType = filterType,
                selectedPackagesCount = selectedPackages.size,
                onSearchChanged = { appSelectionViewModel.onSearchQueryChanged(it) },
                onFilterChanged = { appSelectionViewModel.onFilterTypeChanged(it) },
                onTogglePackage = { appSelectionViewModel.togglePackage(it) },
                onSelectEssential = { appSelectionViewModel.selectEssentialOnly() },
                onSelectAll = { appSelectionViewModel.selectAll() },
                onClearAll = { appSelectionViewModel.clearAll() },
                onSaveDefault = { appSelectionViewModel.saveAsDefault() },
                onDone = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.DURATION_SELECTION) {
            DurationSelectionScreen(
                currentDurationMinutes = selectedDuration,
                onDurationSelected = { mainViewModel.setSelectedDuration(it) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.CONFIRMATION) {
            ConfirmationScreen(
                durationMinutes = selectedDuration,
                selectedPackagesCount = selectedPackages.size,
                isDeviceOwner = isDeviceOwner,
                lockMode = selectedLockMode,
                hasUsageAccess = hasUsageAccess,
                onRequestUsageAccess = onRequestUsageAccess,
                onConfirm = {
                    val activity = context as? Activity
                    if (activity != null) {
                        coroutineScope.launch {
                            val result = mainViewModel.startSession(activity)
                            if (result.isSuccess) {
                                navController.navigate(Screen.ACTIVE_SESSION) {
                                    popUpTo(Screen.DASHBOARD) { inclusive = false }
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    "Error: ${result.exceptionOrNull()?.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                },
                onNavigateToProvisioning = { navController.navigate(Screen.PROVISIONING) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.ACTIVE_SESSION) {
            val session = activeSession
            if (session != null) {
                val allowedAppInfos = apps.filter { selectedPackages.contains(it.packageName) }
                ActiveSessionScreen(
                    session = session,
                    remainingTimeFormatted = remainingTimeFormatted,
                    progress = sessionProgress,
                    allowedApps = allowedAppInfos,
                    onEmergencyEnd = {
                        val activity = context as? Activity
                        coroutineScope.launch {
                            mainViewModel.endSession(activity)
                            navController.navigate(Screen.COMPLETION) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            } else {
                LaunchedEffect(Unit) {
                    navController.navigate(Screen.DASHBOARD) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }

        composable(Screen.COMPLETION) {
            CompletionScreen(
                durationMinutes = selectedDuration,
                onReturnToDashboard = {
                    navController.navigate(Screen.DASHBOARD) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.STATISTICS) {
            StatisticsScreen(
                stats = stats,
                sessions = allSessions,
                onClearHistory = { statsViewModel.clearHistory() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.SETTINGS) {
            SettingsScreen(
                isDeviceOwner = isDeviceOwner,
                systemInfoAllowed = systemInfoAllowed,
                notificationsAllowed = notificationsAllowed,
                globalActionsAllowed = globalActionsAllowed,
                defaultDuration = defaultDurationPref,
                onSystemInfoChanged = { settingsViewModel.setSystemInfoAllowed(it) },
                onNotificationsChanged = { settingsViewModel.setNotificationsAllowed(it) },
                onGlobalActionsChanged = { settingsViewModel.setGlobalActionsAllowed(it) },
                onDefaultDurationChanged = { settingsViewModel.setDefaultDuration(it) },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
