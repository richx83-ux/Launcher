package com.easyhome.launcher.notices

import android.app.Notification
import android.app.Person
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.NotificationListenerService.RankingMap
import android.service.notification.StatusBarNotification
import com.easyhome.launcher.policy.NoticeLines

/**
 * Reads the shade so the home screen can say who is ringing and when WhatsApp
 * is unread. The person turns this on once under notification access.
 */
class HomeNotificationListener : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private var connectReadsLeft = 0
    private var wifiCallback: ConnectivityManager.NetworkCallback? = null

    override fun onListenerConnected() {
        // Pixel can hand back an empty snapshot at the moment access is turned on.
        connectReadsLeft = 2
        NoticeBoard.reminderSync = { NoticeReminderController.sync(this) }
        watchWifi()
        publishActive()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishActive()
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        publishActive()
    }

    override fun onListenerDisconnected() {
        handler.removeCallbacksAndMessages(null)
        connectReadsLeft = 0
        stopWatchingWifi()
        NoticeBoard.reminderSync = null
        NoticeBoard.replace(emptyList())
        NoticeReminderController.stop(this)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopWatchingWifi()
        NoticeReminderController.stop(this)
        super.onDestroy()
    }

    private fun watchWifi() {
        if (wifiCallback != null) return
        val connectivity = getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                handler.post { NoticeReminderController.sync(this@HomeNotificationListener) }
            }
            override fun onLost(network: Network) {
                handler.post { NoticeReminderController.sync(this@HomeNotificationListener) }
            }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                handler.post { NoticeReminderController.sync(this@HomeNotificationListener) }
            }
        }
        try {
            connectivity.registerDefaultNetworkCallback(callback)
            wifiCallback = callback
        } catch (_: RuntimeException) {
            // This phone has no network callback.
        }
    }

    private fun stopWatchingWifi() {
        val callback = wifiCallback ?: return
        wifiCallback = null
        try {
            getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(callback)
        } catch (_: RuntimeException) {
            // Already removed.
        }
    }

    /**
     * Reads notifications that are already posted. A new listener must not wait
     * for the next [onNotificationPosted].
     */
    private fun publishActive() {
        val active = try {
            activeNotifications
        } catch (e: SecurityException) {
            null
        } catch (e: RuntimeException) {
            null
        }
        if (active != null) {
            NoticeBoard.replace(active.map { incoming(it) })
        }
        if (connectReadsLeft > 0 && active.isNullOrEmpty()) {
            connectReadsLeft -= 1
            handler.postDelayed({ publishActive() }, CONNECT_RETRY_MS)
        } else {
            connectReadsLeft = 0
            handler.removeCallbacksAndMessages(null)
        }
    }

    private fun incoming(sbn: StatusBarNotification): NoticeBoard.Incoming {
        val notification = sbn.notification
        return NoticeBoard.Incoming(
            posted = posted(sbn),
            content = notification.contentIntent,
            fullScreen = notification.fullScreenIntent,
        )
    }

    private fun posted(sbn: StatusBarNotification): NoticeLines.Posted {
        val notification = sbn.notification
        val extras = notification.extras
        return NoticeLines.Posted(
            packageName = sbn.packageName,
            category = notification.category,
            title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
            text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
            groupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0,
            callStyle = isCallStyle(notification),
            conversationTitle = extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString(),
            senders = senders(extras),
            channelId = if (Build.VERSION.SDK_INT >= 26) notification.channelId else null,
            ongoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0,
            count = notification.number,
        )
    }

    private fun senders(extras: Bundle?): List<String> {
        if (extras == null) return emptyList()
        val names = ArrayList<String>()
        try {
            val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return names
            for (item in messages) {
                val bundle = item as? Bundle ?: continue
                bundle.getCharSequence("sender")?.toString()?.let { names += it }
                if (Build.VERSION.SDK_INT >= 28) {
                    bundle.getParcelable<Person>("sender_person")?.name?.toString()?.let { names += it }
                }
            }
        } catch (e: RuntimeException) {
            // This notice has no readable message list.
        }
        return names
    }

    private fun isCallStyle(notification: Notification): Boolean {
        if (notification.category == Notification.CATEGORY_CALL) return true
        if (Build.VERSION.SDK_INT < 31) return false
        return notification.extras.getParcelable<android.app.Person>(Notification.EXTRA_CALL_PERSON) != null
    }

    private companion object {
        const val CONNECT_RETRY_MS = 400L
    }
}
