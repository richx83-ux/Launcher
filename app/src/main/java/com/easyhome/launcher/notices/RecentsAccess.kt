package com.easyhome.launcher.notices

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils

/** The Recents button needs this accessibility service when the status bar cannot open overview. */
object RecentsAccess {
    fun allowed(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val expected = ComponentName(context, RecentsAccessibilityService::class.java)
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        for (item in splitter) {
            val component = ComponentName.unflattenFromString(item) ?: continue
            if (component == expected) return true
        }
        return false
    }

    fun settings(): Intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
}
