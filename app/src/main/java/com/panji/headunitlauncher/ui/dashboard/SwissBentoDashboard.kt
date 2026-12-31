package com.panji.headunitlauncher.ui.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.panji.headunitlauncher.R
import com.panji.headunitlauncher.data.media.MediaUiState
import com.panji.headunitlauncher.data.navigation.NavigationUiState
import com.panji.headunitlauncher.data.prefs.BentoPalette
import com.panji.headunitlauncher.data.prefs.SpeedUnit
import com.panji.headunitlauncher.data.telemetry.GpsTelemetryRepository
import com.panji.headunitlauncher.data.telemetry.TelemetryState
import com.panji.headunitlauncher.data.topway.TopwaySlot
import com.panji.headunitlauncher.data.weather.WeatherCondition
import com.panji.headunitlauncher.data.weather.WeatherState
import com.panji.headunitlauncher.ui.HeadunitUiState
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class BentoPaletteTokens(
    val heroBg: Color,
    val heroInk: Color,
    val heroMuted: Color,
    val heroPillBg: Color,
    val heroBarTrack: Color,
    val heroBarFill: Color,
    val heroBorder: Color,
    val driveBg: Color,
    val driveInk: Color,
    val driveMuted: Color,
    val driveBarTrack: Color,
    val driveBarFill: Color,
    val infoBg: Color,
    val infoInk: Color,
    val infoMuted: Color,
    val infoBorder: Color,
    val rainBg: Color,
    val rainInk: Color,
    val rainMuted: Color,
    val carBg: Color,
    val carInk: Color,
    val carMuted: Color,
    val carPillBg: Color,
    val carPillInk: Color,
    val carSecondaryPillBg: Color,
    val carSecondaryPillInk: Color,
    val shortcutBg: Color,
    val shortcutInk: Color,
    val shortcutMuted: Color,
    val shortcutBorder: Color,
    val mediaBg: Color,
    val mediaInk: Color,
    val mediaMuted: Color,
    val mediaBtnBg: Color,
    val mediaBtnInk: Color,
    val mediaDivider: Color,
    val mediaTrack: Color,
    val mediaFill: Color,
    val clockFace: Color,
    val clockInk: Color,
    val clockSecond: Color,
    val clockBorder: Color,
    val danger: Color,
)

