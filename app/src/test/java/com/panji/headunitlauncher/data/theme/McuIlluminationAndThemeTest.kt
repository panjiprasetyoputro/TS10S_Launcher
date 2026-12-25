package com.panji.headunitlauncher.data.theme

import android.content.Intent
import android.os.Bundle
import com.panji.headunitlauncher.data.prefs.ThemeMode
import com.panji.headunitlauncher.ui.theme.computeSunriseSunsetHours
import com.panji.headunitlauncher.ui.theme.resolveIsDark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class McuIlluminationAndThemeTest {

    @Test
    fun `resolveIsDark respects DARK, LIGHT, and AUTO_MCU modes`() {
        assertTrue(resolveIsDark(ThemeMode.DARK, isMcuHeadlightNight = false))
        assertTrue(resolveIsDark(ThemeMode.DARK, isMcuHeadlightNight = true))
        assertFalse(resolveIsDark(ThemeMode.LIGHT, isMcuHeadlightNight = false))
        assertFalse(resolveIsDark(ThemeMode.LIGHT, isMcuHeadlightNight = true))
        assertTrue(resolveIsDark(ThemeMode.AUTO_MCU, isMcuHeadlightNight = true))
        assertFalse(resolveIsDark(ThemeMode.AUTO_MCU, isMcuHeadlightNight = false))
    }

    @Test
    fun `parseIlluminationIntent returns null when extras missing`() {
        val intent = Intent("com.tw.ill")
        assertNull(McuIlluminationRepository.parseIlluminationIntent(intent))
    }

    @Test
    fun `parseIlluminationIntent handles empty bundle cleanly`() {
        val intent = Intent("com.tw.ill").apply {
            putExtras(Bundle())
        }
        assertNull(McuIlluminationRepository.parseIlluminationIntent(intent))
        assertEquals(ThemeMode.AUTO_MCU, ThemeMode.valueOf("AUTO_MCU"))
    }

    @Test
    fun `computeSunriseSunsetHours returns reasonable Jakarta times`() {
        val result = computeSunriseSunsetHours(
            latitude = -6.2,
            longitude = 106.8,
            dayOfYear = 172,
            tzOffsetHours = 7.0,
        )
        assertTrue(result != null)
        val (sunrise, sunset) = result!!
        assertTrue("Sunrise should be ~5.5-6.5, got $sunrise", sunrise in 5.0..6.8)
        assertTrue("Sunset should be ~17.5-18.8, got $sunset", sunset in 17.2..19.0)
    }
}
