package com.easyhome.launcher.apps

import android.content.Context

/**
 * Packages the person hid from this launcher.
 * Hiding does not uninstall, disable, or delete them.
 */
class HiddenAppsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hidden(): Set<String> = prefs.getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun isHidden(packageName: String): Boolean = packageName in hidden()

    fun hide(packageName: String) {
        val next = hidden().toMutableSet()
        next.add(packageName)
        prefs.edit().putStringSet(KEY, next).apply()
    }

    fun show(packageName: String) {
        val next = hidden().toMutableSet()
        next.remove(packageName)
        prefs.edit().putStringSet(KEY, next).apply()
    }

    private companion object {
        const val PREFS = "hidden_apps"
        const val KEY = "packages"
    }
}
