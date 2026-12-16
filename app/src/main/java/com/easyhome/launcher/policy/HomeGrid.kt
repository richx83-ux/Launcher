package com.easyhome.launcher.policy

/**
 * Home icons sit two columns across. A full icon fills one cell. Two half
 * icons stack in that same cell, top then bottom, following the saved order.
 */
object HomeGrid {
    fun <T> pack(items: List<T>, half: (T) -> Boolean): List<List<List<T>>> {
        val rows = ArrayList<List<List<T>>>()
        var row = ArrayList<List<T>>(HomeDensity.COLUMNS)
        var column = ArrayList<T>(2)
        var used = 0

        fun flushColumn() {
            if (column.isEmpty()) return
            row.add(column.toList())
            column = ArrayList(2)
            used = 0
            if (row.size == HomeDensity.COLUMNS) {
                rows.add(row.toList())
                row = ArrayList(HomeDensity.COLUMNS)
            }
        }

        for (item in items) {
            val span = if (half(item)) 1 else 2
            if (used > 0 && used + span > 2) flushColumn()
            column.add(item)
            used += span
            if (used >= 2) flushColumn()
        }
        flushColumn()
        if (row.isNotEmpty()) rows.add(row.toList())
        return rows
    }

    /** One half tile, so two of them plus [gapPx] match one full cell. */
    fun halfHeight(fullHeightPx: Int, gapPx: Int): Int {
        if (fullHeightPx <= 0) return 0
        val inner = fullHeightPx - gapPx.coerceAtLeast(0)
        if (inner <= 1) return 1
        return inner / 2
    }
}
