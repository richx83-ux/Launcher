package com.easyhome.launcher.apps

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Wakes the app when a timed Sound off ends, even if Easy Home is in the background.
 */
class SoundOffAlarm(context: Context) {
    private val app = context.applicationContext

    fun schedule(endsAtMs: Long) {
        val alarm = app.getSystemService(AlarmManager::class.java) ?: return
        val pending = pending()
        try {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMs, pending)
        } catch (e: SecurityException) {
            try {
                alarm.setExact(AlarmManager.RTC_WAKEUP, endsAtMs, pending)
            } catch (e2: RuntimeException) {
                // This phone refused an exact alarm. Sound stays off until the button is tapped.
            }
        }
    }

    fun cancel() {
        val alarm = app.getSystemService(AlarmManager::class.java) ?: return
        alarm.cancel(pending())
    }

    private fun pending(): PendingIntent {
        val intent = Intent(app, SoundOffReceiver::class.java).setAction(SoundOffReceiver.ACTION)
        return PendingIntent.getBroadcast(
            app,
            REQUEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val REQUEST = 17
    }
}
