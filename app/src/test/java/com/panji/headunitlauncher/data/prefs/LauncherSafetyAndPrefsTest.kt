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
}
