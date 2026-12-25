package com.easyhome.launcher.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.easyhome.launcher.notices.NoticeReminderController

/** Plays the unread reminder when its alarm fires, if the notice is still there. */
class NoticeReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION) return
        NoticeReminderController.onAlarm(context)
    }

    companion object {
        const val ACTION = "com.easyhome.launcher.NOTICE_REMINDER"
    }
}
