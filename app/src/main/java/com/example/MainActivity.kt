package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.NegmRoute
import com.example.ui.screens.BackupCenterScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeviceLibraryScreen
import com.example.ui.screens.EnvironmentSettingsScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.NotificationBridgeScreen
import com.example.ui.screens.VirtualDeviceScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonSurface
import com.example.ui.theme.DarkGraphite
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NegmTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.NegmViewModel

private data class TopNavItem(
    val route: NegmRoute,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NegmTheme {
                NegmAppRoot()
            }
        }
    }
}

@Composable
fun NegmAppRoot(viewModel: NegmViewModel = viewModel()) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val environments by viewModel.environments.collectAsStateWithLifecycle()
    val activeEnv by viewModel.activeEnvironment.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val notificationLogs by viewModel.notificationLogs.collectAsStateWithLifecycle()
    val interruptedOps by viewModel.interruptedOperations.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val hostInfo by viewModel.hostInfo.collectAsStateWithLifecycle()
    val storageInspection by viewModel.storageInspection.collectAsStateWithLifecycle()
    val sandboxFiles by viewModel.sandboxFiles.collectAsStateWithLifecycle()
    val currentSubPath by viewModel.currentSubPath.collectAsStateWithLifecycle()
    val safItems by viewModel.safItems.collectAsStateWithLifecycle()
    val releaseCheckState by viewModel.releaseCheckState.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navItems = remember {
        listOf(
            TopNavItem(NegmRoute.Dashboard, "الرئيسية", Icons.Rounded.Dashboard, "nav_dashboard"),
            TopNavItem(NegmRoute.VirtualWorkspace, "الجهاز", Icons.Rounded.PhoneAndroid, "nav_workspace"),
            TopNavItem(NegmRoute.DeviceLibrary, "الأجهزة", Icons.Rounded.Devices, "nav_devices"),
            TopNavItem(NegmRoute.Marketplace, "المتجر", Icons.Rounded.Storefront, "nav_store"),
            TopNavItem(NegmRoute.Notifications, "24/7", Icons.Rounded.NotificationsActive, "nav_notifications"),
            TopNavItem(NegmRoute.Settings, "الإعدادات", Icons.Rounded.Settings, "nav_settings")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isWelcomeScreen = currentDestination?.hasRoute<NegmRoute.Welcome>() == true

    fun navigateTopLevel(route: NegmRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val activeEnvApps = remember(allApps, activeEnv) {
        val envId = activeEnv?.id ?: return@remember emptyList()
        allApps.filter { it.environmentId == envId }
    }
    val unreadCount = remember(notificationLogs) {
        notificationLogs.count { !it.isRead }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWelcomeScreen && !useNavigationRail) {
                    NavigationBar(
                        containerColor = DarkGraphite,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(item.icon, contentDescription = item.label)
                                },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CrimsonBright,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = CrimsonSurface,
                                    unselectedIconColor = MutedSilver,
                                    unselectedTextColor = MutedSilver
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isWelcomeScreen && useNavigationRail) {
                    NavigationRail(containerColor = DarkGraphite) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CrimsonBright,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = CrimsonSurface,
                                    unselectedIconColor = MutedSilver,
                                    unselectedTextColor = MutedSilver
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = if (preferences.hasCompletedOnboarding) {
                            NegmRoute.Dashboard
                        } else {
                            NegmRoute.Welcome
                        }
                    ) {
                        composable<NegmRoute.Welcome> {
                            WelcomeScreen(
                                onStartClick = {
                                    viewModel.ensureQuickWorkspaceAndStart()
                                    navigateTopLevel(NegmRoute.Dashboard)
                                },
                                onCreateDeviceClick = {
                                    viewModel.markOnboardingDone()
                                    navigateTopLevel(NegmRoute.DeviceLibrary)
                                }
                            )
                        }

                        composable<NegmRoute.Dashboard> {
                            DashboardScreen(
                                activeEnv = activeEnv,
                                storageInspection = storageInspection,
                                hostInfo = hostInfo,
                                prefs = preferences,
                                isOnline = isOnline,
                                installedAppsCount = activeEnvApps.size,
                                unreadNotificationsCount = unreadCount,
                                releaseCheckState = releaseCheckState,
                                engineCapabilities = viewModel.engineCapabilities,
                                onEnterWorkspace = { navigateTopLevel(NegmRoute.VirtualWorkspace) },
                                onOpenDeviceLibrary = { navigateTopLevel(NegmRoute.DeviceLibrary) },
                                onOpenNotifications = { navigateTopLevel(NegmRoute.Notifications) },
                                onOpenBackupCenter = { navController.navigate(NegmRoute.BackupCenter) },
                                onStartEnv = { viewModel.selectAndStartEnvironment(it) },
                                onPauseEnv = { viewModel.pauseEnvironment(it) },
                                onStopEnv = { viewModel.stopEnvironment(it) },
                                onRestartEnv = { viewModel.restartEnvironment(it) },
                                onCheckUpdates = { viewModel.checkGitHubUpdates() }
                            )
                        }

                        composable<NegmRoute.DeviceLibrary> {
                            DeviceLibraryScreen(
                                environments = environments,
                                hostInfo = hostInfo,
                                onCreateEnvironment = { envName, dispName, profileId, res, dpi, lang, reg, tz, theme, quota ->
                                    viewModel.createEnvironment(
                                        environmentName = envName,
                                        displayName = dispName,
                                        profileId = profileId,
                                        resolution = res,
                                        densityDpi = dpi,
                                        language = lang,
                                        region = reg,
                                        timeZone = tz,
                                        themeMode = theme,
                                        storageQuotaMb = quota,
                                        onCreated = { navigateTopLevel(NegmRoute.VirtualWorkspace) }
                                    )
                                },
                                onStartEnvironment = { envId ->
                                    viewModel.selectAndStartEnvironment(envId)
                                    navigateTopLevel(NegmRoute.VirtualWorkspace)
                                },
                                onDeleteEnvironment = { viewModel.deleteEnvironment(it) }
                            )
                        }

                        composable<NegmRoute.VirtualWorkspace> {
                            VirtualDeviceScreen(
                                activeEnv = activeEnv,
                                apps = activeEnvApps,
                                sandboxFiles = sandboxFiles,
                                currentSubPath = currentSubPath,
                                storageInspection = storageInspection,
                                safItems = safItems,
                                savedSafUri = preferences.savedSafTreeUri,
                                recentNotifications = notificationLogs,
                                onOpenSubFolder = { viewModel.openSandboxFolder(it) },
                                onCreateNote = { name, body -> viewModel.createSandboxNote(name, body) },
                                onImportFileToSandbox = { viewModel.importFileIntoSandbox(it) },
                                onDeleteSandboxFile = { viewModel.deleteSandboxFile(it) },
                                onSafTreeGranted = { viewModel.saveSafTreeAndCreateIndependentFolder(it) },
                                onRemoveApp = { viewModel.removeWorkspaceApp(it) },
                                onUpdateEnv = { viewModel.updateEnvironment(it) },
                                onOpenMarketplace = { navigateTopLevel(NegmRoute.Marketplace) },
                                onOpenNotifications = { navigateTopLevel(NegmRoute.Notifications) }
                            )
                        }

                        composable<NegmRoute.Marketplace> {
                            MarketplaceScreen(
                                catalog = viewModel.catalogApps,
                                hostInfo = hostInfo,
                                isOnline = isOnline,
                                downloadStates = downloadStates,
                                onDownloadApk = { viewModel.downloadCatalogApp(it) },
                                onImportLocalApk = { viewModel.importLocalApk(it) }
                            )
                        }

                        composable<NegmRoute.Notifications> {
                            NotificationBridgeScreen(
                                hostInfo = hostInfo,
                                prefs = preferences,
                                logs = notificationLogs,
                                onRefreshHostInfo = { viewModel.refreshHostInfo() },
                                onToggleKeepAlive24x7 = { viewModel.setKeepAlive24x7(it) },
                                onToggleBridge = { viewModel.setNotificationBridgeEnabled(it) },
                                onTogglePackage = { pkg, enabled -> viewModel.toggleBridgedPackage(pkg, enabled) },
                                onMarkAllRead = { viewModel.markNotificationsRead() },
                                onClearLogs = { viewModel.clearNotificationLogs() }
                            )
                        }

                        composable<NegmRoute.BackupCenter> {
                            BackupCenterScreen(
                                activeEnv = activeEnv,
                                storageInspection = storageInspection,
                                backups = backups,
                                interruptedOperations = interruptedOps,
                                onCreateBackup = { viewModel.createBackup(it) },
                                onRestoreBackup = { viewModel.restoreBackup(it) },
                                onExportBackupToSaf = { rec, uri -> viewModel.exportBackupToSaf(rec, uri) }
                            )
                        }

                        composable<NegmRoute.Settings> {
                            val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
                            EnvironmentSettingsScreen(
                                prefs = preferences,
                                isOnline = isOnline,
                                releaseCheckState = releaseCheckState,
                                nativeHookNote = viewModel.nativeHookNote,
                                isKeystoreAvailable = remember {
                                    (appContext as? NegmApplication)?.container?.cryptoManager?.isAndroidKeystoreAvailable() ?: false
                                },
                                onSaveGitHubRepo = { owner, repo -> viewModel.saveGitHubRepo(owner, repo) },
                                onCheckUpdates = { viewModel.checkGitHubUpdates() }
                            )
                        }
                    }
                }
            }
        }
    }
}
