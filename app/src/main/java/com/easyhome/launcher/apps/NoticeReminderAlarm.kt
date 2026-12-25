package com.easyhome.launcher.apps

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Wakes Easy Home when an unread notice should sound again. */
class NoticeReminderAlarm(context: Context) {
    private val app = context.applicationContext

    fun schedule(atMs: Long) {
        val alarm = app.getSystemService(AlarmManager::class.java) ?: return
        val pending = pending()
        try {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMs, pending)
        } catch (e: SecurityException) {
            try {
                alarm.setExact(AlarmManager.RTC_WAKEUP, atMs, pending)
            } catch (e2: RuntimeException) {
                // This phone refused an exact alarm.
            }
        }
    }

    fun cancel() {
        val alarm = app.getSystemService(AlarmManager::class.java) ?: return
        alarm.cancel(pending())
    }

    private fun pending(): PendingIntent {
        val intent = Intent(app, NoticeReminderReceiver::class.java).setAction(NoticeReminderReceiver.ACTION)
        return PendingIntent.getBroadcast(
            app,
            REQUEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val REQUEST = 23
    }
}
