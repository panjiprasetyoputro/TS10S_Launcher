package com.panji.headunitlauncher.data.telemetry

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class GpsStatus {
    PERMISSION_DENIED,
    DISABLED,
    SEARCHING,
    LOCKED,
}

data class TripMemorySnapshot(
    val tripADistanceMeters: Float = 0f,
    val tripADurationSeconds: Long = 0L,
    val tripAMaxSpeedKmh: Float = 0f,
    val tripBDistanceMeters: Float = 0f,
    val tripBDurationSeconds: Long = 0L,
    val tripBMaxSpeedKmh: Float = 0f,
)

interface TripMemoryStore {
    fun load(): TripMemorySnapshot
    fun save(snapshot: TripMemorySnapshot)
    fun clearTripA()
    fun clearTripB()
}

class SharedPreferencesTripMemoryStore(context: Context) : TripMemoryStore {
    private val prefs = context.getSharedPreferences("trip_memory_prefs", Context.MODE_PRIVATE)

    override fun load(): TripMemorySnapshot {
        val legacyDist = prefs.getFloat(KEY_LEGACY_DISTANCE, 0f).coerceAtLeast(0f)
        val legacyDur = prefs.getLong(KEY_LEGACY_DURATION, 0L).coerceAtLeast(0L)
        val legacyMax = prefs.getFloat(KEY_LEGACY_MAX_SPEED, 0f).coerceAtLeast(0f)
        return TripMemorySnapshot(
            tripADistanceMeters = prefs.getFloat(KEY_A_DISTANCE, legacyDist).coerceAtLeast(0f),
            tripADurationSeconds = prefs.getLong(KEY_A_DURATION, legacyDur).coerceAtLeast(0L),
            tripAMaxSpeedKmh = prefs.getFloat(KEY_A_MAX_SPEED, legacyMax).coerceAtLeast(0f),
            tripBDistanceMeters = prefs.getFloat(KEY_B_DISTANCE, legacyDist).coerceAtLeast(0f),
            tripBDurationSeconds = prefs.getLong(KEY_B_DURATION, legacyDur).coerceAtLeast(0L),
            tripBMaxSpeedKmh = prefs.getFloat(KEY_B_MAX_SPEED, legacyMax).coerceAtLeast(0f),
        )
    }

    override fun save(snapshot: TripMemorySnapshot) {
        prefs.edit()
            .putFloat(KEY_A_DISTANCE, snapshot.tripADistanceMeters)
            .putLong(KEY_A_DURATION, snapshot.tripADurationSeconds)
            .putFloat(KEY_A_MAX_SPEED, snapshot.tripAMaxSpeedKmh)
            .putFloat(KEY_B_DISTANCE, snapshot.tripBDistanceMeters)
            .putLong(KEY_B_DURATION, snapshot.tripBDurationSeconds)
            .putFloat(KEY_B_MAX_SPEED, snapshot.tripBMaxSpeedKmh)
            .apply()
    }

    override fun clearTripA() {
        prefs.edit()
            .putFloat(KEY_A_DISTANCE, 0f)
            .putLong(KEY_A_DURATION, 0L)
            .putFloat(KEY_A_MAX_SPEED, 0f)
            .remove(KEY_LEGACY_DISTANCE)
            .remove(KEY_LEGACY_DURATION)
            .remove(KEY_LEGACY_MAX_SPEED)
            .apply()
    }

    override fun clearTripB() {
        prefs.edit()
            .putFloat(KEY_B_DISTANCE, 0f)
            .putLong(KEY_B_DURATION, 0L)
            .putFloat(KEY_B_MAX_SPEED, 0f)
            .apply()
    }

    private companion object {
        const val KEY_LEGACY_DISTANCE = "trip_distance_meters"
        const val KEY_LEGACY_DURATION = "trip_duration_seconds"
        const val KEY_LEGACY_MAX_SPEED = "trip_max_speed_kmh"
        const val KEY_A_DISTANCE = "trip_a_distance_meters"
        const val KEY_A_DURATION = "trip_a_duration_seconds"
        const val KEY_A_MAX_SPEED = "trip_a_max_speed_kmh"
        const val KEY_B_DISTANCE = "trip_b_distance_meters"
        const val KEY_B_DURATION = "trip_b_duration_seconds"
        const val KEY_B_MAX_SPEED = "trip_b_max_speed_kmh"
    }
}

