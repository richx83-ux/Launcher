package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RingerSwitchTest {
    @Test
    fun togglesBetweenSilentAndNormal() {
        assertEquals(RingerSwitch.SILENT, RingerSwitch.next(RingerSwitch.NORMAL))
        assertEquals(RingerSwitch.SILENT, RingerSwitch.next(RingerSwitch.VIBRATE))
        assertEquals(RingerSwitch.NORMAL, RingerSwitch.next(RingerSwitch.SILENT))
    }

    @Test
    fun redOnlyWhileSilent() {
        assertTrue(RingerSwitch.silentOn(RingerSwitch.SILENT))
        assertFalse(RingerSwitch.silentOn(RingerSwitch.NORMAL))
        assertFalse(RingerSwitch.silentOn(RingerSwitch.VIBRATE))
    }

    @Test
    fun buttonIsHalfAHomeIcon() {
        assertEquals(0, RingerSwitch.buttonHeight(0))
        assertEquals(80, RingerSwitch.buttonHeight(160))
        assertEquals(77, RingerSwitch.buttonHeight(155))
    }
}
