package com.easyhome.launcher.policy

/**
 * Other apps are opened as their own task.
 * A screen inside Easy Home must stay on the home task, or the home screen
 * takes the start and the new screen never opens.
 */
object HomeLaunch {
    fun opensInsideHome(targetPackage: String?, homePackage: String): Boolean {
        return !targetPackage.isNullOrBlank() && targetPackage == homePackage
    }
}
