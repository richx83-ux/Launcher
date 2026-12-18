package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryLevelTest {
    @Test
    fun percentUsesLevelAndScale() {
        assertEquals(40, BatteryLevel.percent(level = 40, scale = 100))
        assertEquals(50, BatteryLevel.percent(level = 50, scale = 100))
        assertEquals(0, BatteryLevel.percent(level = -1, scale = 100))
    }

    @Test
    fun asksToPlugInOnlyUnderFortyAndUnplugged() {
        assertTrue(BatteryLevel.askToPlugIn(percent = 39, pluggedIn = false))
        assertFalse(BatteryLevel.askToPlugIn(percent = 40, pluggedIn = false))
        assertFalse(BatteryLevel.askToPlugIn(percent = 20, pluggedIn = true))
    }
}
