package com.panji.headunitlauncher.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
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
import com.panji.headunitlauncher.data.navigation.DriverBannerNotification
import com.panji.headunitlauncher.data.navigation.DriverNotificationRepository
import com.panji.headunitlauncher.data.navigation.NavigationStateRepository
import com.panji.headunitlauncher.data.navigation.NavigationUiState
import com.panji.headunitlauncher.data.prefs.AccentColorPreset
import com.panji.headunitlauncher.data.prefs.BentoPalette
import com.panji.headunitlauncher.data.prefs.DashboardMode
import com.panji.headunitlauncher.data.prefs.DockIconStyle
import com.panji.headunitlauncher.data.prefs.DockPosition
import com.panji.headunitlauncher.data.prefs.LauncherPreferences
import com.panji.headunitlauncher.data.prefs.LauncherPreferencesRepository
import com.panji.headunitlauncher.data.prefs.MaintenanceItem
import com.panji.headunitlauncher.data.prefs.SpeedUnit
import com.panji.headunitlauncher.data.prefs.ThemeMode
import com.panji.headunitlauncher.data.telemetry.GpsTelemetryRepository
import com.panji.headunitlauncher.data.telemetry.TelemetryState
import com.panji.headunitlauncher.data.theme.McuIlluminationRepository
import com.panji.headunitlauncher.data.topway.CandidateTarget
import com.panji.headunitlauncher.data.topway.ResolvedTopwaySlot
import com.panji.headunitlauncher.data.topway.TopwayAppRegistry
import com.panji.headunitlauncher.data.topway.TopwaySlot
import com.panji.headunitlauncher.data.update.AppUpdateRepository
import com.panji.headunitlauncher.data.update.UpdateStatus
import com.panji.headunitlauncher.data.update.UpdateUiState
import com.panji.headunitlauncher.data.weather.WeatherRepository
import com.panji.headunitlauncher.data.weather.WeatherState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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
    val driverBanner: DriverBannerNotification? = null,
    val weather: WeatherState = WeatherState(),
    val isMcuHeadlightNight: Boolean = false,
    val isNightDimmed: Boolean = false,
    val installedApps: List<AppEntry> = emptyList(),
    val mappableApps: List<AppEntry> = emptyList(),
    val iconRevision: Int = 0,
    val isLoadingApps: Boolean = true,
    val topwaySlots: Map<TopwaySlot, ResolvedTopwaySlot> = emptyMap(),
    val update: UpdateUiState = UpdateUiState(),
)

