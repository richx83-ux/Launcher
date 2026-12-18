package com.easyhome.launcher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.easyhome.launcher.policy.LauncherPolicy
import com.easyhome.launcher.policy.RemovalKind
import java.text.Collator

class AppCatalog(context: Context) {
    private val pm: PackageManager = context.packageManager

    fun launchableApps(hidden: Set<String>): List<AppEntry> {
        val collator = Collator.getInstance()
        return pm.launchableActivities()
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                val appInfo = activity.applicationInfo ?: return@mapNotNull null
                val pkg = activity.packageName ?: return@mapNotNull null
                if (!LauncherPolicy.isListed(pkg, hidden)) return@mapNotNull null
                val launch = launchIntent(pkg, activity.name)
                entry(pkg, safeLabel(appInfo), launch, appInfo.flags, appInfo.enabled)
            }
            .distinctBy { it.packageName }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    fun hiddenApps(hidden: Set<String>): List<AppEntry> {
        val collator = Collator.getInstance()
        return hidden.map { pkg ->
            val info = pm.application(pkg)
            if (info == null) {
                AppEntry(
                    packageName = pkg,
                    label = pkg,
                    launchIntent = null,
                    removal = RemovalKind.SYSTEM_ONLY,
                    enabled = false,
                    system = false,
                    installed = false,
                    icon = null,
                )
            } else {
                val launch = pm.getLaunchIntentForPackage(pkg)?.let { pm.prepareLaunch(it) }
                entry(pkg, safeLabel(info), launch, info.flags, info.enabled)
            }
        }.sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    fun otherPackages(hidden: Set<String>): OtherPackages {
        val launchable = pm.launchableActivities().mapNotNull { it.activityInfo?.packageName }.toSet()
        val collator = Collator.getInstance()
        val user = mutableListOf<AppEntry>()
        val system = mutableListOf<AppEntry>()
        for (info in pm.installedApps()) {
            val pkg = info.packageName ?: continue
            if (pkg in launchable || !LauncherPolicy.isListed(pkg, hidden)) continue
            val item = entry(pkg, safeLabel(info), null, info.flags, info.enabled)
            if (item.system) system += item else user += item
        }
        val byLabel = Comparator<AppEntry> { a, b -> collator.compare(a.label, b.label) }
        user.sortWith(byLabel)
        system.sortWith(byLabel)
        return OtherPackages(user = user, system = system)
    }

    private fun launchIntent(pkg: String, className: String?): Intent? {
        val fromPackage = pm.getLaunchIntentForPackage(pkg)?.let { pm.prepareLaunch(it) }
        if (fromPackage != null) return fromPackage
        if (className.isNullOrBlank()) return null
        return pm.prepareLaunch(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(pkg, className),
        )
    }

    fun find(packageName: String): AppEntry? {
        val info = pm.application(packageName) ?: return null
        val launch = pm.getLaunchIntentForPackage(packageName)?.let { pm.prepareLaunch(it) }
        return entry(packageName, safeLabel(info), launch, info.flags, info.enabled)
    }

    private fun entry(
        pkg: String,
        label: String,
        launch: Intent?,
        flags: Int,
        enabled: Boolean,
    ): AppEntry {
        val kind = LauncherPolicy.removalKind(flags)
        val icon = try {
            pm.getApplicationIcon(pkg)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
        return AppEntry(
            packageName = pkg,
            label = label.ifBlank { pkg },
            launchIntent = launch,
            removal = kind,
            enabled = enabled,
            system = kind != RemovalKind.UNINSTALL,
            installed = true,
            icon = icon,
        )
    }

    private fun safeLabel(info: ApplicationInfo): String {
        return try {
            info.loadLabel(pm).toString().ifBlank { info.packageName ?: "" }
        } catch (e: RuntimeException) {
            info.packageName ?: ""
        }
    }
}
