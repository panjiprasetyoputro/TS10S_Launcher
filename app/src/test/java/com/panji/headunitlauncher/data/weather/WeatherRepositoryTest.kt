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
}
