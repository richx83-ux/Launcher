package com.easyhome.launcher.apps

import android.content.Context
import com.easyhome.launcher.policy.HomeWifi

/** SSIDs an admin marked as home. Names are stored without extra quotes. */
class HomeWifiStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun names(): Set<String> = prefs.getStringSet(KEY, emptySet())?.mapNotNull(HomeWifi::normalize)?.toSet()
        ?: emptySet()

    fun add(ssid: String) {
        val name = HomeWifi.normalize(ssid) ?: return
        val next = names().toMutableSet()
        next.add(name)
        prefs.edit().putStringSet(KEY, next).apply()
    }

    fun remove(ssid: String) {
        val name = HomeWifi.normalize(ssid) ?: return
        val next = names().toMutableSet()
        next.remove(name)
        prefs.edit().putStringSet(KEY, next).apply()
    }

    private companion object {
        const val PREFS = "home_wifi"
        const val KEY = "ssids"
    }
}
