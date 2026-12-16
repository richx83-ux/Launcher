package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class FullVolumeTest {
    @Test
    fun raisesMediaRingAlarmAndCallToMax() {
        assertEquals("android.media.VOLUME_CHANGED_ACTION", FullVolume.CHANGED_ACTION)
        assertEquals(listOf(3, 2, 4, 0), FullVolume.streams.toList())
        assertEquals(15, FullVolume.level(current = 10, max = 15))
        assertEquals(15, FullVolume.level(current = 15, max = 15))
        assertEquals(4, FullVolume.level(current = 4, max = 0))
    }

    @Test
    fun silentRingerLeavesRingVolumeAlone() {
        assertEquals(listOf(3, 2, 4, 0), FullVolume.streamsToRaise(leaveRingAlone = false).toList())
        assertEquals(listOf(3, 4, 0), FullVolume.streamsToRaise(leaveRingAlone = true).toList())
    }

    @Test
    fun offDoesNotRaiseAnyStream() {
        assertEquals(emptyList<Int>(), FullVolume.streamsToRaise(leaveRingAlone = false, resetToMax = false).toList())
        assertEquals(emptyList<Int>(), FullVolume.streamsToRaise(leaveRingAlone = true, resetToMax = false).toList())
    }
}
