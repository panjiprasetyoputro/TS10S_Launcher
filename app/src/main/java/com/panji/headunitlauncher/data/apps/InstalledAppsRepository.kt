package com.panji.headunitlauncher.data.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class AppEntry(
    val packageName: String,
    val label: String,
    val activityName: String,
    val isTopwaySystem: Boolean,
)

object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun getOrLoad(context: Context, packageName: String, sizePx: Int = 96): ImageBitmap? {
        val key = "$packageName@$sizePx"
        cache.get(key)?.let { return it }
        val bitmap = runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(sizePx, sizePx).asImageBitmap()
        }.getOrNull() ?: return null
        cache.put(key, bitmap)
        return bitmap
    }

    fun evictPackage(packageName: String) {
        val prefix = "$packageName@"
        val keys = cache.snapshot().keys.filter { it.startsWith(prefix) }
        keys.forEach { cache.remove(it) }
    }
}

class InstalledAppsRepository(private val context: Context) {

    private val packageManager = context.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loadMutex = Mutex()
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _mappableApps = MutableStateFlow<List<AppEntry>>(emptyList())
    val mappableApps: StateFlow<List<AppEntry>> = _mappableApps.asStateFlow()

    private val _iconRevision = MutableStateFlow(0)
    val iconRevision: StateFlow<Int> = _iconRevision.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            intent?.data?.schemeSpecificPart?.let { pkg ->
                AppIconCache.evictPackage(pkg)
                _iconRevision.value++
            }
            scope.launch {
                loadApps()
            }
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(packageReceiver, filter)
        }
        receiverRegistered = true
    }

    fun unregisterPackageWatcher() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(packageReceiver) }
        receiverRegistered = false
    }

    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        loadMutex.withLock {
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
                        isTopwaySystem = isTopwayPackage(pkg),
                    )
                }
                .sortedBy { it.label.lowercase() }

            _apps.value = entries
            _mappableApps.value = buildMappableApps(entries, selfPkg)
            _isLoading.value = false
            entries
        }
    }

    private fun buildMappableApps(launcherEntries: List<AppEntry>, selfPkg: String): List<AppEntry> {
        val existingPkgs = launcherEntries.mapTo(mutableSetOf()) { it.packageName }
        val hiddenTopway = runCatching {
            packageManager.getInstalledApplications(0)
                .filter { appInfo ->
                    appInfo.packageName != selfPkg &&
                        appInfo.packageName !in existingPkgs &&
                        isTopwayPackage(appInfo.packageName) &&
                        hasExportedAccessibleActivity(appInfo)
                }
                .map { appInfo ->
                    val pkg = appInfo.packageName
                    AppEntry(
                        packageName = pkg,
                        label = packageManager.getApplicationLabel(appInfo)?.toString().orEmpty().ifBlank { pkg },
                        activityName = "",
                        isTopwaySystem = true,
                    )
                }
        }.getOrDefault(emptyList())
        return (launcherEntries + hiddenTopway).sortedBy { it.label.lowercase() }
    }

    private fun hasExportedAccessibleActivity(appInfo: ApplicationInfo): Boolean {
        return runCatching {
            val pkgInfo = packageManager.getPackageInfo(appInfo.packageName, PackageManager.GET_ACTIVITIES)
            pkgInfo.activities?.any { it.exported && it.permission == null } == true
        }.getOrDefault(false)
    }

    suspend fun queryExportedActivities(packageName: String): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            val pkgInfo = packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
            pkgInfo.activities
                ?.filter { it.exported && it.permission == null }
                ?.map { it.name }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    companion object {
        internal fun isTopwayPackage(pkg: String): Boolean {
            return pkg.startsWith("com.ts.") ||
                pkg.startsWith("com.tw.") ||
                pkg.startsWith("com.syu.") ||
                pkg.startsWith("com.zjinnova.") ||
                pkg.contains("zlink", ignoreCase = true) ||
                pkg.contains("tlink", ignoreCase = true)
        }
    }
}
