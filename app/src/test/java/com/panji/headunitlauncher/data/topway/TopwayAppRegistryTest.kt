package com.panji.headunitlauncher.data.topway

import com.panji.headunitlauncher.data.prefs.LauncherPreferencesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TopwayAppRegistryTest {

    @Test
    fun `resolveFirstAvailable picks first matching candidate`() {
        val candidates = listOf(
            CandidateTarget("com.navradio.navradiopro"),
            CandidateTarget("com.ts.MainUI", "com.ts.RadioActivity"),
            CandidateTarget("com.ts.MainUI"),
        )

        val resolved = TopwayAppRegistry.resolveFirstAvailable(candidates) {
            it.packageName == "com.ts.MainUI" && it.activityClassName == "com.ts.RadioActivity"
        }

        assertEquals("com.ts.MainUI", resolved?.packageName)
        assertEquals("com.ts.RadioActivity", resolved?.activityClassName)
    }

    @Test
    fun `resolveFirstAvailable returns null when no candidate is available`() {
        val resolved = TopwayAppRegistry.resolveFirstAvailable(TopwaySlot.ZLINK_CARPLAY.defaultCandidates) { false }
        assertNull(resolved)
    }

    @Test
    fun `candidate target serialization round-trips package and activity`() {
        val withActivity = CandidateTarget("com.ts.MainUI", "com.ts.bt.BtMusicActivity")
        val raw = LauncherPreferencesRepository.serializeCandidateTarget(withActivity)
        assertEquals("com.ts.MainUI/com.ts.bt.BtMusicActivity", raw)
        assertEquals(withActivity, LauncherPreferencesRepository.parseCandidateTarget(raw))

        val packageOnly = CandidateTarget("com.zjinnova.zlink")
        val rawPkg = LauncherPreferencesRepository.serializeCandidateTarget(packageOnly)
        assertEquals("com.zjinnova.zlink", rawPkg)
        assertEquals(packageOnly, LauncherPreferencesRepository.parseCandidateTarget(rawPkg))
    }
}
