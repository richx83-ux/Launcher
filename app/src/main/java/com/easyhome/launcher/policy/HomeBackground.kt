package com.easyhome.launcher.policy

/**
 * Sizing and rotation for the optional home-screen picture.
 * The plain background stays the default until an admin chooses a picture.
 */
object HomeBackground {
    const val MAX_SIDE = 2048
    const val PREVIEW_SIDE = 256

    /**
     * White wash over the home picture, 0–255.
     * 80 keeps the photo clear. Clock, date, Wi-Fi, and battery use a light halo
     * so they stay readable on a darker picture.
     */
    const val WASH_ALPHA = 80

    /** Power-of-two sample so the longer side lands at or under [maxSide]. */
    fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
        if (width <= 0 || height <= 0 || maxSide <= 0) return 1
        var sample = 1
        while (width / sample > maxSide || height / sample > maxSide) {
            sample *= 2
        }
        return sample
    }

    /**
     * Clockwise degrees for an Exif orientation tag.
     * Unknown values stay upright.
     */
    fun rotationDegrees(exifOrientation: Int): Int {
        return when (exifOrientation) {
            6, 5 -> 90
            3, 4 -> 180
            8, 7 -> 270
            else -> 0
        }
    }

    fun mirrored(exifOrientation: Int): Boolean {
        return exifOrientation == 2 || exifOrientation == 4 ||
            exifOrientation == 5 || exifOrientation == 7
    }
}
