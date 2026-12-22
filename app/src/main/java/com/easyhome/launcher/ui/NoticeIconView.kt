package com.easyhome.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import com.easyhome.launcher.R

/**
 * A home-screen notice as wide as the two icon columns. It is a little
 * shorter than that width so the home icons below keep their bottom borders.
 */
class NoticeIconView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        if (width > 0) {
            val trim = resources.getDimensionPixelSize(R.dimen.notice_height_trim)
            val height = (width - trim).coerceAtLeast(1)
            super.onMeasure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
            )
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }
}
