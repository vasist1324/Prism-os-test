package com.originalos.launcher.data

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.provider.Settings

data class PrismNotification(
    val key: String,
    val appName: String,
    val packageName: String,
    val groupKey: String,
    val title: String,
    val message: String,
    val timestamp: Long,
    val contentIntent: android.app.PendingIntent?
)

/** Android supplies this service's notifications only after the user grants listener access. */
class PrismNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        instance = this
        publish()
    }

    override fun onListenerDisconnected() {
        if (instance === this) instance = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = publish()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = publish()

    private fun publish() {
        val service = this
        runCatching {
            val pm = service.packageManager
            val values = service.activeNotifications.orEmpty().mapNotNull { sbn ->
                val extras = sbn.notification.extras ?: return@mapNotNull null
                val app = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(sbn.packageName, 0)).toString() }
                    .getOrDefault(sbn.packageName)
                PrismNotification(
                    key = sbn.key,
                    appName = app,
                    packageName = sbn.packageName,
                    groupKey = if (sbn.isGroup) (sbn.groupKey ?: sbn.packageName) else sbn.packageName,
                    title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                    message = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                        ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty(),
                    timestamp = sbn.postTime,
                    contentIntent = sbn.notification.contentIntent
                )
            }.sortedByDescending { it.timestamp }
            synchronized(lock) { current = values }
        }
    }

    companion object {
        private val lock = Any()
        @Volatile private var instance: PrismNotificationListener? = null
        @Volatile private var current: List<PrismNotification> = emptyList()

        fun currentNotifications(): List<PrismNotification> = synchronized(lock) { current }

        fun dismiss(key: String) {
            runCatching { instance?.cancelNotification(key) }
        }

        fun dismissAll() {
            runCatching { instance?.cancelAllNotifications() }
        }

        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            return enabled.split(':').any { ComponentName.unflattenFromString(it)?.packageName == context.packageName }
        }
    }
}
