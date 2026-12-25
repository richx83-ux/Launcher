package com.easyhome.launcher.notices

import android.content.Context
import com.easyhome.launcher.apps.HomeWifiStore
import com.easyhome.launcher.apps.LauncherOptionsStore
import com.easyhome.launcher.apps.NoticeReminderAlarm
import com.easyhome.launcher.apps.NoticeReminderSound
import com.easyhome.launcher.apps.WifiControl
import com.easyhome.launcher.policy.NoticeReminder

/** Starts, repeats, or stops the unread reminder from the current notice and Wi-Fi. */
object NoticeReminderController {
    @Volatile
    private var scheduledKey: String? = null

    @Volatile
    private var nextAtMs: Long? = null

    fun nextAt(): Long? = nextAtMs

    fun sync(context: Context) {
        val app = context.applicationContext
        val spot = NoticeBoard.spotlight
        val key = NoticeReminder.noticeKey(spot?.kind, spot?.packageName, spot?.name)
        val home = NoticeReminder.onHomeWifi(
            HomeWifiStore(app).names(),
            WifiControl(app).connectedSsid(),
        )
        if (key == null || !home) {
            stop(app)
            return
        }
        if (scheduledKey == key) return
        scheduledKey = key
        scheduleNext(app)
    }

    fun onAlarm(context: Context) {
        val app = context.applicationContext
        val spot = NoticeBoard.spotlight
        val key = NoticeReminder.noticeKey(spot?.kind, spot?.packageName, spot?.name)
        val home = NoticeReminder.onHomeWifi(
            HomeWifiStore(app).names(),
            WifiControl(app).connectedSsid(),
        )
        if (key == null || !home) {
            stop(app)
            return
        }
        scheduledKey = key
        NoticeReminderSound.play(app)
        scheduleNext(app)
    }

    private fun scheduleNext(context: Context) {
        val wait = NoticeReminder.intervalMs(LauncherOptionsStore(context).noticeReminderMinutes())
        nextAtMs = System.currentTimeMillis() + wait
        NoticeReminderAlarm(context).schedule(nextAtMs!!)
    }

    fun restart(context: Context) {
        stop(context)
        sync(context)
    }

    fun stop(context: Context) {
        scheduledKey = null
        nextAtMs = null
        NoticeReminderAlarm(context.applicationContext).cancel()
    }
}
