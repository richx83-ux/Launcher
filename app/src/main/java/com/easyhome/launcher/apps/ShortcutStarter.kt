package com.easyhome.launcher.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Build
import android.os.Process
import android.os.UserManager

/**
 * Loaded only on API 25+, where [LauncherApps.startShortcut] exists.
 */
internal object ShortcutStarter {
    fun start(context: Context, packageName: String, shortcutId: String, userSerial: Long): Boolean {
        if (Build.VERSION.SDK_INT < 25) return false
        val user = if (userSerial >= 0) {
            context.getSystemService(UserManager::class.java)?.getUserForSerialNumber(userSerial)
        } else {
            null
        } ?: Process.myUserHandle()
        return try {
            context.getSystemService(LauncherApps::class.java)
                .startShortcut(packageName, shortcutId, null, null, user)
            true
        } catch (e: IllegalStateException) {
            false
        } catch (e: SecurityException) {
            false
        } catch (e: android.content.ActivityNotFoundException) {
            false
        }
    }
}
