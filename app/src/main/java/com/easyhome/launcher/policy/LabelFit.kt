package com.easyhome.launcher.policy

/**
 * Size and line count for a home icon name.
 * Shrink one line until the whole name fits. Stay at or above the readable
 * minimum when that is enough. If it still does not fit, use two lines
 * broken on spaces instead of cutting a word. Go below the minimum only
 * when two lines at that size still cannot show the whole name.
 */
object LabelFit {
    data class Choice(
        val textSizePx: Float,
        val lines: Int,
    )

    fun choose(
        text: String,
        widthPx: Float,
        heightPx: Float,
        maxSizePx: Float,
        minSizePx: Float,
        floorSizePx: Float,
        stepPx: Float = 1f,
        measureWidth: (String, Float) -> Float,
        lineHeight: (Float) -> Float,
    ): Choice {
        val max = maxSizePx.coerceAtLeast(1f)
        if (widthPx <= 0f) return Choice(max, 1)
        val step = if (stepPx > 0f) stepPx else 1f
        val min = minSizePx.coerceIn(1f, max)
        val floor = floorSizePx.coerceIn(1f, min)
        val oneLine = largestFit(
            text = text,
            widthPx = widthPx,
            heightPx = heightPx,
            fromPx = max,
            toPx = min,
            stepPx = step,
            lines = 1,
            measureWidth = measureWidth,
            lineHeight = lineHeight,
        )
        if (oneLine != null) return Choice(oneLine, 1)
        val twoLines = largestFit(
            text = text,
            widthPx = widthPx,
            heightPx = heightPx,
            fromPx = max,
            toPx = min,
            stepPx = step,
            lines = 2,
            measureWidth = measureWidth,
            lineHeight = lineHeight,
        )
        if (twoLines != null) return Choice(twoLines, 2)
        if (floor < min) {
            val smaller = largestThatFits(
                text = text,
                widthPx = widthPx,
                heightPx = heightPx,
                fromPx = min - step,
                toPx = floor,
                stepPx = step,
                measureWidth = measureWidth,
                lineHeight = lineHeight,
            )
            if (smaller != null) return smaller
        }
        return Choice(floor, 2)
    }

    private fun largestThatFits(
        text: String,
        widthPx: Float,
        heightPx: Float,
        fromPx: Float,
        toPx: Float,
        stepPx: Float,
        measureWidth: (String, Float) -> Float,
        lineHeight: (Float) -> Float,
    ): Choice? {
        var size = fromPx
        while (size + 0.01f >= toPx) {
            val use = size.coerceAtLeast(toPx)
            if (fits(text, widthPx, heightPx, use, 1, measureWidth, lineHeight)) {
                return Choice(use, 1)
            }
            if (fits(text, widthPx, heightPx, use, 2, measureWidth, lineHeight)) {
                return Choice(use, 2)
            }
            if (use <= toPx + 0.01f) break
            size -= stepPx
        }
        return null
    }

    private fun largestFit(
        text: String,
        widthPx: Float,
        heightPx: Float,
        fromPx: Float,
        toPx: Float,
        stepPx: Float,
        lines: Int,
        measureWidth: (String, Float) -> Float,
        lineHeight: (Float) -> Float,
    ): Float? {
        var size = fromPx
        while (size + 0.01f >= toPx) {
            val use = size.coerceAtLeast(toPx)
            if (fits(text, widthPx, heightPx, use, lines, measureWidth, lineHeight)) return use
            if (use <= toPx + 0.01f) break
            size -= stepPx
        }
        return null
    }

    private fun fits(
        text: String,
        widthPx: Float,
        heightPx: Float,
        sizePx: Float,
        lines: Int,
        measureWidth: (String, Float) -> Float,
        lineHeight: (Float) -> Float,
    ): Boolean {
        val wrapped = wrap(text, widthPx, sizePx, measureWidth) ?: return false
        val used = if (wrapped.isEmpty()) 1 else wrapped.size
        if (used > lines) return false
        if (heightPx > 0f && used * lineHeight(sizePx) > heightPx + 0.5f) return false
        return true
    }

    /** Lines broken on spaces. Null when a word is wider than [widthPx]. */
    private fun wrap(
        text: String,
        widthPx: Float,
        sizePx: Float,
        measureWidth: (String, Float) -> Float,
    ): List<String>? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val words = trimmed.split(Regex("\\s+"))
        val lines = ArrayList<String>()
        var current = ""
        for (word in words) {
            if (measureWidth(word, sizePx) > widthPx) return null
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (measureWidth(candidate, sizePx) <= widthPx) {
                current = candidate
            } else {
                lines += current
                current = word
            }
        }
        if (current.isNotEmpty()) lines += current
        return lines
    }
}