fun resolveBentoPaletteTokens(palette: BentoPalette, isDark: Boolean): BentoPaletteTokens {
    val danger = Color(0xFFDC2626)
    return when (palette) {
        BentoPalette.CLASSIC_SWISS -> BentoPaletteTokens(
            heroBg = if (isDark) Color(0xFFFFE026) else Color(0xFFFCD31D),
            heroInk = Color(0xFF111111),
            heroMuted = Color(0xFF111111).copy(alpha = 0.72f),
            heroPillBg = Color(0xFF111111).copy(alpha = 0.10f),
            heroBarTrack = Color(0xFF111111).copy(alpha = 0.18f),
            heroBarFill = Color(0xFF111111),
            heroBorder = Color.Transparent,
            driveBg = if (isDark) Color(0xFF22E568) else Color(0xFF1ED760),
            driveInk = Color(0xFF111111),
            driveMuted = Color(0xFF111111).copy(alpha = 0.70f),
            driveBarTrack = Color(0xFF111111).copy(alpha = 0.18f),
            driveBarFill = Color(0xFF111111),
            infoBg = if (isDark) Color(0xFFF4F0E8) else Color(0xFFFAF8F4),
            infoInk = Color(0xFF111111),
            infoMuted = Color(0xFF111111).copy(alpha = 0.64f),
            infoBorder = if (isDark) Color.Transparent else Color(0xFFC9C2B4),
            rainBg = Color(0xFFCDE6FA),
            rainInk = Color(0xFF0C2A45),
            rainMuted = Color(0xFF0C2A45).copy(alpha = 0.72f),
            carBg = if (isDark) Color(0xFFF4F0E8) else Color(0xFFFAF8F4),
            carInk = Color(0xFF111111),
            carMuted = Color(0xFF111111).copy(alpha = 0.64f),
            carPillBg = if (isDark) Color(0xFF22E568) else Color(0xFF1ED760),
            carPillInk = Color(0xFF111111),
            carSecondaryPillBg = Color(0xFF111111).copy(alpha = 0.10f),
            carSecondaryPillInk = Color(0xFF111111),
            shortcutBg = if (isDark) Color(0xFFFF9824) else Color(0xFFF5901E),
            shortcutInk = Color(0xFF141414),
            shortcutMuted = Color(0xFF141414).copy(alpha = 0.70f),
            shortcutBorder = Color.Transparent,
            mediaBg = if (isDark) Color(0xFF67C1FF) else Color(0xFF5CB8F7),
            mediaInk = Color(0xFF111111),
            mediaMuted = Color(0xFF111111).copy(alpha = 0.70f),
            mediaBtnBg = Color(0xFF111111),
            mediaBtnInk = if (isDark) Color(0xFF67C1FF) else Color(0xFF5CB8F7),
            mediaDivider = Color(0xFF111111).copy(alpha = 0.16f),
            mediaTrack = Color(0xFF111111).copy(alpha = 0.18f),
            mediaFill = Color(0xFF111111),
            clockFace = if (isDark) Color(0xFFF4F0E8) else Color(0xFFFFFFFF),
            clockInk = Color(0xFF111111),
            clockSecond = danger,
            clockBorder = if (isDark) Color(0xFF2A2A2A) else Color(0xFFB8B0A2),
            danger = danger,
        )

        BentoPalette.BRAUN_INDUSTRIAL -> BentoPaletteTokens(
            heroBg = if (isDark) Color(0xFFEDE9E0) else Color(0xFFFAF7F0),
            heroInk = Color(0xFF111111),
            heroMuted = Color(0xFF111111).copy(alpha = 0.62f),
            heroPillBg = Color(0xFF111111).copy(alpha = 0.09f),
            heroBarTrack = Color(0xFF111111).copy(alpha = 0.16f),
            heroBarFill = Color(0xFFF05A22),
            heroBorder = if (isDark) Color.Transparent else Color(0xFFC5BEB2),
            driveBg = Color(0xFF5BB98C),
            driveInk = Color(0xFF0D1B14),
            driveMuted = Color(0xFF0D1B14).copy(alpha = 0.72f),
            driveBarTrack = Color(0xFF0D1B14).copy(alpha = 0.18f),
            driveBarFill = Color(0xFF0D1B14),
            infoBg = if (isDark) Color(0xFF1A1C20) else Color(0xFFEDE9E0),
            infoInk = if (isDark) Color(0xFFF3F0E8) else Color(0xFF151515),
            infoMuted = if (isDark) Color(0xFFA1A5AE) else Color(0xFF55524C),
            infoBorder = if (isDark) Color(0xFF2B2E35) else Color(0xFFC9C2B6),
            rainBg = if (isDark) Color(0xFF1B2B3A) else Color(0xFFD5E6F5),
            rainInk = if (isDark) Color(0xFFE0F0FF) else Color(0xFF102B44),
            rainMuted = if (isDark) Color(0xFF9AC0E0) else Color(0xFF2E5475),
            carBg = if (isDark) Color(0xFF1A1C20) else Color(0xFFEDE9E0),
            carInk = if (isDark) Color(0xFFF3F0E8) else Color(0xFF151515),
            carMuted = if (isDark) Color(0xFFA1A5AE) else Color(0xFF55524C),
            carPillBg = Color(0xFF5BB98C),
            carPillInk = Color(0xFF0D1B14),
            carSecondaryPillBg = if (isDark) Color(0xFF2B2E35) else Color(0xFFD5CFC4),
            carSecondaryPillInk = if (isDark) Color(0xFFF3F0E8) else Color(0xFF151515),
            shortcutBg = Color(0xFFF05A22),
            shortcutInk = Color(0xFF140A05),
            shortcutMuted = Color(0xFF140A05).copy(alpha = 0.72f),
            shortcutBorder = Color.Transparent,
            mediaBg = if (isDark) Color(0xFF22252A) else Color(0xFFE4E0D7),
            mediaInk = if (isDark) Color(0xFFF3F0E8) else Color(0xFF151515),
            mediaMuted = if (isDark) Color(0xFFA1A5AE) else Color(0xFF55524C),
            mediaBtnBg = Color(0xFFF05A22),
            mediaBtnInk = Color.White,
            mediaDivider = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.12f),
            mediaTrack = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f),
            mediaFill = Color(0xFFF05A22),
            clockFace = if (isDark) Color(0xFFEDE9E0) else Color.White,
            clockInk = Color(0xFF111111),
            clockSecond = Color(0xFFF05A22),
            clockBorder = if (isDark) Color(0xFF2C2F35) else Color(0xFFBDB6AA),
            danger = danger,
        )

        BentoPalette.NIGHT_AMBER -> BentoPaletteTokens(
            heroBg = if (isDark) Color(0xFF151517) else Color(0xFF26231D),
            heroInk = Color(0xFFF5A623),
            heroMuted = Color(0xFFEAE4D7).copy(alpha = 0.68f),
            heroPillBg = Color(0xFFF5A623).copy(alpha = 0.16f),
            heroBarTrack = Color.White.copy(alpha = 0.12f),
            heroBarFill = Color(0xFFF5A623),
            heroBorder = Color(0xFF3A2F1C),
            driveBg = Color(0xFF152422),
            driveInk = Color(0xFF3DD1BC),
            driveMuted = Color(0xFF3DD1BC).copy(alpha = 0.74f),
            driveBarTrack = Color(0xFF3DD1BC).copy(alpha = 0.18f),
            driveBarFill = Color(0xFF3DD1BC),
            infoBg = if (isDark) Color(0xFF141416) else Color(0xFFE9E4DA),
            infoInk = if (isDark) Color(0xFFEAE4D7) else Color(0xFF1E1C18),
            infoMuted = if (isDark) Color(0xFF918D83) else Color(0xFF5D584F),
            infoBorder = if (isDark) Color(0xFF26262B) else Color(0xFFC4BEB3),
            rainBg = Color(0xFF13222E),
            rainInk = Color(0xFF93C5FD),
            rainMuted = Color(0xFF7CA4CC),
            carBg = if (isDark) Color(0xFF141416) else Color(0xFFE9E4DA),
            carInk = if (isDark) Color(0xFFEAE4D7) else Color(0xFF1E1C18),
            carMuted = if (isDark) Color(0xFF918D83) else Color(0xFF5D584F),
            carPillBg = Color(0xFF2DB6A3).copy(alpha = 0.22f),
            carPillInk = if (isDark) Color(0xFF3DD1BC) else Color(0xFF0F766E),
            carSecondaryPillBg = Color(0xFFF5A623).copy(alpha = 0.18f),
            carSecondaryPillInk = if (isDark) Color(0xFFF5A623) else Color(0xFFB45309),
            shortcutBg = if (isDark) Color(0xFF1B1814) else Color(0xFF2C261D),
            shortcutInk = Color(0xFFF5A623),
            shortcutMuted = Color(0xFFEAE4D7).copy(alpha = 0.65f),
            shortcutBorder = Color(0xFF3F311A),
            mediaBg = if (isDark) Color(0xFF151517) else Color(0xFFE9E4DA),
            mediaInk = if (isDark) Color(0xFFEAE4D7) else Color(0xFF1E1C18),
            mediaMuted = if (isDark) Color(0xFF969187) else Color(0xFF5D584F),
            mediaBtnBg = Color(0xFFF5A623),
            mediaBtnInk = Color(0xFF120D04),
            mediaDivider = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.12f),
            mediaTrack = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.14f),
            mediaFill = Color(0xFF2DB6A3),
            clockFace = if (isDark) Color(0xFF151517) else Color(0xFFFAF7F2),
            clockInk = if (isDark) Color(0xFFEAE4D7) else Color(0xFF1E1C18),
            clockSecond = Color(0xFFF5A623),
            clockBorder = if (isDark) Color(0xFF2E2A22) else Color(0xFFC0B9AC),
            danger = Color(0xFFEF4444),
        )

        BentoPalette.SUZUKI_PEARL -> BentoPaletteTokens(
            heroBg = if (isDark) Color(0xFFF2F4F7) else Color.White,
            heroInk = Color(0xFF111317),
            heroMuted = Color(0xFF111317).copy(alpha = 0.60f),
            heroPillBg = Color(0xFF111317).copy(alpha = 0.08f),
            heroBarTrack = Color(0xFF111317).copy(alpha = 0.14f),
            heroBarFill = Color(0xFFD9262E),
            heroBorder = if (isDark) Color.Transparent else Color(0xFFCBD5E1),
            driveBg = if (isDark) Color(0xFF20252E) else Color(0xFFE2E8F0),
            driveInk = if (isDark) Color(0xFF7DC4FF) else Color(0xFF0369A1),
            driveMuted = if (isDark) Color(0xFFB8C7D9) else Color(0xFF334155),
            driveBarTrack = if (isDark) Color(0xFF7DC4FF).copy(alpha = 0.18f) else Color(0xFF0369A1).copy(alpha = 0.18f),
            driveBarFill = if (isDark) Color(0xFF7DC4FF) else Color(0xFF0369A1),
            infoBg = if (isDark) Color(0xFF1D2129) else Color(0xFFEEF2F6),
            infoInk = if (isDark) Color(0xFFF2F4F7) else Color(0xFF0F172A),
            infoMuted = if (isDark) Color(0xFF9BA3B0) else Color(0xFF475569),
            infoBorder = if (isDark) Color(0xFF2E3440) else Color(0xFFCBD5E1),
            rainBg = if (isDark) Color(0xFF172B40) else Color(0xFFD7ECFF),
            rainInk = if (isDark) Color(0xFFBAE6FD) else Color(0xFF0C4A6E),
            rainMuted = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
            carBg = if (isDark) Color(0xFF1D2129) else Color(0xFFEEF2F6),
            carInk = if (isDark) Color(0xFFF2F4F7) else Color(0xFF0F172A),
            carMuted = if (isDark) Color(0xFF9BA3B0) else Color(0xFF475569),
            carPillBg = if (isDark) Color(0xFF2D3A4B) else Color(0xFFBAE6FD),
            carPillInk = if (isDark) Color(0xFF7DC4FF) else Color(0xFF0C4A6E),
            carSecondaryPillBg = Color(0xFFD9262E),
            carSecondaryPillInk = Color.White,
            shortcutBg = if (isDark) Color(0xFF252A34) else Color(0xFF1E293B),
            shortcutInk = Color(0xFFF2F4F7),
            shortcutMuted = Color(0xFFCBD5E1),
            shortcutBorder = if (isDark) Color(0xFF3A4150) else Color(0xFF334155),
            mediaBg = if (isDark) Color(0xFF7DC4FF) else Color(0xFF70BAFA),
            mediaInk = Color(0xFF0C1A28),
            mediaMuted = Color(0xFF0C1A28).copy(alpha = 0.72f),
            mediaBtnBg = Color(0xFF0C1A28),
            mediaBtnInk = Color(0xFF7DC4FF),
            mediaDivider = Color(0xFF0C1A28).copy(alpha = 0.16f),
            mediaTrack = Color(0xFF0C1A28).copy(alpha = 0.16f),
            mediaFill = Color(0xFF0C1A28),
            clockFace = if (isDark) Color(0xFFF2F4F7) else Color.White,
            clockInk = Color(0xFF111317),
            clockSecond = Color(0xFFD9262E),
            clockBorder = if (isDark) Color(0xFF303642) else Color(0xFFCBD5E1),
            danger = Color(0xFFD9262E),
        )

        BentoPalette.PASTEL_NORDIC -> BentoPaletteTokens(
            heroBg = if (isDark) Color(0xFFF4E185) else Color(0xFFF7E79B),
            heroInk = Color(0xFF161719),
            heroMuted = Color(0xFF161719).copy(alpha = 0.64f),
            heroPillBg = Color(0xFF161719).copy(alpha = 0.09f),
            heroBarTrack = Color(0xFF161719).copy(alpha = 0.16f),
            heroBarFill = Color(0xFF161719),
            heroBorder = if (isDark) Color.Transparent else Color(0xFFD8C66E),
            driveBg = Color(0xFF8CE2B0),
            driveInk = Color(0xFF122219),
            driveMuted = Color(0xFF122219).copy(alpha = 0.72f),
            driveBarTrack = Color(0xFF122219).copy(alpha = 0.16f),
            driveBarFill = Color(0xFF122219),
            infoBg = if (isDark) Color(0xFFF2EEE6) else Color(0xFFFAF8F4),
            infoInk = Color(0xFF1A1A1A),
            infoMuted = Color(0xFF1A1A1A).copy(alpha = 0.64f),
            infoBorder = if (isDark) Color.Transparent else Color(0xFFCFC9BE),
            rainBg = Color(0xFFCCE4F7),
            rainInk = Color(0xFF102A40),
            rainMuted = Color(0xFF285070),
            carBg = if (isDark) Color(0xFFF2EEE6) else Color(0xFFFAF8F4),
            carInk = Color(0xFF1A1A1A),
            carMuted = Color(0xFF1A1A1A).copy(alpha = 0.64f),
            carPillBg = Color(0xFF8CE2B0),
            carPillInk = Color(0xFF122219),
            carSecondaryPillBg = Color(0xFF1A1A1A).copy(alpha = 0.10f),
            carSecondaryPillInk = Color(0xFF1A1A1A),
            shortcutBg = Color(0xFFF8B685),
            shortcutInk = Color(0xFF23140A),
            shortcutMuted = Color(0xFF23140A).copy(alpha = 0.70f),
            shortcutBorder = Color.Transparent,
            mediaBg = Color(0xFF9ED0F5),
            mediaInk = Color(0xFF10202D),
            mediaMuted = Color(0xFF10202D).copy(alpha = 0.72f),
            mediaBtnBg = Color(0xFF10202D),
            mediaBtnInk = Color(0xFF9ED0F5),
            mediaDivider = Color(0xFF10202D).copy(alpha = 0.16f),
            mediaTrack = Color(0xFF10202D).copy(alpha = 0.16f),
            mediaFill = Color(0xFF10202D),
            clockFace = if (isDark) Color(0xFFF2EEE6) else Color.White,
            clockInk = Color(0xFF161719),
            clockSecond = Color(0xFFD9534F),
            clockBorder = if (isDark) Color(0xFF2C3036) else Color(0xFFC8C2B8),
            danger = Color(0xFFDC2626),
        )
    }
}

