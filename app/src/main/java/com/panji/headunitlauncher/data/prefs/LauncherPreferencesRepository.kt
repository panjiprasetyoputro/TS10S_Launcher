package com.panji.headunitlauncher.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import org.json.JSONArray
import org.json.JSONObject
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.panji.headunitlauncher.data.topway.CandidateTarget
import com.panji.headunitlauncher.data.topway.TopwaySlot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_prefs")

enum class DashboardMode { ENTHUSIAST, MINIMALIST, SWISS_BENTO }
enum class BentoPalette(val displayName: String, val swatchHex: Long) {
    CLASSIC_SWISS("Classic Swiss", 0xFFFFE026),
    BRAUN_INDUSTRIAL("Braun", 0xFFF05A22),
    NIGHT_AMBER("Night Amber", 0xFFF5A623),
    SUZUKI_PEARL("Suzuki Pearl", 0xFFD9262E),
    PASTEL_NORDIC("Pastel Nordic", 0xFFF4E185),
}
enum class DockPosition { LEFT, RIGHT, BOTTOM }
enum class DockIconStyle { MONOCHROME, COLORED_FRAME }
enum class SpeedUnit(val label: String) { KMH("km/h"), MPH("mph") }
enum class ThemeMode { DARK, LIGHT, AUTO_TIME, AUTO_MCU }
enum class AccentColorPreset(val displayName: String, val hex: Long) {
    ELECTRIC_CYAN("Electric Cyan", 0xFF02A7FF),
    EV_EMERALD("EV Emerald", 0xFF18E05A),
    SPORT_AMBER("Sport Amber", 0xFFF9A845),
    CRIMSON_RED("Crimson Red", 0xFFFF0048),
    PURE_WHITE("Pure White", 0xFFFFFFFF),
}
enum class MaintenanceItem(val label: String) {
    OIL("Oli Mesin"),
    SERVICE("Servis Berkala"),
    TIRE("Rotasi Ban"),
    AC_FILTER("Filter AC"),
}

