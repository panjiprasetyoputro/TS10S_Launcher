package com.panji.headunitlauncher.media

import android.app.Notification
import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import com.panji.headunitlauncher.data.navigation.NavigationStateRepository

/**
 * Observes active media sessions via MediaSessionManager and active turn-by-turn
 * navigation notifications from Google Maps / Waze.
 */
class HeadunitNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val active = activeNotifications ?: return
            val navNotif = active.firstOrNull { isNavPackage(it.packageName) && it.isOngoing }
            if (navNotif != null) {
                pushNavNotification(navNotif)
            } else {
                NavigationStateRepository.clear()
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (isNavPackage(sbn.packageName)) {
            pushNavNotification(sbn)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        if (isNavPackage(sbn.packageName)) {
            val stillActive = runCatching {
                activeNotifications?.firstOrNull {
                    it.packageName == sbn.packageName && it.isOngoing
                }
            }.getOrNull()

            if (stillActive != null) {
                pushNavNotification(stillActive)
            } else {
                NavigationStateRepository.clearIfPackageMatches(sbn.packageName)
            }
        }
    }

    private fun pushNavNotification(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val iconBitmap = extractManeuverBitmap(sbn.notification)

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

    private fun extractManeuverBitmap(notification: Notification): Bitmap? {
        return runCatching {
            val large = notification.getLargeIcon()?.loadDrawable(this)?.toBitmap(128, 128)
            large ?: notification.smallIcon?.loadDrawable(this)?.toBitmap(96, 96)
        }.getOrNull()
    }

    private fun isNavPackage(packageName: String): Boolean =
        packageName == "com.google.android.apps.maps" || packageName == "com.waze"
}
