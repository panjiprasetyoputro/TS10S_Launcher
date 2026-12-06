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

data class TelemetryState(
    val speedKmh: Float = 0f,
    val maxSpeedKmh: Float = 0f,
    val bearingDegrees: Float = 0f,
    val compassCardinal: String = "N",
    val tripDistanceMeters: Float = 0f,
    val tripDurationSeconds: Long = 0L,
    val gpsStatus: GpsStatus = GpsStatus.SEARCHING,
    val accuracyMeters: Float? = null,
)

class GpsTelemetryRepository(private val context: Context) {

    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _telemetry = MutableStateFlow(TelemetryState())
    val telemetry: StateFlow<TelemetryState> = _telemetry.asStateFlow()

    private var lastValidLocation: Location? = null
    private var isListening = false
    private var tripTimerJob: Job? = null
    private var tripStartMillis: Long = System.currentTimeMillis()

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

        startTripTimer()
    }

    fun stop() {
        if (isListening) {
            runCatching { locationManager.removeUpdates(locationListener) }
            isListening = false
        }
        tripTimerJob?.cancel()
        tripTimerJob = null
    }

    fun resetTrip() {
        tripStartMillis = System.currentTimeMillis()
        lastValidLocation = null
        _telemetry.update {
            it.copy(
                tripDistanceMeters = 0f,
                maxSpeedKmh = 0f,
                tripDurationSeconds = 0L,
            )
        }
    }

    private fun startTripTimer() {
        tripTimerJob?.cancel()
        tripTimerJob = scope.launch {
            while (true) {
                val elapsedSec = ((System.currentTimeMillis() - tripStartMillis) / 1000L).coerceAtLeast(0L)
                _telemetry.update { it.copy(tripDurationSeconds = elapsedSec) }
                delay(1000L)
            }
        }
    }

    private fun handleLocationUpdate(location: Location) {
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
                gpsStatus = GpsStatus.LOCKED,
                accuracyMeters = accuracy,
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

        fun convertSpeed(speedKmh: Float, toMph: Boolean): Int {
            val value = if (toMph) speedKmh * KMH_TO_MPH else speedKmh
            return value.roundToInt().coerceAtLeast(0)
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
