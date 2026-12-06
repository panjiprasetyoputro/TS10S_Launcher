package com.panji.headunitlauncher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.panji.headunitlauncher.HeadunitLauncherApp
import com.panji.headunitlauncher.data.apps.AppEntry
import com.panji.headunitlauncher.data.apps.InstalledAppsRepository
import com.panji.headunitlauncher.data.media.MediaSessionRepository
import com.panji.headunitlauncher.data.media.MediaUiState
import com.panji.headunitlauncher.data.navigation.NavigationStateRepository
import com.panji.headunitlauncher.data.navigation.NavigationUiState
import com.panji.headunitlauncher.data.prefs.AccentColorPreset
import com.panji.headunitlauncher.data.prefs.DashboardMode
import com.panji.headunitlauncher.data.prefs.DockPosition
import com.panji.headunitlauncher.data.prefs.LauncherPreferences
import com.panji.headunitlauncher.data.prefs.LauncherPreferencesRepository
import com.panji.headunitlauncher.data.prefs.SpeedUnit
import com.panji.headunitlauncher.data.prefs.ThemeMode
import com.panji.headunitlauncher.data.telemetry.GpsTelemetryRepository
import com.panji.headunitlauncher.data.telemetry.TelemetryState
import com.panji.headunitlauncher.data.topway.CandidateTarget
import com.panji.headunitlauncher.data.topway.ResolvedTopwaySlot
import com.panji.headunitlauncher.data.topway.TopwayAppRegistry
import com.panji.headunitlauncher.data.topway.TopwaySlot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LauncherDestination {
    DASHBOARD,
    APP_DRAWER,
    SETTINGS,
}

data class HeadunitUiState(
    val preferences: LauncherPreferences = LauncherPreferences(),
    val telemetry: TelemetryState = TelemetryState(),
    val media: MediaUiState = MediaUiState(),
    val navigation: NavigationUiState = NavigationUiState(),
    val installedApps: List<AppEntry> = emptyList(),
    val isLoadingApps: Boolean = true,
    val topwaySlots: Map<TopwaySlot, ResolvedTopwaySlot> = emptyMap(),
)

class HeadunitViewModel(
    private val preferencesRepository: LauncherPreferencesRepository,
    private val gpsTelemetryRepository: GpsTelemetryRepository,
    private val mediaSessionRepository: MediaSessionRepository,
    private val installedAppsRepository: InstalledAppsRepository,
    private val topwayAppRegistry: TopwayAppRegistry,
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _currentDestination = MutableStateFlow(LauncherDestination.DASHBOARD)
    val currentDestination: StateFlow<LauncherDestination> = _currentDestination

    val uiState: StateFlow<HeadunitUiState> = combine(
        preferencesRepository.preferencesFlow,
        gpsTelemetryRepository.telemetry,
        mediaSessionRepository.mediaState,
        NavigationStateRepository.navigationState,
        installedAppsRepository.apps,
        installedAppsRepository.isLoading,
    ) { values ->
        val prefs = values[0] as LauncherPreferences
        val telemetry = values[1] as TelemetryState
        val media = values[2] as MediaUiState
        val navigation = values[3] as NavigationUiState
        @Suppress("UNCHECKED_CAST")
        val apps = values[4] as List<AppEntry>
        val isLoadingApps = values[5] as Boolean
        val resolvedSlots = topwayAppRegistry.resolveAll(prefs.topwayOverrides)
        HeadunitUiState(
            preferences = prefs,
            telemetry = telemetry,
            media = media,
            navigation = navigation,
            installedApps = apps,
            isLoadingApps = isLoadingApps,
            topwaySlots = resolvedSlots,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HeadunitUiState(),
    )

    init {
        viewModelScope.launch {
            installedAppsRepository.loadApps()
        }
    }

    fun navigateTo(destination: LauncherDestination) {
        _currentDestination.value = destination
    }

    fun onStart() {
        gpsTelemetryRepository.start()
        mediaSessionRepository.start()
        installedAppsRepository.registerPackageWatcher()
        viewModelScope.launch {
            installedAppsRepository.loadApps()
        }
    }

    fun onStop() {
        gpsTelemetryRepository.stop()
        mediaSessionRepository.stop()
        installedAppsRepository.unregisterPackageWatcher()
    }

    fun resetTrip() = gpsTelemetryRepository.resetTrip()

    fun mediaPlayPause() = mediaSessionRepository.playPause()
    fun mediaNext() = mediaSessionRepository.skipToNext()
    fun mediaPrevious() = mediaSessionRepository.skipToPrevious()
    fun openActiveMediaApp() = mediaSessionRepository.openActiveMediaApp()

    fun launchTopwaySlot(slot: TopwaySlot) {
        val override = uiState.value.preferences.topwayOverrides[slot]
        val launched = topwayAppRegistry.launchSlot(slot, override)
        if (!launched) {
            _toastEvents.tryEmit("${slot.displayName} belum terpetakan. Atur di Settings > Topway Mapper.")
        }
    }

    fun launchApp(context: Context, app: AppEntry) {
        val launched = topwayAppRegistry.launchTarget(CandidateTarget(app.packageName))
        if (!launched) {
            _toastEvents.tryEmit("Gagal membuka ${app.label}")
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openDefaultHomeSettings(context: Context) {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openLocationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun setDashboardMode(mode: DashboardMode) {
        viewModelScope.launch { preferencesRepository.setDashboardMode(mode) }
    }

    fun setDockPosition(position: DockPosition) {
        viewModelScope.launch { preferencesRepository.setDockPosition(position) }
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch { preferencesRepository.setSpeedUnit(unit) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAccentColor(preset: AccentColorPreset) {
        viewModelScope.launch { preferencesRepository.setAccentColor(preset) }
    }

    fun toggleDockTopwaySlot(slot: TopwaySlot) {
        viewModelScope.launch { preferencesRepository.toggleDockTopwaySlot(slot) }
    }

    fun togglePinnedPackage(packageName: String) {
        viewModelScope.launch { preferencesRepository.togglePinnedPackage(packageName) }
    }

    fun toggleHiddenPackage(packageName: String) {
        viewModelScope.launch { preferencesRepository.toggleHiddenPackage(packageName) }
    }

    fun setTopwayOverride(slot: TopwaySlot, target: CandidateTarget?) {
        viewModelScope.launch { preferencesRepository.setTopwayOverride(slot, target) }
    }

    fun queryExportedActivities(packageName: String): List<String> =
        installedAppsRepository.queryExportedActivities(packageName)

    class Factory(private val app: HeadunitLauncherApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HeadunitViewModel(
                preferencesRepository = app.preferencesRepository,
                gpsTelemetryRepository = app.gpsTelemetryRepository,
                mediaSessionRepository = app.mediaSessionRepository,
                installedAppsRepository = app.installedAppsRepository,
                topwayAppRegistry = app.topwayAppRegistry,
            ) as T
        }
    }
}
