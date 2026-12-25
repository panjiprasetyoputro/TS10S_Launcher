package com.panji.headunitlauncher.data.theme

import android.content.Intent
import android.os.Bundle
import com.panji.headunitlauncher.data.prefs.ThemeMode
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
}
