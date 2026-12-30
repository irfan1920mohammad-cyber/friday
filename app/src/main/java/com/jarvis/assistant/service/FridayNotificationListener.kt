package com.jarvis.assistant.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/** One captured notification, kept only in memory so Friday can read the newest ones aloud on request. */
data class FridayNotification(val appLabel: String, val title: String, val text: String, val postedAt: Long)

/**
 * Remembers the newest notifications (in memory only, nothing is stored on disk or sent anywhere)
 * so "notifications padho" can read them aloud. Android only delivers these after the user grants
 * notification access to Friday in system Settings.
 */
class FridayNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        connected = true
        val seedList: Array<StatusBarNotification>? = try {
            activeNotifications
        } catch (e: Exception) {
            Log.w(TAG, "could not seed notifications", e)
            null
        }
        val seeded = seedList?.mapNotNull { sbn -> capture(sbn) }.orEmpty()
        synchronized(lock) {
            val byKey = items.associateBy { it.first }.toMutableMap()
            seeded.forEach { (key, item) -> byKey[key] = item }
            items = byKey.entries.map { it.key to it.value }
                .sortedByDescending { it.second.postedAt }.take(MAX)
        }
    }

    override fun onListenerDisconnected() {
        connected = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        capture(sbn)?.let { (key, item) ->
            synchronized(lock) {
                items = (listOf(key to item) + items.filter { it.first != key })
                    .sortedByDescending { it.second.postedAt }.take(MAX)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        synchronized(lock) { items = items.filter { it.first != sbn.key } }
    }

    private fun capture(sbn: StatusBarNotification): Pair<String, FridayNotification>? {
        if (sbn.packageName == packageName) return null // never read our own status notification back
        val notification: Notification = sbn.notification ?: return null
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty().trim()
        if (title.isEmpty() && text.isEmpty()) return null
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (e: Exception) {
            sbn.packageName
        }
        return sbn.key to FridayNotification(
            label,
            title.take(120),
            text.take(200),
            if (sbn.postTime > 0) sbn.postTime else System.currentTimeMillis(),
        )
    }

    companion object {
        private const val TAG = "FridayNotifications"
        private const val MAX = 20
        private val lock = Any()
        private var items: List<Pair<String, FridayNotification>> = emptyList()

        @Volatile
        var connected: Boolean = false
            private set

        fun snapshot(): List<FridayNotification> = synchronized(lock) { items.map { it.second } }
    }
}
