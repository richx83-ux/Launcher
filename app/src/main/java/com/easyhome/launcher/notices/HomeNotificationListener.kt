package com.easyhome.launcher.notices

import android.app.Notification
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.easyhome.launcher.policy.NoticeLines

/**
 * Reads the shade so the home screen can say who is ringing and when WhatsApp
 * is unread. The person turns this on once under notification access.
 */
class HomeNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        publish()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publish()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publish()
    }

    override fun onListenerDisconnected() {
        NoticeBoard.replace(emptyList())
    }

    private fun publish() {
        val active = try {
            activeNotifications
        } catch (e: SecurityException) {
            null
        }
        NoticeBoard.replace(active?.map { posted(it) }.orEmpty())
    }

    private fun posted(sbn: StatusBarNotification): NoticeLines.Posted {
        val notification = sbn.notification
        return NoticeLines.Posted(
            packageName = sbn.packageName,
            category = notification.category,
            title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            groupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0,
            callStyle = isCallStyle(notification),
        )
    }

    private fun isCallStyle(notification: Notification): Boolean {
        if (notification.category == Notification.CATEGORY_CALL) return true
        if (Build.VERSION.SDK_INT < 31) return false
        return notification.extras.getParcelable<android.app.Person>(Notification.EXTRA_CALL_PERSON) != null
    }
}
