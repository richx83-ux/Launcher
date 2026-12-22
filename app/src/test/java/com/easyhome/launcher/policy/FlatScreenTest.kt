package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FlatScreenTest {
    @Test
    fun faceUpOrFaceDownIsFlat() {
        assertTrue(FlatScreen.isFlat(0.2f, -0.3f, 9.8f))
        assertTrue(FlatScreen.isFlat(-0.4f, 0.1f, -10.1f))
        assertTrue(FlatScreen.isFlat(2.0f, -2.0f, 8.5f))
    }

    @Test
    fun tiltedOrMovingIsNotFlat() {
        assertFalse(FlatScreen.isFlat(0f, 0f, 7.0f))
        assertFalse(FlatScreen.isFlat(3.0f, 0f, 9.8f))
        assertFalse(FlatScreen.isFlat(0f, 0f, 0.2f))
        assertFalse(FlatScreen.isFlat(0.5f, 9.8f, 0.4f))
    }

    @Test
    fun screenOffWaitsOneMinute() {
        assertFalse(FlatScreen.due(null, 60_000L))
        assertFalse(FlatScreen.due(1_000L, 60_999L))
        assertTrue(FlatScreen.due(1_000L, 61_000L))
    }
}
