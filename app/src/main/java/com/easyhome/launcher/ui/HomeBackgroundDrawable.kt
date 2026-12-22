package com.easyhome.launcher.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import com.easyhome.launcher.policy.HomeBackground

/**
 * Home picture, center-cropped, with a light wash. Clock, date, battery,
 * and Wi-Fi use a halo on top. Tiles and the notice keep solid backgrounds.
 */
class HomeBackgroundDrawable(private val bitmap: Bitmap) : Drawable() {
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val wash = Paint().apply {
        color = Color.argb(HomeBackground.WASH_ALPHA, 255, 255, 255)
    }

    override fun draw(canvas: Canvas) {
        val box = bounds
        if (box.isEmpty || bitmap.width <= 0 || bitmap.height <= 0) return
        val scale = maxOf(
            box.width().toFloat() / bitmap.width,
            box.height().toFloat() / bitmap.height,
        )
        val drawW = bitmap.width * scale
        val drawH = bitmap.height * scale
        val left = box.left + (box.width() - drawW) / 2f
        val top = box.top + (box.height() - drawH) / 2f
        canvas.save()
        canvas.clipRect(box)
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        canvas.restore()
        canvas.drawRect(box, wash)
    }

    override fun onBoundsChange(bounds: Rect) {
        invalidateSelf()
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        wash.alpha = (HomeBackground.WASH_ALPHA * alpha) / 255
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
