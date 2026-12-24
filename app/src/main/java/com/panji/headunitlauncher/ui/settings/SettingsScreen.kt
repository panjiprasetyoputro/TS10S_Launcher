package com.panji.headunitlauncher.ui.settings

import android.provider.Settings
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.panji.headunitlauncher.data.prefs.AccentColorPreset
import com.panji.headunitlauncher.data.prefs.DashboardMode
import com.panji.headunitlauncher.data.prefs.DockPosition
import com.panji.headunitlauncher.data.prefs.SpeedUnit
import com.panji.headunitlauncher.data.prefs.ThemeMode
import com.panji.headunitlauncher.data.telemetry.GpsTelemetryRepository
import com.panji.headunitlauncher.data.topway.CandidateTarget
import com.panji.headunitlauncher.data.topway.TopwaySlot
import com.panji.headunitlauncher.ui.HeadunitUiState
import com.panji.headunitlauncher.ui.theme.HeadunitRadii
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors
import com.panji.headunitlauncher.ui.theme.liquidGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: HeadunitUiState,
    onSetDashboardMode: (DashboardMode) -> Unit,
    onSetDockPosition: (DockPosition) -> Unit,
    onSetSpeedUnit: (SpeedUnit) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentColor: (AccentColorPreset) -> Unit,
    onToggleDockTopwaySlot: (TopwaySlot) -> Unit,
    onTogglePinnedPackage: (String) -> Unit,
    onSetTopwayOverride: (TopwaySlot, CandidateTarget?) -> Unit,
    onQueryExportedActivities: (String) -> List<String>,
    onOpenNotificationAccess: () -> Unit,
    onOpenDefaultHomeSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onSetSpeedWarningKmh: (Int) -> Unit,
    onSetSpeedOffsetKmh: (Int) -> Unit,
    onSetServiceIntervalKm: (Int) -> Unit,
    onSetAutoResumeMedia: (Boolean) -> Unit,
    onSetMcuBrightnessSync: (Boolean) -> Unit,
    onSetDayBrightness: (Int) -> Unit,
    onSetNightBrightness: (Int) -> Unit,
    onResetTripB: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val context = LocalContext.current
    var editingSlot by remember { mutableStateOf<TopwaySlot?>(null) }
    var showDockAppPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Pengaturan",
                color = colors.primaryText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            SettingsCard(title = "Tata Letak & Tampilan") {
                OptionRow(
                    label = "Mode Dashboard",
                    options = listOf(
                        "Enthusiast" to (uiState.preferences.dashboardMode == DashboardMode.ENTHUSIAST),
                        "Minimalist" to (uiState.preferences.dashboardMode == DashboardMode.MINIMALIST),
                    ),
                    onSelect = { idx ->
                        onSetDashboardMode(if (idx == 0) DashboardMode.ENTHUSIAST else DashboardMode.MINIMALIST)
                    },
                )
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
                        "Jam" to (uiState.preferences.themeMode == ThemeMode.AUTO_TIME),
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
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentColorPreset.entries.forEach { preset ->
                            val selected = uiState.preferences.accentColor == preset
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) colors.primaryText else colors.cardBorder,
                                        shape = CircleShape,
                                    )
                                    .clickable(role = Role.Button) { onSetAccentColor(preset) },
                            )
                        }
                    }
                }
            }
        }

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
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.accentSoft else colors.background.copy(alpha = 0.5f))
                                .border(0.75.dp, if (active) colors.accent else colors.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { onToggleDockTopwaySlot(slot) }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentSoft)
                            .border(0.75.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { showDockAppPicker = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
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
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.background.copy(alpha = 0.5f))
                                    .border(0.75.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                                    .clickable { onTogglePinnedPackage(pkg) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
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

        item {
            SettingsCard(title = "Berkendara, MCU & Servis Ertiga") {
                val unitFactor = if (uiState.preferences.speedUnit == SpeedUnit.MPH) "mph" else "km/h"
                OptionRow(
                    label = "Peringatan Kecepatan ($unitFactor)",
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
                            text = "Sesuaikan pembacaan GPS agar selaras dengan spidometer mobil (-15 s/d +15 km/h).",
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
                                .liquidGlass(shape = RoundedCornerShape(10.dp), elevated = true)
                                .clickable(role = Role.Button) { onSetSpeedOffsetKmh((offset - 1).coerceAtLeast(-15)) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(text = "−", color = colors.primaryText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .liquidGlass(
                                    shape = RoundedCornerShape(10.dp),
                                    elevated = offset == 0,
                                    accentTint = if (offset != 0) colors.accent else null,
                                )
                                .clickable(role = Role.Button) { onSetSpeedOffsetKmh(0) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                .liquidGlass(shape = RoundedCornerShape(10.dp), elevated = true)
                                .clickable(role = Role.Button) { onSetSpeedOffsetKmh((offset + 1).coerceAtMost(15)) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(text = "+", color = colors.primaryText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OptionRow(
                    label = "Interval Servis (Trip B)",
                    options = listOf(
                        "Mati" to (uiState.preferences.serviceIntervalKm == 0),
                        "5.000 km" to (uiState.preferences.serviceIntervalKm == 5000),
                        "10.000 km" to (uiState.preferences.serviceIntervalKm == 10000),
                    ),
                    onSelect = { idx ->
                        val km = when (idx) {
                            1 -> 5000
                            2 -> 10000
                            else -> 0
                        }
                        onSetServiceIntervalKm(km)
                    },
                )

                val tripBKm = uiState.telemetry.tripBDistanceMeters / 1000f
                val intervalKm = uiState.preferences.serviceIntervalKm
                val serviceSummary = if (intervalKm > 0) {
                    val remaining = (intervalKm - tripBKm).coerceAtLeast(0f)
                    "Trip B: ${GpsTelemetryRepository.formatTripDistance(uiState.telemetry.tripBDistanceMeters, false)} • Sisa menuju servis: ${String.format("%.0f km", remaining)}"
                } else {
                    "Trip B kumulatif: ${GpsTelemetryRepository.formatTripDistance(uiState.telemetry.tripBDistanceMeters, false)}"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = serviceSummary, color = colors.secondaryText, fontSize = 13.sp)
                    TextButton(onClick = onResetTripB) {
                        Text(text = "Reset Trip B", color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Auto-Resume Media Saat ACC On", color = colors.primaryText, fontSize = 15.sp)
                        Text(
                            text = "Lanjutkan pemutar musik terakhir otomatis saat head unit menyala.",
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                        )
                    }
                    Switch(
                        checked = uiState.preferences.autoResumeMedia,
                        onCheckedChange = onSetAutoResumeMedia,
                        colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accent),
                    )
                }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Sinkron Kecerahan Layar dengan MCU", color = colors.primaryText, fontSize = 15.sp)
                        Text(
                            text = if (canWriteSettings) {
                                "Otomatis ubah kecerahan saat Tema MCU mendeteksi lampu utama."
                            } else {
                                "Perlu izin Ubah Pengaturan Sistem untuk mengontrol kecerahan."
                            },
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                        )
                    }
                    if (!canWriteSettings) {
                        TextButton(onClick = onOpenWriteSettings) {
                            Text(text = "Izinkan", color = colors.accent, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Switch(
                            checked = uiState.preferences.mcuBrightnessSync,
                            onCheckedChange = onSetMcuBrightnessSync,
                            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accent),
                        )
                    }
                }

                if (uiState.preferences.mcuBrightnessSync && canWriteSettings) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Kecerahan Siang: ${(uiState.preferences.dayBrightness * 100 / 255)}%",
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                        )
                        Slider(
                            value = uiState.preferences.dayBrightness.toFloat(),
                            onValueChange = { onSetDayBrightness(it.toInt()) },
                            valueRange = 30f..255f,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                        )
                        Text(
                            text = "Kecerahan Malam (Lampu Utama ON): ${(uiState.preferences.nightBrightness * 100 / 255)}%",
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                        )
                        Slider(
                            value = uiState.preferences.nightBrightness.toFloat(),
                            onValueChange = { onSetNightBrightness(it.toInt()) },
                            valueRange = 10f..255f,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                        )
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
                        label = "Set Default Home Launcher",
                        onClick = onOpenDefaultHomeSettings,
                        modifier = Modifier.weight(1f),
                    )
                    SystemActionPill(
                        label = if (uiState.media.hasNotificationAccess) "Media Access: Aktif" else "Aktifkan Media Access",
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
    }

    editingSlot?.let { slot ->
        var selectedPackageForActivities by remember(slot) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingSlot = null },
            title = {
                Text(
                    text = if (selectedPackageForActivities == null) {
                        "Pilih Aplikasi untuk ${slot.displayName}"
                    } else {
                        "Pilih Activity (${selectedPackageForActivities})"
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
                            TextButton(onClick = {
                                onSetTopwayOverride(slot, null)
                                editingSlot = null
                            }) {
                                Text("Reset ke Auto-Discovery")
                            }
                        }
                        items(uiState.installedApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (app.packageName == "com.ts.MainUI" || app.isTopwaySystem) {
                                            val activities = onQueryExportedActivities(app.packageName)
                                            if (activities.size > 1) {
                                                selectedPackageForActivities = app.packageName
                                            } else {
                                                onSetTopwayOverride(slot, CandidateTarget(app.packageName))
                                                editingSlot = null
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
                    val activities = remember(pkg) { onQueryExportedActivities(pkg) }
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
                                Text(act.substringAfterLast('.'))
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
                        .liquidGlass(
                            shape = RoundedCornerShape(HeadunitRadii.small),
                            elevated = !selected,
                            accentTint = if (selected) colors.accent else null,
                        )
                        .clickable(role = Role.Button) { onSelect(index) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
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
            .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), accentTint = colors.accent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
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
