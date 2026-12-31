package com.panji.headunitlauncher.ui.dashboard

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.automirrored.rounded.ViewQuilt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.panji.headunitlauncher.R
import com.panji.headunitlauncher.data.media.MediaUiState
import com.panji.headunitlauncher.data.navigation.NavigationUiState
import com.panji.headunitlauncher.data.prefs.DashboardMode
import com.panji.headunitlauncher.data.prefs.SpeedUnit
import com.panji.headunitlauncher.data.telemetry.GpsStatus
import com.panji.headunitlauncher.data.telemetry.GpsTelemetryRepository
import com.panji.headunitlauncher.data.telemetry.TelemetryState
import com.panji.headunitlauncher.data.topway.ResolvedTopwaySlot
import com.panji.headunitlauncher.data.topway.TopwaySlot
import com.panji.headunitlauncher.data.weather.WeatherCondition
import com.panji.headunitlauncher.data.weather.WeatherState
import com.panji.headunitlauncher.ui.HeadunitUiState
import com.panji.headunitlauncher.ui.theme.HeadunitRadii
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors
import com.panji.headunitlauncher.ui.theme.liquidGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: HeadunitUiState,
    onToggleDashboardMode: (DashboardMode) -> Unit,
    onResetTrip: () -> Unit,
    onResetTripB: () -> Unit,
    onClearTripLog: () -> Unit = {},
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onSkipToQueueItem: (Long) -> Unit,
    onOpenActiveMediaApp: () -> Unit,
    onToggleMuteMusic: () -> Boolean = { false },
    isMusicMuted: () -> Boolean = { false },
    onDismissDriverBanner: () -> Unit = {},
    onLaunchSplitScreen: (String, String) -> Unit = { _, _ -> },
    onOpenNotificationAccess: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onLaunchTopwaySlot: (TopwaySlot) -> Unit,
    onLaunchPackage: (String) -> Boolean = { false },
    onRefreshWeather: () -> Unit,
    onToggleNightDim: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showWeatherDetail by remember { mutableStateOf(false) }
    var showDimBrightnessDialog by remember { mutableStateOf(false) }
    var showParkingDialog by remember { mutableStateOf(false) }
    var showTripLogDialog by remember { mutableStateOf(false) }
    var hasParkingSpot by remember { mutableStateOf(hasSavedParkingSpot(context)) }
    var parkingSavedAtMillis by remember { mutableLongStateOf(getSavedParkingTimestamp(context)) }
    var showClockScreensaver by remember { mutableStateOf(false) }
    var lastChimeElapsedMs by remember { mutableLongStateOf(0L) }
    var mutedUi by remember { mutableStateOf(isMusicMuted()) }

    val adjustedSpeedKmh = GpsTelemetryRepository.applySpeedOffset(
        uiState.telemetry.speedKmh,
        uiState.preferences.speedOffsetKmh,
    )
    LaunchedEffect(adjustedSpeedKmh, uiState.preferences.speedChimeEnabled, uiState.preferences.speedWarningKmh) {
        val warning = uiState.preferences.speedWarningKmh
        if (uiState.preferences.speedChimeEnabled && warning > 0 && adjustedSpeedKmh >= warning) {
            val nowElapsed = android.os.SystemClock.elapsedRealtime()
            if (nowElapsed - lastChimeElapsedMs >= 20_000L) {
                lastChimeElapsedMs = nowElapsed
                playSpeedWarningChime()
            }
        }
    }

    val banner = uiState.driverBanner
    val hideForFocus = uiState.preferences.notifFocusMode && adjustedSpeedKmh > 60f
    val showBanner = banner != null && uiState.preferences.notifBannerEnabled && !hideForFocus
    LaunchedEffect(banner?.id, showBanner) {
        if (showBanner && banner != null) {
            delay(4_000L)
            onDismissDriverBanner()
        }
    }

    val dueAlertLabel = remember(
        uiState.preferences.taxDueDateMillis,
        uiState.preferences.insuranceDueDateMillis,
        nowMillis / 86_400_000L,
        adjustedSpeedKmh < 5f,
    ) {
        if (adjustedSpeedKmh >= 5f) return@remember null
        val candidates = listOf(
            "Pajak" to uiState.preferences.taxDueDateMillis,
            "Asuransi" to uiState.preferences.insuranceDueDateMillis,
        )
        candidates.firstNotNullOfOrNull { (label, dueMs) ->
            if (dueMs <= 0L) null
            else {
                val days = ((dueMs - nowMillis) / 86_400_000L).toInt()
                if (days in 0..14) "$label H-$days" else null
            }
        }
    }

    val restReminderActive = uiState.preferences.restReminderEnabled &&
        uiState.telemetry.sessionContinuousDrivingSeconds >= 7_200L

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StatusHeaderBar(
            nowMillis = nowMillis,
            telemetry = uiState.telemetry,
            weather = uiState.weather,
            dashboardMode = uiState.preferences.dashboardMode,
            isNightDimmed = uiState.isNightDimmed,
            dueAlertLabel = dueAlertLabel,
            restReminderActive = restReminderActive,
            parkingDurationLabel = if (hasParkingSpot && parkingSavedAtMillis > 0L) {
                formatParkingDuration(parkingSavedAtMillis, nowMillis)
            } else null,
            protectedPackages = setOfNotNull(uiState.media.packageName, uiState.navigation.packageName),
            onToggleMode = {
                val next = when (uiState.preferences.dashboardMode) {
                    DashboardMode.ENTHUSIAST -> DashboardMode.MINIMALIST
                    DashboardMode.MINIMALIST -> DashboardMode.SWISS_BENTO
                    DashboardMode.SWISS_BENTO -> DashboardMode.ENTHUSIAST
                }
                onToggleDashboardMode(next)
            },
            onRequestLocationPermission = onRequestLocationPermission,
            onOpenLocationSettings = onOpenLocationSettings,
            onOpenWeatherDetail = {
                onRefreshWeather()
                showWeatherDetail = true
            },
            onOpenDimDialog = { showDimBrightnessDialog = true },
            onOpenParkingDialog = { showParkingDialog = true },
            hasParkingSpot = hasParkingSpot,
        )

        if (showBanner && banner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.medium), accentTint = colors.accent)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = banner.title,
                        color = colors.primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (banner.text.isNotBlank()) {
                        Text(
                            text = banner.text,
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(HeadunitRadii.small))
                        .background(colors.accentSoft)
                        .clickable(role = Role.Button, onClick = onDismissDriverBanner)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Tutup", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedContent(
            targetState = uiState.preferences.dashboardMode,
            label = "DashboardModeTransition",
            modifier = Modifier.weight(1f),
        ) { mode ->
            when (mode) {
                DashboardMode.ENTHUSIAST -> {
                    EnthusiastDashboardContent(
                        uiState = uiState,
                        isMuted = mutedUi,
                        onResetTrip = onResetTrip,
                        onResetTripB = onResetTripB,
                        onOpenTripLog = { showTripLogDialog = true },
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrevious = onMediaPrevious,
                        onToggleMute = { mutedUi = onToggleMuteMusic() },
                        onOpenActiveMediaApp = onOpenActiveMediaApp,
                        onOpenNotificationAccess = onOpenNotificationAccess,
                        onLaunchTopwaySlot = onLaunchTopwaySlot,
                        onLaunchPackage = onLaunchPackage,
                        onLaunchSplitScreen = onLaunchSplitScreen,
                    )
                }
                DashboardMode.MINIMALIST -> {
                    MinimalistDashboardContent(
                        uiState = uiState,
                        isMuted = mutedUi,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrevious = onMediaPrevious,
                        onToggleMute = { mutedUi = onToggleMuteMusic() },
                        onSkipToQueueItem = onSkipToQueueItem,
                        onOpenActiveMediaApp = onOpenActiveMediaApp,
                        onLaunchTopwaySlot = onLaunchTopwaySlot,
                        onOpenNotificationAccess = onOpenNotificationAccess,
                        onOpenTripLog = { showTripLogDialog = true },
                        onLaunchNav = {
                            val navPkg = uiState.navigation.packageName
                            if (navPkg.isNullOrBlank() || !onLaunchPackage(navPkg)) {
                                onLaunchTopwaySlot(TopwaySlot.NAVIGATION)
                            }
                        },
                    )
                }
                DashboardMode.SWISS_BENTO -> {
                    SwissBentoDashboardContent(
                        uiState = uiState,
                        isMuted = mutedUi,
                        nowMillis = nowMillis,
                        onResetTrip = onResetTrip,
                        onResetTripB = onResetTripB,
                        onOpenTripLog = { showTripLogDialog = true },
                        onOpenWeatherDetail = {
                            onRefreshWeather()
                            showWeatherDetail = true
                        },
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrevious = onMediaPrevious,
                        onToggleMute = { mutedUi = onToggleMuteMusic() },
                        onSkipToQueueItem = onSkipToQueueItem,
                        onOpenActiveMediaApp = onOpenActiveMediaApp,
                        onOpenNotificationAccess = onOpenNotificationAccess,
                        onLaunchTopwaySlot = onLaunchTopwaySlot,
                        onLaunchPackage = onLaunchPackage,
                        onLaunchSplitScreen = onLaunchSplitScreen,
                    )
                }
            }
        }
    }

    if (showWeatherDetail) {
        WeatherDetailDialog(
            weather = uiState.weather,
            onRefresh = onRefreshWeather,
            onDismiss = { showWeatherDetail = false },
        )
    }

    if (showDimBrightnessDialog) {
        QuickDimBrightnessDialog(
            isNightDimmed = uiState.isNightDimmed,
            onToggleNightDim = onToggleNightDim,
            onEnterClockScreensaver = { showClockScreensaver = true },
            onDismiss = { showDimBrightnessDialog = false },
        )
    }

    if (showParkingDialog) {
        ParkingLocationDialog(
            telemetry = uiState.telemetry,
            onSavedStateChanged = {
                hasParkingSpot = it
                parkingSavedAtMillis = getSavedParkingTimestamp(context)
            },
            onDismiss = { showParkingDialog = false },
        )
    }

    if (showTripLogDialog) {
        TripLogDialog(
            entries = uiState.telemetry.tripLog,
            useMiles = uiState.preferences.speedUnit == SpeedUnit.MPH,
            avgSpeedKmh = uiState.telemetry.tripAvgSpeedKmh,
            onClearLog = onClearTripLog,
            onDismiss = { showTripLogDialog = false },
        )
    }

    if (showClockScreensaver) {
        Dialog(
            onDismissRequest = { showClockScreensaver = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            NightClockScreensaverOverlay(
                nowMillis = nowMillis,
                weather = uiState.weather,
                onDismiss = { showClockScreensaver = false },
            )
        }
    }
}