data class LauncherPreferences(
    val dashboardMode: DashboardMode = DashboardMode.ENTHUSIAST,
    val bentoPalette: BentoPalette = BentoPalette.BRAUN_INDUSTRIAL,
    val dockPosition: DockPosition = DockPosition.RIGHT,
    val dockIconStyle: DockIconStyle = DockIconStyle.MONOCHROME,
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
    val speedChimeEnabled: Boolean = false,
    val restReminderEnabled: Boolean = false,
    val autoResetTripA: Boolean = false,
    val serviceIntervalKm: Int = 5000,
    val oilIntervalKm: Int = 5000,
    val tireIntervalKm: Int = 10000,
    val acFilterIntervalKm: Int = 10000,
    val serviceBaselineTripBKm: Float = 0f,
    val oilBaselineTripBKm: Float = 0f,
    val tireBaselineTripBKm: Float = 0f,
    val acFilterBaselineTripBKm: Float = 0f,
    val taxDueDateMillis: Long = 0L,
    val insuranceDueDateMillis: Long = 0L,
    val notifBannerEnabled: Boolean = false,
    val notifFocusMode: Boolean = true,
    val notifAllowedPackages: Set<String> = emptySet(),
    val autoResumeMedia: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val mcuBrightnessSync: Boolean = false,
    val dayBrightness: Int = 220,
    val nightBrightness: Int = 70,
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val DASHBOARD_MODE = stringPreferencesKey("dashboard_mode")
        val BENTO_PALETTE = stringPreferencesKey("bento_palette")
        val DOCK_POSITION = stringPreferencesKey("dock_position")
        val DOCK_ICON_STYLE = stringPreferencesKey("dock_icon_style")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val DOCK_TOPWAY_SLOTS = stringPreferencesKey("dock_topway_slots_csv")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_csv")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val SPEED_WARNING_KMH = intPreferencesKey("speed_warning_kmh")
        val SPEED_OFFSET_KMH = intPreferencesKey("speed_offset_kmh")
        val SPEED_CHIME_ENABLED = booleanPreferencesKey("speed_chime_enabled")
        val REST_REMINDER_ENABLED = booleanPreferencesKey("rest_reminder_enabled")
        val AUTO_RESET_TRIP_A = booleanPreferencesKey("auto_reset_trip_a")
        val SERVICE_INTERVAL_KM = intPreferencesKey("service_interval_km")
        val OIL_INTERVAL_KM = intPreferencesKey("oil_interval_km")
        val TIRE_INTERVAL_KM = intPreferencesKey("tire_interval_km")
        val AC_FILTER_INTERVAL_KM = intPreferencesKey("ac_filter_interval_km")
        val SERVICE_BASELINE_TRIP_B_KM = floatPreferencesKey("service_baseline_trip_b_km")
        val OIL_BASELINE_TRIP_B_KM = floatPreferencesKey("oil_baseline_trip_b_km")
        val TIRE_BASELINE_TRIP_B_KM = floatPreferencesKey("tire_baseline_trip_b_km")
        val AC_FILTER_BASELINE_TRIP_B_KM = floatPreferencesKey("ac_filter_baseline_trip_b_km")

        fun maintenanceBaselineKey(item: MaintenanceItem) = when (item) {
            MaintenanceItem.OIL -> OIL_BASELINE_TRIP_B_KM
            MaintenanceItem.SERVICE -> SERVICE_BASELINE_TRIP_B_KM
            MaintenanceItem.TIRE -> TIRE_BASELINE_TRIP_B_KM
            MaintenanceItem.AC_FILTER -> AC_FILTER_BASELINE_TRIP_B_KM
        }
        val TAX_DUE_DATE_MS = longPreferencesKey("tax_due_date_ms")
        val INSURANCE_DUE_DATE_MS = longPreferencesKey("insurance_due_date_ms")
        val NOTIF_BANNER_ENABLED = booleanPreferencesKey("notif_banner_enabled")
        val NOTIF_FOCUS_MODE = booleanPreferencesKey("notif_focus_mode")
        val NOTIF_ALLOWED_PACKAGES = stringSetPreferencesKey("notif_allowed_packages")
        val AUTO_RESUME_MEDIA = booleanPreferencesKey("auto_resume_media")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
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
            bentoPalette = prefs[Keys.BENTO_PALETTE]?.let { runCatching { BentoPalette.valueOf(it) }.getOrNull() }
                ?: BentoPalette.BRAUN_INDUSTRIAL,
            dockPosition = prefs[Keys.DOCK_POSITION]?.let { runCatching { DockPosition.valueOf(it) }.getOrNull() }
                ?: DockPosition.RIGHT,
            dockIconStyle = prefs[Keys.DOCK_ICON_STYLE]?.let { runCatching { DockIconStyle.valueOf(it) }.getOrNull() }
                ?: DockIconStyle.MONOCHROME,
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
            speedChimeEnabled = prefs[Keys.SPEED_CHIME_ENABLED] ?: false,
            restReminderEnabled = prefs[Keys.REST_REMINDER_ENABLED] ?: false,
            autoResetTripA = prefs[Keys.AUTO_RESET_TRIP_A] ?: false,
            serviceIntervalKm = prefs[Keys.SERVICE_INTERVAL_KM] ?: 5000,
            oilIntervalKm = prefs[Keys.OIL_INTERVAL_KM] ?: 5000,
            tireIntervalKm = prefs[Keys.TIRE_INTERVAL_KM] ?: 10000,
            acFilterIntervalKm = prefs[Keys.AC_FILTER_INTERVAL_KM] ?: 10000,
            serviceBaselineTripBKm = sanitizeBaseline(prefs[Keys.SERVICE_BASELINE_TRIP_B_KM] ?: 0f),
            oilBaselineTripBKm = sanitizeBaseline(prefs[Keys.OIL_BASELINE_TRIP_B_KM] ?: 0f),
            tireBaselineTripBKm = sanitizeBaseline(prefs[Keys.TIRE_BASELINE_TRIP_B_KM] ?: 0f),
            acFilterBaselineTripBKm = sanitizeBaseline(prefs[Keys.AC_FILTER_BASELINE_TRIP_B_KM] ?: 0f),
            taxDueDateMillis = prefs[Keys.TAX_DUE_DATE_MS] ?: 0L,
            insuranceDueDateMillis = prefs[Keys.INSURANCE_DUE_DATE_MS] ?: 0L,
            notifBannerEnabled = prefs[Keys.NOTIF_BANNER_ENABLED] ?: false,
            notifFocusMode = prefs[Keys.NOTIF_FOCUS_MODE] ?: true,
            notifAllowedPackages = prefs[Keys.NOTIF_ALLOWED_PACKAGES] ?: emptySet(),
            autoResumeMedia = prefs[Keys.AUTO_RESUME_MEDIA] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            mcuBrightnessSync = prefs[Keys.MCU_BRIGHTNESS_SYNC] ?: false,
            dayBrightness = (prefs[Keys.DAY_BRIGHTNESS] ?: 220).coerceIn(30, 255),
            nightBrightness = (prefs[Keys.NIGHT_BRIGHTNESS] ?: 70).coerceIn(10, 255),
        )
    }

    suspend fun setDashboardMode(mode: DashboardMode) {
        context.dataStore.edit { it[Keys.DASHBOARD_MODE] = mode.name }
    }

    suspend fun setBentoPalette(palette: BentoPalette) {
        context.dataStore.edit { it[Keys.BENTO_PALETTE] = palette.name }
    }

    suspend fun setDockPosition(position: DockPosition) {
        context.dataStore.edit { it[Keys.DOCK_POSITION] = position.name }
    }

    suspend fun setDockIconStyle(style: DockIconStyle) {
        context.dataStore.edit { it[Keys.DOCK_ICON_STYLE] = style.name }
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

    suspend fun setSpeedChimeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SPEED_CHIME_ENABLED] = enabled }
    }

    suspend fun setRestReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REST_REMINDER_ENABLED] = enabled }
    }

    suspend fun setAutoResetTripA(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RESET_TRIP_A] = enabled }
    }

    suspend fun setServiceIntervalKm(km: Int) {
        context.dataStore.edit { it[Keys.SERVICE_INTERVAL_KM] = km.coerceAtLeast(0) }
    }

    suspend fun setOilIntervalKm(km: Int) {
        context.dataStore.edit { it[Keys.OIL_INTERVAL_KM] = km.coerceAtLeast(0) }
    }

    suspend fun setTireIntervalKm(km: Int) {
        context.dataStore.edit { it[Keys.TIRE_INTERVAL_KM] = km.coerceAtLeast(0) }
    }

    suspend fun setAcFilterIntervalKm(km: Int) {
        context.dataStore.edit { it[Keys.AC_FILTER_INTERVAL_KM] = km.coerceAtLeast(0) }
    }

    suspend fun setMaintenanceBaselineKm(item: MaintenanceItem, baselineTripBKm: Float) {
        context.dataStore.edit { it[Keys.maintenanceBaselineKey(item)] = sanitizeBaseline(baselineTripBKm) }
    }

    suspend fun reanchorMaintenanceOnTripBReset(previousTripBKm: Float) {
        context.dataStore.edit { prefs ->
            for (item in MaintenanceItem.entries) {
                val key = Keys.maintenanceBaselineKey(item)
                val oldBaseline = sanitizeBaseline(prefs[key] ?: 0f)
                prefs[key] = reanchorBaselineOnTripBReset(previousTripBKm, oldBaseline)
            }
        }
    }

    suspend fun setTaxDueDateMillis(millis: Long) {
        context.dataStore.edit { it[Keys.TAX_DUE_DATE_MS] = millis.coerceAtLeast(0L) }
    }

    suspend fun setInsuranceDueDateMillis(millis: Long) {
        context.dataStore.edit { it[Keys.INSURANCE_DUE_DATE_MS] = millis.coerceAtLeast(0L) }
    }

    suspend fun setNotifBannerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_BANNER_ENABLED] = enabled }
    }

    suspend fun setNotifFocusMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_FOCUS_MODE] = enabled }
    }

    suspend fun toggleNotifAllowedPackage(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.NOTIF_ALLOWED_PACKAGES] ?: emptySet()).toMutableSet()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.NOTIF_ALLOWED_PACKAGES] = current
        }
    }

    suspend fun applyImportedPreferences(imported: LauncherPreferences) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DASHBOARD_MODE] = imported.dashboardMode.name
            prefs[Keys.BENTO_PALETTE] = imported.bentoPalette.name
            prefs[Keys.DOCK_POSITION] = imported.dockPosition.name
            prefs[Keys.DOCK_ICON_STYLE] = imported.dockIconStyle.name
            prefs[Keys.SPEED_UNIT] = imported.speedUnit.name
            prefs[Keys.THEME_MODE] = imported.themeMode.name
            prefs[Keys.ACCENT_COLOR] = imported.accentColor.name
            prefs[Keys.DOCK_TOPWAY_SLOTS] = imported.dockTopwaySlots.joinToString(",") { it.id }
            prefs[Keys.PINNED_PACKAGES] = imported.pinnedPackages.joinToString(",")
            prefs[Keys.HIDDEN_PACKAGES] = imported.hiddenPackages
            prefs[Keys.SPEED_WARNING_KMH] = imported.speedWarningKmh.coerceAtLeast(0)
            prefs[Keys.SPEED_OFFSET_KMH] = imported.speedOffsetKmh.coerceIn(-15, 15)
            prefs[Keys.SPEED_CHIME_ENABLED] = imported.speedChimeEnabled
            prefs[Keys.REST_REMINDER_ENABLED] = imported.restReminderEnabled
            prefs[Keys.AUTO_RESET_TRIP_A] = imported.autoResetTripA
            prefs[Keys.SERVICE_INTERVAL_KM] = imported.serviceIntervalKm.coerceAtLeast(0)
            prefs[Keys.OIL_INTERVAL_KM] = imported.oilIntervalKm.coerceAtLeast(0)
            prefs[Keys.TIRE_INTERVAL_KM] = imported.tireIntervalKm.coerceAtLeast(0)
            prefs[Keys.AC_FILTER_INTERVAL_KM] = imported.acFilterIntervalKm.coerceAtLeast(0)
            prefs[Keys.SERVICE_BASELINE_TRIP_B_KM] = sanitizeBaseline(imported.serviceBaselineTripBKm)
            prefs[Keys.OIL_BASELINE_TRIP_B_KM] = sanitizeBaseline(imported.oilBaselineTripBKm)
            prefs[Keys.TIRE_BASELINE_TRIP_B_KM] = sanitizeBaseline(imported.tireBaselineTripBKm)
            prefs[Keys.AC_FILTER_BASELINE_TRIP_B_KM] = sanitizeBaseline(imported.acFilterBaselineTripBKm)
            prefs[Keys.TAX_DUE_DATE_MS] = imported.taxDueDateMillis.coerceAtLeast(0L)
            prefs[Keys.INSURANCE_DUE_DATE_MS] = imported.insuranceDueDateMillis.coerceAtLeast(0L)
            prefs[Keys.NOTIF_BANNER_ENABLED] = imported.notifBannerEnabled
            prefs[Keys.NOTIF_FOCUS_MODE] = imported.notifFocusMode
            prefs[Keys.NOTIF_ALLOWED_PACKAGES] = imported.notifAllowedPackages
            prefs[Keys.AUTO_RESUME_MEDIA] = imported.autoResumeMedia
            prefs[Keys.AUTO_CHECK_UPDATES] = imported.autoCheckUpdates
            prefs[Keys.MCU_BRIGHTNESS_SYNC] = imported.mcuBrightnessSync
            prefs[Keys.DAY_BRIGHTNESS] = imported.dayBrightness.coerceIn(30, 255)
            prefs[Keys.NIGHT_BRIGHTNESS] = imported.nightBrightness.coerceIn(10, 255)
            for (slot in TopwaySlot.entries) {
                val target = imported.topwayOverrides[slot]
                if (target != null) {
                    prefs[Keys.topwayOverrideKey(slot)] = serializeCandidateTarget(target)
                } else {
                    prefs.remove(Keys.topwayOverrideKey(slot))
                }
            }
        }
    }

    suspend fun setAutoResumeMedia(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RESUME_MEDIA] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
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
        private fun sanitizeBaseline(value: Float): Float = if (value.isFinite()) value else 0f

        fun drivenKmSince(currentTripBKm: Float, baselineTripBKm: Float): Float {
            val safeTripB = if (currentTripBKm.isFinite()) currentTripBKm.coerceAtLeast(0f) else 0f
            val safeBaseline = sanitizeBaseline(baselineTripBKm)
            return (safeTripB - safeBaseline).coerceAtLeast(0f)
        }

        fun remainingKm(intervalKm: Int, currentTripBKm: Float, baselineTripBKm: Float): Float? =
            if (intervalKm > 0) (intervalKm - drivenKmSince(currentTripBKm, baselineTripBKm)).coerceAtLeast(0f) else null

        fun baselineForDrivenKm(currentTripBKm: Float, drivenKm: Float): Float {
            val safeTripB = if (currentTripBKm.isFinite()) currentTripBKm.coerceAtLeast(0f) else 0f
            val safeDriven = if (drivenKm.isFinite()) drivenKm.coerceAtLeast(0f) else 0f
            return safeTripB - safeDriven
        }

        fun reanchorBaselineOnTripBReset(oldTripBKm: Float, oldBaselineTripBKm: Float): Float =
            -drivenKmSince(oldTripBKm, oldBaselineTripBKm)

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

        fun exportToJson(prefs: LauncherPreferences): String {
            val obj = JSONObject()
            obj.put("version", 1)
            obj.put("dashboardMode", prefs.dashboardMode.name)
            obj.put("bentoPalette", prefs.bentoPalette.name)
            obj.put("dockPosition", prefs.dockPosition.name)
            obj.put("dockIconStyle", prefs.dockIconStyle.name)
            obj.put("speedUnit", prefs.speedUnit.name)
            obj.put("themeMode", prefs.themeMode.name)
            obj.put("accentColor", prefs.accentColor.name)
            obj.put("dockTopwaySlots", JSONArray(prefs.dockTopwaySlots.map { it.id }))
            obj.put("pinnedPackages", JSONArray(prefs.pinnedPackages))
            obj.put("hiddenPackages", JSONArray(prefs.hiddenPackages.toList()))
            val overridesObj = JSONObject()
            prefs.topwayOverrides.forEach { (slot, target) ->
                overridesObj.put(slot.id, serializeCandidateTarget(target))
            }
            obj.put("topwayOverrides", overridesObj)
            obj.put("speedWarningKmh", prefs.speedWarningKmh)
            obj.put("speedOffsetKmh", prefs.speedOffsetKmh)
            obj.put("speedChimeEnabled", prefs.speedChimeEnabled)
            obj.put("restReminderEnabled", prefs.restReminderEnabled)
            obj.put("autoResetTripA", prefs.autoResetTripA)
            obj.put("serviceIntervalKm", prefs.serviceIntervalKm)
            obj.put("oilIntervalKm", prefs.oilIntervalKm)
            obj.put("tireIntervalKm", prefs.tireIntervalKm)
            obj.put("acFilterIntervalKm", prefs.acFilterIntervalKm)
            obj.put("serviceBaselineTripBKm", sanitizeBaseline(prefs.serviceBaselineTripBKm).toDouble())
            obj.put("oilBaselineTripBKm", sanitizeBaseline(prefs.oilBaselineTripBKm).toDouble())
            obj.put("tireBaselineTripBKm", sanitizeBaseline(prefs.tireBaselineTripBKm).toDouble())
            obj.put("acFilterBaselineTripBKm", sanitizeBaseline(prefs.acFilterBaselineTripBKm).toDouble())
            obj.put("taxDueDateMillis", prefs.taxDueDateMillis)
            obj.put("insuranceDueDateMillis", prefs.insuranceDueDateMillis)
            obj.put("notifBannerEnabled", prefs.notifBannerEnabled)
            obj.put("notifFocusMode", prefs.notifFocusMode)
            obj.put("notifAllowedPackages", JSONArray(prefs.notifAllowedPackages.toList()))
            obj.put("autoResumeMedia", prefs.autoResumeMedia)
            obj.put("autoCheckUpdates", prefs.autoCheckUpdates)
            obj.put("mcuBrightnessSync", prefs.mcuBrightnessSync)
            obj.put("dayBrightness", prefs.dayBrightness)
            obj.put("nightBrightness", prefs.nightBrightness)
            return obj.toString(2)
        }

        fun importFromJson(raw: String): LauncherPreferences? {
            return runCatching {
                val obj = JSONObject(raw)
                val dockSlots = mutableListOf<TopwaySlot>()
                obj.optJSONArray("dockTopwaySlots")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        TopwaySlot.fromId(arr.optString(i))?.let { dockSlots.add(it) }
                    }
                }
                val pinned = mutableListOf<String>()
                obj.optJSONArray("pinnedPackages")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val pkg = arr.optString(i)
                        if (pkg.isNotBlank()) pinned.add(pkg)
                    }
                }
                val hidden = mutableSetOf<String>()
                obj.optJSONArray("hiddenPackages")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val pkg = arr.optString(i)
                        if (pkg.isNotBlank()) hidden.add(pkg)
                    }
                }
                val notifAllowed = mutableSetOf<String>()
                obj.optJSONArray("notifAllowedPackages")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val pkg = arr.optString(i)
                        if (pkg.isNotBlank()) notifAllowed.add(pkg)
                    }
                }
                val overrides = mutableMapOf<TopwaySlot, CandidateTarget>()
                obj.optJSONObject("topwayOverrides")?.let { oObj ->
                    for (slot in TopwaySlot.entries) {
                        val value = oObj.optString(slot.id)
                        if (value.isNotBlank()) {
                            parseCandidateTarget(value)?.let { overrides[slot] = it }
                        }
                    }
                }
                LauncherPreferences(
                    dashboardMode = runCatching { DashboardMode.valueOf(obj.optString("dashboardMode")) }.getOrDefault(DashboardMode.ENTHUSIAST),
                    bentoPalette = runCatching { BentoPalette.valueOf(obj.optString("bentoPalette")) }.getOrDefault(BentoPalette.BRAUN_INDUSTRIAL),
                    dockPosition = runCatching { DockPosition.valueOf(obj.optString("dockPosition")) }.getOrDefault(DockPosition.RIGHT),
                    dockIconStyle = runCatching { DockIconStyle.valueOf(obj.optString("dockIconStyle")) }.getOrDefault(DockIconStyle.MONOCHROME),
                    speedUnit = runCatching { SpeedUnit.valueOf(obj.optString("speedUnit")) }.getOrDefault(SpeedUnit.KMH),
                    themeMode = runCatching { ThemeMode.valueOf(obj.optString("themeMode")) }.getOrDefault(ThemeMode.DARK),
                    accentColor = runCatching { AccentColorPreset.valueOf(obj.optString("accentColor")) }.getOrDefault(AccentColorPreset.ELECTRIC_CYAN),
                    dockTopwaySlots = if (obj.has("dockTopwaySlots")) dockSlots else listOf(TopwaySlot.NAVIGATION, TopwaySlot.RADIO, TopwaySlot.ZLINK_CARPLAY),
                    pinnedPackages = pinned.take(6),
                    hiddenPackages = hidden,
                    topwayOverrides = overrides,
                    speedWarningKmh = obj.optInt("speedWarningKmh", 0).coerceAtLeast(0),
                    speedOffsetKmh = obj.optInt("speedOffsetKmh", 0).coerceIn(-15, 15),
                    speedChimeEnabled = obj.optBoolean("speedChimeEnabled", false),
                    restReminderEnabled = obj.optBoolean("restReminderEnabled", false),
                    autoResetTripA = obj.optBoolean("autoResetTripA", false),
                    serviceIntervalKm = obj.optInt("serviceIntervalKm", 5000).coerceAtLeast(0),
                    oilIntervalKm = obj.optInt("oilIntervalKm", 5000).coerceAtLeast(0),
                    tireIntervalKm = obj.optInt("tireIntervalKm", 10000).coerceAtLeast(0),
                    acFilterIntervalKm = obj.optInt("acFilterIntervalKm", 10000).coerceAtLeast(0),
                    serviceBaselineTripBKm = sanitizeBaseline(obj.optDouble("serviceBaselineTripBKm", 0.0).toFloat()),
                    oilBaselineTripBKm = sanitizeBaseline(obj.optDouble("oilBaselineTripBKm", 0.0).toFloat()),
                    tireBaselineTripBKm = sanitizeBaseline(obj.optDouble("tireBaselineTripBKm", 0.0).toFloat()),
                    acFilterBaselineTripBKm = sanitizeBaseline(obj.optDouble("acFilterBaselineTripBKm", 0.0).toFloat()),
                    taxDueDateMillis = obj.optLong("taxDueDateMillis", 0L).coerceAtLeast(0L),
                    insuranceDueDateMillis = obj.optLong("insuranceDueDateMillis", 0L).coerceAtLeast(0L),
                    notifBannerEnabled = obj.optBoolean("notifBannerEnabled", false),
                    notifFocusMode = obj.optBoolean("notifFocusMode", true),
                    notifAllowedPackages = notifAllowed,
                    autoResumeMedia = obj.optBoolean("autoResumeMedia", false),
                    autoCheckUpdates = obj.optBoolean("autoCheckUpdates", true),
                    mcuBrightnessSync = obj.optBoolean("mcuBrightnessSync", false),
                    dayBrightness = obj.optInt("dayBrightness", 220).coerceIn(30, 255),
                    nightBrightness = obj.optInt("nightBrightness", 70).coerceIn(10, 255),
                )
            }.getOrNull()
        }
    }
}
