package com.panji.headunitlauncher.data.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    STORM,
    UNKNOWN,
}

data class WeatherState(
    val temperatureCelsius: Int? = null,
    val feelsLikeCelsius: Int? = null,
    val humidityPercent: Int? = null,
    val windSpeedKmh: Int? = null,
    val rainChancePercent: Int? = null,
    val rainChance6hPercent: Int? = null,
    val rainChance12hPercent: Int? = null,
    val condition: WeatherCondition = WeatherCondition.UNKNOWN,
    val conditionLabel: String = "Cuaca",
    val isDay: Boolean = true,
    val updatedAtMillis: Long = 0L,
    val isAvailable: Boolean = false,
) {
    val hasRainAlert: Boolean
        get() = isAvailable && (
            condition == WeatherCondition.STORM ||
                condition == WeatherCondition.RAIN ||
                condition == WeatherCondition.DRIZZLE ||
                (rainChancePercent ?: 0) >= 60
            )
}

data class WeatherInfo(
    val temperatureCelsius: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val feelsLikeCelsius: Int? = null,
    val humidityPercent: Int? = null,
    val windSpeedKmh: Int? = null,
    val rainChancePercent: Int? = null,
    val rainChance6hPercent: Int? = null,
    val rainChance12hPercent: Int? = null,
)

class WeatherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE)
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _weather = MutableStateFlow(loadCachedWeather())
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private var refreshJob: Job? = null
    private val fetchMutex = Mutex()
    private var lastFetchMillis: Long = 0L
    private var lastFetchedCoords: Pair<Double, Double>? = null
    private var lastFetchUsedFallbackLocation: Boolean = false
    private var latestLat: Double? = null
    private var latestLon: Double? = null

    fun start() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            while (true) {
                maybeFetchWeather(force = false)
                delay(REFRESH_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        refreshJob?.cancel()
        refreshJob = null
    }

    fun updateLocation(latitude: Double?, longitude: Double?) {
        if (latitude == null || longitude == null) return
        val firstCoord = latestLat == null || latestLon == null
        latestLat = latitude
        latestLon = longitude
        val prevFetched = lastFetchedCoords
        val movedSignificantly = prevFetched == null ||
            haversineDistanceKm(prevFetched.first, prevFetched.second, latitude, longitude) > LOCATION_JUMP_REFRESH_KM
        if (firstCoord && (lastFetchUsedFallbackLocation || movedSignificantly)) {
            scope.launch { maybeFetchWeather(force = true) }
        }
    }

    fun forceRefresh() {
        scope.launch { maybeFetchWeather(force = true) }
    }

    private suspend fun maybeFetchWeather(force: Boolean) {
        if (!fetchMutex.tryLock()) return
        try {
            val now = System.currentTimeMillis()
            val (coords, usedFallback) = resolveCoordinatesWithSource() ?: return
            val prevFetched = lastFetchedCoords
            val movedSignificantly = prevFetched != null &&
                haversineDistanceKm(prevFetched.first, prevFetched.second, coords.first, coords.second) > LOCATION_JUMP_REFRESH_KM
            val bypassCooldown = force || movedSignificantly || (lastFetchUsedFallbackLocation && !usedFallback)
            if (!bypassCooldown && (now - lastFetchMillis) < MIN_FETCH_COOLDOWN_MS && _weather.value.isAvailable) {
                return
            }

            val info = withContext(Dispatchers.IO) {
                fetchFromOpenMeteo(coords.first, coords.second)
            } ?: return

            lastFetchMillis = now
            lastFetchedCoords = coords
            lastFetchUsedFallbackLocation = usedFallback

            val (condition, label) = mapWeatherCode(info.weatherCode)
            val newState = WeatherState(
                temperatureCelsius = info.temperatureCelsius,
                feelsLikeCelsius = info.feelsLikeCelsius,
                humidityPercent = info.humidityPercent,
                windSpeedKmh = info.windSpeedKmh,
                rainChancePercent = info.rainChancePercent,
                rainChance6hPercent = info.rainChance6hPercent,
                rainChance12hPercent = info.rainChance12hPercent,
                condition = condition,
                conditionLabel = label,
                isDay = info.isDay,
                updatedAtMillis = System.currentTimeMillis(),
                isAvailable = true,
            )
            _weather.value = newState
            saveCachedWeather(newState, info.weatherCode)
        } finally {
            fetchMutex.unlock()
        }
    }

    @SuppressLint("MissingPermission")
    private fun resolveCoordinatesWithSource(): Pair<Pair<Double, Double>, Boolean>? {
        val lat = latestLat
        val lon = latestLon
        if (lat != null && lon != null) return (lat to lon) to false

        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED && coarse != PackageManager.PERMISSION_GRANTED) {
            return null
        }

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        return best?.let { (it.latitude to it.longitude) to true }
    }

    private fun fetchFromOpenMeteo(lat: Double, lon: Double): WeatherInfo? {
        return runCatching {
            val urlString = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code,is_day" +
                "&hourly=precipitation_probability&forecast_hours=12&timezone=auto"
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
            }
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                parseOpenMeteoJson(body)
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun loadCachedWeather(): WeatherState {
        if (!prefs.contains(KEY_TEMP)) return WeatherState()
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        if (System.currentTimeMillis() - updatedAt > CACHE_MAX_AGE_MS) {
            return WeatherState()
        }
        val temp = prefs.getInt(KEY_TEMP, 0)
        val code = prefs.getInt(KEY_CODE, 0)
        val isDay = prefs.getBoolean(KEY_IS_DAY, true)
        val feelsLike = if (prefs.contains(KEY_FEELS_LIKE)) prefs.getInt(KEY_FEELS_LIKE, temp) else null
        val humidity = if (prefs.contains(KEY_HUMIDITY)) prefs.getInt(KEY_HUMIDITY, 0) else null
        val wind = if (prefs.contains(KEY_WIND)) prefs.getInt(KEY_WIND, 0) else null
        val rainChance = if (prefs.contains(KEY_RAIN_CHANCE)) prefs.getInt(KEY_RAIN_CHANCE, 0) else null
        val rainChance6h = if (prefs.contains(KEY_RAIN_CHANCE_6H)) prefs.getInt(KEY_RAIN_CHANCE_6H, 0) else null
        val rainChance12h = if (prefs.contains(KEY_RAIN_CHANCE_12H)) prefs.getInt(KEY_RAIN_CHANCE_12H, 0) else null
        val (condition, label) = mapWeatherCode(code)
        return WeatherState(
            temperatureCelsius = temp,
            feelsLikeCelsius = feelsLike,
            humidityPercent = humidity,
            windSpeedKmh = wind,
            rainChancePercent = rainChance,
            rainChance6hPercent = rainChance6h,
            rainChance12hPercent = rainChance12h,
            condition = condition,
            conditionLabel = label,
            isDay = isDay,
            updatedAtMillis = updatedAt,
            isAvailable = true,
        )
    }

    private fun saveCachedWeather(state: WeatherState, weatherCode: Int) {
        val temp = state.temperatureCelsius ?: return
        prefs.edit()
            .putInt(KEY_TEMP, temp)
            .putInt(KEY_CODE, weatherCode)
            .putBoolean(KEY_IS_DAY, state.isDay)
            .putLong(KEY_UPDATED_AT, state.updatedAtMillis)
            .apply {
                if (state.feelsLikeCelsius != null) putInt(KEY_FEELS_LIKE, state.feelsLikeCelsius) else remove(KEY_FEELS_LIKE)
                if (state.humidityPercent != null) putInt(KEY_HUMIDITY, state.humidityPercent) else remove(KEY_HUMIDITY)
                if (state.windSpeedKmh != null) putInt(KEY_WIND, state.windSpeedKmh) else remove(KEY_WIND)
                if (state.rainChancePercent != null) putInt(KEY_RAIN_CHANCE, state.rainChancePercent) else remove(KEY_RAIN_CHANCE)
                if (state.rainChance6hPercent != null) putInt(KEY_RAIN_CHANCE_6H, state.rainChance6hPercent) else remove(KEY_RAIN_CHANCE_6H)
                if (state.rainChance12hPercent != null) putInt(KEY_RAIN_CHANCE_12H, state.rainChance12hPercent) else remove(KEY_RAIN_CHANCE_12H)
            }
            .apply()
    }

    companion object {
        private const val MIN_FETCH_COOLDOWN_MS = 10 * 60 * 1000L
        private const val REFRESH_INTERVAL_MS = 20 * 60 * 1000L
        private const val CACHE_MAX_AGE_MS = 6 * 60 * 60 * 1000L
        internal const val LOCATION_JUMP_REFRESH_KM = 5.0

        internal fun haversineDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val earthRadiusKm = 6371.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return earthRadiusKm * c
        }

        private const val KEY_TEMP = "temp_c"
        private const val KEY_FEELS_LIKE = "feels_like_c"
        private const val KEY_HUMIDITY = "humidity_pct"
        private const val KEY_WIND = "wind_kmh"
        private const val KEY_RAIN_CHANCE = "rain_chance_pct"
        private const val KEY_RAIN_CHANCE_6H = "rain_chance_6h_pct"
        private const val KEY_RAIN_CHANCE_12H = "rain_chance_12h_pct"
        private const val KEY_CODE = "weather_code"
        private const val KEY_IS_DAY = "is_day"
        private const val KEY_UPDATED_AT = "updated_at"

        fun parseOpenMeteoJson(jsonString: String): WeatherInfo? {
            return runCatching {
                val currentIdx = jsonString.indexOf("\"current\"")
                if (currentIdx < 0) return null
                val openBrace = jsonString.indexOf('{', currentIdx)
                val closeBrace = jsonString.indexOf('}', openBrace)
                if (openBrace < 0 || closeBrace <= openBrace) return null
                val currentBlock = jsonString.substring(openBrace, closeBrace + 1)

                val tempMatch = Regex("\"temperature_2m\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)").find(currentBlock)
                    ?: return null
                val temp = tempMatch.groupValues[1].toDouble().roundToInt()

                val feelsLike = Regex("\"apparent_temperature\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)")
                    .find(currentBlock)?.groupValues?.get(1)?.toDoubleOrNull()?.roundToInt()
                val humidity = Regex("\"relative_humidity_2m\"\\s*:\\s*(\\d+(?:\\.\\d+)?)")
                    .find(currentBlock)?.groupValues?.get(1)?.toDoubleOrNull()?.roundToInt()
                val wind = Regex("\"wind_speed_10m\"\\s*:\\s*(\\d+(?:\\.\\d+)?)")
                    .find(currentBlock)?.groupValues?.get(1)?.toDoubleOrNull()?.roundToInt()
                val code = Regex("\"weather_code\"\\s*:\\s*(\\d+)")
                    .find(currentBlock)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val isDay = Regex("\"is_day\"\\s*:\\s*(\\d+)")
                    .find(currentBlock)?.groupValues?.get(1)?.toIntOrNull() != 0

                val hourlyRainList = Regex("\"precipitation_probability\"\\s*:\\s*\\[([^\\]]+)\\]")
                    .find(jsonString)
                    ?.groupValues?.get(1)
                    ?.split(",")
                    ?.mapNotNull { it.trim().toIntOrNull() }
                    .orEmpty()
                val rainChance = hourlyRainList.take(3).maxOrNull()
                val rainChance6h = hourlyRainList.take(6).maxOrNull()
                val rainChance12h = hourlyRainList.take(12).maxOrNull()

                WeatherInfo(
                    temperatureCelsius = temp,
                    weatherCode = code,
                    isDay = isDay,
                    feelsLikeCelsius = feelsLike,
                    humidityPercent = humidity,
                    windSpeedKmh = wind,
                    rainChancePercent = rainChance,
                    rainChance6hPercent = rainChance6h,
                    rainChance12hPercent = rainChance12h,
                )
            }.getOrNull()
        }

        fun mapWeatherCode(code: Int): Pair<WeatherCondition, String> {
            return when (code) {
                0 -> WeatherCondition.CLEAR to "Cerah"
                1, 2 -> WeatherCondition.PARTLY_CLOUDY to "Cerah Berawan"
                3 -> WeatherCondition.CLOUDY to "Berawan"
                45, 48 -> WeatherCondition.FOG to "Berkabut"
                51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE to "Gerimis"
                61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition.RAIN to "Hujan"
                95, 96, 99 -> WeatherCondition.STORM to "Badai Petir"
                else -> WeatherCondition.CLOUDY to "Berawan"
            }
        }
    }
}
