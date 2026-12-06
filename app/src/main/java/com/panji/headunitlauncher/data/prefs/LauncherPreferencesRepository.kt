package com.panji.headunitlauncher.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
enum class ThemeMode { DARK, LIGHT, AUTO_TIME }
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
