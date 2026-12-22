package com.supershade.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.supershade.domain.notification.NotificationRepository
import org.koin.android.ext.android.inject

/**
 * Listens for posted/removed notifications from the system and forwards them
 * to [NotificationRepository], which owns the authoritative in-memory list.
 *
 * The service must be enabled by the user via Settings → Notification Access.
 * Once connected, [onListenerConnected] replays all currently active notifications
 * so the shade starts fully populated.
 */
class NotificationCollector : NotificationListenerService() {

    companion object {
        private const val TAG = "Luma Shade/NLS"
        @Volatile var instance: NotificationCollector? = null
            private set
    }

    private val repository: NotificationRepository by inject()

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        repository.onNotificationPosted(sbn)
        if (!sbn.isOngoing) runCatching { com.supershade.domain.rules.RecentApps.record(this, sbn.packageName) }
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        super.onNotificationRankingUpdate(rankingMap)
        repository.onRankingUpdate()
    }

    /**
     * The 3-argument form carries why the notification went away (user dismiss, app cancel,
     * snooze, and so on). The Vault needs that to tell "the app withdrew this" apart from
     * "the user cleared it". Overriding this one means the shorter overloads aren't called.
     */
    override fun onNotificationRemoved(
        sbn: StatusBarNotification,
        rankingMap: RankingMap?,
        reason: Int,
    ) {
        repository.onNotificationRemoved(sbn.key, reason)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        repository.canceller = { key ->
            try {
                cancelNotification(key)
            } catch (e: Exception) {
                android.util.Log.w(TAG, "cancelNotification failed for $key", e)
            }
        }
        repository.snoozer = { key, durationMs ->
            try {
                snoozeNotification(key, durationMs)
            } catch (e: Exception) {
                android.util.Log.w(TAG, "snoozeNotification failed for $key", e)
            }
        }
        repository.clearAller = { keys ->
            try {
                cancelNotifications(keys.toTypedArray())
            } catch (e: Exception) {
                android.util.Log.w(TAG, "cancelNotifications failed", e)
            }
        }
        refreshNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        instance = null
        repository.canceller = null
        repository.snoozer = null
        repository.clearAller = null
        // Without this, swipes only hide cards until something else reconnects the listener.
        runCatching { requestRebind(android.content.ComponentName(this, NotificationCollector::class.java)) }
    }

    fun refreshNotifications() {
        try {
            val current = activeNotifications ?: return
            current.forEach { repository.onNotificationPosted(it) }
            repository.reconcile(current.map { it.key }.toSet())
        } catch (_: Exception) {}
        // Separate, so a failure here can't stop the list above from loading.
        try {
            snoozedNotifications?.let { repository.restoreSnoozed(it.toList()) }
        } catch (_: Exception) {}
    }
}
