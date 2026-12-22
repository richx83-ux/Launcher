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
        val wait = NoticeReminder.intervalMs(LauncherOptionsStore(app).noticeReminderMinutes())
        NoticeReminderAlarm(app).schedule(System.currentTimeMillis() + wait)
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
        val wait = NoticeReminder.intervalMs(LauncherOptionsStore(app).noticeReminderMinutes())
        NoticeReminderAlarm(app).schedule(System.currentTimeMillis() + wait)
    }

    fun restart(context: Context) {
        stop(context)
        sync(context)
    }

    fun stop(context: Context) {
        scheduledKey = null
        NoticeReminderAlarm(context.applicationContext).cancel()
    }
}
