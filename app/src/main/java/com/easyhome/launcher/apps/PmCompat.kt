package com.easyhome.launcher.apps

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

fun PackageManager.resolve(intent: Intent): ResolveInfo? {
    return try {
        if (Build.VERSION.SDK_INT >= 33) {
            resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            resolveActivity(intent, 0)
        }
    } catch (e: RuntimeException) {
        null
    }
}

fun PackageManager.launchableActivities(): List<ResolveInfo> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return try {
        if (Build.VERSION.SDK_INT >= 33) {
            queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            queryIntentActivities(intent, 0)
        }
    } catch (e: RuntimeException) {
        emptyList()
    }
}

fun PackageManager.installedApps(): List<ApplicationInfo> {
    return try {
        if (Build.VERSION.SDK_INT >= 33) {
            getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            getInstalledApplications(0)
        }
    } catch (e: RuntimeException) {
        emptyList()
    }
}

fun PackageManager.application(packageName: String): ApplicationInfo? {
    return try {
        if (Build.VERSION.SDK_INT >= 33) {
            getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            getApplicationInfo(packageName, 0)
        }
    } catch (e: PackageManager.NameNotFoundException) {
        null
    } catch (e: RuntimeException) {
        null
    }
}

/**
 * Turns a resolved intent into an explicit launch. Returns null when Android
 * has no activity for it, so the caller can hide that button.
 */
fun PackageManager.prepareLaunch(intent: Intent): Intent? {
    val resolved = resolve(intent) ?: return null
    val activity = resolved.activityInfo ?: return null
    val packageName = activity.packageName ?: return null
    val className = activity.name ?: return null
    val launch = Intent(intent).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
    // The system resolver is not an app the person can hide or uninstall from here.
    if (packageName == "android" || className.startsWith("com.android.internal.app.")) {
        return launch
    }
    launch.component = ComponentName(packageName, className)
    return launch
}
