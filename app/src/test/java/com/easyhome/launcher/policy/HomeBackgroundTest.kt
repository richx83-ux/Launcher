package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeBackgroundTest {
    @Test
    fun smallPictureIsNotSampled() {
        assertEquals(1, HomeBackground.sampleSize(800, 600, HomeBackground.MAX_SIDE))
    }

    @Test
    fun largePictureIsSampledToTheMaxSide() {
        assertEquals(2, HomeBackground.sampleSize(4000, 3000, HomeBackground.MAX_SIDE))
        assertEquals(8, HomeBackground.sampleSize(9000, 1000, HomeBackground.MAX_SIDE))
    }

    @Test
    fun missingSizeStaysUnsampled() {
        assertEquals(1, HomeBackground.sampleSize(0, 100, HomeBackground.MAX_SIDE))
    }

    @Test
    fun washLetsThePhotoShowThrough() {
        assertEquals(80, HomeBackground.WASH_ALPHA)
        assertTrue(HomeBackground.WASH_ALPHA < 176)
    }

    @Test
    fun exifTurnsMatchTheCamera() {
        assertEquals(0, HomeBackground.rotationDegrees(1))
        assertEquals(90, HomeBackground.rotationDegrees(6))
        assertEquals(180, HomeBackground.rotationDegrees(3))
        assertEquals(270, HomeBackground.rotationDegrees(8))
        assertTrue(HomeBackground.mirrored(2))
        assertFalse(HomeBackground.mirrored(1))
    }
}
