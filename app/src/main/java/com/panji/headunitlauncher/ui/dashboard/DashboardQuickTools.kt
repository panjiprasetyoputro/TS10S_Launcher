package com.panji.headunitlauncher.ui.dashboard

import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.panji.headunitlauncher.data.telemetry.TelemetryState
import com.panji.headunitlauncher.data.weather.WeatherState
import com.panji.headunitlauncher.ui.theme.HeadunitRadii
import com.panji.headunitlauncher.ui.theme.LocalHeadunitColors
import com.panji.headunitlauncher.ui.theme.liquidGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PARKING_PREFS_NAME = "parking_spot_prefs"
private const val KEY_PARK_LAT = "lat"
private const val KEY_PARK_LON = "lon"
private const val KEY_PARK_TIME = "time_ms"

data class SavedParkingSpot(
    val latitude: Double,
    val longitude: Double,
    val savedAtMillis: Long,
)

private fun loadParkingSpot(context: Context): SavedParkingSpot? {
    val prefs = context.getSharedPreferences(PARKING_PREFS_NAME, Context.MODE_PRIVATE)
    if (!prefs.contains(KEY_PARK_LAT) || !prefs.contains(KEY_PARK_LON)) return null
    val lat = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_PARK_LAT, 0L))
    val lon = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_PARK_LON, 0L))
    val time = prefs.getLong(KEY_PARK_TIME, 0L)
    return SavedParkingSpot(lat, lon, time)
}

private fun saveParkingSpot(context: Context, lat: Double, lon: Double): SavedParkingSpot {
    val now = System.currentTimeMillis()
    context.getSharedPreferences(PARKING_PREFS_NAME, Context.MODE_PRIVATE).edit()
        .putLong(KEY_PARK_LAT, java.lang.Double.doubleToRawLongBits(lat))
        .putLong(KEY_PARK_LON, java.lang.Double.doubleToRawLongBits(lon))
        .putLong(KEY_PARK_TIME, now)
        .apply()
    return SavedParkingSpot(lat, lon, now)
}

