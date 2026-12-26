package com.glassframe.studio.control

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveGlassNotification(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val clearable: Boolean,
    val contentIntent: PendingIntent?
)

/**
 * Streams real live Android notifications into the iPhone Liquid Glass Notification Shade
 * and Control Center, with tap-to-open and dismiss support.
 */
class GlassNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        _connected.value = true
        publishSnapshot()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        if (instance === this) instance = null
        _connected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        publishSnapshot()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        publishSnapshot()
    }

    private fun publishSnapshot() {
        val pm = packageManager
        val list = runCatching { activeNotifications }.getOrNull().orEmpty()
            .filter { sbn ->
                val isGroupSummary = (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
                val isOngoingSelf = sbn.packageName == packageName && sbn.isOngoing
                !isGroupSummary && !isOngoingSelf
            }
            .sortedByDescending { it.postTime }
            .take(30)
            .map { sbn ->
                val extras = sbn.notification.extras
                val appLabel = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString()
                }.getOrDefault(sbn.packageName)
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                    .ifEmpty { extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty() }
                ActiveGlassNotification(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appLabel = appLabel,
                    title = title.ifEmpty { appLabel },
                    text = text,
                    postTime = sbn.postTime,
                    clearable = sbn.isClearable,
                    contentIntent = sbn.notification.contentIntent
                )
            }
        _notifications.value = list
    }

    companion object {
        private var instance: GlassNotificationListener? = null

        private val _connected = MutableStateFlow(false)
        val connected: StateFlow<Boolean> = _connected.asStateFlow()

        private val _notifications = MutableStateFlow<List<ActiveGlassNotification>>(emptyList())
        val notifications: StateFlow<List<ActiveGlassNotification>> = _notifications.asStateFlow()

        fun isAccessEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            val target = ComponentName(context, GlassNotificationListener::class.java).flattenToString()
            return flat.contains(target) || flat.contains(context.packageName)
        }

        fun openAccessSettings(context: Context) {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }

        fun dismiss(key: String) {
            runCatching { instance?.cancelNotification(key) }
        }

        fun clearAll() {
            runCatching { instance?.cancelAllNotifications() }
        }

        fun refresh() {
            instance?.publishSnapshot()
        }
    }
}
