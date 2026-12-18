package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class WifiEnableTest {
    @Test
    fun appProcessToggleTargetsSdk28AndTrustsTheRadio() {
        assertEquals(28, WifiEnable.MAX_TARGET_SDK)
        assertEquals(
            WifiEnable.Result.ON,
            WifiEnable.result(wantedOn = true, radioNow = true),
        )
        assertEquals(
            WifiEnable.Result.OFF,
            WifiEnable.result(wantedOn = false, radioNow = false),
        )
    }

    @Test
    fun mismatchFailsWithoutAPanel() {
        assertEquals(
            WifiEnable.Result.FAILED,
            WifiEnable.result(wantedOn = true, radioNow = false),
        )
        assertEquals(
            WifiEnable.Result.FAILED,
            WifiEnable.result(wantedOn = false, radioNow = true),
        )
    }
}
