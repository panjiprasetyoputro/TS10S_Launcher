package com.panji.headunitlauncher.data.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherRepositoryTest {

    @Test
    fun `parseOpenMeteoJson parses valid response`() {
        val json = """
            {
              "current": {
                "temperature_2m": 29.6,
                "weather_code": 2,
                "is_day": 1
              }
            }
        """.trimIndent()
        val info = WeatherRepository.parseOpenMeteoJson(json)
        assertNotNull(info)
        assertEquals(30, info!!.temperatureCelsius)
        assertEquals(2, info.weatherCode)
        assertTrue(info.isDay)
    }

    @Test
    fun `parseOpenMeteoJson handles night and invalid json`() {
        val nightJson = """{"current":{"temperature_2m":24.2,"weather_code":61,"is_day":0}}"""
        val nightInfo = WeatherRepository.parseOpenMeteoJson(nightJson)
        assertNotNull(nightInfo)
        assertEquals(24, nightInfo!!.temperatureCelsius)
        assertFalse(nightInfo.isDay)

        assertNull(WeatherRepository.parseOpenMeteoJson("not json"))
    }

    @Test
    fun `mapWeatherCode maps WMO codes to Indonesian labels`() {
        assertEquals(WeatherCondition.CLEAR to "Cerah", WeatherRepository.mapWeatherCode(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY to "Cerah Berawan", WeatherRepository.mapWeatherCode(2))
        assertEquals(WeatherCondition.RAIN to "Hujan", WeatherRepository.mapWeatherCode(63))
        assertEquals(WeatherCondition.STORM to "Badai Petir", WeatherRepository.mapWeatherCode(95))
    }

    @Test
    fun `parseOpenMeteoJson extracts extended fields and negative temperatures`() {
        val json = """
            {
              "current": {
                "temperature_2m": -1.6,
                "apparent_temperature": -4.2,
                "relative_humidity_2m": 82,
                "wind_speed_10m": 18.7,
                "weather_code": 3,
                "is_day": 0
              },
              "hourly": {
                "precipitation_probability": [10, 65, 30]
              }
            }
        """.trimIndent()
        val info = WeatherRepository.parseOpenMeteoJson(json)
        assertNotNull(info)
        assertEquals(-2, info!!.temperatureCelsius)
        assertEquals(-4, info.feelsLikeCelsius)
        assertEquals(82, info.humidityPercent)
        assertEquals(19, info.windSpeedKmh)
        assertEquals(65, info.rainChancePercent)
        assertFalse(info.isDay)
    }

    @Test
    fun `haversineDistanceKm detects city-level jump`() {
        // Jakarta to Bandung ~120 km
        val dist = WeatherRepository.haversineDistanceKm(-6.2088, 106.8456, -6.9175, 107.6191)
        assertTrue(dist > 100.0 && dist < 140.0)
    }
}
