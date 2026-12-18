package com.easyhome.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout

/**
 * A home-screen notice that is as wide as the two icon columns and equally
 * tall, so it fills one 2 by 2 block and leaves the icon grid below it.
 */
class NoticeIconView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        if (width > 0) {
            val exact = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
            super.onMeasure(exact, exact)
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        }
    }
}