class HeadunitViewModel(
    private val appContext: Context,
    private val preferencesRepository: LauncherPreferencesRepository,
    private val gpsTelemetryRepository: GpsTelemetryRepository,
    private val mediaSessionRepository: MediaSessionRepository,
    private val installedAppsRepository: InstalledAppsRepository,
    private val topwayAppRegistry: TopwayAppRegistry,
    private val mcuIlluminationRepository: McuIlluminationRepository,
    private val weatherRepository: WeatherRepository,
    private val appUpdateRepository: AppUpdateRepository,
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _currentDestination = MutableStateFlow(LauncherDestination.DASHBOARD)
    val currentDestination: StateFlow<LauncherDestination> = _currentDestination

    private val _isNightDimmed = MutableStateFlow(false)
    private val _brightnessSyncTick = MutableStateFlow(0)
    private var hasAutoResumedThisSession = false
    private var hasAutoCheckedUpdateThisSession = false

    private val resolvedTopwaySlots: StateFlow<Map<TopwaySlot, ResolvedTopwaySlot>> = combine(
        preferencesRepository.preferencesFlow.map { it.topwayOverrides }.distinctUntilChanged(),
        installedAppsRepository.apps.map { apps -> apps.map { it.packageName } }.distinctUntilChanged(),
    ) { overrides, _ ->
        topwayAppRegistry.resolveAll(overrides)
    }
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap(),
        )

    val uiState: StateFlow<HeadunitUiState> = combine(
        preferencesRepository.preferencesFlow,
        gpsTelemetryRepository.telemetry,
        mediaSessionRepository.mediaState,
        NavigationStateRepository.navigationState,
        weatherRepository.weather,
        mcuIlluminationRepository.isHeadlightNight,
        _isNightDimmed,
        installedAppsRepository.apps,
        installedAppsRepository.mappableApps,
        installedAppsRepository.iconRevision,
        installedAppsRepository.isLoading,
        resolvedTopwaySlots,
        DriverNotificationRepository.latestBanner,
        appUpdateRepository.state,
    ) { values ->
        val prefs = values[0] as LauncherPreferences
        val telemetry = values[1] as TelemetryState
        val media = values[2] as MediaUiState
        val navigation = values[3] as NavigationUiState
        val weather = values[4] as WeatherState
        val isMcuHeadlightNight = values[5] as Boolean
        val isNightDimmed = values[6] as Boolean
        @Suppress("UNCHECKED_CAST")
        val apps = values[7] as List<AppEntry>
        @Suppress("UNCHECKED_CAST")
        val mappable = values[8] as List<AppEntry>
        val iconRev = values[9] as Int
        val isLoadingApps = values[10] as Boolean
        @Suppress("UNCHECKED_CAST")
        val resolvedSlots = values[11] as Map<TopwaySlot, ResolvedTopwaySlot>
        val driverBanner = values[12] as DriverBannerNotification?
        val updateState = values[13] as UpdateUiState
        HeadunitUiState(
            preferences = prefs,
            telemetry = telemetry,
            media = media,
            navigation = navigation,
            driverBanner = driverBanner,
            weather = weather,
            isMcuHeadlightNight = isMcuHeadlightNight,
            isNightDimmed = isNightDimmed,
            installedApps = apps,
            mappableApps = mappable,
            iconRevision = iconRev,
            isLoadingApps = isLoadingApps,
            topwaySlots = resolvedSlots,
            update = updateState,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HeadunitUiState(),
    )

    init {
        viewModelScope.launch {
            gpsTelemetryRepository.telemetry.collect { telemetry ->
                weatherRepository.updateLocation(telemetry.latitude, telemetry.longitude)
            }
        }
        viewModelScope.launch {
            preferencesRepository.preferencesFlow
                .map { it.autoResetTripA }
                .distinctUntilChanged()
                .collect { enabled ->
                    gpsTelemetryRepository.setAutoResetTripA(enabled)
                }
        }
        viewModelScope.launch {
            preferencesRepository.preferencesFlow
                .map { if (it.notifBannerEnabled) it.notifAllowedPackages else emptySet() }
                .distinctUntilChanged()
                .collect { allowed ->
                    DriverNotificationRepository.setAllowedPackages(allowed)
                }
        }
        viewModelScope.launch {
            preferencesRepository.preferencesFlow
                .map { it.themeMode == ThemeMode.AUTO_MCU }
                .distinctUntilChanged()
                .collect { shouldPoll ->
                    mcuIlluminationRepository.setPollingEnabled(shouldPoll)
                }
        }
        viewModelScope.launch {
            combine(
                preferencesRepository.preferencesFlow,
                mcuIlluminationRepository.isHeadlightNight,
                _brightnessSyncTick,
            ) { prefs, isNight, _ ->
                val enabled = prefs.themeMode == ThemeMode.AUTO_MCU && prefs.mcuBrightnessSync
                val targetBrightness = if (isNight) prefs.nightBrightness else prefs.dayBrightness
                val canWrite = Settings.System.canWrite(appContext)
                Triple(enabled && canWrite, isNight, targetBrightness)
            }.distinctUntilChanged().collect { (shouldApply, _, targetBrightness) ->
                if (shouldApply) {
                    runCatching {
                        Settings.System.putInt(
                            appContext.contentResolver,
                            Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                        )
                        Settings.System.putInt(
                            appContext.contentResolver,
                            Settings.System.SCREEN_BRIGHTNESS,
                            targetBrightness,
                        )
                    }
                }
            }
        }
    }

    fun navigateTo(destination: LauncherDestination) {
        _currentDestination.value = destination
    }

    fun toggleNightDim() {
        _isNightDimmed.value = !_isNightDimmed.value
    }

    fun onStart() {
        gpsTelemetryRepository.start()
        mediaSessionRepository.start()
        mcuIlluminationRepository.start()
        weatherRepository.start()
        installedAppsRepository.registerPackageWatcher()
        appUpdateRepository.cleanupOldApks()
        appUpdateRepository.refreshInstallPermissionState()
        _brightnessSyncTick.value++
        viewModelScope.launch {
            installedAppsRepository.loadApps()
        }
        if (!hasAutoCheckedUpdateThisSession) {
            hasAutoCheckedUpdateThisSession = true
            viewModelScope.launch {
                delay(4_000L)
                if (preferencesRepository.preferencesFlow.first().autoCheckUpdates) {
                    appUpdateRepository.checkForUpdates(manual = false)
                }
            }
        }
        if (!hasAutoResumedThisSession) {
            hasAutoResumedThisSession = true
            viewModelScope.launch {
                delay(1500L)
                if (uiState.value.preferences.autoResumeMedia) {
                    mediaSessionRepository.resumeIfIdle()
                }
            }
        }
    }

    fun onStop() {
        // Keep GPS telemetry alive so Trip A/B continue recording while Maps/Waze/ZLink is in foreground
        mediaSessionRepository.stop()
        mcuIlluminationRepository.stop()
        weatherRepository.stop()
        installedAppsRepository.unregisterPackageWatcher()
    }

    override fun onCleared() {
        gpsTelemetryRepository.stop()
        super.onCleared()
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        mcuIlluminationRepository.onConfigurationChanged(newConfig)
    }

    fun refreshWeather() = weatherRepository.forceRefresh()

    fun resetTrip() = gpsTelemetryRepository.resetTrip()
    fun resetTripB() {
        val previousTripBKm = uiState.value.telemetry.tripBDistanceMeters / 1000f
        gpsTelemetryRepository.resetTripB()
        viewModelScope.launch {
            preferencesRepository.reanchorMaintenanceOnTripBReset(previousTripBKm)
        }
    }
    fun clearTripLog() = gpsTelemetryRepository.clearTripLog()
    fun dismissDriverBanner() = DriverNotificationRepository.dismiss()

    fun mediaPlayPause() = mediaSessionRepository.playPause()
    fun mediaNext() = mediaSessionRepository.skipToNext()
    fun mediaPrevious() = mediaSessionRepository.skipToPrevious()
    fun skipToQueueItem(queueId: Long) = mediaSessionRepository.skipToQueueItem(queueId)
    fun openActiveMediaApp() = mediaSessionRepository.openActiveMediaApp()
    fun getMusicVolume(): Int = mediaSessionRepository.getMusicVolume()
    fun getMaxMusicVolume(): Int = mediaSessionRepository.getMaxMusicVolume()
    fun setMusicVolume(volume: Int) = mediaSessionRepository.setMusicVolume(volume)
    fun isMusicMuted(): Boolean = mediaSessionRepository.isMusicMuted()
    fun toggleMuteMusic(): Boolean = mediaSessionRepository.toggleMuteMusic()

    fun launchSplitScreen(primaryPackage: String, secondaryPackage: String) {
        val ok = topwayAppRegistry.launchSplitScreen(primaryPackage, secondaryPackage)
        if (!ok) {
            _toastEvents.tryEmit("Split-screen tidak didukung atau aplikasi tidak tersedia.")
        }
    }

    fun launchPackage(packageName: String): Boolean {
        val launched = topwayAppRegistry.launchTarget(CandidateTarget(packageName))
        if (!launched) {
            _toastEvents.tryEmit("Gagal membuka $packageName")
        }
        return launched
    }

    fun launchTopwaySlot(slot: TopwaySlot) {
        val cachedTarget = uiState.value.topwaySlots[slot]?.target
        val launched = if (cachedTarget != null) {
            topwayAppRegistry.launchTarget(cachedTarget)
        } else {
            val override = uiState.value.preferences.topwayOverrides[slot]
            topwayAppRegistry.launchSlot(slot, override)
        }
        if (!launched) {
            _toastEvents.tryEmit("${slot.displayName} belum terpetakan. Atur di Pengaturan > App Mapper.")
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

    fun openWriteSettings(context: Context) {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun setDashboardMode(mode: DashboardMode) {
        viewModelScope.launch { preferencesRepository.setDashboardMode(mode) }
    }

    fun setBentoPalette(palette: BentoPalette) {
        viewModelScope.launch { preferencesRepository.setBentoPalette(palette) }
    }

    fun setDockPosition(position: DockPosition) {
        viewModelScope.launch { preferencesRepository.setDockPosition(position) }
    }

    fun setDockIconStyle(style: DockIconStyle) {
        viewModelScope.launch { preferencesRepository.setDockIconStyle(style) }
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

    fun setSpeedWarningKmh(kmh: Int) {
        viewModelScope.launch { preferencesRepository.setSpeedWarningKmh(kmh) }
    }

    fun setSpeedOffsetKmh(offsetKmh: Int) {
        viewModelScope.launch { preferencesRepository.setSpeedOffsetKmh(offsetKmh) }
    }

    fun setSpeedChimeEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSpeedChimeEnabled(enabled) }
    }

    fun setRestReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setRestReminderEnabled(enabled) }
    }

    fun setAutoResetTripA(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoResetTripA(enabled) }
    }

    fun setServiceIntervalKm(km: Int) {
        viewModelScope.launch { preferencesRepository.setServiceIntervalKm(km) }
    }

    fun setOilIntervalKm(km: Int) {
        viewModelScope.launch { preferencesRepository.setOilIntervalKm(km) }
    }

    fun setTireIntervalKm(km: Int) {
        viewModelScope.launch { preferencesRepository.setTireIntervalKm(km) }
    }

    fun setAcFilterIntervalKm(km: Int) {
        viewModelScope.launch { preferencesRepository.setAcFilterIntervalKm(km) }
    }

    fun setMaintenanceDrivenKm(item: MaintenanceItem, drivenKm: Float) {
        val currentTripBKm = uiState.value.telemetry.tripBDistanceMeters / 1000f
        viewModelScope.launch {
            preferencesRepository.setMaintenanceBaselineKm(
                item = item,
                baselineTripBKm = LauncherPreferencesRepository.baselineForDrivenKm(currentTripBKm, drivenKm),
            )
        }
    }

    fun setTaxDueDateMillis(millis: Long) {
        viewModelScope.launch { preferencesRepository.setTaxDueDateMillis(millis) }
    }

    fun setInsuranceDueDateMillis(millis: Long) {
        viewModelScope.launch { preferencesRepository.setInsuranceDueDateMillis(millis) }
    }

    fun setNotifBannerEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotifBannerEnabled(enabled) }
    }

    fun setNotifFocusMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotifFocusMode(enabled) }
    }

    fun toggleNotifAllowedPackage(packageName: String) {
        viewModelScope.launch { preferencesRepository.toggleNotifAllowedPackage(packageName) }
    }

    fun exportPreferencesJson(): String = LauncherPreferencesRepository.exportToJson(uiState.value.preferences)

    fun importPreferencesJson(rawJson: String) {
        val imported = LauncherPreferencesRepository.importFromJson(rawJson)
        if (imported == null) {
            _toastEvents.tryEmit("File backup tidak valid.")
            return
        }
        viewModelScope.launch {
            preferencesRepository.applyImportedPreferences(imported)
            _toastEvents.tryEmit("Pengaturan berhasil dipulihkan.")
        }
    }

    fun setAutoResumeMedia(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoResumeMedia(enabled) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoCheckUpdates(enabled) }
    }

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch {
            val status = appUpdateRepository.checkForUpdates(manual = manual)
            if (manual) {
                when (status) {
                    is UpdateStatus.UpToDate ->
                        _toastEvents.tryEmit("Sudah menggunakan versi terbaru (v${appUpdateRepository.state.value.currentVersion}).")
                    is UpdateStatus.Available ->
                        _toastEvents.tryEmit("Pembaruan ${status.release.tagName} tersedia!")
                    is UpdateStatus.ReadyToInstall ->
                        _toastEvents.tryEmit("Update ${status.release.tagName} siap dipasang.")
                    is UpdateStatus.Error ->
                        _toastEvents.tryEmit(status.message)
                    else -> Unit
                }
            }
        }
    }

    fun downloadUpdate() {
        val status = appUpdateRepository.state.value.status
        val release = when (status) {
            is UpdateStatus.Available -> status.release
            is UpdateStatus.Error -> status.release
            else -> return
        } ?: return
        viewModelScope.launch {
            val result = appUpdateRepository.downloadUpdate(release)
            when (result) {
                is UpdateStatus.ReadyToInstall -> {
                    if (result.needsInstallPermission) {
                        _toastEvents.tryEmit("Aktifkan izin \"Izinkan dari sumber ini\" sekali untuk memasang update.")
                    }
                    appUpdateRepository.triggerInstall(result.apkFile, result.release)
                }
                is UpdateStatus.Error -> _toastEvents.tryEmit(result.message)
                else -> Unit
            }
        }
    }

    fun installUpdate() {
        val status = appUpdateRepository.state.value.status as? UpdateStatus.ReadyToInstall ?: return
        if (status.needsInstallPermission) {
            _toastEvents.tryEmit("Aktifkan izin \"Izinkan dari sumber ini\" lalu kembali untuk memasang.")
        }
        appUpdateRepository.triggerInstall(status.apkFile, status.release)
    }

    fun setMcuBrightnessSync(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setMcuBrightnessSync(enabled) }
    }

    fun setDayBrightness(value: Int) {
        viewModelScope.launch { preferencesRepository.setDayBrightness(value) }
    }

    fun setNightBrightness(value: Int) {
        viewModelScope.launch { preferencesRepository.setNightBrightness(value) }
    }

    suspend fun queryExportedActivities(packageName: String): List<String> =
        installedAppsRepository.queryExportedActivities(packageName)

    class Factory(private val app: HeadunitLauncherApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HeadunitViewModel(
                appContext = app.applicationContext,
                preferencesRepository = app.preferencesRepository,
                gpsTelemetryRepository = app.gpsTelemetryRepository,
                mediaSessionRepository = app.mediaSessionRepository,
                installedAppsRepository = app.installedAppsRepository,
                topwayAppRegistry = app.topwayAppRegistry,
                mcuIlluminationRepository = app.mcuIlluminationRepository,
                weatherRepository = app.weatherRepository,
                appUpdateRepository = app.appUpdateRepository,
            ) as T
        }
    }
}
