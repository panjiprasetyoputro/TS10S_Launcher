package com.panji.headunitlauncher.data.prefs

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
        assertTrue(shouldKillBackgroundPackage("com.example.unusedapp", self, active))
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
}
