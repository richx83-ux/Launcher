package com.easyhome.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Older apps send com.android.launcher.action.INSTALL_SHORTCUT.
 * The confirm screen still has to be accepted, so a broadcast cannot pin silently.
 */
class InstallShortcutReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val confirm = Intent(context, PinShortcutActivity::class.java)
        confirm.action = ACTION
        intent.extras?.let { confirm.putExtras(it) }
        confirm.putExtra(PinShortcutActivity.EXTRA_LEGACY, true)
        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(confirm)
        } catch (e: RuntimeException) {
            // A background start can be refused. The ShortcutManager path does not use this receiver.
        }
    }

    companion object {
        const val ACTION = "com.android.launcher.action.INSTALL_SHORTCUT"
    }
}
