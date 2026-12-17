package com.easyhome.launcher.policy

/**
 * Picture size on a half-height home tile. The full-tile picture stays at its
 * own size. A half tile keeps the picture small enough that the name beside it
 * has clear space above and below inside the cell.
 */
object HalfTileIcon {
    fun size(innerHeightPx: Int, fullIconPx: Int): Int {
        val cap = (fullIconPx / 2).coerceAtLeast(1)
        if (innerHeightPx <= 0) return cap
        val fitted = innerHeightPx * 3 / 5
        return fitted.coerceIn(1, cap)
    }
}
