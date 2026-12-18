package com.easyhome.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout

/**
 * Home icon rows. A stack with no full icon beside it still uses the full
 * icon height measured in another row.
 */
class HomeIconsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    init {
        orientation = VERTICAL
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        var full = 0
        for (index in 0 until childCount) {
            val row = getChildAt(index) as? HomeRowView ?: continue
            val tile = row.fullTileHeight()
            if (tile > full) full = tile
        }
        if (full <= 0) return
        var changed = false
        for (index in 0 until childCount) {
            val row = getChildAt(index) as? HomeRowView ?: continue
            if (row.useFullHeight(full)) changed = true
        }
        if (changed) super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