data class TelemetryState(
    val speedKmh: Float = 0f,
    val maxSpeedKmh: Float = 0f,
    val bearingDegrees: Float = 0f,
    val compassCardinal: String = "N",
    val tripDistanceMeters: Float = 0f,
    val tripDurationSeconds: Long = 0L,
    val tripBDistanceMeters: Float = 0f,
    val tripBDurationSeconds: Long = 0L,
    val tripBMaxSpeedKmh: Float = 0f,
    val gpsStatus: GpsStatus = GpsStatus.SEARCHING,
    val accuracyMeters: Float? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

class GpsTelemetryRepository(
    private val context: Context,
    private val tripMemoryStore: TripMemoryStore = SharedPreferencesTripMemoryStore(context),
    private val elapsedRealtimeMs: () -> Long = { SystemClock.elapsedRealtime() },
) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val initialTrip = tripMemoryStore.load()
    private val _telemetry = MutableStateFlow(
        TelemetryState(
            tripDistanceMeters = initialTrip.tripADistanceMeters,
            tripDurationSeconds = initialTrip.tripADurationSeconds,
            maxSpeedKmh = initialTrip.tripAMaxSpeedKmh,
            tripBDistanceMeters = initialTrip.tripBDistanceMeters,
            tripBDurationSeconds = initialTrip.tripBDurationSeconds,
            tripBMaxSpeedKmh = initialTrip.tripBMaxSpeedKmh,
        ),
    )
    val telemetry: StateFlow<TelemetryState> = _telemetry.asStateFlow()

    private var lastValidLocation: Location? = null
    private var lastLocationElapsedMs: Long = 0L
    private var isListening = false
    private var tripTimerJob: Job? = null
    private var baseTripADurationSeconds: Long = initialTrip.tripADurationSeconds
    private var baseTripBDurationSeconds: Long = initialTrip.tripBDurationSeconds
    private var tripStartElapsedMs: Long = elapsedRealtimeMs()

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocationUpdate(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) {
            if (provider == LocationManager.GPS_PROVIDER) {
                _telemetry.update { it.copy(gpsStatus = GpsStatus.SEARCHING) }
            }
        }

        override fun onProviderDisabled(provider: String) {
            if (provider == LocationManager.GPS_PROVIDER) {
                _telemetry.update { it.copy(gpsStatus = GpsStatus.DISABLED, speedKmh = 0f) }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasLocationPermission()) {
            _telemetry.update { it.copy(gpsStatus = GpsStatus.PERMISSION_DENIED) }
            return
        }
        if (isListening) return

        val gpsEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)

        _telemetry.update {
            it.copy(gpsStatus = if (gpsEnabled) GpsStatus.SEARCHING else GpsStatus.DISABLED)
        }

        runCatching {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                500L,
                0f,
                locationListener,
                Looper.getMainLooper(),
            )
            isListening = true
        }

        tripStartElapsedMs = elapsedRealtimeMs()
        startTripTimer()
    }

    fun stop() {
        if (isListening) {
            runCatching { locationManager.removeUpdates(locationListener) }
            isListening = false
        }
        tripTimerJob?.cancel()
        tripTimerJob = null
        baseTripADurationSeconds = _telemetry.value.tripDurationSeconds
        baseTripBDurationSeconds = _telemetry.value.tripBDurationSeconds
        tripStartElapsedMs = elapsedRealtimeMs()
        lastValidLocation = null
        persistTripMemory()
    }

    fun resetTrip() {
        baseTripADurationSeconds = 0L
        baseTripBDurationSeconds = _telemetry.value.tripBDurationSeconds
        tripStartElapsedMs = elapsedRealtimeMs()
        lastValidLocation = null
        _telemetry.update {
            it.copy(
                tripDistanceMeters = 0f,
                maxSpeedKmh = 0f,
                tripDurationSeconds = 0L,
            )
        }
        tripMemoryStore.clearTripA()
    }

    fun resetTripB() {
        baseTripADurationSeconds = _telemetry.value.tripDurationSeconds
        baseTripBDurationSeconds = 0L
        tripStartElapsedMs = elapsedRealtimeMs()
        lastValidLocation = null
        _telemetry.update {
            it.copy(
                tripBDistanceMeters = 0f,
                tripBMaxSpeedKmh = 0f,
                tripBDurationSeconds = 0L,
            )
        }
        tripMemoryStore.clearTripB()
    }

    private fun persistTripMemory() {
        val state = _telemetry.value
        tripMemoryStore.save(
            TripMemorySnapshot(
                tripADistanceMeters = state.tripDistanceMeters,
                tripADurationSeconds = state.tripDurationSeconds,
                tripAMaxSpeedKmh = state.maxSpeedKmh,
                tripBDistanceMeters = state.tripBDistanceMeters,
                tripBDurationSeconds = state.tripBDurationSeconds,
                tripBMaxSpeedKmh = state.tripBMaxSpeedKmh,
            ),
        )
    }

    private fun startTripTimer() {
        tripTimerJob?.cancel()
        tripTimerJob = scope.launch {
            var tickCount = 0
            while (true) {
                val nowElapsed = elapsedRealtimeMs()
                val elapsedSec = ((nowElapsed - tripStartElapsedMs) / 1000L).coerceAtLeast(0L)
                val totalA = baseTripADurationSeconds + elapsedSec
                val totalB = baseTripBDurationSeconds + elapsedSec
                val isStale = isFixStale(
                    currentStatus = _telemetry.value.gpsStatus,
                    lastFixElapsedMs = lastLocationElapsedMs,
                    nowElapsedMs = nowElapsed,
                )
                _telemetry.update { state ->
                    state.copy(
                        tripDurationSeconds = totalA,
                        tripBDurationSeconds = totalB,
                        speedKmh = if (isStale) 0f else state.speedKmh,
                        gpsStatus = if (isStale) GpsStatus.SEARCHING else state.gpsStatus,
                    )
                }
                tickCount++
                if (tickCount % 5 == 0) {
                    persistTripMemory()
                }
                delay(1000L)
            }
        }
    }

    private fun handleLocationUpdate(location: Location) {
        lastLocationElapsedMs = elapsedRealtimeMs()
        val rawSpeedKmh = if (location.hasSpeed()) location.speed * 3.6f else 0f
        val currentState = _telemetry.value
        val smoothedSpeed = smoothSpeedKmh(currentState.speedKmh, rawSpeedKmh)
        val bearing = if (location.hasBearing()) location.bearing else currentState.bearingDegrees
        val accuracy = if (location.hasAccuracy()) location.accuracy else null

        var addedDistance = 0f
        val prev = lastValidLocation
        if (prev != null && shouldAccumulateDistance(smoothedSpeed, accuracy)) {
            val delta = prev.distanceTo(location)
            if (delta in 0.5f..500f) {
                addedDistance = delta
            }
        }
        if (accuracy == null || accuracy <= MAX_ACCURACY_FOR_DISTANCE_M) {
            lastValidLocation = location
        }

        _telemetry.update { state ->
            state.copy(
                speedKmh = smoothedSpeed,
                maxSpeedKmh = maxOf(state.maxSpeedKmh, smoothedSpeed),
                bearingDegrees = bearing,
                compassCardinal = bearingToCardinal(bearing),
                tripDistanceMeters = state.tripDistanceMeters + addedDistance,
                tripBDistanceMeters = state.tripBDistanceMeters + addedDistance,
                tripBMaxSpeedKmh = maxOf(state.tripBMaxSpeedKmh, smoothedSpeed),
                gpsStatus = GpsStatus.LOCKED,
                accuracyMeters = accuracy,
                latitude = location.latitude,
                longitude = location.longitude,
            )
        }
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        private const val MAX_ACCURACY_FOR_DISTANCE_M = 25f
        private const val MIN_MOVING_SPEED_KMH = 1.5f
        private const val KMH_TO_MPH = 0.621371f
        internal const val GPS_STALE_TIMEOUT_MS = 6_000L

        internal fun isFixStale(
            currentStatus: GpsStatus,
            lastFixElapsedMs: Long,
            nowElapsedMs: Long,
            timeoutMs: Long = GPS_STALE_TIMEOUT_MS,
        ): Boolean {
            return currentStatus == GpsStatus.LOCKED &&
                lastFixElapsedMs > 0L &&
                (nowElapsedMs - lastFixElapsedMs) > timeoutMs
        }

        fun convertSpeed(speedKmh: Float, toMph: Boolean): Int {
            val value = if (toMph) speedKmh * KMH_TO_MPH else speedKmh
            return value.roundToInt().coerceAtLeast(0)
        }

        fun applySpeedOffset(speedKmh: Float, offsetKmh: Int): Float {
            if (speedKmh < 1.0f) return 0f
            return (speedKmh + offsetKmh).coerceAtLeast(0f)
        }

        fun smoothSpeedKmh(previousKmh: Float, newRawKmh: Float): Float {
            if (newRawKmh < 1.0f) return 0f
            return (previousKmh * 0.35f) + (newRawKmh * 0.65f)
        }

        fun shouldAccumulateDistance(speedKmh: Float, accuracyMeters: Float?): Boolean {
            if (speedKmh < MIN_MOVING_SPEED_KMH) return false
            if (accuracyMeters != null && accuracyMeters > MAX_ACCURACY_FOR_DISTANCE_M) return false
            return true
        }

        fun bearingToCardinal(bearingDegrees: Float): String {
            val normalized = ((bearingDegrees % 360f) + 360f) % 360f
            val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
            val index = ((normalized + 22.5f) / 45f).toInt() % 8
            return dirs[index]
        }

        fun formatTripDistance(meters: Float, useMiles: Boolean): String {
            return if (useMiles) {
                val miles = meters / 1609.344f
                String.format("%.1f mi", miles)
            } else {
                val km = meters / 1000f
                String.format("%.1f km", km)
            }
        }

        fun formatDuration(seconds: Long): String {
            val hrs = seconds / 3600
            val mins = (seconds % 3600) / 60
            return if (hrs > 0) String.format("%dh %02dm", hrs, mins) else String.format("%02dm", mins)
        }
    }
}
