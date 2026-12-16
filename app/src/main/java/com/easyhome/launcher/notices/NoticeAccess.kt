package com.easyhome.launcher.notices

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

/** Notification access is the one switch that lets the home screen read calls and WhatsApp. */
object NoticeAccess {
    fun allowed(context: Context): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    fun settings(): Intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
}
