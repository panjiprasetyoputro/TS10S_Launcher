package com.panji.headunitlauncher.data.navigation

import android.app.Notification
import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NavigationUiState(
    val isNavigating: Boolean = false,
    val packageName: String? = null,
    val maneuverIcon: Bitmap? = null,
    val instruction: String = "",
    val etaOrDistance: String = "",
    val subInfo: String = "",
)

object NavigationStateRepository {

    private val _navigationState = MutableStateFlow(NavigationUiState())
    val navigationState: StateFlow<NavigationUiState> = _navigationState.asStateFlow()

    fun updateFromNotification(
        packageName: String,
        category: String?,
        isOngoing: Boolean,
        title: String?,
        text: String?,
        subText: String?,
        maneuverIcon: Bitmap?,
    ) {
        val parsed = parseNavigationNotification(
            packageName = packageName,
            category = category,
            isOngoing = isOngoing,
            title = title,
            text = text,
            subText = subText,
        )
        if (parsed != null) {
            _navigationState.value = parsed.copy(maneuverIcon = maneuverIcon)
        }
    }

    fun clearIfPackageMatches(packageName: String) {
        if (_navigationState.value.packageName == packageName) {
            _navigationState.value = NavigationUiState()
        }
    }

    fun clear() {
        _navigationState.value = NavigationUiState()
    }

    internal fun parseNavigationNotification(
        packageName: String,
        category: String?,
        isOngoing: Boolean,
        title: String?,
        text: String?,
        subText: String?,
    ): NavigationUiState? {
        val isSupportedNavApp = packageName == "com.google.android.apps.maps" ||
            packageName == "com.waze"
        if (!isSupportedNavApp || !isOngoing) return null

        val cleanTitle = title?.trim().orEmpty()
        val cleanText = text?.trim().orEmpty()
        val cleanSub = subText?.trim().orEmpty()

        // Ignore non-navigation ongoing notifications such as offline map downloads
        val isExplicitNav = category == Notification.CATEGORY_NAVIGATION
        if (!isExplicitNav && cleanTitle.isBlank()) return null
        if (!isExplicitNav && isDownloadOrOfflineNoise(cleanTitle, cleanText)) {
            return null
        }

        if (cleanTitle.isBlank() && cleanText.isBlank()) return null

        return NavigationUiState(
            isNavigating = true,
            packageName = packageName,
            instruction = cleanTitle.ifBlank { cleanText },
            etaOrDistance = if (cleanTitle.isNotBlank()) cleanText else cleanSub,
            subInfo = if (cleanTitle.isNotBlank()) cleanSub else "",
        )
    }

    private fun isDownloadOrOfflineNoise(title: String, text: String): Boolean {
        val keywords = listOf("offline", "download", "mengunduh")
        return keywords.any { kw ->
            title.contains(kw, ignoreCase = true) || text.contains(kw, ignoreCase = true)
        }
    }
}
