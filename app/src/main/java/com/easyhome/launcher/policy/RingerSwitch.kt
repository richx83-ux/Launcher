package com.easyhome.launcher.policy

/**
 * The home Sound off button switches the phone ringer between silent and
 * normal. It is not a pinned app. Its height is half of one home tile.
 *
 * The numbers match [android.media.AudioManager] ringer modes.
 */
object RingerSwitch {
    const val SILENT = 0
    const val VIBRATE = 1
    const val NORMAL = 2

    fun next(current: Int): Int = if (current == SILENT) NORMAL else SILENT

    fun silentOn(current: Int): Boolean = current == SILENT

    /** Pixel height of the button. Zero until a home tile has been measured. */
    fun buttonHeight(iconHeightPx: Int): Int {
        if (iconHeightPx <= 0) return 0
        return iconHeightPx / 2
    }
}
