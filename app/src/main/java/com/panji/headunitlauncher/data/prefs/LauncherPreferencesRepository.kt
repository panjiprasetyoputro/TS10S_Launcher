package com.panji.headunitlauncher.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.panji.headunitlauncher.data.topway.CandidateTarget
import com.panji.headunitlauncher.data.topway.TopwaySlot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_prefs")

enum class DashboardMode { ENTHUSIAST, MINIMALIST }
enum class DockPosition { LEFT, RIGHT, BOTTOM }
enum class SpeedUnit(val label: String) { KMH("km/h"), MPH("mph") }
enum class ThemeMode { DARK, LIGHT, AUTO_TIME, AUTO_MCU }
enum class AccentColorPreset(val displayName: String, val hex: Long) {
    ELECTRIC_CYAN("Electric Cyan", 0xFF02A7FF),
    EV_EMERALD("EV Emerald", 0xFF18E05A),
    SPORT_AMBER("Sport Amber", 0xFFF9A845),
    CRIMSON_RED("Crimson Red", 0xFFFF0048),
    PURE_WHITE("Pure White", 0xFFFFFFFF),
}

data class LauncherPreferences(
    val dashboardMode: DashboardMode = DashboardMode.ENTHUSIAST,
    val dockPosition: DockPosition = DockPosition.RIGHT,
    val speedUnit: SpeedUnit = SpeedUnit.KMH,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AccentColorPreset = AccentColorPreset.ELECTRIC_CYAN,
    val dockTopwaySlots: List<TopwaySlot> = listOf(
        TopwaySlot.NAVIGATION,
        TopwaySlot.RADIO,
        TopwaySlot.ZLINK_CARPLAY,
    ),
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val topwayOverrides: Map<TopwaySlot, CandidateTarget> = emptyMap(),
    val speedWarningKmh: Int = 0,
    val speedOffsetKmh: Int = 0,
    val serviceIntervalKm: Int = 5000,
    val autoResumeMedia: Boolean = false,
    val mcuBrightnessSync: Boolean = false,
    val dayBrightness: Int = 220,
    val nightBrightness: Int = 70,
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val DASHBOARD_MODE = stringPreferencesKey("dashboard_mode")
        val DOCK_POSITION = stringPreferencesKey("dock_position")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val DOCK_TOPWAY_SLOTS = stringPreferencesKey("dock_topway_slots_csv")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_csv")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val SPEED_WARNING_KMH = intPreferencesKey("speed_warning_kmh")
        val SPEED_OFFSET_KMH = intPreferencesKey("speed_offset_kmh")
        val SERVICE_INTERVAL_KM = intPreferencesKey("service_interval_km")
        val AUTO_RESUME_MEDIA = booleanPreferencesKey("auto_resume_media")
        val MCU_BRIGHTNESS_SYNC = booleanPreferencesKey("mcu_brightness_sync")
        val DAY_BRIGHTNESS = intPreferencesKey("day_brightness")
        val NIGHT_BRIGHTNESS = intPreferencesKey("night_brightness")

        fun topwayOverrideKey(slot: TopwaySlot) = stringPreferencesKey("topway_override_${slot.id}")
    }

    val preferencesFlow: Flow<LauncherPreferences> = context.dataStore.data.map { prefs ->
        val overrides = buildMap {
            for (slot in TopwaySlot.entries) {
                val raw = prefs[Keys.topwayOverrideKey(slot)] ?: continue
                parseCandidateTarget(raw)?.let { put(slot, it) }
            }
        }
        val pinnedCsv = prefs[Keys.PINNED_PACKAGES].orEmpty()
        val pinned = if (pinnedCsv.isBlank()) emptyList() else pinnedCsv.split(",").filter { it.isNotBlank() }

        val dockSlotsRaw = prefs[Keys.DOCK_TOPWAY_SLOTS]
        val dockSlots = if (dockSlotsRaw == null) {
            listOf(TopwaySlot.NAVIGATION, TopwaySlot.RADIO, TopwaySlot.ZLINK_CARPLAY)
        } else if (dockSlotsRaw.isBlank()) {
            emptyList()
        } else {
            dockSlotsRaw.split(",").mapNotNull { TopwaySlot.fromId(it) }
        }

        LauncherPreferences(
            dashboardMode = prefs[Keys.DASHBOARD_MODE]?.let { runCatching { DashboardMode.valueOf(it) }.getOrNull() }
                ?: DashboardMode.ENTHUSIAST,
            dockPosition = prefs[Keys.DOCK_POSITION]?.let { runCatching { DockPosition.valueOf(it) }.getOrNull() }
                ?: DockPosition.RIGHT,
            speedUnit = prefs[Keys.SPEED_UNIT]?.let { runCatching { SpeedUnit.valueOf(it) }.getOrNull() }
                ?: SpeedUnit.KMH,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            accentColor = prefs[Keys.ACCENT_COLOR]?.let { runCatching { AccentColorPreset.valueOf(it) }.getOrNull() }
                ?: AccentColorPreset.ELECTRIC_CYAN,
            dockTopwaySlots = dockSlots,
            pinnedPackages = pinned,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            topwayOverrides = overrides,
            speedWarningKmh = prefs[Keys.SPEED_WARNING_KMH] ?: 0,
            speedOffsetKmh = (prefs[Keys.SPEED_OFFSET_KMH] ?: 0).coerceIn(-15, 15),
            serviceIntervalKm = prefs[Keys.SERVICE_INTERVAL_KM] ?: 5000,
            autoResumeMedia = prefs[Keys.AUTO_RESUME_MEDIA] ?: false,
            mcuBrightnessSync = prefs[Keys.MCU_BRIGHTNESS_SYNC] ?: false,
            dayBrightness = (prefs[Keys.DAY_BRIGHTNESS] ?: 220).coerceIn(30, 255),
            nightBrightness = (prefs[Keys.NIGHT_BRIGHTNESS] ?: 70).coerceIn(10, 255),
        )
    }

    suspend fun setDashboardMode(mode: DashboardMode) {
        context.dataStore.edit { it[Keys.DASHBOARD_MODE] = mode.name }
    }

    suspend fun setDockPosition(position: DockPosition) {
        context.dataStore.edit { it[Keys.DOCK_POSITION] = position.name }
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        context.dataStore.edit { it[Keys.SPEED_UNIT] = unit.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(preset: AccentColorPreset) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = preset.name }
    }

    suspend fun toggleDockTopwaySlot(slot: TopwaySlot) {
        context.dataStore.edit { prefs ->
            val currentRaw = prefs[Keys.DOCK_TOPWAY_SLOTS]
            val current = if (currentRaw == null) {
                mutableListOf(TopwaySlot.NAVIGATION, TopwaySlot.RADIO, TopwaySlot.ZLINK_CARPLAY)
            } else {
                currentRaw.split(",").mapNotNull { TopwaySlot.fromId(it) }.toMutableList()
            }
            if (!current.remove(slot)) {
                current.add(slot)
            }
            prefs[Keys.DOCK_TOPWAY_SLOTS] = current.joinToString(",") { it.id }
        }
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]
                .orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                if (current.size >= 6) current.removeAt(0)
                current.add(packageName)
            }
            prefs[Keys.PINNED_PACKAGES] = current.joinToString(",")
        }
    }

    suspend fun toggleHiddenPackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()).toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.HIDDEN_PACKAGES] = current
        }
    }

    suspend fun setTopwayOverride(slot: TopwaySlot, target: CandidateTarget?) {
        context.dataStore.edit { prefs ->
            val key = Keys.topwayOverrideKey(slot)
            if (target == null) {
                prefs.remove(key)
            } else {
                prefs[key] = serializeCandidateTarget(target)
            }
        }
    }

    suspend fun setSpeedWarningKmh(kmh: Int) {
        context.dataStore.edit { it[Keys.SPEED_WARNING_KMH] = kmh.coerceAtLeast(0) }
    }

    suspend fun setSpeedOffsetKmh(offsetKmh: Int) {
        context.dataStore.edit { it[Keys.SPEED_OFFSET_KMH] = offsetKmh.coerceIn(-15, 15) }
    }

    suspend fun setServiceIntervalKm(km: Int) {
        context.dataStore.edit { it[Keys.SERVICE_INTERVAL_KM] = km.coerceAtLeast(0) }
    }

    suspend fun setAutoResumeMedia(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RESUME_MEDIA] = enabled }
    }

    suspend fun setMcuBrightnessSync(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MCU_BRIGHTNESS_SYNC] = enabled }
    }

    suspend fun setDayBrightness(value: Int) {
        context.dataStore.edit { it[Keys.DAY_BRIGHTNESS] = value.coerceIn(30, 255) }
    }

    suspend fun setNightBrightness(value: Int) {
        context.dataStore.edit { it[Keys.NIGHT_BRIGHTNESS] = value.coerceIn(10, 255) }
    }

    companion object {
        internal fun serializeCandidateTarget(target: CandidateTarget): String =
            if (target.activityClassName.isNullOrBlank()) {
                target.packageName
            } else {
                "${target.packageName}/${target.activityClassName}"
            }

        internal fun parseCandidateTarget(raw: String): CandidateTarget? {
            if (raw.isBlank()) return null
            val parts = raw.split("/", limit = 2)
            return CandidateTarget(
                packageName = parts[0],
                activityClassName = parts.getOrNull(1)?.takeIf { it.isNotBlank() },
            )
        }
    }
}
