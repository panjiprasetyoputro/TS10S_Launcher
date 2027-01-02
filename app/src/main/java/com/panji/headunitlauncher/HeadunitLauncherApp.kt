package com.panji.headunitlauncher

import android.app.Application
import com.panji.headunitlauncher.data.apps.InstalledAppsRepository
import com.panji.headunitlauncher.data.media.MediaSessionRepository
import com.panji.headunitlauncher.data.prefs.LauncherPreferencesRepository
import com.panji.headunitlauncher.data.telemetry.GpsTelemetryRepository
import com.panji.headunitlauncher.data.theme.McuIlluminationRepository
import com.panji.headunitlauncher.data.topway.TopwayAppRegistry
import com.panji.headunitlauncher.data.update.AppUpdateRepository
import com.panji.headunitlauncher.data.weather.WeatherRepository

class HeadunitLauncherApp : Application() {
    lateinit var preferencesRepository: LauncherPreferencesRepository
        private set
    lateinit var gpsTelemetryRepository: GpsTelemetryRepository
        private set
    lateinit var mediaSessionRepository: MediaSessionRepository
        private set
    lateinit var installedAppsRepository: InstalledAppsRepository
        private set
    lateinit var topwayAppRegistry: TopwayAppRegistry
        private set
    lateinit var mcuIlluminationRepository: McuIlluminationRepository
        private set
    lateinit var weatherRepository: WeatherRepository
        private set
    lateinit var appUpdateRepository: AppUpdateRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = LauncherPreferencesRepository(this)
        gpsTelemetryRepository = GpsTelemetryRepository(this)
        mediaSessionRepository = MediaSessionRepository(this)
        installedAppsRepository = InstalledAppsRepository(this)
        topwayAppRegistry = TopwayAppRegistry(this)
        mcuIlluminationRepository = McuIlluminationRepository(this)
        weatherRepository = WeatherRepository(this)
        appUpdateRepository = AppUpdateRepository(this)
    }
}