@Composable
fun SwissBentoDashboardContent(
    uiState: HeadunitUiState,
    isMuted: Boolean,
    nowMillis: Long,
    onResetTrip: () -> Unit,
    onResetTripB: () -> Unit,
    onOpenTripLog: () -> Unit,
    onOpenWeatherDetail: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onToggleMute: () -> Unit,
    onSkipToQueueItem: (Long) -> Unit,
    onOpenActiveMediaApp: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onLaunchTopwaySlot: (TopwaySlot) -> Unit,
    onLaunchPackage: (String) -> Boolean,
    onLaunchSplitScreen: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    val tokens = remember(uiState.preferences.bentoPalette, colors.isDark) {
        resolveBentoPaletteTokens(uiState.preferences.bentoPalette, colors.isDark)
    }
    val secondaryAlpha = if (uiState.isNightDimmed) 0.45f else 1f
    var showTripB by remember { mutableStateOf(false) }

    AnimatedContent(
        targetState = uiState.navigation.isNavigating,
        label = "SwissBentoNavSwitch",
        modifier = modifier.fillMaxSize(),
    ) { isNavigating ->
        if (isNavigating) {
            SwissBentoNavigatingLayout(
                uiState = uiState,
                tokens = tokens,
                isDark = colors.isDark,
                isMuted = isMuted,
                nowMillis = nowMillis,
                secondaryAlpha = secondaryAlpha,
                onOpenTripLog = onOpenTripLog,
                onOpenWeatherDetail = onOpenWeatherDetail,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onMediaPrevious = onMediaPrevious,
                onToggleMute = onToggleMute,
                onOpenActiveMediaApp = onOpenActiveMediaApp,
                onLaunchTopwaySlot = onLaunchTopwaySlot,
                onLaunchMaps = {
                    val navPkg = uiState.navigation.packageName
                    if (navPkg.isNullOrBlank() || !onLaunchPackage(navPkg)) {
                        onLaunchTopwaySlot(TopwaySlot.NAVIGATION)
                    }
                },
                onSplitMapsSpotify = {
                    onLaunchSplitScreen("com.google.android.apps.maps", "com.spotify.music")
                },
            )
        } else {
            SwissBentoDrivingLayout(
                uiState = uiState,
                tokens = tokens,
                isMuted = isMuted,
                nowMillis = nowMillis,
                showTripB = showTripB,
                secondaryAlpha = secondaryAlpha,
                onToggleTrip = { showTripB = !showTripB },
                onResetTrip = onResetTrip,
                onResetTripB = onResetTripB,
                onOpenTripLog = onOpenTripLog,
                onOpenWeatherDetail = onOpenWeatherDetail,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onMediaPrevious = onMediaPrevious,
                onToggleMute = onToggleMute,
                onSkipToQueueItem = onSkipToQueueItem,
                onOpenActiveMediaApp = onOpenActiveMediaApp,
                onOpenNotificationAccess = onOpenNotificationAccess,
                onLaunchTopwaySlot = onLaunchTopwaySlot,
            )
        }
    }
}

