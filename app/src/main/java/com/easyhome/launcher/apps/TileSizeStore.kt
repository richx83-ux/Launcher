package com.easyhome.launcher.apps

import android.content.Context
import com.easyhome.launcher.policy.TileHeight

/** Saved full or half choice for each home icon. Order is stored with the pins. */
class TileSizeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isHalf(key: String, packageName: String?): Boolean {
        return TileHeight.isHalf(key, packageName, forcedHalf(), forcedFull())
    }

    fun toggle(key: String, packageName: String?) {
        val half = forcedHalf().toMutableSet()
        val full = forcedFull().toMutableSet()
        if (isHalf(key, packageName)) {
            half.remove(key)
            full.add(key)
        } else {
            full.remove(key)
            half.add(key)
        }
        prefs.edit()
            .putString(HALF, half.joinToString("\n"))
            .putString(FULL, full.joinToString("\n"))
            .apply()
    }

    private fun forcedHalf(): Set<String> = read(HALF)

    private fun forcedFull(): Set<String> = read(FULL)

    private fun read(name: String): Set<String> {
        return prefs.getString(name, "").orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    private companion object {
        const val PREFS = "tile_sizes"
        const val HALF = "half"
        const val FULL = "full"
    }
}
