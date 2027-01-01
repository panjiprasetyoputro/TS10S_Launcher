package com.panji.headunitlauncher.data.prefs

import com.panji.headunitlauncher.data.apps.InstalledAppsRepository
import com.panji.headunitlauncher.data.topway.CandidateTarget
import com.panji.headunitlauncher.ui.dashboard.shouldKillBackgroundPackage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherSafetyAndPrefsTest {

    @Test
    fun `shouldKillBackgroundPackage protects active media, nav, and headunit packages`() {
        val self = "com.panji.headunitlauncher"
        val active = setOf("com.custom.musicplayer", "com.custom.nav")

        assertFalse(shouldKillBackgroundPackage(self, self, active))
        assertFalse(shouldKillBackgroundPackage("com.custom.musicplayer", self, active))
        assertFalse(shouldKillBackgroundPackage("com.custom.nav", self, active))
        assertFalse(shouldKillBackgroundPackage("com.spotify.music", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.google.android.apps.maps", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.waze", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.zjinnova.zlink", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.ts.MainUI", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.android.systemui", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.android.bluetooth", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.android.phone", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.unisoc.engineermode", self, emptySet()))
        assertFalse(shouldKillBackgroundPackage("com.sprd.logmanager", self, emptySet()))
        assertTrue(shouldKillBackgroundPackage("com.example.unusedapp", self, active))
    }

    @Test
    fun `isTopwayPackage detects Topway and Unisoc headunit packages`() {
        assertTrue(InstalledAppsRepository.isTopwayPackage("com.ts.MainUI"))
        assertTrue(InstalledAppsRepository.isTopwayPackage("com.tw.reverse"))
        assertTrue(InstalledAppsRepository.isTopwayPackage("com.syu.carlink"))
        assertTrue(InstalledAppsRepository.isTopwayPackage("com.zjinnova.zlink"))
        assertFalse(InstalledAppsRepository.isTopwayPackage("com.spotify.music"))
    }

    @Test
    fun `serialize and parse CandidateTarget round-trips cleanly`() {
        val pkgOnly = CandidateTarget("com.spotify.music")
        val encodedPkg = LauncherPreferencesRepository.serializeCandidateTarget(pkgOnly)
        assertEquals("com.spotify.music", encodedPkg)
        assertEquals(pkgOnly, LauncherPreferencesRepository.parseCandidateTarget(encodedPkg))

        val withActivity = CandidateTarget("com.ts.MainUI", "com.ts.main.radio.RadioMainActivity")
        val encodedAct = LauncherPreferencesRepository.serializeCandidateTarget(withActivity)
        assertEquals("com.ts.MainUI/com.ts.main.radio.RadioMainActivity", encodedAct)
        val parsed = LauncherPreferencesRepository.parseCandidateTarget(encodedAct)
        assertNotNull(parsed)
        assertEquals(withActivity, parsed)

        assertNull(LauncherPreferencesRepository.parseCandidateTarget(""))
    }

    @Test
    fun `all five BentoPalette entries resolve distinct dark and light tokens`() {
        val heroDarkColors = mutableSetOf<androidx.compose.ui.graphics.Color>()
        assertEquals(3, DashboardMode.entries.size)
        assertEquals(DashboardMode.SWISS_BENTO, DashboardMode.valueOf("SWISS_BENTO"))
        assertEquals(5, BentoPalette.entries.size)

        for (palette in BentoPalette.entries) {
            assertEquals(palette, BentoPalette.valueOf(palette.name))
            val dark = com.panji.headunitlauncher.ui.dashboard.resolveBentoPaletteTokens(palette, isDark = true)
            val light = com.panji.headunitlauncher.ui.dashboard.resolveBentoPaletteTokens(palette, isDark = false)
            assertTrue(dark.heroBg.alpha == 1f)
            assertTrue(light.heroBg.alpha == 1f)
            assertTrue(dark.heroInk != dark.heroBg)
            assertTrue(light.heroInk != light.heroBg)
            assertTrue(dark.mediaBtnInk != dark.mediaBtnBg)
            heroDarkColors.add(dark.heroBg)
        }
        assertEquals(5, heroDarkColors.size)
    }

    @Test
    fun `maintenance baseline math supports manual offset and Trip B reset reanchoring`() {
        // Default upgrade from v1.4.0 (baseline 0) matches Trip B
        assertEquals(320f, LauncherPreferencesRepository.drivenKmSince(320f, 0f), 0.001f)
        assertEquals(4680f, LauncherPreferencesRepository.remainingKm(5000, 320f, 0f) ?: -1f, 0.001f)

        // User sets "sudah jalan 2350 km" when Trip B is only 10 km -> negative baseline
        val baseline = LauncherPreferencesRepository.baselineForDrivenKm(10f, 2350f)
        assertEquals(-2340f, baseline, 0.001f)
        assertEquals(2350f, LauncherPreferencesRepository.drivenKmSince(10f, baseline), 0.001f)
        assertEquals(2650f, LauncherPreferencesRepository.remainingKm(5000, 10f, baseline) ?: -1f, 0.001f)

        // After driving 15 km more (Trip B = 25 km), driven increases accurately
        assertEquals(2365f, LauncherPreferencesRepository.drivenKmSince(25f, baseline), 0.001f)

        // Resetting Trip B re-anchors baseline so item progress is preserved
        val reanchored = LauncherPreferencesRepository.reanchorBaselineOnTripBReset(25f, baseline)
        assertEquals(-2365f, reanchored, 0.001f)
        assertEquals(2365f, LauncherPreferencesRepository.drivenKmSince(0f, reanchored), 0.001f)
        assertEquals(2415f, LauncherPreferencesRepository.drivenKmSince(50f, reanchored), 0.001f)

        // Resetting single item ("Baru ganti") anchors to current Trip B
        val resetBaseline = LauncherPreferencesRepository.baselineForDrivenKm(50f, 0f)
        assertEquals(0f, LauncherPreferencesRepository.drivenKmSince(50f, resetBaseline), 0.001f)
        assertEquals(30f, LauncherPreferencesRepository.drivenKmSince(80f, resetBaseline), 0.001f)

        // Disabled interval returns null; non-finite inputs sanitize safely
        assertNull(LauncherPreferencesRepository.remainingKm(0, 100f, 0f))
        assertEquals(0f, LauncherPreferencesRepository.drivenKmSince(Float.NaN, Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(4, MaintenanceItem.entries.size)
    }

    @Test
    fun `weather hasRainAlert triggers for drizzle, rain, storm, or high rain chance`() {
        val base = com.panji.headunitlauncher.data.weather.WeatherState(isAvailable = true)
        assertFalse(base.copy(isAvailable = false, condition = com.panji.headunitlauncher.data.weather.WeatherCondition.RAIN).hasRainAlert)
        assertFalse(base.copy(condition = com.panji.headunitlauncher.data.weather.WeatherCondition.CLOUDY, rainChancePercent = 30).hasRainAlert)
        assertTrue(base.copy(condition = com.panji.headunitlauncher.data.weather.WeatherCondition.DRIZZLE, rainChancePercent = 20).hasRainAlert)
        assertTrue(base.copy(condition = com.panji.headunitlauncher.data.weather.WeatherCondition.RAIN, rainChancePercent = 40).hasRainAlert)
        assertTrue(base.copy(condition = com.panji.headunitlauncher.data.weather.WeatherCondition.STORM, rainChancePercent = 50).hasRainAlert)
        assertTrue(base.copy(condition = com.panji.headunitlauncher.data.weather.WeatherCondition.CLOUDY, rainChancePercent = 60).hasRainAlert)
    }
}