@Composable
private fun StatusHeaderBar(
    nowMillis: Long,
    telemetry: TelemetryState,
    weather: WeatherState,
    dashboardMode: DashboardMode,
    isNightDimmed: Boolean,
    dueAlertLabel: String? = null,
    restReminderActive: Boolean = false,
    parkingDurationLabel: String? = null,
    protectedPackages: Set<String> = emptySet(),
    onToggleMode: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenWeatherDetail: () -> Unit,
    onOpenDimDialog: () -> Unit,
    onOpenParkingDialog: () -> Unit,
    hasParkingSpot: Boolean,
) {
    val colors = LocalHeadunitColors.current
    val context = LocalContext.current
    val dateText = remember(nowMillis / 60000L) {
        SimpleDateFormat("EEE, dd MMM", Locale.forLanguageTag("id-ID")).format(Date(nowMillis))
    }
    val hasFinePerm = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val hasCoarsePerm = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val hasAnyLocPerm = hasFinePerm || hasCoarsePerm

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .liquidGlass(shape = RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accentSoft)
                    .border(0.75.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_suzuki_emblem),
                    contentDescription = "Suzuki",
                    tint = colors.primaryText,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "ERTIGA",
                    color = colors.primaryText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Text(
                text = dateText,
                color = colors.primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (dueAlertLabel != null) {
                Text(
                    text = dueAlertLabel,
                    color = colors.warning,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.warning.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            if (restReminderActive) {
                Text(
                    text = "Istirahat",
                    color = colors.warning,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.warning.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ConnectivityStatusPill(
                modifier = if (isNightDimmed) Modifier.alpha(0.32f) else Modifier,
            )

            WeatherSummaryPill(
                weather = weather,
                onClick = onOpenWeatherDetail,
                modifier = if (isNightDimmed) Modifier.alpha(0.32f) else Modifier,
            )

            RamUsagePill(
                protectedPackages = protectedPackages,
                modifier = if (isNightDimmed) Modifier.alpha(0.32f) else Modifier,
            )

            ParkingQuickButton(
                onClick = onOpenParkingDialog,
                hasSavedSpot = hasParkingSpot,
                durationLabel = parkingDurationLabel,
                modifier = if (isNightDimmed) Modifier.alpha(0.32f) else Modifier,
            )

            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .liquidGlass(
                        shape = RoundedCornerShape(HeadunitRadii.small),
                        elevated = !isNightDimmed,
                        accentTint = if (isNightDimmed) colors.accent else null,
                    )
                    .clickable(role = Role.Button, onClick = onOpenDimDialog)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BrightnessLow,
                    contentDescription = "Night Dim",
                    tint = if (isNightDimmed) colors.accent else colors.primaryText,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (isNightDimmed) "Dim ON" else "Dim",
                    color = if (isNightDimmed) colors.accent else colors.primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            val (gpsIcon, gpsText, gpsColor) = when {
                !hasAnyLocPerm || telemetry.gpsStatus == GpsStatus.PERMISSION_DENIED ->
                    Triple(Icons.Rounded.GpsOff, "Izinkan GPS", colors.warning)
                !hasFinePerm ->
                    Triple(Icons.Rounded.GpsOff, "GPS Kasar", colors.warning)
                telemetry.gpsStatus == GpsStatus.DISABLED ->
                    Triple(Icons.Rounded.GpsOff, "GPS Off", colors.danger)
                telemetry.gpsStatus == GpsStatus.LOCKED ->
                    Triple(Icons.Rounded.GpsFixed, "GPS", colors.success)
                else ->
                    Triple(Icons.Rounded.GpsFixed, "GPS…", colors.secondaryText)
            }

            val gpsClickable = !hasFinePerm ||
                telemetry.gpsStatus == GpsStatus.PERMISSION_DENIED ||
                telemetry.gpsStatus == GpsStatus.DISABLED
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(HeadunitRadii.small))
                    .background(gpsColor.copy(alpha = 0.12f))
                    .clickable(enabled = gpsClickable, role = Role.Button) {
                        if (!hasFinePerm || telemetry.gpsStatus == GpsStatus.PERMISSION_DENIED) {
                            onRequestLocationPermission()
                        } else {
                            onOpenLocationSettings()
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(gpsIcon, contentDescription = gpsText, tint = gpsColor, modifier = Modifier.size(15.dp))
                Text(text = gpsText, color = gpsColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(HeadunitRadii.small))
                    .background(colors.accentSoft)
                    .border(0.75.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(HeadunitRadii.small))
                    .clickable(role = Role.Button, onClick = onToggleMode)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ViewQuilt, contentDescription = "Mode", tint = colors.accent, modifier = Modifier.size(16.dp))
                Text(
                    text = when (dashboardMode) {
                        DashboardMode.ENTHUSIAST -> "Enthusiast"
                        DashboardMode.MINIMALIST -> "Minimalist"
                        DashboardMode.SWISS_BENTO -> "Bento"
                    },
                    color = colors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun RamUsagePill(
    protectedPackages: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalHeadunitColors.current
    var usedPercent by remember { mutableStateOf(0) }
    var usedGb by remember { mutableStateOf(0f) }
    var totalGb by remember { mutableStateOf(0f) }
    var showRamDialog by remember { mutableStateOf(false) }

    val readMemory: () -> Unit = remember(context) {
        {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val memInfo = ActivityManager.MemoryInfo()
                am.getMemoryInfo(memInfo)
                val total = memInfo.totalMem.coerceAtLeast(1L)
                val used = (total - memInfo.availMem).coerceAtLeast(0L)
                val bytesPerGb = 1024f * 1024f * 1024f
                totalGb = total / bytesPerGb
                usedGb = used / bytesPerGb
                usedPercent = ((used * 100L) / total).toInt().coerceIn(0, 100)
            }
        }
    }

    LaunchedEffect(lifecycleOwner, readMemory) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                readMemory()
                delay(3_000L)
            }
        }
    }

    val tint = when {
        usedPercent >= 85 -> colors.danger
        usedPercent >= 70 -> colors.warning
        else -> colors.secondaryText
    }
    val label = if (totalGb > 0f) "RAM $usedPercent%" else "RAM --%"

    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(HeadunitRadii.small))
            .background(colors.cardSurface.copy(alpha = if (colors.isDark) 0.45f else 0.55f))
            .clickable(role = Role.Button) {
                readMemory()
                showRamDialog = true
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Memory,
            contentDescription = "RAM",
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }

    if (showRamDialog) {
        RamDetailDialog(
            usedPercent = usedPercent,
            usedGb = usedGb,
            totalGb = totalGb,
            protectedPackages = protectedPackages,
            onRefreshRam = readMemory,
            onDismiss = { showRamDialog = false },
        )
    }
}

@Composable
private fun WeatherSummaryPill(
    weather: WeatherState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val icon = when (weather.condition) {
        WeatherCondition.CLEAR -> if (weather.isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
        WeatherCondition.PARTLY_CLOUDY, WeatherCondition.CLOUDY, WeatherCondition.FOG -> Icons.Rounded.Cloud
        WeatherCondition.DRIZZLE -> Icons.Rounded.Grain
        WeatherCondition.RAIN -> Icons.Rounded.WaterDrop
        WeatherCondition.STORM -> Icons.Rounded.Thunderstorm
        WeatherCondition.UNKNOWN -> Icons.Rounded.Thermostat
    }
    val iconTint = when (weather.condition) {
        WeatherCondition.CLEAR -> if (weather.isDay) colors.warning else colors.accent
        WeatherCondition.RAIN, WeatherCondition.DRIZZLE -> colors.accent
        WeatherCondition.STORM -> colors.danger
        else -> colors.secondaryText
    }
    val label = if (weather.isAvailable && weather.temperatureCelsius != null) {
        "${weather.temperatureCelsius}°C · ${weather.conditionLabel}"
    } else {
        "--° · Cuaca"
    }

    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(HeadunitRadii.small))
            .background(
                if (weather.hasRainAlert) colors.warning.copy(alpha = 0.16f)
                else colors.cardSurface.copy(alpha = if (colors.isDark) 0.45f else 0.55f),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = weather.conditionLabel,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            color = colors.primaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (weather.hasRainAlert) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(colors.danger),
            )
        }
    }
}

