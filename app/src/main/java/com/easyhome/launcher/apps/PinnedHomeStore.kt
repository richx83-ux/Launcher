package com.easyhome.launcher.apps

import android.content.Context
import com.easyhome.launcher.policy.HomePins

/**
 * Ordered home-screen keys. Until someone pins or removes an icon, the built-in
 * defaults are used. After that, the saved list is used, even if it is empty.
 *
 * When [displayKeys] is asked to include WhatsApp chat and a saved list has no
 * `whatsapp_chat` key, that key is written in after `whatsapp`. Reinstalling
 * over an older layout does not clear this file, so the merge has to happen here.
 */
class PinnedHomeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun customized(): Boolean = prefs.getBoolean(CUSTOM, false)

    fun stored(): List<String> {
        if (!customized()) return emptyList()
        return prefs.getString(KEYS, "").orEmpty().lines().filter { it.isNotBlank() }
    }

    fun displayKeys(defaults: List<String>, includeWhatsAppChat: Boolean = false): List<String> {
        val stored = if (customized()) stored() else null
        val base = HomePins.displayKeys(stored, defaults)
        val shown = HomePins.insertWhatsAppChat(base, includeWhatsAppChat)
        if (stored != null && shown != base) save(shown)
        return shown
    }

    fun pin(key: String, defaults: List<String>, includeWhatsAppChat: Boolean = false): Boolean {
        val current = displayKeys(defaults, includeWhatsAppChat)
        if (key in current) return true
        if (!HomePins.canAdd(current, key)) return false
        save(HomePins.pin(current, key))
        return true
    }

    fun unpin(key: String, defaults: List<String>, includeWhatsAppChat: Boolean = false) {
        save(HomePins.unpin(displayKeys(defaults, includeWhatsAppChat), key))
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
