package com.panji.headunitlauncher.data.navigation

import android.app.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationStateRepositoryTest {

    @Test
    fun `parseNavigationNotification parses active Google Maps turn-by-turn notification`() {
        val state = NavigationStateRepository.parseNavigationNotification(
            packageName = "com.google.android.apps.maps",
            category = Notification.CATEGORY_NAVIGATION,
            isOngoing = true,
            title = "200 m • Belok kanan",
            text = "Jl. Jenderal Sudirman • 12 mnt (4.2 km)",
            subText = "09:15 tiba",
        )

        assertNotNull(state)
        assertTrue(state!!.isNavigating)
        assertEquals("200 m • Belok kanan", state.instruction)
        assertEquals("Jl. Jenderal Sudirman • 12 mnt (4.2 km)", state.etaOrDistance)
        assertEquals("09:15 tiba", state.subInfo)
    }

    @Test
    fun `parseNavigationNotification ignores non-ongoing and offline download notifications`() {
        assertNull(
            NavigationStateRepository.parseNavigationNotification(
                packageName = "com.google.android.apps.maps",
                category = Notification.CATEGORY_NAVIGATION,
                isOngoing = false,
                title = "200 m • Belok kanan",
                text = "Jl. Sudirman",
                subText = null,
            ),
        )
        assertNull(
            NavigationStateRepository.parseNavigationNotification(
                packageName = "com.google.android.apps.maps",
                category = null,
                isOngoing = true,
                title = "Downloading offline maps",
                text = "50%",
                subText = null,
            ),
        )
    }

    @Test
    fun `parseNavigationNotification ignores unrelated packages`() {
        assertNull(
            NavigationStateRepository.parseNavigationNotification(
                packageName = "com.spotify.music",
                category = Notification.CATEGORY_TRANSPORT,
                isOngoing = true,
                title = "Song Title",
                text = "Artist",
                subText = null,
            ),
        )
    }

    @Test
    fun `parseNavigationNotification filters Indonesian mengunduh in text and supports Waze`() {
        assertNull(
            NavigationStateRepository.parseNavigationNotification(
                packageName = "com.google.android.apps.maps",
                category = null,
                isOngoing = true,
                title = "Google Maps",
                text = "Mengunduh peta offline... 45%",
                subText = null,
            ),
        )

        val waze = NavigationStateRepository.parseNavigationNotification(
            packageName = "com.waze",
            category = Notification.CATEGORY_NAVIGATION,
            isOngoing = true,
            title = "500 m • Lurus terus",
            text = "Tol Jagorawi",
            subText = "10:20",
        )
        assertNotNull(waze)
        assertEquals("com.waze", waze!!.packageName)
        NavigationStateRepository.updateFromNotification(
            packageName = "com.waze",
            category = Notification.CATEGORY_NAVIGATION,
            isOngoing = true,
            title = "500 m • Lurus terus",
            text = "Tol Jagorawi",
            subText = "10:20",
            maneuverIcon = null,
        )
        NavigationStateRepository.clearIfPackageMatches("com.google.android.apps.maps")
        assertTrue(NavigationStateRepository.navigationState.value.isNavigating)
        NavigationStateRepository.clearIfPackageMatches("com.waze")
        assertEquals(false, NavigationStateRepository.navigationState.value.isNavigating)
    }
}