@Composable
private fun WeatherDetailDialog(
    weather: WeatherState,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurfaceElevated,
        titleContentColor = colors.primaryText,
        textContentColor = colors.secondaryText,
        title = {
            Text(
                text = if (weather.isAvailable && weather.temperatureCelsius != null) {
                    "Cuaca Saat Ini • ${weather.temperatureCelsius}°C (${weather.conditionLabel})"
                } else {
                    "Cuaca Saat Ini"
                },
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            if (!weather.isAvailable) {
                Text(
                    text = "Data cuaca belum tersedia. Pastikan GPS aktif dan head unit terhubung ke internet (hotspot/Wi-Fi).",
                    fontSize = 14.sp,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    weather.feelsLikeCelsius?.let {
                        Text(text = "Terasa seperti: $it°C", fontSize = 14.sp, color = colors.primaryText)
                    }
                    weather.humidityPercent?.let {
                        Text(text = "Kelembapan udara: $it%", fontSize = 14.sp, color = colors.primaryText)
                    }
                    weather.windSpeedKmh?.let {
                        Text(text = "Kecepatan angin: $it km/h", fontSize = 14.sp, color = colors.primaryText)
                    }
                    weather.rainChancePercent?.let {
                        Text(text = "Peluang hujan 3 jam: $it%", fontSize = 14.sp, color = colors.primaryText)
                    }
                    weather.rainChance6hPercent?.let {
                        Text(text = "Peluang hujan 6 jam: $it%", fontSize = 14.sp, color = colors.primaryText)
                    }
                    weather.rainChance12hPercent?.let {
                        Text(text = "Peluang hujan 12 jam: $it%", fontSize = 14.sp, color = colors.primaryText)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRefresh) {
                Text(text = "Refresh", color = colors.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Tutup", color = colors.secondaryText)
            }
        },
    )
}

@Composable
private fun EnthusiastDashboardContent(
    uiState: HeadunitUiState,
    isMuted: Boolean = false,
    onResetTrip: () -> Unit,
    onResetTripB: () -> Unit,
    onOpenTripLog: () -> Unit = {},
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onToggleMute: () -> Unit = {},
    onOpenActiveMediaApp: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onLaunchTopwaySlot: (TopwaySlot) -> Unit,
    onLaunchPackage: (String) -> Boolean = { false },
    onLaunchSplitScreen: (String, String) -> Unit = { _, _ -> },
) {
    val secondaryAlpha = if (uiState.isNightDimmed) 0.30f else 1f
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Left Hero Panel (52%): Switches automatically between Speedometer and Active Google Maps Nav
        AnimatedContent(
            targetState = uiState.navigation.isNavigating,
            label = "EnthusiastNavSwitch",
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight(),
        ) { isNavigating ->
            if (isNavigating) {
                ActiveNavigationPanel(
                    navigation = uiState.navigation,
                    telemetry = uiState.telemetry,
                    speedUnit = uiState.preferences.speedUnit,
                    speedOffsetKmh = uiState.preferences.speedOffsetKmh,
                    isNightDimmed = uiState.isNightDimmed,
                    onOpenMaps = {
                        val navPkg = uiState.navigation.packageName
                        if (navPkg.isNullOrBlank() || !onLaunchPackage(navPkg)) {
                            onLaunchTopwaySlot(TopwaySlot.NAVIGATION)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                SpeedometerCockpitCard(
                    telemetry = uiState.telemetry,
                    speedUnit = uiState.preferences.speedUnit,
                    speedWarningKmh = uiState.preferences.speedWarningKmh,
                    speedOffsetKmh = uiState.preferences.speedOffsetKmh,
                    serviceIntervalKm = uiState.preferences.serviceIntervalKm,
                    isNightDimmed = uiState.isNightDimmed,
                    onResetTrip = onResetTrip,
                    onResetTripB = onResetTripB,
                    onOpenTripLog = onOpenTripLog,
                    onLaunchNav = { onLaunchTopwaySlot(TopwaySlot.NAVIGATION) },
                    onLaunchCamera = { onLaunchTopwaySlot(TopwaySlot.CAMERA_360) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Right Stack (48%): Media Controller + Topway Hardware Hub
        Column(
            modifier = Modifier
                .weight(0.48f)
                .fillMaxHeight()
                .alpha(secondaryAlpha),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            UniversalMediaCard(
                media = uiState.media,
                isMuted = isMuted,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                onPrevious = onMediaPrevious,
                onToggleMute = onToggleMute,
                onOpenApp = onOpenActiveMediaApp,
                onLaunchTopwaySlot = onLaunchTopwaySlot,
                onEnableNotificationAccess = onOpenNotificationAccess,
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxWidth(),
            )

            TopwayQuickHubCard(
                slots = uiState.topwaySlots,
                pinnedDockSlots = uiState.preferences.dockTopwaySlots,
                onLaunchSlot = onLaunchTopwaySlot,
                onSplitMapsSpotify = { onLaunchSplitScreen("com.google.android.apps.maps", "com.spotify.music") },
                onToggleMute = onToggleMute,
                onOpenTripLog = onOpenTripLog,
                isMuted = isMuted,
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MinimalistDashboardContent(
    uiState: HeadunitUiState,
    isMuted: Boolean = false,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onToggleMute: () -> Unit = {},
    onSkipToQueueItem: (Long) -> Unit,
    onOpenActiveMediaApp: () -> Unit,
    onLaunchTopwaySlot: (TopwaySlot) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenTripLog: () -> Unit = {},
    onLaunchNav: () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    val useMiles = uiState.preferences.speedUnit == SpeedUnit.MPH
    val adjustedSpeedKmh = GpsTelemetryRepository.applySpeedOffset(
        uiState.telemetry.speedKmh,
        uiState.preferences.speedOffsetKmh,
    )
    val speed = GpsTelemetryRepository.convertSpeed(adjustedSpeedKmh, useMiles)
    val speedWarning = uiState.preferences.speedWarningKmh
    val speedColor = when {
        speedWarning > 0 && adjustedSpeedKmh >= speedWarning + 15f -> colors.danger
        speedWarning > 0 && adjustedSpeedKmh >= speedWarning -> colors.warning
        else -> colors.primaryText
    }
    val secondaryAlpha = if (uiState.isNightDimmed) 0.30f else 1f

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AnimatedContent(
            targetState = uiState.navigation.isNavigating,
            label = "MinimalistNavSwitch",
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight(),
        ) { isNavigating ->
            if (isNavigating) {
                ActiveNavigationPanel(
                    navigation = uiState.navigation,
                    telemetry = uiState.telemetry,
                    speedUnit = uiState.preferences.speedUnit,
                    speedOffsetKmh = uiState.preferences.speedOffsetKmh,
                    isNightDimmed = uiState.isNightDimmed,
                    onOpenMaps = onLaunchNav,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.large)),
                ) {
                    Box(
                        modifier = Modifier
                            .width(340.dp)
                            .height(210.dp)
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 14.dp)
                            .alpha(if (uiState.isNightDimmed) 0.20f else 1f),
                    ) {
                        val shadowColor = if (colors.isDark) Color.Black.copy(alpha = 0.55f) else Color(0xFF1E293B).copy(alpha = 0.34f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .align(Alignment.BottomCenter),
                        ) {
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(shadowColor, Color.Transparent),
                                    center = Offset(size.width * 0.5f, size.height * 0.55f),
                                    radius = size.width * 0.50f,
                                ),
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.ertiga_2024_white),
                            contentDescription = "Suzuki Ertiga 2024 Putih",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (colors.isDark) 0.95f else 0.98f),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(HeadunitRadii.small))
                                .background(colors.background.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = "Kompas",
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "${uiState.telemetry.compassCardinal}  ${uiState.telemetry.bearingDegrees.toInt()}°",
                                color = colors.primaryText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Column {
                            Text(
                                text = speed.toString(),
                                color = speedColor,
                                fontSize = 116.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 116.sp,
                            )
                            Text(
                                text = uiState.preferences.speedUnit.label,
                                color = colors.accent,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "Trip ${GpsTelemetryRepository.formatTripDistance(uiState.telemetry.tripDistanceMeters, useMiles)}  •  Avg ${GpsTelemetryRepository.convertSpeed(uiState.telemetry.tripAvgSpeedKmh, useMiles)}  •  ${GpsTelemetryRepository.formatDuration(uiState.telemetry.tripDurationSeconds)}",
                            color = colors.secondaryText,
                            fontSize = 15.sp,
                            modifier = Modifier.clickable(role = Role.Button, onClick = onOpenTripLog),
                        )
                    }
                }
            }
        }

        UniversalMediaCard(
            media = uiState.media,
            isMuted = isMuted,
            onPlayPause = onMediaPlayPause,
            onNext = onMediaNext,
            onPrevious = onMediaPrevious,
            onToggleMute = onToggleMute,
            onSkipToQueueItem = onSkipToQueueItem,
            onOpenApp = onOpenActiveMediaApp,
            onLaunchTopwaySlot = onLaunchTopwaySlot,
            onEnableNotificationAccess = onOpenNotificationAccess,
            showQueue = true,
            modifier = Modifier
                .weight(0.48f)
                .fillMaxHeight()
                .alpha(secondaryAlpha),
        )
    }
}

@Composable
private fun ActiveNavigationPanel(
    navigation: NavigationUiState,
    telemetry: TelemetryState,
    speedUnit: SpeedUnit,
    speedOffsetKmh: Int = 0,
    isNightDimmed: Boolean = false,
    onOpenMaps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val useMiles = speedUnit == SpeedUnit.MPH
    val speed = GpsTelemetryRepository.convertSpeed(
        GpsTelemetryRepository.applySpeedOffset(telemetry.speedKmh, speedOffsetKmh),
        useMiles,
    )

    Box(
        modifier = modifier
            .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.large), accentTint = colors.accent)
            .clickable(role = Role.Button, onClick = onOpenMaps),
    ) {
        LiveMiniMapBackdrop(
            latitude = telemetry.latitude,
            longitude = telemetry.longitude,
            bearingDegrees = telemetry.bearingDegrees,
            isDark = colors.isDark,
            speedKmh = GpsTelemetryRepository.applySpeedOffset(telemetry.speedKmh, speedOffsetKmh),
            isNightDimmed = isNightDimmed,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HeadunitRadii.medium))
                .background(colors.cardSurface.copy(alpha = 0.90f))
                .border(0.75.dp, colors.cardBorder.copy(alpha = 0.65f), RoundedCornerShape(HeadunitRadii.medium))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(HeadunitRadii.small))
                    .background(colors.success.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Navigation, contentDescription = null, tint = colors.success, modifier = Modifier.size(16.dp))
                Text(
                    text = if (navigation.packageName == "com.waze") "Waze Aktif" else "Google Maps Aktif",
                    color = colors.success,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(HeadunitRadii.small))
                    .background(colors.accent)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Buka Peta Penuh",
                    color = colors.onAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(HeadunitRadii.medium))
                    .background(colors.accentSoft)
                    .border(0.75.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(HeadunitRadii.medium)),
                contentAlignment = Alignment.Center,
            ) {
                val maneuverIcon = navigation.maneuverIcon
                if (maneuverIcon != null && !maneuverIcon.isRecycled) {
                    val maneuverBitmap = remember(maneuverIcon) {
                        runCatching { maneuverIcon.asImageBitmap() }.getOrNull()
                    }
                    if (maneuverBitmap != null) {
                        Image(
                            bitmap = maneuverBitmap,
                            contentDescription = "Arah Belokan",
                            modifier = Modifier.size(48.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = "Arah Belokan",
                            tint = colors.accent,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = "Arah Belokan",
                        tint = colors.accent,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = navigation.instruction,
                    color = colors.primaryText,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (navigation.etaOrDistance.isNotBlank()) {
                    Text(
                        text = navigation.etaOrDistance,
                        color = colors.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (navigation.subInfo.isNotBlank()) {
                    Text(
                        text = navigation.subInfo,
                        color = colors.secondaryText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(HeadunitRadii.medium))
                .background(colors.cardSurface.copy(alpha = 0.88f))
                .border(0.75.dp, colors.cardBorder.copy(alpha = 0.55f), RoundedCornerShape(HeadunitRadii.medium))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = speed.toString(),
                    color = colors.primaryText,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = speedUnit.label,
                    color = colors.secondaryText,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                text = "${telemetry.compassCardinal} ${telemetry.bearingDegrees.toInt()}°  •  Trip ${GpsTelemetryRepository.formatTripDistance(telemetry.tripDistanceMeters, useMiles)}",
                color = colors.secondaryText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        }
    }
}

@Composable
private fun SpeedometerCockpitCard(
    telemetry: TelemetryState,
    speedUnit: SpeedUnit,
    speedWarningKmh: Int,
    speedOffsetKmh: Int = 0,
    serviceIntervalKm: Int,
    isNightDimmed: Boolean,
    onResetTrip: () -> Unit,
    onResetTripB: () -> Unit,
    onOpenTripLog: () -> Unit = {},
    onLaunchNav: () -> Unit,
    onLaunchCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val useMiles = speedUnit == SpeedUnit.MPH
    val adjustedSpeedKmh = GpsTelemetryRepository.applySpeedOffset(
        telemetry.speedKmh,
        speedOffsetKmh,
    )
    val speed = GpsTelemetryRepository.convertSpeed(adjustedSpeedKmh, useMiles)
    val maxGaugeSpeed = if (useMiles) 140f else 220f
    val targetFraction = (speed / maxGaugeSpeed).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 350),
        label = "SpeedSweep",
    )
    var showTripB by remember { mutableStateOf(false) }

    val activeSpeedColor = when {
        speedWarningKmh > 0 && adjustedSpeedKmh >= speedWarningKmh + 15f -> colors.danger
        speedWarningKmh > 0 && adjustedSpeedKmh >= speedWarningKmh -> colors.warning
        else -> colors.primaryText
    }
    val activeArcColor = when {
        speedWarningKmh > 0 && adjustedSpeedKmh >= speedWarningKmh + 15f -> colors.danger
        speedWarningKmh > 0 && adjustedSpeedKmh >= speedWarningKmh -> colors.warning
        else -> colors.accent
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(colors.cardSurfaceElevated, colors.cardSurface),
                ),
            )
            .border(0.75.dp, colors.cardBorder.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Row: Compass + Quick Camera + Quick Nav
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.background.copy(alpha = 0.55f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = "Kompas", tint = colors.accent, modifier = Modifier.size(18.dp))
                Text(
                    text = "${telemetry.compassCardinal}  ${telemetry.bearingDegrees.toInt()}°",
                    color = colors.primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(HeadunitRadii.small))
                        .background(colors.background.copy(alpha = 0.55f))
                        .border(0.75.dp, colors.cardBorder.copy(alpha = 0.5f), RoundedCornerShape(HeadunitRadii.small))
                        .clickable(role = Role.Button, onClick = onLaunchCamera)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Kamera", tint = colors.primaryText, modifier = Modifier.size(16.dp))
                    Text(text = "Kamera", color = colors.primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(HeadunitRadii.small))
                        .background(colors.accentSoft)
                        .border(0.75.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(HeadunitRadii.small))
                        .clickable(role = Role.Button, onClick = onLaunchNav)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = "Navigasi", tint = colors.accent, modifier = Modifier.size(18.dp))
                    Text(text = "Navigasi", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Center Arc Gauge with cleanly separated Suzuki Ertiga 2024 silhouette below
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val isCompactVertical = maxHeight < 370.dp
            val arcDiameter = if (isCompactVertical) 172.dp else 216.dp
            val speedFontSize = if (isCompactVertical) 56.sp else 72.sp
            val ertigaWidth = if (isCompactVertical) 216.dp else 268.dp
            val ertigaHeight = if (isCompactVertical) 116.dp else 148.dp

            Box(
                modifier = Modifier
                    .width(ertigaWidth)
                    .height(ertigaHeight)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .alpha(if (isNightDimmed) 0.14f else 1f),
            ) {
                val shadowColor = if (colors.isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFF1E293B).copy(alpha = 0.30f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .align(Alignment.BottomCenter),
                ) {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(shadowColor, Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.55f),
                            radius = size.width * 0.48f,
                        ),
                    )
                }
                Image(
                    painter = painterResource(id = R.drawable.ertiga_2024_white),
                    contentDescription = "Suzuki Ertiga 2024 Putih",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (colors.isDark) 0.36f else 0.94f),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val trackColor = colors.cardBorder
                Canvas(modifier = Modifier.size(arcDiameter)) {
                    val strokeWidth = if (isCompactVertical) 13.dp.toPx() else 16.dp.toPx()
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                    drawArc(
                        color = trackColor,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                activeArcColor.copy(alpha = 0.45f),
                                activeArcColor.copy(alpha = 0.8f),
                                activeArcColor,
                            ),
                        ),
                        startAngle = 135f,
                        sweepAngle = 270f * animatedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = speed.toString(),
                        color = activeSpeedColor,
                        fontSize = speedFontSize,
                        fontWeight = FontWeight.Bold,
                        lineHeight = speedFontSize,
                    )
                    Text(
                        text = speedUnit.label,
                        color = colors.secondaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                }
            }
        }

        // Bottom Telemetry Row (Tap Trip A/B to toggle; badge when service is due)
        val tripDistance = if (showTripB) telemetry.tripBDistanceMeters else telemetry.tripDistanceMeters
        val tripDuration = if (showTripB) telemetry.tripBDurationSeconds else telemetry.tripDurationSeconds
        val tripMax = if (showTripB) telemetry.tripBMaxSpeedKmh else telemetry.maxSpeedKmh
        val adjustedTripMax = GpsTelemetryRepository.applySpeedOffset(tripMax, speedOffsetKmh)
        val tripBKm = telemetry.tripBDistanceMeters / 1000f
        val serviceDueSoon = serviceIntervalKm > 0 && (serviceIntervalKm - tripBKm) <= 500f

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.background.copy(alpha = 0.55f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { showTripB = !showTripB }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TelemetryStatItem(
                    label = if (showTripB) "Trip B ⇄" else "Trip A ⇄",
                    value = GpsTelemetryRepository.formatTripDistance(tripDistance, useMiles),
                )
                if (serviceDueSoon) {
                    Text(
                        text = "Servis",
                        color = colors.warning,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.warning.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            TelemetryStatItem(
                label = "Durasi",
                value = GpsTelemetryRepository.formatDuration(tripDuration),
            )
            Box(modifier = Modifier.clickable(role = Role.Button, onClick = onOpenTripLog)) {
                TelemetryStatItem(
                    label = "Avg / Maks",
                    value = "${GpsTelemetryRepository.convertSpeed(telemetry.tripAvgSpeedKmh, useMiles)} / ${GpsTelemetryRepository.convertSpeed(adjustedTripMax, useMiles)}",
                )
            }
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.cardSurfaceElevated)
                    .border(0.75.dp, colors.cardBorder.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = { if (showTripB) onResetTripB() else onResetTrip() }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = if (showTripB) "Reset Trip B" else "Reset Trip A",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TelemetryStatItem(label: String, value: String) {
    val colors = LocalHeadunitColors.current
    Column {
        Text(text = label, color = colors.secondaryText, fontSize = 11.sp)
        Text(text = value, color = colors.primaryText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun UniversalMediaCard(
    media: MediaUiState,
    isMuted: Boolean = false,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleMute: () -> Unit = {},
    onOpenApp: () -> Unit,
    onLaunchTopwaySlot: (TopwaySlot) -> Unit = {},
    onEnableNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier,
    showQueue: Boolean = false,
    onSkipToQueueItem: (Long) -> Unit = {},
) {
    val colors = LocalHeadunitColors.current
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .liquidGlass(shape = shape)
            .clickable(enabled = media.hasNotificationAccess && media.isActive, onClick = onOpenApp),
    ) {
        val bgArtworkBitmap = remember(media.artwork) {
            media.artwork?.takeUnless { it.isRecycled }?.let { bmp ->
                runCatching { bmp.asImageBitmap() }.getOrNull()
            }
        }
        if (bgArtworkBitmap != null) {
            Image(
                bitmap = bgArtworkBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.22f),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.cardSurface.copy(alpha = 0.72f),
                                colors.cardSurface.copy(alpha = 0.90f),
                            ),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (!media.hasNotificationAccess) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = colors.warning)
                        Text(
                            text = "Aktifkan Akses Notifikasi Media",
                            color = colors.primaryText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = "Diperlukan sekali agar launcher dapat menampilkan judul lagu, album art, dan kontrol Spotify / YouTube Music.",
                        color = colors.secondaryText,
                        fontSize = 13.sp,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent)
                            .clickable(onClick = onEnableNotificationAccess)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Buka Pengaturan Akses Notifikasi",
                            color = colors.onAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.cardSurfaceElevated)
                            .border(0.75.dp, colors.cardBorder.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val artworkBitmap = remember(media.artwork) {
                            media.artwork?.takeUnless { it.isRecycled }?.let { bmp ->
                                runCatching { bmp.asImageBitmap() }.getOrNull()
                            }
                        }
                        if (artworkBitmap != null) {
                            Image(
                                bitmap = artworkBitmap,
                                contentDescription = media.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title,
                            color = colors.primaryText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = media.artist,
                            color = colors.secondaryText,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (media.album.isNotBlank() || !media.packageName.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (media.album.isNotBlank()) {
                                    Text(
                                        text = media.album,
                                        color = colors.secondaryText.copy(alpha = 0.8f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                                media.packageName?.let { pkg ->
                                    val badge = when {
                                        pkg.contains("spotify") -> "Spotify"
                                        pkg.contains("youtube") -> "YT Music"
                                        pkg.contains("apple") -> "Apple Music"
                                        else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
                                    }
                                    Text(
                                        text = badge,
                                        color = colors.accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.accentSoft)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (!media.isActive) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accentSoft)
                                .clickable(role = Role.Button) { onLaunchTopwaySlot(TopwaySlot.RADIO) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Radio, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                            Text("Putar Radio FM", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.background.copy(alpha = 0.5f))
                                .border(0.75.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) { onLaunchTopwaySlot(TopwaySlot.ZLINK_CARPLAY) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.CastConnected, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(16.dp))
                            Text("Buka ZLink", color = colors.primaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (showQueue) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.background.copy(alpha = 0.42f))
                            .border(0.75.dp, colors.cardBorder.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "DAFTAR PUTAR",
                                color = colors.secondaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            )
                            if (media.isActive) {
                                Text(
                                    text = "Ketuk untuk buka",
                                    color = colors.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        if (media.queue.isEmpty()) {
                            if (media.isActive) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = "Antrean putar belum dikirim oleh aplikasi pemutar. Ketuk kartu ini untuk membuka aplikasi.",
                                        color = colors.secondaryText,
                                        fontSize = 12.sp,
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.Start,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(HeadunitRadii.small))
                                            .background(colors.accentSoft)
                                            .border(0.75.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(HeadunitRadii.small))
                                            .clickable(role = Role.Button, onClick = onOpenApp)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Buka Spotify / Pemutar",
                                            color = colors.accent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Putar lagu untuk melihat daftar antrean berikutnya di sini.",
                                        color = colors.secondaryText,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(media.queue, key = { it.queueId }) { item ->
                                    val isCurrentItem = media.isActive && item.title.equals(media.title, ignoreCase = true)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCurrentItem) colors.accentSoft else colors.cardSurfaceElevated.copy(alpha = 0.65f))
                                            .border(
                                                width = if (isCurrentItem) 0.75.dp else 0.dp,
                                                color = if (isCurrentItem) colors.accent.copy(alpha = 0.45f) else Color.Transparent,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .clickable(role = Role.Button) { onSkipToQueueItem(item.queueId) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isCurrentItem) Icons.Rounded.Equalizer else Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = if (isCurrentItem) colors.accent else colors.secondaryText,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                color = colors.primaryText,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (item.subtitle.isNotBlank()) {
                                                Text(
                                                    text = item.subtitle,
                                                    color = colors.secondaryText,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val progress = if (media.durationMs > 0L) {
                        (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    if (media.durationMs > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = formatMediaClock(media.positionMs),
                                color = colors.secondaryText,
                                fontSize = 11.sp,
                                style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                            )
                            Text(
                                text = formatMediaClock(media.durationMs),
                                color = colors.secondaryText,
                                fontSize = 11.sp,
                                style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = colors.accent,
                        trackColor = colors.cardBorder,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MediaControlButton(
                            icon = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            isPrimary = false,
                            enabled = true,
                            onClick = onToggleMute,
                        )
                        MediaControlButton(
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            isPrimary = false,
                            enabled = media.isActive,
                            onClick = onPrevious,
                        )
                        MediaControlButton(
                            icon = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (media.isPlaying) "Pause" else "Play",
                            isPrimary = true,
                            enabled = media.isActive,
                            onClick = onPlayPause,
                        )
                        MediaControlButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            isPrimary = false,
                            enabled = media.isActive,
                            onClick = onNext,
                        )
                    }
                }
            }
        }
    }
}

private fun formatMediaClock(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
private fun MediaControlButton(
    icon: ImageVector,
    contentDescription: String,
    isPrimary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalHeadunitColors.current
    val size = if (isPrimary) 66.dp else 50.dp
    val bg = when {
        isPrimary -> colors.accent
        !colors.isDark -> Color(0xFFE2E8F0)
        else -> colors.cardSurfaceElevated
    }
    val tint = if (isPrimary) colors.onAccent else colors.primaryText
    val borderColor = when {
        isPrimary -> colors.accent.copy(alpha = 0.5f)
        !colors.isDark -> Color(0xFFCBD5E1)
        else -> colors.cardBorder.copy(alpha = 0.45f)
    }

    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(CircleShape)
            .background(bg)
            .border(if (!isPrimary && !colors.isDark) 1.dp else 0.75.dp, borderColor, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(if (isPrimary) 34.dp else 24.dp),
        )
    }
}

private data class QuickHubEntry(
    val icon: ImageVector,
    val title: String,
    val isMapped: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun TopwayQuickHubCard(
    slots: Map<TopwaySlot, ResolvedTopwaySlot>,
    pinnedDockSlots: List<TopwaySlot> = emptyList(),
    onLaunchSlot: (TopwaySlot) -> Unit,
    onSplitMapsSpotify: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onOpenTripLog: () -> Unit = {},
    isMuted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val shape = RoundedCornerShape(24.dp)

    val allSlots = listOf(
        Triple(TopwaySlot.RADIO, Icons.Rounded.Radio, "Radio FM"),
        Triple(TopwaySlot.BLUETOOTH, Icons.Rounded.Bluetooth, "Bluetooth"),
        Triple(TopwaySlot.DSP_EQ, Icons.Rounded.Equalizer, "DSP / EQ"),
        Triple(TopwaySlot.ZLINK_CARPLAY, Icons.Rounded.CastConnected, "ZLink"),
        Triple(TopwaySlot.CAMERA_360, Icons.Rounded.CameraAlt, "Kamera 360"),
        Triple(TopwaySlot.NAVIGATION, Icons.Rounded.Navigation, "Navigasi"),
    )
    // Prioritize slots not already pinned on QuickDock, then fill with unique utility actions
    val nonDuplicated = allSlots.filter { it.first !in pinnedDockSlots }.map { (slot, icon, defaultTitle) ->
        val resolvedSlot = slots[slot]
        val title = if (resolvedSlot?.isOverride == true && !resolvedSlot.resolvedAppLabel.isNullOrBlank()) {
            resolvedSlot.resolvedAppLabel
        } else defaultTitle
        QuickHubEntry(icon, title, resolvedSlot?.target != null) { onLaunchSlot(slot) }
    }
    val utilityEntries = listOf(
        QuickHubEntry(Icons.Rounded.Splitscreen, "Split Maps", true, onSplitMapsSpotify),
        QuickHubEntry(if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, if (isMuted) "Unmute" else "Mute Audio", true, onToggleMute),
        QuickHubEntry(Icons.Rounded.History, "Riwayat Trip", true, onOpenTripLog),
    )
    val hubItems = (nonDuplicated + utilityEntries).take(6)

    Column(
        modifier = modifier
            .liquidGlass(shape = shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Quick Hub",
            color = colors.secondaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            hubItems.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { entry ->
                        TopwayTileButton(
                            icon = entry.icon,
                            title = entry.title,
                            isMapped = entry.isMapped,
                            onClick = entry.onClick,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopwayTileButton(
    icon: ImageVector,
    title: String,
    isMapped: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val shape = RoundedCornerShape(HeadunitRadii.medium)
    val tint = if (isMapped) colors.accent else colors.secondaryText

    Column(
        modifier = modifier
            .liquidGlass(shape = shape, elevated = true)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tint,
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            color = colors.primaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
