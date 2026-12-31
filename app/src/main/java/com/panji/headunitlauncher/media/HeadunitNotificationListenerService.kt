package com.panji.headunitlauncher.media

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import com.panji.headunitlauncher.data.navigation.DriverNotificationRepository
import com.panji.headunitlauncher.data.navigation.NavigationStateRepository

/**
 * Observes active media sessions via MediaSessionManager and active turn-by-turn
 * navigation notifications from Google Maps / Waze.
 */
class HeadunitNotificationListenerService : NotificationListenerService() {

    private val iconCacheLock = Any()
    private var lastIconKey: String? = null
    private var lastIconBitmap: Bitmap? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val active = activeNotifications ?: return@runCatching
            val navNotif = selectBestNavigationNotification(active)
            if (navNotif != null) {
                pushNavNotification(navNotif)
            } else {
                clearIconCache()
                NavigationStateRepository.clear()
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed to sync active notifications", error)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        runCatching {
            if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return@runCatching
            if (!isNavPackage(sbn.packageName)) {
                if (!sbn.isOngoing) {
                    val extras = sbn.notification.extras
                    val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                    val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    DriverNotificationRepository.onNotificationPosted(sbn.packageName, title, text)
                }
                return@runCatching
            }

            val best = runCatching {
                activeNotifications?.let { list ->
                    selectBestNavigationNotification(list.filter { it.packageName == sbn.packageName }.toTypedArray())
                }
            }.getOrNull() ?: sbn

            pushNavNotification(best)
        }.onFailure { error ->
            Log.w(TAG, "Failed to process posted notification from ${sbn.packageName}", error)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        runCatching {
            if (isNavPackage(sbn.packageName)) {
                val stillActive = runCatching {
                    activeNotifications?.let { list ->
                        selectBestNavigationNotification(list.filter { it.packageName == sbn.packageName }.toTypedArray())
                    }
                }.getOrNull()

                if (stillActive != null) {
                    pushNavNotification(stillActive)
                } else {
                    clearIconCache()
                    NavigationStateRepository.clearIfPackageMatches(sbn.packageName)
                }
            }
        }.onFailure { error ->
            Log.w(TAG, "Failed to process removed notification from ${sbn.packageName}", error)
        }
    }

    private fun clearIconCache() {
        synchronized(iconCacheLock) {
            lastIconKey = null
            lastIconBitmap = null
        }
    }

    private fun pushNavNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val parsed = NavigationStateRepository.parseNavigationNotification(
            packageName = sbn.packageName,
            category = sbn.notification.category,
            isOngoing = sbn.isOngoing,
            title = title,
            text = text,
            subText = subText,
        ) ?: return

        val iconBitmap = extractManeuverBitmap(sbn.packageName, sbn.notification, parsed.instruction)

        NavigationStateRepository.updateFromNotification(
            packageName = sbn.packageName,
            category = sbn.notification.category,
            isOngoing = sbn.isOngoing,
            title = title,
            text = text,
            subText = subText,
            maneuverIcon = iconBitmap,
        )
    }

    private fun extractManeuverBitmap(packageName: String, notification: Notification, title: String?): Bitmap? {
        val largeIcon = notification.getLargeIcon()
        val iconObj = largeIcon ?: notification.smallIcon
        val key = buildResourceIconCacheKey(
            packageName = packageName,
            iconType = iconObj?.type,
            resPackageProvider = { iconObj?.resPackage },
            resIdProvider = { iconObj?.resId },
            title = title,
        )
        synchronized(iconCacheLock) {
            val cached = lastIconBitmap
            if (key != null && key == lastIconKey && cached != null && !cached.isRecycled) {
                return cached
            }
        }
        val bitmap = runCatching {
            val large = largeIcon?.loadDrawable(this)?.toBitmap(128, 128, Bitmap.Config.ARGB_8888)
            large ?: notification.smallIcon?.loadDrawable(this)?.toBitmap(96, 96, Bitmap.Config.ARGB_8888)
        }.getOrNull()
        synchronized(iconCacheLock) {
            val cached = lastIconBitmap
            if (
                key == null &&
                bitmap != null &&
                cached != null &&
                !cached.isRecycled &&
                runCatching { cached.sameAs(bitmap) }.getOrDefault(false)
            ) {
                return cached
            }
            lastIconKey = key
            lastIconBitmap = bitmap
            return bitmap
        }
    }

    private fun isNavPackage(packageName: String): Boolean =
        packageName == "com.google.android.apps.maps" || packageName == "com.waze"

    private fun selectBestNavigationNotification(notifications: Array<StatusBarNotification>): StatusBarNotification? {
        val candidates = notifications.filter {
            isNavPackage(it.packageName) &&
                it.isOngoing &&
                (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0
        }
        if (candidates.isEmpty()) return null
        return candidates.firstOrNull { it.notification.category == Notification.CATEGORY_NAVIGATION }
            ?: candidates.firstOrNull { sbn ->
                val text = sbn.notification.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                val title = sbn.notification.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                !text.contains("offline", ignoreCase = true) &&
                    !text.contains("download", ignoreCase = true) &&
                    !text.contains("mengunduh", ignoreCase = true) &&
                    !title.contains("offline", ignoreCase = true) &&
                    !title.contains("download", ignoreCase = true) &&
                    !title.contains("mengunduh", ignoreCase = true)
            }
    }

    companion object {
        private const val TAG = "HeadunitNotifListener"

        internal fun buildResourceIconCacheKey(
            packageName: String,
            iconType: Int?,
            resPackageProvider: () -> String?,
            resIdProvider: () -> Int?,
            title: String?,
        ): String? {
            if (iconType != Icon.TYPE_RESOURCE) return null
            val resPackage = runCatching { resPackageProvider() }.getOrNull().orEmpty()
            val resId = runCatching { resIdProvider() }.getOrNull() ?: return null
            return "$packageName|$iconType|$resPackage|$resId|${title.orEmpty()}"
        }
    }
}
