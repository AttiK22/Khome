package com.kiptv.home.system

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A notification as the panel shows it. */
class NotificationItem(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val open: PendingIntent?,
    val clearable: Boolean,
)

/**
 * The TV's notifications for KHome's panel. The system starts this only after the user allows
 * "notification access" for KHome, and calls it when a notification comes or goes: it then keeps the
 * short list the panel shows. Nothing is written to disk and nothing leaves the TV.
 */
class KHomeNotifications : NotificationListenerService() {
    override fun onListenerConnected() {
        instance = this
        publish()
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
        state.value = emptyList()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = publish()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = publish()

    private fun publish() {
        state.value = try {
            activeNotifications.orEmpty()
                // What a person would call a notification: not the permanent "running" markers of services.
                .filter { !it.isOngoing }
                .sortedByDescending { it.postTime }
                .take(MAX)
                .mapNotNull { sbn ->
                    val extras = sbn.notification.extras
                    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                    if (title.isEmpty() && text.isEmpty()) null
                    else NotificationItem(sbn.key, sbn.packageName, title, text, sbn.notification.contentIntent, sbn.isClearable)
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val MAX = 30
        @Volatile private var instance: KHomeNotifications? = null
        private val state = MutableStateFlow<List<NotificationItem>>(emptyList())
        val items: StateFlow<List<NotificationItem>> = state

        /** The user allowed notification access (read from the system, not remembered). */
        fun isAllowed(context: Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
            val mine = ComponentName(context, KHomeNotifications::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == mine }
        }

        fun dismiss(key: String) {
            runCatching { instance?.cancelNotification(key) }
        }

        fun dismissAll() {
            runCatching { instance?.cancelAllNotifications() }
        }
    }
}