@Composable
private fun SwissBentoDrivingLayout(
    uiState: HeadunitUiState,
    tokens: BentoPaletteTokens,
    isMuted: Boolean,
    nowMillis: Long,
    showTripB: Boolean,
    secondaryAlpha: Float,
    onToggleTrip: () -> Unit,
    onResetTrip: () -> Unit,
    onResetTripB: () -> Unit,
    onOpenTripLog: () -> Unit,
    onOpenWeatherDetail: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onToggleMute: () -> Unit,
    onSkipToQueueItem: (Long) -> Unit,
    onOpenActiveMediaApp: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onLaunchTopwaySlot: (TopwaySlot) -> Unit,
) {
    val useMiles = uiState.preferences.speedUnit == SpeedUnit.MPH
    val adjustedSpeedKmh = GpsTelemetryRepository.applySpeedOffset(
        uiState.telemetry.speedKmh,
        uiState.preferences.speedOffsetKmh,
    )

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Column 1 (Left, away from RHD driver's hand): Driving Time + Weather / Trip A-B / Ertiga 2024
        Column(
            modifier = Modifier
                .weight(0.31f)
                .fillMaxHeight()
                .alpha(secondaryAlpha),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(0.31f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BentoDrivingTimeTile(
                    drivingSeconds = uiState.telemetry.sessionContinuousDrivingSeconds,
                    restEnabled = uiState.preferences.restReminderEnabled,
                    tokens = tokens,
                    onClick = onOpenTripLog,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                BentoWeatherTile(
                    weather = uiState.weather,
                    tokens = tokens,
                    onClick = onOpenWeatherDetail,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            Row(
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BentoTripToggleTile(
                    telemetry = uiState.telemetry,
                    useMiles = useMiles,
                    showTripB = showTripB,
                    tokens = tokens,
                    onToggle = onToggleTrip,
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight(),
                )
                BentoTripSummaryTile(
                    telemetry = uiState.telemetry,
                    useMiles = useMiles,
                    speedOffsetKmh = uiState.preferences.speedOffsetKmh,
                    tokens = tokens,
                    onClick = onOpenTripLog,
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight(),
                )
            }

            BentoErtigaCard(
                telemetry = uiState.telemetry,
                oilIntervalKm = uiState.preferences.oilIntervalKm,
                taxDueDateMillis = uiState.preferences.taxDueDateMillis,
                nowMillis = nowMillis,
                tokens = tokens,
                onClick = onOpenTripLog,
                modifier = Modifier
                    .weight(0.39f)
                    .fillMaxWidth(),
            )
        }

        // Column 2 (Center Hero): Road Speed + Compass + 20-pill bar
        BentoSpeedHeroTile(
            telemetry = uiState.telemetry,
            adjustedSpeedKmh = adjustedSpeedKmh,
            speedUnit = uiState.preferences.speedUnit,
            speedWarningKmh = uiState.preferences.speedWarningKmh,
            tokens = tokens,
            modifier = Modifier
                .weight(0.28f)
                .fillMaxHeight(),
        )

        // Column 3 (Right, closest to RHD driver's hand): Clock + 2x2 Shortcuts / Expanded Spotify
        Column(
            modifier = Modifier
                .weight(0.41f)
                .fillMaxHeight()
                .alpha(secondaryAlpha),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    SwissAnalogClock(
                        tokens = tokens,
                        modifier = Modifier
                            .fillMaxHeight(0.88f)
                            .aspectRatio(1f),
                    )
                }
                BentoShortcutGrid(
                    tokens = tokens,
                    onLaunchSlot = onLaunchTopwaySlot,
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                )
            }

            BentoMediaCard(
                media = uiState.media,
                isMuted = isMuted,
                tokens = tokens,
                compact = false,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                onPrevious = onMediaPrevious,
                onToggleMute = onToggleMute,
                onSkipToQueueItem = onSkipToQueueItem,
                onOpenApp = onOpenActiveMediaApp,
                onEnableNotificationAccess = onOpenNotificationAccess,
                onLaunchRadio = { onLaunchTopwaySlot(TopwaySlot.RADIO) },
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SwissBentoNavigatingLayout(
    uiState: HeadunitUiState,
    tokens: BentoPaletteTokens,
    isDark: Boolean,
    isMuted: Boolean,
    nowMillis: Long,
    secondaryAlpha: Float,
    onOpenTripLog: () -> Unit,
    onOpenWeatherDetail: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenActiveMediaApp: () -> Unit,
    onLaunchTopwaySlot: (TopwaySlot) -> Unit,
    onLaunchMaps: () -> Unit,
    onSplitMapsSpotify: () -> Unit,
) {
    val useMiles = uiState.preferences.speedUnit == SpeedUnit.MPH
    val adjustedSpeedKmh = GpsTelemetryRepository.applySpeedOffset(
        uiState.telemetry.speedKmh,
        uiState.preferences.speedOffsetKmh,
    )

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Compact left column
        Column(
            modifier = Modifier
                .weight(0.21f)
                .fillMaxHeight()
                .alpha(secondaryAlpha),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(0.32f)
                    .fillMaxWidth()
                    .bentoCard(tokens.infoBg, tokens.infoBorder),
                contentAlignment = Alignment.Center,
            ) {
                SwissAnalogClock(
                    tokens = tokens,
                    modifier = Modifier
                        .fillMaxHeight(0.84f)
                        .aspectRatio(1f),
                )
            }
            BentoWeatherTile(
                weather = uiState.weather,
                tokens = tokens,
                onClick = onOpenWeatherDetail,
                compact = true,
                modifier = Modifier
                    .weight(0.22f)
                    .fillMaxWidth(),
            )
            BentoCompactTripTile(
                telemetry = uiState.telemetry,
                useMiles = useMiles,
                tokens = tokens,
                onClick = onOpenTripLog,
                modifier = Modifier
                    .weight(0.22f)
                    .fillMaxWidth(),
            )
            BentoErtigaCard(
                telemetry = uiState.telemetry,
                oilIntervalKm = uiState.preferences.oilIntervalKm,
                taxDueDateMillis = uiState.preferences.taxDueDateMillis,
                nowMillis = nowMillis,
                tokens = tokens,
                compact = true,
                onClick = onOpenTripLog,
                modifier = Modifier
                    .weight(0.24f)
                    .fillMaxWidth(),
            )
        }

        // Expanded center REAL OSM Heading-Up Navigation Card (zero fake route polylines)
        BentoNavigationHeroCard(
            navigation = uiState.navigation,
            telemetry = uiState.telemetry,
            adjustedSpeedKmh = adjustedSpeedKmh,
            speedUnit = uiState.preferences.speedUnit,
            isDark = isDark,
            isNightDimmed = uiState.isNightDimmed,
            tokens = tokens,
            onOpenMaps = onLaunchMaps,
            onSplitMapsSpotify = onSplitMapsSpotify,
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight(),
        )

        // Right column (RHD driver's hand): 2x2 Shortcuts + Compact Spotify
        Column(
            modifier = Modifier
                .weight(0.27f)
                .fillMaxHeight()
                .alpha(secondaryAlpha),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoShortcutGrid(
                tokens = tokens,
                onLaunchSlot = onLaunchTopwaySlot,
                compact = true,
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxWidth(),
            )
            BentoMediaCard(
                media = uiState.media,
                isMuted = isMuted,
                tokens = tokens,
                compact = true,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                onPrevious = onMediaPrevious,
                onToggleMute = onToggleMute,
                onSkipToQueueItem = {},
                onOpenApp = onOpenActiveMediaApp,
                onEnableNotificationAccess = {},
                onLaunchRadio = { onLaunchTopwaySlot(TopwaySlot.RADIO) },
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxWidth(),
            )
        }
    }
}

private fun Modifier.bentoCard(
    background: Color,
    border: Color = Color.Transparent,
    radiusDp: Int = 22,
): Modifier {
    val shape = RoundedCornerShape(radiusDp.dp)
    return this
        .clip(shape)
        .background(background)
        .then(
            if (border != Color.Transparent) {
                Modifier.border(1.dp, border, shape)
            } else {
                Modifier
            },
        )
}

@Composable
private fun BentoDrivingTimeTile(
    drivingSeconds: Long,
    restEnabled: Boolean,
    tokens: BentoPaletteTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val limitSeconds = 7_200L
    val progress = (drivingSeconds.toFloat() / limitSeconds.toFloat()).coerceIn(0f, 1f)
    val remainingMinutes = ((limitSeconds - drivingSeconds).coerceAtLeast(0L) / 60L).toInt()
    val hours = drivingSeconds / 3600L
    val minutes = (drivingSeconds % 3600L) / 60L
    val timeText = String.format("%02d:%02d", hours, minutes)
    val subText = when {
        !restEnabled -> "Durasi sesi"
        drivingSeconds >= limitSeconds -> "Waktunya istirahat!"
        else -> "Sisa ${remainingMinutes} mnt"
    }

    Column(
        modifier = modifier
            .bentoCard(tokens.driveBg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "Waktu Jalan",
                color = tokens.driveInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = if (restEnabled) "Istirahat 2 jam" else "Sesi aktif",
                color = tokens.driveMuted,
                fontSize = 10.sp,
                maxLines = 1,
            )
        }
        Text(
            text = timeText,
            color = tokens.driveInk,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1).sp,
            maxLines = 1,
        )
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(tokens.driveBarTrack)
                    .padding(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.coerceAtLeast(0.06f))
                        .clip(CircleShape)
                        .background(tokens.driveBarFill),
                )
            }
            Text(
                text = subText,
                color = tokens.driveMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BentoWeatherTile(
    weather: WeatherState,
    tokens: BentoPaletteTokens,
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isRainAlert = weather.hasRainAlert
    val bg = if (isRainAlert) tokens.rainBg else tokens.infoBg
    val ink = if (isRainAlert) tokens.rainInk else tokens.infoInk
    val muted = if (isRainAlert) tokens.rainMuted else tokens.infoMuted
    val icon = when (weather.condition) {
        WeatherCondition.CLEAR -> Icons.Rounded.WbSunny
        WeatherCondition.STORM -> Icons.Rounded.Thunderstorm
        WeatherCondition.RAIN -> Icons.Rounded.WaterDrop
        WeatherCondition.DRIZZLE -> Icons.Rounded.Grain
        else -> Icons.Rounded.Cloud
    }
    val tempText = if (weather.isAvailable && weather.temperatureCelsius != null) {
        "${weather.temperatureCelsius}°"
    } else {
        "--°"
    }
    val rainPct = weather.rainChancePercent?.let { "Hujan $it%" } ?: "Cuaca lokal"

    if (compact) {
        Row(
            modifier = modifier
                .bentoCard(bg, tokens.infoBorder)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Cuaca", color = muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(tempText, color = ink, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(4.dp))
                Text(rainPct, color = muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    } else {
        Column(
            modifier = modifier
                .bentoCard(bg, tokens.infoBorder)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Cuaca", color = muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            }
            Text(
                text = tempText,
                color = ink,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                maxLines = 1,
            )
            Column {
                Text(
                    text = weather.conditionLabel,
                    color = ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = rainPct,
                    color = muted,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BentoTripToggleTile(
    telemetry: TelemetryState,
    useMiles: Boolean,
    showTripB: Boolean,
    tokens: BentoPaletteTokens,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = if (showTripB) "Trip B ⇄" else "Trip A ⇄"
    val meters = if (showTripB) telemetry.tripBDistanceMeters else telemetry.tripDistanceMeters
    val distanceNumber = if (useMiles) {
        String.format("%.1f", meters / 1609.344f)
    } else {
        String.format("%.1f", meters / 1000f)
    }

    Column(
        modifier = modifier
            .bentoCard(tokens.infoBg, tokens.infoBorder)
            .clickable(role = Role.Button, onClick = onToggle)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = tokens.infoMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(
            text = distanceNumber,
            color = tokens.infoInk,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1).sp,
            maxLines = 1,
        )
        Text(if (useMiles) "mi" else "km", color = tokens.infoMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BentoTripSummaryTile(
    telemetry: TelemetryState,
    useMiles: Boolean,
    speedOffsetKmh: Int,
    tokens: BentoPaletteTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tripBDist = if (useMiles) {
        String.format("%.0f", telemetry.tripBDistanceMeters / 1609.344f)
    } else {
        String.format("%.0f", telemetry.tripBDistanceMeters / 1000f)
    }
    val avg = GpsTelemetryRepository.convertSpeed(telemetry.tripAvgSpeedKmh, useMiles)
    val maxAdj = GpsTelemetryRepository.applySpeedOffset(telemetry.maxSpeedKmh, speedOffsetKmh)
    val max = GpsTelemetryRepository.convertSpeed(maxAdj, useMiles)

    Column(
        modifier = modifier
            .bentoCard(tokens.infoBg, tokens.infoBorder)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Trip B · Total", color = tokens.infoMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(
            text = tripBDist,
            color = tokens.infoInk,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1).sp,
            maxLines = 1,
        )
        Text(
            text = "Avg $avg · Max $max",
            color = tokens.infoMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BentoCompactTripTile(
    telemetry: TelemetryState,
    useMiles: Boolean,
    tokens: BentoPaletteTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dist = GpsTelemetryRepository.formatTripDistance(telemetry.tripDistanceMeters, useMiles)
    val avg = GpsTelemetryRepository.convertSpeed(telemetry.tripAvgSpeedKmh, useMiles)
    val dur = GpsTelemetryRepository.formatDuration(telemetry.tripDurationSeconds)
    Column(
        modifier = modifier
            .bentoCard(tokens.infoBg, tokens.infoBorder)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Trip A · Waktu", color = tokens.infoMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(dist, color = tokens.infoInk, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text("$dur · Avg $avg", color = tokens.infoMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BentoErtigaCard(
    telemetry: TelemetryState,
    oilIntervalKm: Int,
    taxDueDateMillis: Long,
    nowMillis: Long,
    tokens: BentoPaletteTokens,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val drivenKm = (telemetry.tripBDistanceMeters / 1000f).toInt()
    val oilRemainingKm = if (oilIntervalKm > 0) (oilIntervalKm - drivenKm).coerceAtLeast(0) else null
    val taxDays = if (taxDueDateMillis > 0L) ((taxDueDateMillis - nowMillis) / 86_400_000L).toInt() else null

    val oilUrgent = oilRemainingKm != null && oilRemainingKm <= 500
    val taxUrgent = taxDays != null && taxDays in 0..14

    val oilLabel = when {
        oilRemainingKm == null -> "Log Trip"
        oilRemainingKm >= 1000 -> String.format("Oli %.1fk km", oilRemainingKm / 1000f)
        else -> "Oli $oilRemainingKm km"
    }
    val taxLabel = when {
        taxDays == null -> "STNK --"
        taxDays < 0 -> "STNK lewat"
        else -> "STNK ${taxDays}h"
    }

    Row(
        modifier = modifier
            .bentoCard(tokens.carBg, tokens.infoBorder)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(if (compact) 0.56f else 0.46f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = if (compact) "Ertiga 2024" else "Suzuki Ertiga",
                    color = tokens.carInk,
                    fontSize = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                if (!compact) {
                    Text(
                        text = "2024 · Pearl White",
                        color = tokens.carMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (oilUrgent) tokens.danger else tokens.carPillBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = oilLabel,
                        color = if (oilUrgent) Color.White else tokens.carPillInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (taxUrgent) tokens.danger else tokens.carSecondaryPillBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = taxLabel,
                        color = if (taxUrgent) Color.White else tokens.carSecondaryPillInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(if (compact) 0.44f else 0.54f)
                .fillMaxHeight(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(18.dp)
                    .align(Alignment.BottomCenter),
            ) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.6f),
                        radius = size.width * 0.5f,
                    ),
                )
            }
            Image(
                painter = painterResource(id = R.drawable.ertiga_2024_white),
                contentDescription = "Suzuki Ertiga 2024 Putih",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun BentoSpeedHeroTile(
    telemetry: TelemetryState,
    adjustedSpeedKmh: Float,
    speedUnit: SpeedUnit,
    speedWarningKmh: Int,
    tokens: BentoPaletteTokens,
    modifier: Modifier = Modifier,
) {
    val useMiles = speedUnit == SpeedUnit.MPH
    val displaySpeed = GpsTelemetryRepository.convertSpeed(adjustedSpeedKmh, useMiles)
    val isWarning = speedWarningKmh > 0 && adjustedSpeedKmh >= speedWarningKmh
    val barMaxKmh = if (speedWarningKmh > 0) (speedWarningKmh * 1.25f).coerceAtLeast(100f) else 120f
    val activeBars = ((adjustedSpeedKmh / barMaxKmh) * 20f).toInt().coerceIn(0, 20)
    val limitLabel = if (speedWarningKmh > 0) {
        val lim = GpsTelemetryRepository.convertSpeed(speedWarningKmh.toFloat(), useMiles)
        "Batas $lim"
    } else {
        val max = GpsTelemetryRepository.convertSpeed(barMaxKmh, useMiles)
        "Max $max"
    }

    Column(
        modifier = modifier
            .bentoCard(
                background = tokens.heroBg,
                border = if (isWarning) tokens.danger else tokens.heroBorder,
            )
            .then(
                if (isWarning) {
                    Modifier.border(3.dp, tokens.danger, RoundedCornerShape(22.dp))
                } else {
                    Modifier
                },
            )
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Road speed",
                color = tokens.heroInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = speedUnit.label,
                color = tokens.heroMuted,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = displaySpeed.toString(),
                color = if (isWarning) tokens.danger else tokens.heroInk,
                fontSize = 112.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-4).sp,
                lineHeight = 108.sp,
                maxLines = 1,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.heroPillBg)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "${telemetry.compassCardinal} · ${String.format("%03d", telemetry.bearingDegrees.toInt())}°",
                        color = tokens.heroInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (isWarning) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tokens.danger)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "LEBIH",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("0 ${speedUnit.label}", color = tokens.heroMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(limitLabel, color = if (isWarning) tokens.danger else tokens.heroMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (i in 0 until 20) {
                    val active = i < activeBars
                    val overCap = active && speedWarningKmh > 0 && (i.toFloat() / 20f) * barMaxKmh >= speedWarningKmh
                    val barColor = when {
                        overCap -> tokens.danger
                        active -> tokens.heroBarFill
                        else -> tokens.heroBarTrack
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(barColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoNavigationHeroCard(
    navigation: NavigationUiState,
    telemetry: TelemetryState,
    adjustedSpeedKmh: Float,
    speedUnit: SpeedUnit,
    isDark: Boolean,
    isNightDimmed: Boolean,
    tokens: BentoPaletteTokens,
    onOpenMaps: () -> Unit,
    onSplitMapsSpotify: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val useMiles = speedUnit == SpeedUnit.MPH
    val displaySpeed = GpsTelemetryRepository.convertSpeed(adjustedSpeedKmh, useMiles)
    val safeManeuverBitmap = remember(navigation.maneuverIcon) {
        val bmp = navigation.maneuverIcon
        if (bmp != null && !bmp.isRecycled) runCatching { bmp.asImageBitmap() }.getOrNull() else null
    }

    Box(
        modifier = modifier
            .bentoCard(if (isDark) Color(0xFF12161C) else Color(0xFFE5EAF0), tokens.infoBorder),
    ) {
        // Real OpenStreetMap Heading-Up backdrop (no fake route polyline)
        LiveMiniMapBackdrop(
            latitude = telemetry.latitude,
            longitude = telemetry.longitude,
            bearingDegrees = telemetry.bearingDegrees,
            isDark = isDark,
            speedKmh = adjustedSpeedKmh,
            isNightDimmed = isNightDimmed,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle label clarifying live OSM without polyline
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 96.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.68f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = "OSM Heading-Up",
                color = Color(0xFFF3F0E8),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Top turn-by-turn banner from real Google Maps / Waze notification
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp)
                .bentoCard(tokens.heroBg, tokens.heroBorder, radiusDp = 18)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF111111)),
                contentAlignment = Alignment.Center,
            ) {
                if (safeManeuverBitmap != null) {
                    Image(
                        bitmap = safeManeuverBitmap,
                        contentDescription = "Arah belokan",
                        modifier = Modifier.size(30.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = "Navigasi",
                        tint = tokens.heroBarFill,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = navigation.etaOrDistance.ifBlank { "Navigasi aktif" },
                    color = tokens.heroInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (navigation.instruction.isNotBlank()) {
                    Text(
                        text = navigation.instruction,
                        color = tokens.heroMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF111111))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = displaySpeed.toString(),
                    color = if (tokens.heroBarFill == Color(0xFF111111)) tokens.heroBg else tokens.heroBarFill,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 19.sp,
                )
                Text(
                    text = speedUnit.label,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Bottom ETA + Split Spotify + Buka Peta bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(12.dp)
                .bentoCard(
                    background = Color(0xFF14171C).copy(alpha = 0.92f),
                    border = Color.White.copy(alpha = 0.14f),
                    radiusDp = 18,
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = navigation.subInfo.ifBlank { "Menuju tujuan" },
                    color = Color(0xFFF3F0E8),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Peta langsung + notifikasi belokan",
                    color = Color(0xFF9CA3AF),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF282C33))
                    .border(1.dp, Color(0xFF3C424D), RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onSplitMapsSpotify)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Split Spotify", color = Color(0xFFF3F0E8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.mediaBtnBg)
                    .clickable(role = Role.Button, onClick = onOpenMaps)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Buka Peta", color = tokens.mediaBtnInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SwissAnalogClock(
    tokens: BentoPaletteTokens,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val cal = remember(nowMs) { Calendar.getInstance().apply { timeInMillis = nowMs } }
    val second = cal.get(Calendar.SECOND).toFloat()
    val minute = cal.get(Calendar.MINUTE) + second / 60f
    val hour = (cal.get(Calendar.HOUR) % 12) + minute / 60f

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(color = tokens.clockFace, radius = radius, center = center)
        drawCircle(
            color = tokens.clockBorder,
            radius = radius - 1.dp.toPx(),
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
        )

        for (i in 0 until 60) {
            val isHour = i % 5 == 0
            val angle = i * 6.0 * PI / 180.0
            val outer = radius - 5.dp.toPx()
            val inner = if (isHour) radius - 13.dp.toPx() else radius - 8.5.dp.toPx()
            drawLine(
                color = tokens.clockInk,
                start = Offset(center.x + (sin(angle) * inner).toFloat(), center.y - (cos(angle) * inner).toFloat()),
                end = Offset(center.x + (sin(angle) * outer).toFloat(), center.y - (cos(angle) * outer).toFloat()),
                strokeWidth = if (isHour) 2.6.dp.toPx() else 1.1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        val hAngle = hour * 30.0 * PI / 180.0
        drawLine(
            color = tokens.clockInk,
            start = Offset(center.x - (sin(hAngle) * 7.dp.toPx()).toFloat(), center.y + (cos(hAngle) * 7.dp.toPx()).toFloat()),
            end = Offset(center.x + (sin(hAngle) * radius * 0.48f).toFloat(), center.y - (cos(hAngle) * radius * 0.48f).toFloat()),
            strokeWidth = 4.6.dp.toPx(),
            cap = StrokeCap.Round,
        )

        val mAngle = minute * 6.0 * PI / 180.0
        drawLine(
            color = tokens.clockInk,
            start = Offset(center.x - (sin(mAngle) * 9.dp.toPx()).toFloat(), center.y + (cos(mAngle) * 9.dp.toPx()).toFloat()),
            end = Offset(center.x + (sin(mAngle) * radius * 0.72f).toFloat(), center.y - (cos(mAngle) * radius * 0.72f).toFloat()),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round,
        )

        val sAngle = second * 6.0 * PI / 180.0
        drawLine(
            color = tokens.clockSecond,
            start = Offset(center.x - (sin(sAngle) * 12.dp.toPx()).toFloat(), center.y + (cos(sAngle) * 12.dp.toPx()).toFloat()),
            end = Offset(center.x + (sin(sAngle) * radius * 0.74f).toFloat(), center.y - (cos(sAngle) * radius * 0.74f).toFloat()),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )

        drawCircle(color = tokens.clockInk, radius = 4.2.dp.toPx(), center = center)
        drawCircle(color = tokens.clockSecond, radius = 1.8.dp.toPx(), center = center)
    }
}

@Composable
private fun BentoShortcutGrid(
    tokens: BentoPaletteTokens,
    onLaunchSlot: (TopwaySlot) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BentoShortcutTile(
                icon = Icons.Rounded.Navigation,
                label = "Navigasi",
                sub = "Maps",
                tokens = tokens,
                compact = compact,
                onClick = { onLaunchSlot(TopwaySlot.NAVIGATION) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            BentoShortcutTile(
                icon = Icons.Rounded.CameraAlt,
                label = "Kamera",
                sub = "360 / AV",
                tokens = tokens,
                compact = compact,
                onClick = { onLaunchSlot(TopwaySlot.CAMERA_360) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BentoShortcutTile(
                icon = Icons.Rounded.Radio,
                label = "Radio FM",
                sub = "Tuner",
                tokens = tokens,
                compact = compact,
                onClick = { onLaunchSlot(TopwaySlot.RADIO) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            BentoShortcutTile(
                icon = Icons.Rounded.CastConnected,
                label = "ZLink",
                sub = "Mirror",
                tokens = tokens,
                compact = compact,
                onClick = { onLaunchSlot(TopwaySlot.ZLINK_CARPLAY) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun BentoShortcutTile(
    icon: ImageVector,
    label: String,
    sub: String,
    tokens: BentoPaletteTokens,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .bentoCard(tokens.shortcutBg, tokens.shortcutBorder, radiusDp = 20)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tokens.shortcutInk,
            modifier = Modifier.size(if (compact) 22.dp else 26.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = tokens.shortcutInk,
            fontSize = if (compact) 12.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!compact) {
            Text(
                text = sub,
                color = tokens.shortcutMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BentoMediaCard(
    media: MediaUiState,
    isMuted: Boolean,
    tokens: BentoPaletteTokens,
    compact: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleMute: () -> Unit,
    onSkipToQueueItem: (Long) -> Unit,
    onOpenApp: () -> Unit,
    onEnableNotificationAccess: () -> Unit,
    onLaunchRadio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (media.durationMs > 0L) {
        (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val playerLabel = when {
        media.packageName?.contains("spotify", ignoreCase = true) == true -> "Spotify · Aktif"
        media.packageName?.contains("youtube", ignoreCase = true) == true -> "YT Music · Aktif"
        media.isActive -> "Media · Aktif"
        else -> "Media · Siap"
    }

    Column(
        modifier = modifier
            .bentoCard(tokens.mediaBg, tokens.infoBorder)
            .padding(if (compact) 14.dp else 18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Upper track info (tap opens active media player)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) {
                    if (!media.hasNotificationAccess && !compact) {
                        onEnableNotificationAccess()
                    } else {
                        onOpenApp()
                    }
                },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (media.isPlaying) tokens.mediaFill else tokens.mediaMuted),
                    )
                    Text(
                        text = playerLabel,
                        color = tokens.mediaInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                if (media.durationMs > 0L && !compact) {
                    Text(
                        text = "${formatBentoClock(media.positionMs)} / ${formatBentoClock(media.durationMs)}",
                        color = tokens.mediaMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                text = media.title,
                color = tokens.mediaInk,
                fontSize = if (compact) 18.sp else 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = media.artist,
                color = tokens.mediaMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(tokens.mediaTrack),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .clip(CircleShape)
                        .background(tokens.mediaFill),
                )
            }
        }

        // Hairline divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(tokens.mediaDivider),
        )

        if (compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BentoMediaIconBtn(Icons.Rounded.SkipPrevious, "Sebelumnya", tokens.mediaInk, onPrevious)
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.mediaBtnBg)
                        .clickable(role = Role.Button, onClick = onPlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) "Jeda" else "Putar",
                        tint = tokens.mediaBtnInk,
                        modifier = Modifier.size(26.dp),
                    )
                }
                BentoMediaIconBtn(Icons.Rounded.SkipNext, "Berikutnya", tokens.mediaInk, onNext)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, tokens.mediaDivider, RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onToggleMute),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "Bunyikan" else "Bisukan",
                        tint = tokens.mediaInk,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else {
            // Split Kontrol | Daftar Putar mirroring reference Gear | Drive mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 82.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(0.50f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Kontrol", color = tokens.mediaMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BentoMediaIconBtn(Icons.Rounded.SkipPrevious, "Sebelumnya", tokens.mediaInk, onPrevious)
                        Box(
                            modifier = Modifier
                                .size(width = 52.dp, height = 46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.mediaBtnBg)
                                .clickable(role = Role.Button, onClick = onPlayPause),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (media.isPlaying) "Jeda" else "Putar",
                                tint = tokens.mediaBtnInk,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        BentoMediaIconBtn(Icons.Rounded.SkipNext, "Berikutnya", tokens.mediaInk, onNext)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, tokens.mediaDivider, RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onToggleMute),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isMuted) "Bunyikan" else "Bisukan",
                                tint = tokens.mediaInk,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .width(1.dp)
                        .height(74.dp)
                        .background(tokens.mediaDivider),
                )

                Column(
                    modifier = Modifier.weight(0.50f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button, onClick = onOpenApp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Daftar Putar", color = tokens.mediaMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Buka pemutar",
                            tint = tokens.mediaMuted,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (media.queue.isNotEmpty()) {
                        media.queue.take(3).forEachIndexed { idx, item ->
                            Text(
                                text = "${idx + 1}. ${item.title}",
                                color = if (idx == 0) tokens.mediaInk else tokens.mediaMuted,
                                fontSize = 12.sp,
                                fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { onSkipToQueueItem(item.queueId) }
                                    .padding(vertical = 1.dp),
                            )
                        }
                    } else {
                        Text(
                            text = if (media.hasNotificationAccess) "Buka Spotify / Pemutar" else "Aktifkan Akses Media",
                            color = tokens.mediaInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.clickable(role = Role.Button) {
                                if (media.hasNotificationAccess) onOpenApp() else onEnableNotificationAccess()
                            },
                        )
                        Text(
                            text = "Putar Radio FM →",
                            color = tokens.mediaMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            modifier = Modifier.clickable(role = Role.Button, onClick = onLaunchRadio),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoMediaIconBtn(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

private fun formatBentoClock(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%02d:%02d", min, sec)
}
