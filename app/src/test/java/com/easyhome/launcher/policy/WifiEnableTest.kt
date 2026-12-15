package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class WifiEnableTest {
    @Test
    fun grantPathReportsTheRadioThatStuck() {
        assertEquals(1, WifiEnable.setting(on = true))
        assertEquals("enabled", WifiEnable.command(on = true))
        assertEquals(0, WifiEnable.setting(on = false))
        assertEquals("disabled", WifiEnable.command(on = false))
        assertEquals(
            WifiEnable.Result.ON,
            WifiEnable.result(secureAllowed = true, wantedOn = true, radioNow = true),
        )
        assertEquals(
            WifiEnable.Result.OFF,
            WifiEnable.result(secureAllowed = true, wantedOn = false, radioNow = false),
        )
    }

    @Test
    fun mismatchOrMissingGrantFailsWithoutAPanel() {
        assertEquals(
            WifiEnable.Result.FAILED,
            WifiEnable.result(secureAllowed = true, wantedOn = true, radioNow = false),
        )
        assertEquals(
            WifiEnable.Result.FAILED,
            WifiEnable.result(secureAllowed = true, wantedOn = false, radioNow = true),
        )
        assertEquals(
            WifiEnable.Result.FAILED,
            WifiEnable.result(secureAllowed = false, wantedOn = true, radioNow = false),
        )
        assertEquals(
            WifiEnable.Result.FAILED,
            WifiEnable.result(secureAllowed = false, wantedOn = true, radioNow = true),
        )
    }
}
