package com.easyhome.launcher.apps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

object PackageActions {
    /**
     * Opens the system uninstall confirmation. This app cannot remove a package
     * by itself, and the screen does not appear for protected system packages
     * we never send here.
     */
    fun uninstall(packageName: String): Intent {
        return Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
        }
    }

    /** System app-info screen, where Disable is shown only if Android allows it. */
    fun appInfo(packageName: String): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
    }

    fun homeSettings(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)

    /** The main Android Settings app, not this launcher’s admin screen. */
    fun deviceSettings(): Intent = Intent(Settings.ACTION_SETTINGS)

    fun isDefaultHome(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && HomeRoles.roleAvailable(context)) {
            return HomeRoles.isHeld(context)
        }
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolve(home) ?: return false
        return resolved.activityInfo?.packageName == context.packageName
    }

    fun requestHomeRole(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return HomeRoles.requestIntent(context)
    }
}
