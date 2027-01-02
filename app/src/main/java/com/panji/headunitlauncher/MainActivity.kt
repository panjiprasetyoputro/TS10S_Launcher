package com.panji.headunitlauncher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.panji.headunitlauncher.ui.settings.SettingsCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.panji.headunitlauncher.data.prefs.DockPosition
import com.panji.headunitlauncher.ui.HeadunitViewModel
import com.panji.headunitlauncher.ui.LauncherDestination
import com.panji.headunitlauncher.ui.components.QuickDock
import com.panji.headunitlauncher.ui.dashboard.DashboardScreen
import com.panji.headunitlauncher.ui.drawer.AppDrawerScreen
import com.panji.headunitlauncher.ui.settings.SettingsScreen
import com.panji.headunitlauncher.ui.theme.HeadunitLauncherTheme
import com.panji.headunitlauncher.ui.theme.LiquidGlassBackdrop
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors

class MainActivity : ComponentActivity() {

    private val viewModel: HeadunitViewModel by viewModels {
        HeadunitViewModel.Factory(application as HeadunitLauncherApp)
    }

    private var hasAutoRequestedLocation = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.onStart()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureImmersiveWindow()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (viewModel.currentDestination.value != LauncherDestination.DASHBOARD) {
                        viewModel.navigateTo(LauncherDestination.DASHBOARD)
                    }
                    // On Home Launcher dashboard, Back is intentionally a no-op
                }
            },
        )

        if (!hasAutoRequestedLocation) {
            hasAutoRequestedLocation = true
            requestLocationPermissionIfNeeded()
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val destination by viewModel.currentDestination.collectAsStateWithLifecycle()

            LaunchedEffect(Unit) {
                viewModel.toastEvents.collect { message ->
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                }
            }

            HeadunitLauncherTheme(
                themeMode = uiState.preferences.themeMode,
                accentPreset = uiState.preferences.accentColor,
                isMcuHeadlightNight = uiState.isMcuHeadlightNight,
                latitude = uiState.telemetry.latitude,
                longitude = uiState.telemetry.longitude,
            ) {
                var settingsInitialCategory by remember { mutableStateOf(SettingsCategory.APPEARANCE) }
                val pinnedApps = remember(uiState.installedApps, uiState.preferences.pinnedPackages) {
                    val map = uiState.installedApps.associateBy { it.packageName }
                    uiState.preferences.pinnedPackages.mapNotNull { map[it] }
                }

                val dockContent: @Composable () -> Unit = {
                    QuickDock(
                        position = uiState.preferences.dockPosition,
                        iconStyle = uiState.preferences.dockIconStyle,
                        currentDestination = destination,
                        dockTopwaySlots = uiState.preferences.dockTopwaySlots,
                        topwaySlots = uiState.topwaySlots,
                        pinnedApps = pinnedApps,
                        iconRevision = uiState.iconRevision,
                        hasUpdateAvailable = uiState.update.hasUpdateAvailable,
                        onNavigate = { target ->
                            if (target == LauncherDestination.SETTINGS) {
                                settingsInitialCategory = SettingsCategory.APPEARANCE
                            }
                            viewModel.navigateTo(target)
                        },
                        onLaunchSlot = viewModel::launchTopwaySlot,
                        onLaunchApp = { app -> viewModel.launchApp(this@MainActivity, app) },
                        modifier = if (uiState.isNightDimmed && destination == LauncherDestination.DASHBOARD) {
                            Modifier.alpha(0.32f)
                        } else {
                            Modifier
                        },
                    )
                }

                val mainBody: @Composable (Modifier) -> Unit = { bodyModifier ->
                    Box(modifier = bodyModifier) {
                        when (destination) {
                            LauncherDestination.DASHBOARD -> DashboardScreen(
                                uiState = uiState,
                                onToggleDashboardMode = viewModel::setDashboardMode,
                                onResetTrip = viewModel::resetTrip,
                                onResetTripB = viewModel::resetTripB,
                                onClearTripLog = viewModel::clearTripLog,
                                onMediaPlayPause = viewModel::mediaPlayPause,
                                onMediaNext = viewModel::mediaNext,
                                onMediaPrevious = viewModel::mediaPrevious,
                                onSkipToQueueItem = viewModel::skipToQueueItem,
                                onOpenActiveMediaApp = viewModel::openActiveMediaApp,
                                onToggleMuteMusic = viewModel::toggleMuteMusic,
                                isMusicMuted = viewModel::isMusicMuted,
                                onDismissDriverBanner = viewModel::dismissDriverBanner,
                                onLaunchSplitScreen = viewModel::launchSplitScreen,
                                onOpenNotificationAccess = { viewModel.openNotificationAccessSettings(this@MainActivity) },
                                onRequestLocationPermission = ::requestLocationPermissionIfNeeded,
                                onOpenLocationSettings = { viewModel.openLocationSettings(this@MainActivity) },
                                onLaunchTopwaySlot = viewModel::launchTopwaySlot,
                                onLaunchPackage = viewModel::launchPackage,
                                onRefreshWeather = viewModel::refreshWeather,
                                onToggleNightDim = viewModel::toggleNightDim,
                            )
                            LauncherDestination.APP_DRAWER -> AppDrawerScreen(
                                uiState = uiState,
                                onLaunchApp = { app -> viewModel.launchApp(this@MainActivity, app) },
                                onTogglePin = viewModel::togglePinnedPackage,
                                onToggleHide = viewModel::toggleHiddenPackage,
                                onMapToTopwaySlot = viewModel::setTopwayOverride,
                                onOpenAppInfo = { pkg -> viewModel.openAppInfo(this@MainActivity, pkg) },
                                onManageDock = {
                                    settingsInitialCategory = SettingsCategory.QUICK_DOCK
                                    viewModel.navigateTo(LauncherDestination.SETTINGS)
                                },
                                onLaunchSplitScreen = viewModel::launchSplitScreen,
                            )
                            LauncherDestination.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                initialCategory = settingsInitialCategory,
                                onSetDashboardMode = viewModel::setDashboardMode,
                                onSetBentoPalette = viewModel::setBentoPalette,
                                onSetDockPosition = viewModel::setDockPosition,
                                onSetDockIconStyle = viewModel::setDockIconStyle,
                                onSetSpeedUnit = viewModel::setSpeedUnit,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetAccentColor = viewModel::setAccentColor,
                                onToggleDockTopwaySlot = viewModel::toggleDockTopwaySlot,
                                onTogglePinnedPackage = viewModel::togglePinnedPackage,
                                onSetTopwayOverride = viewModel::setTopwayOverride,
                                onQueryExportedActivities = viewModel::queryExportedActivities,
                                onOpenNotificationAccess = { viewModel.openNotificationAccessSettings(this@MainActivity) },
                                onOpenDefaultHomeSettings = { viewModel.openDefaultHomeSettings(this@MainActivity) },
                                onOpenLocationSettings = { viewModel.openLocationSettings(this@MainActivity) },
                                onSetSpeedWarningKmh = viewModel::setSpeedWarningKmh,
                                onSetSpeedOffsetKmh = viewModel::setSpeedOffsetKmh,
                                onSetSpeedChimeEnabled = viewModel::setSpeedChimeEnabled,
                                onSetRestReminderEnabled = viewModel::setRestReminderEnabled,
                                onSetAutoResetTripA = viewModel::setAutoResetTripA,
                                onSetServiceIntervalKm = viewModel::setServiceIntervalKm,
                                onSetOilIntervalKm = viewModel::setOilIntervalKm,
                                onSetTireIntervalKm = viewModel::setTireIntervalKm,
                                onSetAcFilterIntervalKm = viewModel::setAcFilterIntervalKm,
                                onSetMaintenanceDrivenKm = viewModel::setMaintenanceDrivenKm,
                                onSetTaxDueDateMillis = viewModel::setTaxDueDateMillis,
                                onSetInsuranceDueDateMillis = viewModel::setInsuranceDueDateMillis,
                                onSetNotifBannerEnabled = viewModel::setNotifBannerEnabled,
                                onSetNotifFocusMode = viewModel::setNotifFocusMode,
                                onToggleNotifAllowedPackage = viewModel::toggleNotifAllowedPackage,
                                onSetAutoResumeMedia = viewModel::setAutoResumeMedia,
                                onSetAutoCheckUpdates = viewModel::setAutoCheckUpdates,
                                onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                onDownloadUpdate = viewModel::downloadUpdate,
                                onInstallUpdate = viewModel::installUpdate,
                                onSetMcuBrightnessSync = viewModel::setMcuBrightnessSync,
                                onSetDayBrightness = viewModel::setDayBrightness,
                                onSetNightBrightness = viewModel::setNightBrightness,
                                onResetTripB = viewModel::resetTripB,
                                onOpenWriteSettings = { viewModel.openWriteSettings(this@MainActivity) },
                                onExportBackupJson = viewModel::exportPreferencesJson,
                                onImportBackupJson = viewModel::importPreferencesJson,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LocalHeadunitColors.current.background),
                ) {
                    LiquidGlassBackdrop(modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                    ) {
                        when (uiState.preferences.dockPosition) {
                            DockPosition.LEFT -> {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    dockContent()
                                    mainBody(Modifier.weight(1f).fillMaxSize())
                                }
                            }
                            DockPosition.RIGHT -> {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    mainBody(Modifier.weight(1f).fillMaxSize())
                                    dockContent()
                                }
                            }
                            DockPosition.BOTTOM -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    mainBody(Modifier.weight(1f).fillMaxSize())
                                    dockContent()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onStart()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            viewModel.navigateTo(LauncherDestination.DASHBOARD)
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onStop()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        viewModel.onConfigurationChanged(newConfig)
    }

    private fun configureImmersiveWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.show(WindowInsetsCompat.Type.statusBars())
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    }

    private fun requestLocationPermissionIfNeeded() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted) return

        val shouldShowFine = ActivityCompat.shouldShowRequestPermissionRationale(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        )
        val hasAskedBefore = getSharedPreferences("permission_prefs", MODE_PRIVATE)
            .getBoolean("asked_location_once", false)
        if (hasAskedBefore && !shouldShowFine) {
            viewModel.openAppInfo(this, packageName)
            return
        }
        getSharedPreferences("permission_prefs", MODE_PRIVATE)
            .edit()
            .putBoolean("asked_location_once", true)
            .apply()
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }
}
