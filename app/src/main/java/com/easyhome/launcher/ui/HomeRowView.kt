package com.easyhome.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import com.easyhome.launcher.R
import com.easyhome.launcher.policy.HomeGrid

/**
 * One home row. After the full icon has a real height, each half tile in
 * the same row is set so two of them plus the gap equal that icon.
 */
class HomeRowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    init {
        orientation = HORIZONTAL
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val full = tallestFullTile()
        if (full <= 0) return
        val (top, bottom) = HomeGrid.split(full, stackGap())
        if (top <= 0 && bottom <= 0) return
        if (applyHalfHeights(top, bottom)) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }

    private fun tallestFullTile(): Int {
        var tallest = 0
        for (index in 0 until childCount) {
            val column = getChildAt(index) as? LinearLayout ?: continue
            val tile = onlyFull(column) ?: continue
            if (tile.measuredHeight > tallest) tallest = tile.measuredHeight
        }
        return tallest
    }

    private fun onlyFull(column: LinearLayout): View? {
        var full: View? = null
        for (index in 0 until column.childCount) {
            val child = column.getChildAt(index)
            if (child.visibility == GONE) continue
            if (isHalf(child)) return null
            if (full != null) return null
            full = child
        }
        return full
    }

    private fun stackGap(): Int {
        var gap = 0
        for (columnIndex in 0 until childCount) {
            val column = getChildAt(columnIndex) as? LinearLayout ?: continue
            for (index in 0 until column.childCount - 1) {
                val child = column.getChildAt(index)
                if (!isHalf(child)) continue
                val margin = (child.layoutParams as? MarginLayoutParams)?.bottomMargin ?: 0
                if (margin > gap) gap = margin
            }
        }
        return gap
    }

    private fun applyHalfHeights(top: Int, bottom: Int): Boolean {
        var changed = false
        val preferredPad = resources.getDimensionPixelSize(R.dimen.home_half_pad)
        for (columnIndex in 0 until childCount) {
            val column = getChildAt(columnIndex) as? LinearLayout ?: continue
            var placed = 0
            for (index in 0 until column.childCount) {
                val child = column.getChildAt(index)
                if (!isHalf(child)) continue
                val height = if (placed == 0) top else bottom
                placed += 1
                if (height <= 0) continue
                val params = child.layoutParams ?: continue
                if (params.height != height) {
                    params.height = height
                    changed = true
                }
                if (fitPicture(child, height, preferredPad)) changed = true
            }
        }
        return changed
    }

    /** Height of the full icon in this row, or 0 when the row has none. */
    fun fullTileHeight(): Int = tallestFullTile()

    /**
     * Sizes half tiles from a full icon measured in another row.
     * A row that already has its own full icon keeps that height.
     */
    fun useFullHeight(full: Int): Boolean {
        if (full <= 0 || fullTileHeight() > 0) return false
        val (top, bottom) = HomeGrid.split(full, stackGap())
        return applyHalfHeights(top, bottom)
    }

    /** Shrinks vertical padding so the 48dp picture stays inside the tile. */
    private fun fitPicture(tile: View, tileHeight: Int, preferredPad: Int): Boolean {
        val icon = tile.findViewById<ImageView>(R.id.icon) ?: return false
        val picture = icon.layoutParams?.height ?: return false
        if (picture <= 0) return false
        val pad = HomeGrid.verticalPadding(tileHeight, picture, preferredPad)
        if (tile.paddingTop == pad && tile.paddingBottom == pad) return false
        tile.setPadding(tile.paddingLeft, pad, tile.paddingRight, pad)
        return true
    }

    companion object {
        fun mark(view: View) {
            view.setTag(R.id.home_half, true)
        }

        fun isHalf(view: View): Boolean = view.getTag(R.id.home_half) == true
    }
}
