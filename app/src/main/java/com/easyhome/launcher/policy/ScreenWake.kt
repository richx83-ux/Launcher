package com.easyhome.launcher.policy

/**
 * When the screen turns on and no lock is showing, Easy Home comes forward.
 * A lock that is still up, including a Pixel PIN, pattern, password, or swipe, stays as it is.
 */
object ScreenWake {
    fun returnHome(keyguardLocked: Boolean): Boolean = !keyguardLocked

    /** Other apps can be closed. The phone, system UI, and this launcher stay. */
    fun shouldClose(packageName: String, homePackage: String): Boolean {
        if (packageName.isBlank() || packageName == homePackage) return false
        if (packageName == "android") return false
        if (packageName == "com.android.systemui" || packageName.endsWith(".systemui")) return false
        if (packageName in CALL_PACKAGES) return false
        if (packageName.endsWith(".incallui") || packageName.endsWith(".telecom")) return false
        return true
    }

    /**
     * A task stays if any of its packages is one we must not close.
     * A task with no package name stays, so an unknown system task is left alone.
     */
    fun shouldCloseTask(packages: Collection<String?>, homePackage: String): Boolean {
        val names = packages.mapNotNull { it?.takeIf(String::isNotBlank) }.distinct()
        if (names.isEmpty()) return false
        return names.all { shouldClose(it, homePackage) }
    }

    /** Id passed to removeTask. A missing id is -1. */
    fun taskId(taskId: Int, persistentId: Int): Int {
        if (taskId > 0) return taskId
        if (persistentId > 0) return persistentId
        return -1
    }

    private val CALL_PACKAGES = setOf(
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.samsung.android.incallui",
        "com.android.incallui",
    )
}
