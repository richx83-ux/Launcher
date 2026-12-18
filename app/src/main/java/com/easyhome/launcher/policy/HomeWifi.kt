package com.easyhome.launcher.policy

/**
 * Home Wi-Fi names are SSIDs an admin marked while the phone was joined to them.
 *
 * The yellow Wi-Fi-off control stays whenever the radio is off.
 * "Wi-Fi is not connected" stays when a saved home network is in range, or when
 * Easy Home cannot tell. It also stays when no home network has been marked.
 * Away from every saved home network, that line is hidden. Mobile data off then
 * shows its own status line. Mobile data on shows nothing.
 *
 * Neither line turns the Wi-Fi radio off or opens a settings panel.
 */
object HomeWifi {
    enum class Reach { NONE_SAVED, DETECTED, NOT_DETECTED, UNKNOWN }

    enum class Banner { HIDDEN, WIFI_OFF, WIFI_NOT_CONNECTED, MOBILE_DATA_OFF }

    /** Quoted SSIDs and the unknown placeholder become a plain name, or null. */
    fun normalize(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var text = raw.trim()
        if (text.length >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            text = text.substring(1, text.length - 1).trim()
        }
        if (text.isBlank()) return null
        if (text.equals("<unknown ssid>", ignoreCase = true)) return null
        return text
    }

    /**
     * [scan] is null when the last scan cannot be read. An empty set means the
     * phone looked and saw no names. [connected] is the joined SSID, if known.
     */
    fun reach(saved: Set<String>, scan: Set<String>?, connected: String?): Reach {
        val homes = saved.mapNotNull(::normalize).toSet()
        if (homes.isEmpty()) return Reach.NONE_SAVED
        val joined = normalize(connected)
        if (joined != null && joined in homes) return Reach.DETECTED
        if (scan == null) return Reach.UNKNOWN
        val visible = scan.mapNotNull(::normalize).toSet()
        return if (visible.any { it in homes }) Reach.DETECTED else Reach.NOT_DETECTED
    }

    fun banner(
        radioOn: Boolean,
        joined: Boolean,
        reach: Reach,
        mobileDataOn: Boolean,
        hasMobile: Boolean,
    ): Banner {
        if (!radioOn) return Banner.WIFI_OFF
        if (joined) return Banner.HIDDEN
        if (reach != Reach.NOT_DETECTED) return Banner.WIFI_NOT_CONNECTED
        if (hasMobile && !mobileDataOn) return Banner.MOBILE_DATA_OFF
        return Banner.HIDDEN
    }
}
