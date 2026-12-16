package com.easyhome.launcher.ui

import android.content.Context
import android.content.Intent

/**
 * Closes the notification shade. Everyday home calls this as soon as a swipe
 * opens it. [blockExpand] is tried as well; most phones reject it, and the
 * close still runs.
 */
object ShadeCloser {
    private const val CLOSE_DIALOGS = "android.intent.action.CLOSE_SYSTEM_DIALOGS"

    /** [android.view.View.STATUS_BAR_DISABLE_EXPAND] */
    private const val DISABLE_EXPAND = 0x00010000

    fun close(context: Context) {
        try {
            context.sendBroadcast(Intent(CLOSE_DIALOGS))
        } catch (e: RuntimeException) {
            // This Android build blocked the broadcast.
        }
        invokeStatusBar(context, "collapsePanels")
    }

    fun blockExpand(context: Context) {
        invokeStatusBar(context, "disable", DISABLE_EXPAND)
    }

    fun allowExpand(context: Context) {
        invokeStatusBar(context, "disable", 0)
    }

    private fun invokeStatusBar(context: Context, name: String, arg: Int? = null) {
        try {
            val service = context.getSystemService("statusbar") ?: return
            val method = if (arg == null) {
                service.javaClass.getMethod(name)
            } else {
                service.javaClass.getMethod(name, Int::class.javaPrimitiveType)
            }
            if (arg == null) method.invoke(service) else method.invoke(service, arg)
        } catch (e: Exception) {
            // Hidden status-bar calls need a system permission. The broadcast remains.
        }
    }
}
