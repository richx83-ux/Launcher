package com.easyhome.launcher.ui

import android.content.Context
import com.easyhome.launcher.R
import com.easyhome.launcher.apps.AppEntry

sealed class ListRow {
    data class Header(val title: String, val section: String) : ListRow()

    data class App(
        val entry: AppEntry,
        val subtitle: String?,
        val actionLabel: String,
        val actionDescription: String,
        val section: String,
        val openLabel: String? = null,
    ) : ListRow()
}

enum class ListMode {
    ALL,
    HIDDEN,
    OTHER,
}

fun Context.subtitleFor(entry: AppEntry, mode: ListMode): String? {
    return when (mode) {
        ListMode.HIDDEN -> if (entry.installed) {
            getString(R.string.still_installed)
        } else {
            getString(R.string.not_installed_anymore)
        }
        ListMode.ALL -> when {
            !entry.enabled -> getString(R.string.switched_off)
            entry.system -> getString(R.string.comes_with_phone)
            else -> null
        }
        ListMode.OTHER -> when {
            !entry.enabled -> getString(R.string.switched_off)
            entry.system -> getString(R.string.comes_with_phone)
            else -> getString(R.string.no_home_icon)
        }
    }
}
