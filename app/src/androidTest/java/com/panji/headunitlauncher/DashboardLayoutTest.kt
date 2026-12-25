package com.panji.headunitlauncher

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.panji.headunitlauncher.data.prefs.DashboardMode
import com.panji.headunitlauncher.data.prefs.DockPosition
import com.panji.headunitlauncher.data.prefs.LauncherPreferences
import com.panji.headunitlauncher.data.prefs.ThemeMode
import com.panji.headunitlauncher.ui.HeadunitUiState
import com.panji.headunitlauncher.ui.dashboard.DashboardScreen
import com.panji.headunitlauncher.ui.theme.HeadunitLauncherTheme
import org.junit.Rule
import org.junit.Test

class DashboardLayoutTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun enthusiastDashboardRendersAt1280x720WithBottomDock() {
        val state = HeadunitUiState(
            preferences = LauncherPreferences(
                dashboardMode = DashboardMode.ENTHUSIAST,
                dockPosition = DockPosition.BOTTOM,
                themeMode = ThemeMode.DARK,
            ),
        )
        composeTestRule.setContent {
            HeadunitLauncherTheme(
                themeMode = state.preferences.themeMode,
                accentPreset = state.preferences.accentColor,
            ) {
                Box(modifier = Modifier.size(width = 1280.dp, height = 720.dp)) {
                    DashboardScreen(
                        uiState = state,
                        onToggleDashboardMode = {},
                        onResetTrip = {},
                        onResetTripB = {},
                        onMediaPlayPause = {},
                        onMediaNext = {},
                        onMediaPrevious = {},
                        onSkipToQueueItem = {},
                        onOpenActiveMediaApp = {},
                        onOpenNotificationAccess = {},
                        onRequestLocationPermission = {},
                        onOpenLocationSettings = {},
                        onLaunchTopwaySlot = {},
                        onLaunchPackage = { true },
                        onRefreshWeather = {},
                        onToggleNightDim = {},
                    )
                }
            }
        }
        composeTestRule.onNodeWithText("ERTIGA").assertIsDisplayed()
        composeTestRule.onNodeWithText("Enthusiast").assertIsDisplayed()
    }
}
