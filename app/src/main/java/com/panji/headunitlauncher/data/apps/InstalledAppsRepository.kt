package com.panji.headunitlauncher.data.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class AppEntry(
    val packageName: String,
    val label: String,
    val activityName: String,
    val icon: Drawable?,
    val isTopwaySystem: Boolean,
)

class InstalledAppsRepository(private val context: Context) {

    private val packageManager = context.packageManager
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            loadAppsAsync()
        }
    }
    private var receiverRegistered = false

    fun registerPackageWatcher() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        context.registerReceiver(packageReceiver, filter)
        receiverRegistered = true
    }

    fun unregisterPackageWatcher() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(packageReceiver) }
        receiverRegistered = false
    }

    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val selfPkg = context.packageName

        val entries = resolved
            .filter { it.activityInfo.packageName != selfPkg }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                AppEntry(
                    packageName = pkg,
                    label = info.loadLabel(packageManager)?.toString().orEmpty().ifBlank { pkg },
                    activityName = info.activityInfo.name,
                    icon = runCatching { info.loadIcon(packageManager) }.getOrNull(),
                    isTopwaySystem = pkg.startsWith("com.ts.") ||
                        pkg.startsWith("com.tw.") ||
                        pkg.contains("zlink", ignoreCase = true),
                )
            }
            .sortedBy { it.label.lowercase() }

        _apps.value = entries
        _isLoading.value = false
        entries
    }

    private fun loadAppsAsync() {
        // Triggered from BroadcastReceiver; callers observing apps flow will refresh on next coroutine load
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val selfPkg = context.packageName
        _apps.value = resolved
            .filter { it.activityInfo.packageName != selfPkg }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                AppEntry(
                    packageName = pkg,
                    label = info.loadLabel(packageManager)?.toString().orEmpty().ifBlank { pkg },
                    activityName = info.activityInfo.name,
                    icon = runCatching { info.loadIcon(packageManager) }.getOrNull(),
                    isTopwaySystem = pkg.startsWith("com.ts.") ||
                        pkg.startsWith("com.tw.") ||
                        pkg.contains("zlink", ignoreCase = true),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun queryExportedActivities(packageName: String): List<String> {
        return runCatching {
            val pkgInfo = packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
            pkgInfo.activities
                ?.filter { it.exported }
                ?.map { it.name }
                .orEmpty()
        }.getOrDefault(emptyList())
    }
}
