package com.panji.headunitlauncher.ui.settings

import android.app.DatePickerDialog
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.panji.headunitlauncher.data.prefs.AccentColorPreset
import com.panji.headunitlauncher.data.prefs.BentoPalette
import com.panji.headunitlauncher.data.prefs.DashboardMode
import com.panji.headunitlauncher.data.prefs.DockIconStyle
import com.panji.headunitlauncher.data.prefs.DockPosition
import com.panji.headunitlauncher.data.prefs.LauncherPreferencesRepository
import com.panji.headunitlauncher.data.prefs.MaintenanceItem
import com.panji.headunitlauncher.data.prefs.SpeedUnit
import com.panji.headunitlauncher.data.prefs.ThemeMode
import com.panji.headunitlauncher.data.telemetry.GpsTelemetryRepository
import com.panji.headunitlauncher.data.topway.CandidateTarget
import com.panji.headunitlauncher.data.topway.TopwaySlot
import com.panji.headunitlauncher.data.update.UpdateStatus
import com.panji.headunitlauncher.data.update.UpdateUiState
import com.panji.headunitlauncher.ui.HeadunitUiState
import com.panji.headunitlauncher.ui.theme.HeadunitRadii
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors
import com.panji.headunitlauncher.ui.theme.liquidGlass
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class SettingsCategory(val label: String, val icon: ImageVector) {
    APPEARANCE("Tampilan", Icons.Rounded.Palette),
    QUICK_DOCK("Quick Dock", Icons.Rounded.Apps),
    APP_MAPPER("App Mapper", Icons.Rounded.Tune),
    ERTIGA_MCU("Ertiga & MCU", Icons.Rounded.DirectionsCar),
    SYSTEM_BACKUP("Sistem & Backup", Icons.Rounded.SettingsApplications),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: HeadunitUiState,
    initialCategory: SettingsCategory = SettingsCategory.APPEARANCE,
    onSetDashboardMode: (DashboardMode) -> Unit,
    onSetBentoPalette: (BentoPalette) -> Unit = {},
    onSetDockPosition: (DockPosition) -> Unit,
    onSetDockIconStyle: (DockIconStyle) -> Unit = {},
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentColor: (AccentColorPreset) -> Unit,
    onToggleDockTopwaySlot: (TopwaySlot) -> Unit,
    onTogglePinnedPackage: (String) -> Unit,
    onSetTopwayOverride: (TopwaySlot, CandidateTarget?) -> Unit,
    onQueryExportedActivities: suspend (String) -> List<String>,
    onOpenNotificationAccess: () -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onSetSpeedWarningKmh: (Int) -> Unit,
    onSetSpeedOffsetKmh: (Int) -> Unit,
    onSetSpeedChimeEnabled: (Boolean) -> Unit = {},
    onSetRestReminderEnabled: (Boolean) -> Unit = {},
    onSetAutoResetTripA: (Boolean) -> Unit = {},
    onSetServiceIntervalKm: (Int) -> Unit,
    onSetOilIntervalKm: (Int) -> Unit = {},
    onSetTireIntervalKm: (Int) -> Unit = {},
    onSetAcFilterIntervalKm: (Int) -> Unit = {},
    onSetMaintenanceDrivenKm: (MaintenanceItem, Float) -> Unit = { _, _ -> },
    onSetTaxDueDateMillis: (Long) -> Unit = {},
    onSetInsuranceDueDateMillis: (Long) -> Unit = {},
    onSetNotifBannerEnabled: (Boolean) -> Unit = {},
    onSetNotifFocusMode: (Boolean) -> Unit = {},
    onToggleNotifAllowedPackage: (String) -> Unit = {},
    onSetAutoResumeMedia: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onDownloadUpdate: () -> Unit = {},
    onInstallUpdate: () -> Unit = {},
    onSetMcuBrightnessSync: (Boolean) -> Unit,
    onSetDayBrightness: (Int) -> Unit,
    onSetNightBrightness: (Int) -> Unit,
    onResetTripB: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onExportBackupJson: () -> String = { "{}" },
    onImportBackupJson: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val context = LocalContext.current
    var activeCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var editingSlot by remember { mutableStateOf<TopwaySlot?>(null) }
    var showDockAppPicker by remember { mutableStateOf(false) }
    var editingMaintenanceItem by remember { mutableStateOf<MaintenanceItem?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(onExportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank()) {
                onImportBackupJson(content)
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Left Sidebar (~230dp) for landscape 1280x720 usability
        Column(
            modifier = Modifier
                .width(230.dp)
                .fillMaxHeight()
                .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.large))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Pengaturan",
                color = colors.primaryText,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            )
            SettingsCategory.entries.forEach { cat ->
                val selected = activeCategory == cat
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(HeadunitRadii.small))
                        .background(if (selected) colors.accentSoft else Color.Transparent)
                        .border(
                            width = if (selected) 0.75.dp else 0.dp,
                            color = if (selected) colors.accent.copy(alpha = 0.5f) else Color.Transparent,
                            shape = RoundedCornerShape(HeadunitRadii.small),
                        )
                        .clickable(role = Role.Tab) { activeCategory = cat }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = cat.icon,
                        contentDescription = cat.label,
                        tint = if (selected) colors.accent else colors.secondaryText,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = cat.label,
                        color = if (selected) colors.accent else colors.primaryText,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (cat == SettingsCategory.SYSTEM_BACKUP && uiState.update.hasUpdateAvailable) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.warning),
                        )
                    }
                }
            }
        }

        // Right Content Panel
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (activeCategory) {
                SettingsCategory.APPEARANCE -> {
                    item {
                        SettingsCard(title = "Tata Letak & Tampilan") {
                            OptionRow(
                                label = "Mode Dashboard",
                                options = listOf(
                                    "Enthusiast" to (uiState.preferences.dashboardMode == DashboardMode.ENTHUSIAST),
                                    "Minimalist" to (uiState.preferences.dashboardMode == DashboardMode.MINIMALIST),
                                    "Swiss Bento" to (uiState.preferences.dashboardMode == DashboardMode.SWISS_BENTO),
                                ),
                                onSelect = { idx ->
                                    val mode = when (idx) {
                                        0 -> DashboardMode.ENTHUSIAST
                                        1 -> DashboardMode.MINIMALIST
                                        else -> DashboardMode.SWISS_BENTO
                                    }
                                    onSetDashboardMode(mode)
                                },
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(text = "Palet Warna Bento", color = colors.primaryText, fontSize = 15.sp)
                                    if (uiState.preferences.dashboardMode != DashboardMode.SWISS_BENTO) {
                                        Text(
                                            text = "Aktif di mode Swiss Bento",
                                            color = colors.secondaryText,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BentoPalette.entries.forEach { palette ->
                                        val selected = uiState.preferences.bentoPalette == palette
                                        val previewTokens = com.panji.headunitlauncher.ui.dashboard.resolveBentoPaletteTokens(
                                            palette = palette,
                                            isDark = colors.isDark,
                                        )
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(HeadunitRadii.small))
                                                .background(if (selected) colors.accentSoft else colors.cardSurfaceElevated)
                                                .border(
                                                    width = if (selected) 1.5.dp else 0.75.dp,
                                                    color = if (selected) colors.accent else colors.cardBorder,
                                                    shape = RoundedCornerShape(HeadunitRadii.small),
                                                )
                                                .semantics {
                                                    contentDescription = "Palet Bento ${palette.displayName}"
                                                    semanticsSelected = selected
                                                }
                                                .clickable(role = Role.Button) {
                                                    onSetBentoPalette(palette)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                val swatchDots = when (palette) {
                                                    BentoPalette.NIGHT_AMBER -> listOf(
                                                        previewTokens.heroInk,
                                                        previewTokens.driveInk,
                                                        previewTokens.clockInk,
                                                        previewTokens.heroBg,
                                                    )
                                                    BentoPalette.SUZUKI_PEARL -> listOf(
                                                        previewTokens.heroBg,
                                                        previewTokens.heroBarFill,
                                                        previewTokens.mediaBg,
                                                        previewTokens.shortcutBg,
                                                    )
                                                    else -> listOf(
                                                        previewTokens.heroBg,
                                                        previewTokens.driveBg,
                                                        previewTokens.shortcutBg,
                                                        previewTokens.mediaBg,
                                                    )
                                                }
                                                val dotBorder = if (colors.isDark) {
                                                    Color.White.copy(alpha = 0.24f)
                                                } else {
                                                    Color.Black.copy(alpha = 0.16f)
                                                }
                                                swatchDots.forEach { dotColor ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(dotColor)
                                                            .border(0.6.dp, dotBorder, CircleShape),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = palette.displayName,
                                                color = if (selected) colors.accent else colors.primaryText,
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = colors.accent,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            OptionRow(
                                label = "Posisi Quick Dock",
                                options = listOf(
                                    "Kiri" to (uiState.preferences.dockPosition == DockPosition.LEFT),
                                    "Kanan" to (uiState.preferences.dockPosition == DockPosition.RIGHT),
                                    "Bawah" to (uiState.preferences.dockPosition == DockPosition.BOTTOM),
                                ),
                                onSelect = { idx ->
                                    val pos = when (idx) {
                                        0 -> DockPosition.LEFT
                                        1 -> DockPosition.RIGHT
                                        else -> DockPosition.BOTTOM
                                    }
                                    onSetDockPosition(pos)
                                },
                            )
                            OptionRow(
                                label = "Gaya Ikon Dock",
                                options = listOf(
                                    "Monokrom" to (uiState.preferences.dockIconStyle == DockIconStyle.MONOCHROME),
                                    "Berwarna" to (uiState.preferences.dockIconStyle == DockIconStyle.COLORED_FRAME),
                                ),
                                onSelect = { idx ->
                                    onSetDockIconStyle(
                                        if (idx == 0) DockIconStyle.MONOCHROME else DockIconStyle.COLORED_FRAME,
                                    )
                                },
                            )
                            OptionRow(
                                label = "Satuan Kecepatan",
                                options = listOf(
                                    "km/h" to (uiState.preferences.speedUnit == SpeedUnit.KMH),
                                    "mph" to (uiState.preferences.speedUnit == SpeedUnit.MPH),
                                ),
                                onSelect = { idx ->
                                    onSetSpeedUnit(if (idx == 0) SpeedUnit.KMH else SpeedUnit.MPH)
                                },
                            )
                            OptionRow(
                                label = "Tema Siang / Malam",
                                options = listOf(
                                    "Dark" to (uiState.preferences.themeMode == ThemeMode.DARK),
                                    "MCU" to (uiState.preferences.themeMode == ThemeMode.AUTO_MCU),
                                    "Jam/GPS" to (uiState.preferences.themeMode == ThemeMode.AUTO_TIME),
                                    "Light" to (uiState.preferences.themeMode == ThemeMode.LIGHT),
                                ),
                                onSelect = { idx ->
                                    val mode = when (idx) {
                                        0 -> ThemeMode.DARK
                                        1 -> ThemeMode.AUTO_MCU
                                        2 -> ThemeMode.AUTO_TIME
                                        else -> ThemeMode.LIGHT
                                    }
                                    onSetThemeMode(mode)
                                },
                            )
                            if (uiState.preferences.themeMode == ThemeMode.AUTO_MCU) {
                                Text(
                                    text = if (uiState.isMcuHeadlightNight) {
                                        "MCU Lampu Utama: Menyala (Mode Malam aktif)"
                                    } else {
                                        "MCU Lampu Utama: Mati (Mode Siang aktif)"
                                    },
                                    color = colors.secondaryText,
                                    fontSize = 12.sp,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(text = "Warna Aksen", color = colors.primaryText, fontSize = 15.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AccentColorPreset.entries.forEach { preset ->
                                        val selected = uiState.preferences.accentColor == preset
                                        val swatchColor = Color(preset.hex)
                                        val checkTint = if (swatchColor.luminance() > 0.55f) Color.Black else Color.White
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(2.dp, colors.primaryText, CircleShape)
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .padding(3.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(1.dp, colors.cardBorder, CircleShape)
                                                .semantics {
                                                    contentDescription = "Warna aksen ${preset.displayName}"
                                                    semanticsSelected = selected
                                                }
                                                .clickable(role = Role.Button) { onSetAccentColor(preset) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = checkTint,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsCategory.QUICK_DOCK -> {
                    item {
                        SettingsCard(title = "Aplikasi di Quick Dock") {
                            Text(
                                text = "Pilih shortcut sistem dan aplikasi favorit yang ditampilkan pada Quick Dock.",
                                color = colors.secondaryText,
                                fontSize = 13.sp,
                            )

                            Text(
                                text = "Shortcut Sistem",
                                color = colors.primaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TopwaySlot.entries.forEach { slot ->
                                    val active = uiState.preferences.dockTopwaySlots.contains(slot)
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) colors.accentSoft else colors.background.copy(alpha = 0.5f))
                                            .border(0.75.dp, if (active) colors.accent else colors.cardBorder, RoundedCornerShape(12.dp))
                                            .clickable(role = Role.Button) { onToggleDockTopwaySlot(slot) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = slot.displayName,
                                            color = if (active) colors.accent else colors.primaryText,
                                            fontSize = 13.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Aplikasi Terpasang (Maks. 6)",
                                    color = colors.primaryText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.accentSoft)
                                        .border(0.75.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) { showDockAppPicker = true }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "+ Tambah / Atur Aplikasi",
                                        color = colors.accent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            val appMap = remember(uiState.installedApps) {
                                uiState.installedApps.associateBy { it.packageName }
                            }
                            if (uiState.preferences.pinnedPackages.isEmpty()) {
                                Text(
                                    text = "Belum ada aplikasi tambahan di Quick Dock.",
                                    color = colors.secondaryText,
                                    fontSize = 13.sp,
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    uiState.preferences.pinnedPackages.forEach { pkg ->
                                        val label = appMap[pkg]?.label ?: pkg
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.background.copy(alpha = 0.5f))
                                                .border(0.75.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                                                .clickable(role = Role.Button) { onTogglePinnedPackage(pkg) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(text = label, color = colors.primaryText, fontSize = 13.sp)
                                            Text(text = "×", color = colors.danger, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsCategory.APP_MAPPER -> {
                    item {
                        SettingsCard(title = "App & Activity Mapper") {
                            Text(
                                text = "Sesuaikan target aplikasi atau sub-activity internal (seperti com.ts.MainUI) untuk tombol Quick Hub.",
                                color = colors.secondaryText,
                                fontSize = 13.sp,
                            )
                            TopwaySlot.entries.forEach { slot ->
                                val resolved = uiState.topwaySlots[slot]
                                val targetDesc = resolved?.target?.let { t ->
                                    if (t.activityClassName != null) "${t.packageName} / ${t.activityClassName.substringAfterLast('.')}"
                                    else t.packageName
                                } ?: "Belum terpetakan"

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.background.copy(alpha = 0.5f))
                                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                        .clickable { editingSlot = slot }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = slot.displayName, color = colors.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = targetDesc,
                                            color = if (resolved?.target != null) colors.accent else colors.secondaryText,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(text = "Ubah", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                SettingsCategory.ERTIGA_MCU -> {
                    item {
                        SettingsCard(title = "Berkendara & Peringatan") {
                            OptionRow(
                                label = "Peringatan Kecepatan (km/h)",
                                options = listOf(
                                    "Mati" to (uiState.preferences.speedWarningKmh == 0),
                                    "80" to (uiState.preferences.speedWarningKmh == 80),
                                    "100" to (uiState.preferences.speedWarningKmh == 100),
                                    "120" to (uiState.preferences.speedWarningKmh == 120),
                                ),
                                onSelect = { idx ->
                                    val target = when (idx) {
                                        1 -> 80
                                        2 -> 100
                                        3 -> 120
                                        else -> 0
                                    }
                                    onSetSpeedWarningKmh(target)
                                },
                            )

                            val offset = uiState.preferences.speedOffsetKmh
                            val offsetLabel = if (offset > 0) "+$offset km/h" else "$offset km/h"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Toleransi Kecepatan GPS", color = colors.primaryText, fontSize = 15.sp)
                                    Text(
                                        text = "Selaraskan GPS dengan spidometer (-15 s/d +15 km/h).",
                                        color = colors.secondaryText,
                                        fontSize = 12.sp,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .liquidGlass(shape = RoundedCornerShape(10.dp), elevated = true)
                                            .clickable(role = Role.Button) { onSetSpeedOffsetKmh((offset - 1).coerceAtLeast(-15)) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(text = "−", color = colors.primaryText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .liquidGlass(
                                                shape = RoundedCornerShape(10.dp),
                                                elevated = offset == 0,
                                                accentTint = if (offset != 0) colors.accent else null,
                                            )
                                            .clickable(role = Role.Button) { onSetSpeedOffsetKmh(0) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = offsetLabel,
                                            color = if (offset != 0) colors.accent else colors.primaryText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .liquidGlass(shape = RoundedCornerShape(10.dp), elevated = true)
                                            .clickable(role = Role.Button) { onSetSpeedOffsetKmh((offset + 1).coerceAtMost(15)) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(text = "+", color = colors.primaryText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            ToggleRow(
                                label = "Nada Peringatan Kecepatan",
                                description = "Chime halus 1× (cooldown 20 detik) saat melewati batas kecepatan.",
                                checked = uiState.preferences.speedChimeEnabled,
                                onCheckedChange = onSetSpeedChimeEnabled,
                            )
                            ToggleRow(
                                label = "Pengingat Istirahat",
                                description = "Badge halus setelah mengemudi terus-menerus >= 2 jam.",
                                checked = uiState.preferences.restReminderEnabled,
                                onCheckedChange = onSetRestReminderEnabled,
                            )
                            ToggleRow(
                                label = "Auto-Reset Trip A",
                                description = "Simpan ke riwayat dan reset Trip A otomatis setelah parkir > 4 jam atau ganti hari.",
                                checked = uiState.preferences.autoResetTripA,
                                onCheckedChange = onSetAutoResetTripA,
                            )
                        }
                    }

                    item {
                        val tripBKm = uiState.telemetry.tripBDistanceMeters / 1000f
                        val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("id-ID")) }
                        SettingsCard(title = "Perawatan & Pajak Ertiga 2024") {
                            MaintenanceItemSection(
                                label = "Oli Mesin",
                                intervalKm = uiState.preferences.oilIntervalKm,
                                intervalOptions = listOf(0 to "Mati", 5000 to "5.000 km", 10000 to "10.000 km"),
                                currentTripBKm = tripBKm,
                                baselineTripBKm = uiState.preferences.oilBaselineTripBKm,
                                onSelectInterval = onSetOilIntervalKm,
                                onEditKm = { editingMaintenanceItem = MaintenanceItem.OIL },
                                onResetItem = { onSetMaintenanceDrivenKm(MaintenanceItem.OIL, 0f) },
                            )
                            MaintenanceItemSection(
                                label = "Servis Berkala",
                                intervalKm = uiState.preferences.serviceIntervalKm,
                                intervalOptions = listOf(0 to "Mati", 5000 to "5.000 km", 10000 to "10.000 km"),
                                currentTripBKm = tripBKm,
                                baselineTripBKm = uiState.preferences.serviceBaselineTripBKm,
                                onSelectInterval = onSetServiceIntervalKm,
                                onEditKm = { editingMaintenanceItem = MaintenanceItem.SERVICE },
                                onResetItem = { onSetMaintenanceDrivenKm(MaintenanceItem.SERVICE, 0f) },
                            )
                            MaintenanceItemSection(
                                label = "Rotasi Ban",
                                intervalKm = uiState.preferences.tireIntervalKm,
                                intervalOptions = listOf(0 to "Mati", 10000 to "10.000 km", 20000 to "20.000 km"),
                                currentTripBKm = tripBKm,
                                baselineTripBKm = uiState.preferences.tireBaselineTripBKm,
                                onSelectInterval = onSetTireIntervalKm,
                                onEditKm = { editingMaintenanceItem = MaintenanceItem.TIRE },
                                onResetItem = { onSetMaintenanceDrivenKm(MaintenanceItem.TIRE, 0f) },
                            )
                            MaintenanceItemSection(
                                label = "Filter AC",
                                intervalKm = uiState.preferences.acFilterIntervalKm,
                                intervalOptions = listOf(0 to "Mati", 10000 to "10.000 km", 15000 to "15.000 km"),
                                currentTripBKm = tripBKm,
                                baselineTripBKm = uiState.preferences.acFilterBaselineTripBKm,
                                onSelectInterval = onSetAcFilterIntervalKm,
                                onEditKm = { editingMaintenanceItem = MaintenanceItem.AC_FILTER },
                                onResetItem = { onSetMaintenanceDrivenKm(MaintenanceItem.AC_FILTER, 0f) },
                            )

                            DateSettingRow(
                                label = "Jatuh Tempo Pajak STNK",
                                dateMillis = uiState.preferences.taxDueDateMillis,
                                dateFmt = dateFmt,
                                onPickDate = {
                                    showDatePicker(context, uiState.preferences.taxDueDateMillis, onSetTaxDueDateMillis)
                                },
                                onClear = { onSetTaxDueDateMillis(0L) },
                            )
                            DateSettingRow(
                                label = "Jatuh Tempo Asuransi",
                                dateMillis = uiState.preferences.insuranceDueDateMillis,
                                dateFmt = dateFmt,
                                onPickDate = {
                                    showDatePicker(context, uiState.preferences.insuranceDueDateMillis, onSetInsuranceDueDateMillis)
                                },
                                onClear = { onSetInsuranceDueDateMillis(0L) },
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Trip B: ${GpsTelemetryRepository.formatTripDistance(uiState.telemetry.tripBDistanceMeters, false)} (terpisah dari pengingat perawatan)",
                                    color = colors.secondaryText,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onResetTripB) {
                                    Text(text = "Reset Trip B", color = colors.accent, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "MCU & Media") {
                            ToggleRow(
                                label = "Auto-Resume Media Saat ACC On",
                                description = "Lanjutkan pemutar musik terakhir otomatis saat head unit menyala.",
                                checked = uiState.preferences.autoResumeMedia,
                                onCheckedChange = onSetAutoResumeMedia,
                            )

                            val lifecycleOwner = LocalLifecycleOwner.current
                            var canWriteSettings by remember { mutableStateOf(Settings.System.canWrite(context)) }
                            DisposableEffect(lifecycleOwner, context) {
                                val observer = LifecycleEventObserver { _, event ->
                                    if (event == Lifecycle.Event.ON_RESUME) {
                                        canWriteSettings = Settings.System.canWrite(context)
                                    }
                                }
                                lifecycleOwner.lifecycle.addObserver(observer)
                                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                            }
                            val isAutoMcu = uiState.preferences.themeMode == ThemeMode.AUTO_MCU
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = "Sinkron Kecerahan Layar dengan MCU", color = colors.primaryText, fontSize = 15.sp)
                                    Text(
                                        text = when {
                                            !canWriteSettings -> "Perlu izin Ubah Pengaturan Sistem untuk mengontrol kecerahan."
                                            !isAutoMcu -> "Aktif saat Tema Siang/Malam disetel ke MCU."
                                            else -> "Otomatis ubah kecerahan saat Tema MCU mendeteksi lampu utama."
                                        },
                                        color = if (!isAutoMcu && canWriteSettings) colors.warning else colors.secondaryText,
                                        fontSize = 12.sp,
                                    )
                                }
                                when {
                                    !canWriteSettings -> {
                                        TextButton(onClick = onOpenWriteSettings) {
                                            Text(text = "Izinkan", color = colors.accent, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    !isAutoMcu -> {
                                        TextButton(onClick = { onSetThemeMode(ThemeMode.AUTO_MCU) }) {
                                            Text(text = "Pakai MCU", color = colors.accent, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    else -> {
                                        Switch(
                                            checked = uiState.preferences.mcuBrightnessSync,
                                            onCheckedChange = onSetMcuBrightnessSync,
                                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accent),
                                        )
                                    }
                                }
                            }

                            if (uiState.preferences.mcuBrightnessSync && canWriteSettings && isAutoMcu) {
                                var daySlider by remember(uiState.preferences.dayBrightness) {
                                    mutableFloatStateOf(uiState.preferences.dayBrightness.toFloat())
                                }
                                var nightSlider by remember(uiState.preferences.nightBrightness) {
                                    mutableFloatStateOf(uiState.preferences.nightBrightness.toFloat())
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Kecerahan Siang: ${(daySlider.toInt() * 100 / 255)}%",
                                        color = colors.secondaryText,
                                        fontSize = 12.sp,
                                    )
                                    Slider(
                                        value = daySlider,
                                        onValueChange = { daySlider = it },
                                        onValueChangeFinished = { onSetDayBrightness(daySlider.toInt()) },
                                        valueRange = 30f..255f,
                                        colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                                    )
                                    Text(
                                        text = "Kecerahan Malam (Lampu Utama ON): ${(nightSlider.toInt() * 100 / 255)}%",
                                        color = colors.secondaryText,
                                        fontSize = 12.sp,
                                    )
                                    Slider(
                                        value = nightSlider,
                                        onValueChange = { nightSlider = it },
                                        onValueChangeFinished = { onSetNightBrightness(nightSlider.toInt()) },
                                        valueRange = 10f..255f,
                                        colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                                    )
                                }
                            }
                        }
                    }
                }

                SettingsCategory.SYSTEM_BACKUP -> {
                    item {
                        AppUpdateCard(
                            updateState = uiState.update,
                            autoCheckEnabled = uiState.preferences.autoCheckUpdates,
                            onToggleAutoCheck = onSetAutoCheckUpdates,
                            onCheckForUpdates = onCheckForUpdates,
                            onDownloadUpdate = onDownloadUpdate,
                            onInstallUpdate = onInstallUpdate,
                        )
                    }

                    item {
                        SettingsCard(title = "Banner Notifikasi Berkendara") {
                            ToggleRow(
                                label = "Tampilkan Banner Ringkas (4 detik)",
                                description = "Memakai izin Akses Notifikasi yang sudah aktif tanpa izin baru.",
                                checked = uiState.preferences.notifBannerEnabled,
                                onCheckedChange = onSetNotifBannerEnabled,
                            )
                            ToggleRow(
                                label = "Mode Fokus Tol (> 60 km/h)",
                                description = "Sembunyikan banner pesan otomatis saat kecepatan di atas 60 km/h.",
                                checked = uiState.preferences.notifFocusMode,
                                onCheckedChange = onSetNotifFocusMode,
                            )
                            val commonApps = remember {
                                listOf(
                                    "com.whatsapp" to "WhatsApp",
                                    "org.telegram.messenger" to "Telegram",
                                    "com.google.android.dialer" to "Telepon",
                                    "com.google.android.apps.messaging" to "SMS",
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                commonApps.forEach { (pkg, label) ->
                                    val active = uiState.preferences.notifAllowedPackages.contains(pkg)
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) colors.accentSoft else colors.background.copy(alpha = 0.5f))
                                            .border(0.75.dp, if (active) colors.accent else colors.cardBorder, RoundedCornerShape(10.dp))
                                            .clickable(role = Role.Button) { onToggleNotifAllowedPackage(pkg) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (active) colors.accent else colors.primaryText,
                                            fontSize = 12.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Izin Sistem & Default Launcher") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                SystemActionPill(
                                    label = "Set Default Home",
                                    onClick = onOpenDefaultHomeSettings,
                                    modifier = Modifier.weight(1f),
                                )
                                SystemActionPill(
                                    label = if (uiState.media.hasNotificationAccess) "Notifikasi: Aktif" else "Aktifkan Notifikasi",
                                    onClick = onOpenNotificationAccess,
                                    modifier = Modifier.weight(1f),
                                )
                                SystemActionPill(
                                    label = "Pengaturan GPS",
                                    onClick = onOpenLocationSettings,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    item {
                        SettingsCard(title = "Backup & Restore Pengaturan (.json)") {
                            Text(
                                text = "Simpan atau pulihkan susunan Quick Dock, App Mapper, toleransi GPS, dan jadwal perawatan via memori internal atau USB.",
                                color = colors.secondaryText,
                                fontSize = 13.sp,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), accentTint = colors.accent)
                                        .clickable(role = Role.Button) {
                                            exportLauncher.launch("topway_mini_launcher_backup.json")
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Ekspor Backup", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), elevated = true)
                                        .clickable(role = Role.Button) {
                                            importLauncher.launch(arrayOf("application/json", "*/*"))
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.Upload, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Impor Backup", color = colors.primaryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSlot?.let { slot ->
        var selectedPackageForActivities by remember(slot) { mutableStateOf<String?>(null) }
        var showTopwaySystem by remember(slot) { mutableStateOf(true) }
        val coroutineScope = rememberCoroutineScope()
        val mappableSource = remember(uiState.mappableApps, uiState.installedApps, showTopwaySystem) {
            when {
                showTopwaySystem && uiState.mappableApps.isNotEmpty() -> uiState.mappableApps
                else -> uiState.installedApps
            }
        }

        AlertDialog(
            onDismissRequest = { editingSlot = null },
            title = {
                Text(
                    text = if (selectedPackageForActivities == null) {
                        "Pilih Aplikasi untuk ${slot.displayName}"
                    } else {
                        "Pilih Activity ($selectedPackageForActivities)"
                    },
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                if (selectedPackageForActivities == null) {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(onClick = {
                                    onSetTopwayOverride(slot, null)
                                    editingSlot = null
                                }) {
                                    Text("Reset Auto")
                                }
                                TextButton(onClick = { showTopwaySystem = !showTopwaySystem }) {
                                    Text(if (showTopwaySystem) "Topway: ON" else "Topway: OFF")
                                }
                            }
                        }
                        items(mappableSource, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (app.packageName == "com.ts.MainUI" || app.isTopwaySystem) {
                                            coroutineScope.launch {
                                                val activities = onQueryExportedActivities(app.packageName)
                                                if (activities.size > 1) {
                                                    selectedPackageForActivities = app.packageName
                                                } else if (activities.size == 1) {
                                                    onSetTopwayOverride(slot, CandidateTarget(app.packageName, activities.first()))
                                                    editingSlot = null
                                                } else {
                                                    onSetTopwayOverride(slot, CandidateTarget(app.packageName))
                                                    editingSlot = null
                                                }
                                            }
                                        } else {
                                            onSetTopwayOverride(slot, CandidateTarget(app.packageName))
                                            editingSlot = null
                                        }
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(text = app.label, fontWeight = FontWeight.Medium)
                                    Text(text = app.packageName, fontSize = 11.sp, color = colors.secondaryText)
                                }
                            }
                        }
                    }
                } else {
                    val pkg = selectedPackageForActivities!!
                    var activities by remember(pkg) { mutableStateOf<List<String>>(emptyList()) }
                    LaunchedEffect(pkg) {
                        activities = onQueryExportedActivities(pkg)
                    }
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item {
                            TextButton(onClick = {
                                onSetTopwayOverride(slot, CandidateTarget(pkg))
                                editingSlot = null
                            }) {
                                Text("Gunakan Launcher Utama ($pkg)")
                            }
                        }
                        items(activities) { act ->
                            TextButton(onClick = {
                                onSetTopwayOverride(slot, CandidateTarget(pkg, act))
                                editingSlot = null
                            }) {
                                Text(act.removePrefix("$pkg."))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingSlot = null }) {
                    Text("Tutup")
                }
            },
        )
    }

    if (showDockAppPicker) {
        val pinnedSet = uiState.preferences.pinnedPackages.toSet()
        AlertDialog(
            onDismissRequest = { showDockAppPicker = false },
            title = { Text("Pilih Aplikasi untuk Quick Dock", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(uiState.installedApps, key = { it.packageName }) { app ->
                        val isPinned = pinnedSet.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPinned) colors.accentSoft else Color.Transparent)
                                .clickable { onTogglePinnedPackage(app.packageName) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = app.label, fontWeight = FontWeight.Medium)
                                Text(text = app.packageName, fontSize = 11.sp, color = colors.secondaryText)
                            }
                            Text(
                                text = if (isPinned) "Aktif ✓" else "Tambah",
                                color = if (isPinned) colors.accent else colors.secondaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDockAppPicker = false }) {
                    Text("Selesai")
                }
            },
        )
    }

    editingMaintenanceItem?.let { item ->
        val tripBKm = uiState.telemetry.tripBDistanceMeters / 1000f
        val baselineKm = when (item) {
            MaintenanceItem.OIL -> uiState.preferences.oilBaselineTripBKm
            MaintenanceItem.SERVICE -> uiState.preferences.serviceBaselineTripBKm
            MaintenanceItem.TIRE -> uiState.preferences.tireBaselineTripBKm
            MaintenanceItem.AC_FILTER -> uiState.preferences.acFilterBaselineTripBKm
        }
        val intervalKm = when (item) {
            MaintenanceItem.OIL -> uiState.preferences.oilIntervalKm
            MaintenanceItem.SERVICE -> uiState.preferences.serviceIntervalKm
            MaintenanceItem.TIRE -> uiState.preferences.tireIntervalKm
            MaintenanceItem.AC_FILTER -> uiState.preferences.acFilterIntervalKm
        }
        val currentDrivenInt = LauncherPreferencesRepository.drivenKmSince(tripBKm, baselineKm).toInt()
        var inputText by remember(item) { mutableStateOf(currentDrivenInt.toString()) }
        val parsedKm = inputText.toIntOrNull()
        val isValid = parsedKm != null && parsedKm in 0..999_999

        AlertDialog(
            onDismissRequest = { editingMaintenanceItem = null },
            title = { Text("Atur Jarak ${item.label}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (intervalKm > 0) {
                            "Isi jarak yang sudah ditempuh sejak perawatan terakhir (interval ${formatKmId(intervalKm)})."
                        } else {
                            "Isi jarak yang sudah ditempuh sejak perawatan terakhir."
                        },
                        color = colors.secondaryText,
                        fontSize = 13.sp,
                    )
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { raw -> inputText = raw.filter { it.isDigit() }.take(6) },
                        label = { Text("Jarak saat ini (km)") },
                        singleLine = true,
                        isError = inputText.isNotEmpty() && !isValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { inputText = "0" }) {
                            Text("0 km (Baru ganti)", color = colors.accent, fontSize = 12.sp)
                        }
                        if (intervalKm > 0 && parsedKm != null && isValid) {
                            val remaining = (intervalKm - parsedKm).coerceAtLeast(0)
                            Text(
                                text = "Sisa: ${formatKmId(remaining)}",
                                color = if (remaining <= 500) colors.warning else colors.secondaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMaintenanceItem = null }) {
                    Text("Batal")
                }
            },
            confirmButton = {
                TextButton(
                    enabled = isValid,
                    onClick = {
                        parsedKm?.let { onSetMaintenanceDrivenKm(item, it.toFloat()) }
                        editingMaintenanceItem = null
                    },
                ) {
                    Text("Simpan", fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}

private fun formatKmId(km: Int): String =
    String.format(Locale.forLanguageTag("id-ID"), "%,d km", km)

@Composable
private fun MaintenanceItemSection(
    label: String,
    intervalKm: Int,
    intervalOptions: List<Pair<Int, String>>,
    currentTripBKm: Float,
    baselineTripBKm: Float,
    onSelectInterval: (Int) -> Unit,
    onEditKm: () -> Unit,
    onResetItem: () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    val drivenKm = LauncherPreferencesRepository.drivenKmSince(currentTripBKm, baselineTripBKm).toInt()
    val remainingKm = LauncherPreferencesRepository.remainingKm(intervalKm, currentTripBKm, baselineTripBKm)?.toInt()
    val statusText = if (remainingKm != null) {
        "Sudah jalan: ${formatKmId(drivenKm)} • Sisa: ${formatKmId(remainingKm)}"
    } else {
        "Sudah jalan: ${formatKmId(drivenKm)}"
    }
    val statusColor = when {
        remainingKm == null -> colors.secondaryText
        remainingKm == 0 -> colors.danger
        remainingKm <= 500 -> colors.warning
        else -> colors.secondaryText
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OptionRow(
            label = label,
            options = intervalOptions.map { (km, title) -> title to (intervalKm == km) },
            onSelect = { idx -> onSelectInterval(intervalOptions[idx].first) },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.cardSurfaceElevated.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = statusText,
                color = statusColor,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onEditKm) {
                    Text(text = "Atur km", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onResetItem) {
                    Text(text = "Reset", color = colors.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

private fun showDatePicker(
    context: android.content.Context,
    currentMillis: Long,
    onPicked: (Long) -> Unit,
) {
    val cal = Calendar.getInstance()
    if (currentMillis > 0L) cal.timeInMillis = currentMillis
    DatePickerDialog(
        context,
        { _, year, month, day ->
            val chosen = Calendar.getInstance().apply {
                set(year, month, day, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            onPicked(chosen.timeInMillis)
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH),
    ).show()
}

@Composable
private fun DateSettingRow(
    label: String,
    dateMillis: Long,
    dateFmt: SimpleDateFormat,
    onPickDate: () -> Unit,
    onClear: () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, color = colors.primaryText, fontSize = 14.sp)
            Text(
                text = if (dateMillis > 0L) dateFmt.format(Date(dateMillis)) else "Belum diatur",
                color = if (dateMillis > 0L) colors.accent else colors.secondaryText,
                fontSize = 12.sp,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (dateMillis > 0L) {
                TextButton(onClick = onClear) {
                    Text("Hapus", color = colors.danger, fontSize = 12.sp)
                }
            }
            TextButton(onClick = onPickDate) {
                Text(if (dateMillis > 0L) "Ubah" else "Atur Tanggal", color = colors.accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalHeadunitColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = label, color = colors.primaryText, fontSize = 15.sp)
            Text(text = description, color = colors.secondaryText, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accent),
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.large))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            color = colors.primaryText,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
        content()
    }
}

@Composable
private fun OptionRow(
    label: String,
    options: List<Pair<String, Boolean>>,
    onSelect: (Int) -> Unit,
) {
    val colors = LocalHeadunitColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, color = colors.primaryText, fontSize = 15.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { index, (title, selected) ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(HeadunitRadii.small),
                            elevated = !selected,
                            accentTint = if (selected) colors.accent else null,
                        )
                        .clickable(role = Role.Button) { onSelect(index) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = title,
                        color = if (selected) colors.accent else colors.primaryText,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), accentTint = colors.accent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = colors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AppUpdateCard(
    updateState: UpdateUiState,
    autoCheckEnabled: Boolean,
    onToggleAutoCheck: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    val lastCheckedLabel = remember(updateState.lastCheckedMillis) {
        if (updateState.lastCheckedMillis <= 0L) {
            "Belum pernah dicek"
        } else {
            val fmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
            "Terakhir dicek: ${fmt.format(Date(updateState.lastCheckedMillis))}"
        }
    }

    SettingsCard(title = "Pembaruan Aplikasi (OTA)") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Versi terpasang: v${updateState.currentVersion}",
                    color = colors.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = lastCheckedLabel,
                    color = colors.secondaryText,
                    fontSize = 12.sp,
                )
            }
            val badgeText = when (val s = updateState.status) {
                is UpdateStatus.Available -> "${s.release.tagName} baru"
                is UpdateStatus.Downloading -> "${s.progressPercent}%"
                is UpdateStatus.ReadyToInstall -> "Siap dipasang"
                is UpdateStatus.UpToDate -> "Terbaru"
                is UpdateStatus.Checking -> "Mengecek..."
                else -> null
            }
            if (badgeText != null) {
                val isHighlight = updateState.hasUpdateAvailable
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isHighlight) colors.warning.copy(alpha = 0.2f) else colors.accentSoft)
                        .border(
                            0.75.dp,
                            if (isHighlight) colors.warning else colors.accent.copy(alpha = 0.5f),
                            CircleShape,
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = badgeText,
                        color = if (isHighlight) colors.warning else colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        ToggleRow(
            label = "Cek Update Otomatis",
            description = "Periksa rilis GitHub terbaru maks. 1× per hari saat terhubung internet.",
            checked = autoCheckEnabled,
            onCheckedChange = onToggleAutoCheck,
        )

        when (val status = updateState.status) {
            is UpdateStatus.Idle, is UpdateStatus.UpToDate -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), accentTint = colors.accent)
                            .clickable(role = Role.Button, onClick = onCheckForUpdates)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Text("Cek Update Sekarang", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    if (status is UpdateStatus.UpToDate) {
                        Text(
                            text = "Sudah versi terbaru.",
                            color = colors.success,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            is UpdateStatus.Checking -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Memeriksa rilis terbaru di GitHub...",
                        color = colors.secondaryText,
                        fontSize = 13.sp,
                    )
                }
            }

            is UpdateStatus.Available -> {
                val release = status.release
                val sizeMb = if (release.sizeBytes > 0L) {
                    String.format(Locale.US, "%.1f MB", release.sizeBytes / (1024.0 * 1024.0))
                } else {
                    "APK"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(HeadunitRadii.small))
                        .background(colors.background.copy(alpha = 0.45f))
                        .border(0.75.dp, colors.warning.copy(alpha = 0.55f), RoundedCornerShape(HeadunitRadii.small))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Versi ${release.tagName} tersedia ($sizeMb)",
                        color = colors.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (release.releaseNotes.isNotBlank()) {
                        Text(
                            text = release.releaseNotes,
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(HeadunitRadii.small))
                                .background(colors.accent)
                                .clickable(role = Role.Button, onClick = onDownloadUpdate)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unduh & Pasang", color = colors.onAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        SystemActionPill(
                            label = "Cek Ulang",
                            onClick = onCheckForUpdates,
                        )
                    }
                }
            }

            is UpdateStatus.Downloading -> {
                val dlMb = String.format(Locale.US, "%.1f", status.downloadedBytes / (1024.0 * 1024.0))
                val totalMb = if (status.totalBytes > 0L) {
                    String.format(Locale.US, "%.1f MB", status.totalBytes / (1024.0 * 1024.0))
                } else {
                    "..."
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Mengunduh ${status.release.tagName}...",
                            color = colors.primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${status.progressPercent}% ($dlMb / $totalMb)",
                            color = colors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { status.progressPercent / 100f },
                        color = colors.accent,
                        trackColor = colors.cardBorder.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                    )
                }
            }

            is UpdateStatus.ReadyToInstall -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (status.needsInstallPermission) {
                            "APK ${status.release.tagName} siap. Aktifkan izin \"Izinkan dari sumber ini\" sekali, lalu tekan Pasang lagi."
                        } else {
                            "APK ${status.release.tagName} terverifikasi dan siap dipasang. Data Trip & perawatan tetap aman."
                        },
                        color = if (status.needsInstallPermission) colors.warning else colors.success,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(HeadunitRadii.small))
                            .background(colors.accent)
                            .clickable(role = Role.Button, onClick = onInstallUpdate)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (status.needsInstallPermission) "Buka Izin Instalasi" else "Pasang Update ${status.release.tagName}",
                            color = colors.onAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            is UpdateStatus.Error -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = status.message,
                        color = colors.danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SystemActionPill(
                            label = "Coba Lagi",
                            onClick = if (status.release != null) onDownloadUpdate else onCheckForUpdates,
                        )
                        if (status.release != null) {
                            SystemActionPill(
                                label = "Cek Ulang",
                                onClick = onCheckForUpdates,
                            )
                        }
                    }
                }
            }
        }
    }
}
