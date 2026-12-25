package com.panji.headunitlauncher.media

import android.app.Notification
import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import com.panji.headunitlauncher.data.navigation.DriverNotificationRepository
import com.panji.headunitlauncher.data.navigation.NavigationStateRepository

/**
 * Observes active media sessions via MediaSessionManager and active turn-by-turn
 * navigation notifications from Google Maps / Waze.
 */
class HeadunitNotificationListenerService : NotificationListenerService() {

    private var lastIconKey: String? = null
    private var lastIconBitmap: Bitmap? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val active = activeNotifications ?: return
            val navNotif = selectBestNavigationNotification(active)
            if (navNotif != null) {
                pushNavNotification(navNotif)
            } else {
                lastIconKey = null
                lastIconBitmap = null
                NavigationStateRepository.clear()
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (!isNavPackage(sbn.packageName)) {
            if (!sbn.isOngoing) {
                val extras = sbn.notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                DriverNotificationRepository.onNotificationPosted(sbn.packageName, title, text)
            }
            return
        }

        val best = runCatching {
            activeNotifications?.let { list ->
                selectBestNavigationNotification(list.filter { it.packageName == sbn.packageName }.toTypedArray())
            }
        }.getOrNull() ?: sbn

        pushNavNotification(best)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        if (isNavPackage(sbn.packageName)) {
            val stillActive = runCatching {
                activeNotifications?.let { list ->
                    selectBestNavigationNotification(list.filter { it.packageName == sbn.packageName }.toTypedArray())
                }
            }.getOrNull()

            if (stillActive != null) {
                pushNavNotification(stillActive)
            } else {
                lastIconKey = null
                lastIconBitmap = null
                NavigationStateRepository.clearIfPackageMatches(sbn.packageName)
            }
        }
    }

    private fun pushNavNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val iconBitmap = extractManeuverBitmap(sbn.packageName, sbn.notification, title)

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
        val iconObj = notification.getLargeIcon() ?: notification.smallIcon
        val key = "$packageName|${iconObj?.type}|${iconObj?.resId}|${title.orEmpty()}"
        if (key == lastIconKey && lastIconBitmap != null) {
            return lastIconBitmap
        }
        val bitmap = runCatching {
            val large = notification.getLargeIcon()?.loadDrawable(this)?.toBitmap(128, 128)
            large ?: notification.smallIcon?.loadDrawable(this)?.toBitmap(96, 96)
        }.getOrNull()
        lastIconKey = key
        lastIconBitmap = bitmap
        return bitmap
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
}
