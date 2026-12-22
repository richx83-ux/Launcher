package com.easyhome.launcher.apps

import android.content.Context
import android.content.Intent

/** Same actions as the phone navigation buttons. */
object NavActions {
    fun goHome(context: Context) {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(home)
    }

    /**
     * Opens Recents. Uses the status-bar toggle, which needs the normal
     * EXPAND_STATUS_BAR permission. Returns false if the phone refused it.
     */
    fun openRecents(context: Context): Boolean {
        return try {
            val service = context.getSystemService("statusbar") ?: return false
            val method = service.javaClass.getMethod("toggleRecentApps")
            method.invoke(service)
            true
        } catch (e: Exception) {
            false
        }
    }
}