private fun clearParkingSpot(context: Context) {
    context.getSharedPreferences(PARKING_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
}

private fun openIntentSafe(context: Context, intent: Intent) {
    runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

@Composable
fun ConnectivityStatusPill(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalHeadunitColors.current
    var isWifiConnected by remember { mutableStateOf(false) }
    var isBluetoothOn by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner, context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                isWifiConnected = runCatching {
                    val active = cm?.activeNetwork
                    val caps = active?.let { cm.getNetworkCapabilities(it) }
                    caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
                }.getOrDefault(false)
                isBluetoothOn = runCatching {
                    bm?.adapter?.isEnabled == true
                }.getOrDefault(false)
                delay(4_000L)
            }
        }
    }

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), elevated = true)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(HeadunitRadii.small))
                .clickable(role = Role.Button) {
                    openIntentSafe(context, Intent(Settings.ACTION_WIFI_SETTINGS))
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = if (isWifiConnected) "Wi-Fi Terhubung" else "Wi-Fi Mati",
                tint = if (isWifiConnected) colors.accent else colors.secondaryText.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(HeadunitRadii.small))
                .clickable(role = Role.Button) {
                    openIntentSafe(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isBluetoothOn) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                contentDescription = if (isBluetoothOn) "Bluetooth Aktif" else "Bluetooth Mati",
                tint = if (isBluetoothOn) colors.accent else colors.secondaryText.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun ParkingQuickButton(
    onClick: () -> Unit,
    hasSavedSpot: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalHeadunitColors.current
    Box(
        modifier = modifier
            .size(44.dp)
            .liquidGlass(
                shape = RoundedCornerShape(HeadunitRadii.small),
                elevated = !hasSavedSpot,
                accentTint = if (hasSavedSpot) colors.accent else null,
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.LocalParking,
            contentDescription = "Lokasi Parkir",
            tint = if (hasSavedSpot) colors.accent else colors.secondaryText,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
fun RamDetailDialog(
    usedPercent: Int,
    usedGb: Float,
    totalGb: Float,
    protectedPackages: Set<String> = emptySet(),
    onRefreshRam: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalHeadunitColors.current
    val scope = rememberCoroutineScope()
    var isCleaning by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<String?>(null) }

    val barColor = when {
        usedPercent >= 85 -> colors.danger
        usedPercent >= 70 -> colors.warning
        else -> colors.accent
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Memory, contentDescription = null, tint = barColor)
                Text("Kondisi RAM", color = colors.primaryText, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = String.format(Locale.US, "Terpakai: %.2f / %.2f GB (%d%%)", usedGb, totalGb, usedPercent),
                    color = colors.primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                LinearProgressIndicator(
                    progress = { (usedPercent / 100f).coerceIn(0f, 1f) },
                    color = barColor,
                    trackColor = colors.cardBorder.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
                lastResult?.let { result ->
                    Text(text = result, color = colors.success, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), accentTint = colors.accent)
                        .clickable(enabled = !isCleaning, role = Role.Button) {
                            isCleaning = true
                            scope.launch {
                                val (killedCount, freedMb) = cleanBackgroundProcesses(context, protectedPackages)
                                isCleaning = false
                                onRefreshRam()
                                lastResult = when {
                                    freedMb > 0 -> "Selesai: ~$freedMb MB RAM dibebaskan ($killedCount proses background)."
                                    killedCount > 0 -> "Selesai: $killedCount proses background diminta berhenti."
                                    else -> "Tidak ada proses background berlebih saat ini."
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (isCleaning) "Membersihkan..." else "Bersihkan Background",
                        color = colors.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

private suspend fun cleanBackgroundProcesses(
    context: Context,
    protectedPackages: Set<String> = emptySet(),
): Pair<Int, Long> = withContext(Dispatchers.IO) {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return@withContext 0 to 0L
    val before = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem
    val myPkg = context.packageName
    val pm = context.packageManager
    val activeImePkg = runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')
    }.getOrNull()
    val effectiveProtected = buildSet {
        addAll(protectedPackages)
        if (!activeImePkg.isNullOrBlank()) add(activeImePkg)
    }

    val runningPackages = runCatching {
        am.runningAppProcesses
            .orEmpty()
            .filter { it.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED }
            .flatMap { it.pkgList.orEmpty().toList() }
            .toSet()
    }.getOrDefault(emptySet())

    val candidates = runCatching {
        pm.getInstalledApplications(0)
            .filter { appInfo ->
                val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isRunning = runningPackages.isEmpty() || appInfo.packageName in runningPackages
                !isSystemApp && isRunning && shouldKillBackgroundPackage(appInfo.packageName, myPkg, effectiveProtected)
            }
            .map { it.packageName }
    }.getOrDefault(emptyList())

    var count = 0
    for (pkg in candidates) {
        val ok = runCatching {
            am.killBackgroundProcesses(pkg)
            true
        }.getOrDefault(false)
        if (ok) count++
    }
    delay(250L)
    val after = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem
    val freedMb = ((after - before) / (1024L * 1024L)).coerceAtLeast(0L)
    count to freedMb
}

internal fun shouldKillBackgroundPackage(
    pkg: String,
    selfPackage: String,
    protectedPackages: Set<String>,
): Boolean {
    if (pkg == selfPackage || pkg in protectedPackages) return false
    val lower = pkg.lowercase(Locale.ROOT)
    val systemOrEssential = lower.startsWith("com.android.systemui") ||
        lower == "com.android.bluetooth" ||
        lower == "com.android.phone" ||
        lower.startsWith("com.android.providers.") ||
        lower.startsWith("com.sprd.") ||
        lower.startsWith("com.unisoc.") ||
        lower.startsWith("com.ts.") ||
        lower.startsWith("com.tw.") ||
        lower.startsWith("com.syu.") ||
        lower.contains("google.android.gms") ||
        lower == "com.google.android.apps.maps" ||
        lower == "com.waze" ||
        lower == "com.spotify.music" ||
        lower == "com.google.android.apps.youtube.music" ||
        lower == "com.apple.android.music" ||
        lower.contains("zlink") ||
        lower.contains("tlink") ||
        lower.contains("carletter") ||
        lower.contains("navradio")
    return !systemOrEssential
}

@Composable
fun QuickDimBrightnessDialog(
    isNightDimmed: Boolean,
    onToggleNightDim: () -> Unit,
    onEnterClockScreensaver: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = LocalHeadunitColors.current
    var canWrite by remember { mutableStateOf(Settings.System.canWrite(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canWrite = Settings.System.canWrite(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var brightness by remember {
        val current = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 140)
        }.getOrDefault(140)
        mutableFloatStateOf(current.toFloat().coerceIn(10f, 255f))
    }
    var lastBrightnessWriteMs by remember { mutableStateOf(0L) }
    val applySystemBrightness: (Int) -> Unit = { target ->
        if (canWrite) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    target,
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        title = {
            Text("Layar & Kecerahan", color = colors.primaryText, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Night Dim Overlay", color = colors.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Redupkan kartu agar nyaman di malam hari", color = colors.secondaryText, fontSize = 12.sp)
                    }
                    Switch(checked = isNightDimmed, onCheckedChange = { onToggleNightDim() })
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Kecerahan Layar", color = colors.primaryText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("${((brightness / 255f) * 100).toInt()}%", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = brightness,
                        onValueChange = { value ->
                            brightness = value
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastBrightnessWriteMs >= 65L) {
                                lastBrightnessWriteMs = now
                                applySystemBrightness(value.toInt())
                            }
                        },
                        onValueChangeFinished = {
                            lastBrightnessWriteMs = SystemClock.elapsedRealtime()
                            applySystemBrightness(brightness.toInt())
                        },
                        valueRange = 10f..255f,
                        enabled = canWrite,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                        ),
                    )
                    if (!canWrite) {
                        TextButton(
                            onClick = {
                                openIntentSafe(
                                    context,
                                    Intent(
                                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                        Uri.parse("package:${context.packageName}"),
                                    ),
                                )
                            },
                        ) {
                            Text("Izinkan Ubah Kecerahan Sistem", color = colors.warning, fontSize = 12.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), elevated = true)
                        .clickable(role = Role.Button) {
                            onDismiss()
                            onEnterClockScreensaver()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Mode Jam / Screensaver Malam", color = colors.primaryText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
fun ParkingLocationDialog(
    telemetry: TelemetryState,
    onSavedStateChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalHeadunitColors.current
    var savedSpot by remember { mutableStateOf(loadParkingSpot(context)) }
    val timeFmt = remember { SimpleDateFormat("EEE, dd MMM · HH:mm", Locale.forLanguageTag("id-ID")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.LocalParking, contentDescription = null, tint = colors.accent)
                Text("Lokasi Parkir", color = colors.primaryText, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (savedSpot != null) {
                    val spot = savedSpot!!
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(HeadunitRadii.small))
                            .background(colors.accentSoft)
                            .border(0.75.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(HeadunitRadii.small))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Tersimpan: ${timeFmt.format(Date(spot.savedAtMillis))}",
                            color = colors.primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = String.format(Locale.US, "%.5f, %.5f", spot.latitude, spot.longitude),
                            color = colors.secondaryText,
                            fontSize = 12.sp,
                        )
                    }
                } else {
                    Text(
                        text = "Belum ada titik parkir yang tersimpan.",
                        color = colors.secondaryText,
                        fontSize = 14.sp,
                    )
                }

                val hasGps = telemetry.latitude != null && telemetry.longitude != null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), accentTint = colors.accent)
                        .clickable(enabled = hasGps, role = Role.Button) {
                            val lat = telemetry.latitude ?: return@clickable
                            val lon = telemetry.longitude ?: return@clickable
                            savedSpot = saveParkingSpot(context, lat, lon)
                            onSavedStateChanged(true)
                            Toast.makeText(context, "Lokasi parkir tersimpan", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.LocalParking, contentDescription = null, tint = if (hasGps) colors.accent else colors.secondaryText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (hasGps) "Simpan Posisi Sekarang" else "Menunggu Sinyal GPS...",
                        color = if (hasGps) colors.accent else colors.secondaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (savedSpot != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), elevated = true)
                                .clickable(role = Role.Button) {
                                    val spot = savedSpot ?: return@clickable
                                    val uri = Uri.parse("google.navigation:q=${spot.latitude},${spot.longitude}&mode=w")
                                    val intent = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
                                    if (intent.resolveActivity(context.packageManager) != null) {
                                        openIntentSafe(context, intent)
                                    } else {
                                        openIntentSafe(
                                            context,
                                            Intent(Intent.ACTION_VIEW, Uri.parse("geo:${spot.latitude},${spot.longitude}?q=${spot.latitude},${spot.longitude}(Parkir)")),
                                        )
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, contentDescription = null, tint = colors.primaryText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Navigasi", color = colors.primaryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .liquidGlass(shape = RoundedCornerShape(HeadunitRadii.small), elevated = true)
                                .clickable(role = Role.Button) {
                                    clearParkingSpot(context)
                                    savedSpot = null
                                    onSavedStateChanged(false)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = colors.danger, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
fun NightClockScreensaverOverlay(
    nowMillis: Long,
    weather: WeatherState,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        val insetsController = dialogWindow?.let { WindowCompat.getInsetsController(it, view) }
        insetsController?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            view.keepScreenOn = previous
            insetsController?.show(WindowInsetsCompat.Type.statusBars())
        }
    }
    val timeText = remember(nowMillis / 1000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEEE, dd MMMM", Locale.forLanguageTag("id-ID")).format(Date(nowMillis))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = timeText,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 112.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Text(
                text = dateText,
                color = Color.White.copy(alpha = 0.42f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
            )
            if (weather.isAvailable && weather.temperatureCelsius != null) {
                Text(
                    text = "${weather.temperatureCelsius}°C · ${weather.conditionLabel}",
                    color = Color.White.copy(alpha = 0.34f),
                    fontSize = 16.sp,
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "Ketuk layar untuk kembali",
                color = Color.White.copy(alpha = 0.22f),
                fontSize = 12.sp,
            )
        }
    }
}

fun hasSavedParkingSpot(context: Context): Boolean = loadParkingSpot(context) != null
