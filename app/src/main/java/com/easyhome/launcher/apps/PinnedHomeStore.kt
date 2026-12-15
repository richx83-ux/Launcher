package com.easyhome.launcher.apps

import android.content.Context
import com.easyhome.launcher.policy.HomePins

/**
 * Ordered home-screen keys. Until someone pins or removes an icon, the built-in
 * defaults are used. After that, the saved list is used, even if it is empty.
 */
class PinnedHomeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun customized(): Boolean = prefs.getBoolean(CUSTOM, false)

    fun stored(): List<String> {
        if (!customized()) return emptyList()
        return prefs.getString(KEYS, "").orEmpty().lines().filter { it.isNotBlank() }
    }

    fun displayKeys(defaults: List<String>): List<String> {
        val stored = if (customized()) stored() else null
        return HomePins.displayKeys(stored, defaults)
    }

    fun pin(key: String, defaults: List<String>): Boolean {
        val current = displayKeys(defaults)
        if (key in current) return true
        if (!HomePins.canAdd(current, key)) return false
        save(HomePins.pin(current, key))
        return true
    }

    fun unpin(key: String, defaults: List<String>) {
        save(HomePins.unpin(displayKeys(defaults), key))
    }

    private fun save(keys: List<String>) {
        prefs.edit()
            .putBoolean(CUSTOM, true)
            .putString(KEYS, keys.joinToString("\n"))
            .apply()
    }

    private companion object {
        const val PREFS = "home_pins"
        const val CUSTOM = "customized"
        const val KEYS = "keys"
    }
}
