package com.easyhome.launcher.apps

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.easyhome.launcher.R

/**
 * Turns the screen off with the device-admin lock.
 * A normal app cannot do this until that admin is turned on.
 */
object ScreenOff {
    fun admin(context: Context): ComponentName {
        return ComponentName(context, ScreenOffAdmin::class.java)
    }

    fun allowed(context: Context): Boolean {
        val policy = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        return policy.isAdminActive(admin(context))
    }

    fun enableIntent(context: Context): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin(context))
            .putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                context.getString(R.string.screen_off_admin_explain),
            )
    }

    fun turnOff(context: Context): Boolean {
        val policy = context.getSystemService(DevicePolicyManager::class.java) ?: return false
        if (!policy.isAdminActive(admin(context))) return false
        return try {
            policy.lockNow()
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
