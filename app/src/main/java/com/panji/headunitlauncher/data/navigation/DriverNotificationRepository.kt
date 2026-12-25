package com.panji.headunitlauncher.data.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DriverBannerNotification(
    val id: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postedAtMillis: Long,
)

object DriverNotificationRepository {
    private val _latestBanner = MutableStateFlow<DriverBannerNotification?>(null)
    val latestBanner: StateFlow<DriverBannerNotification?> = _latestBanner.asStateFlow()

    private val _allowedPackages = MutableStateFlow<Set<String>>(emptySet())

    fun setAllowedPackages(packages: Set<String>) {
        _allowedPackages.value = packages
    }

    fun onNotificationPosted(
        packageName: String,
        title: String?,
        text: String?,
    ) {
        if (packageName !in _allowedPackages.value) return
        val cleanTitle = title?.trim().orEmpty()
        val cleanText = text?.trim().orEmpty()
        if (cleanTitle.isBlank() && cleanText.isBlank()) return
        val now = System.currentTimeMillis()
        _latestBanner.value = DriverBannerNotification(
            id = "$packageName|$now",
            packageName = packageName,
            title = cleanTitle.ifBlank { packageName.substringAfterLast('.') },
            text = cleanText.take(120),
            postedAtMillis = now,
        )
    }

    fun dismiss() {
        _latestBanner.value = null
    }
}
