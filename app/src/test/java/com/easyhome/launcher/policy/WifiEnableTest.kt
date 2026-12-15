package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class WifiEnableTest {
    @Test
    fun silentStaysClosedWhenTheRadioMatches() {
        assertEquals(1, WifiEnable.setting(on = true))
        assertEquals("enabled", WifiEnable.command(on = true))
        assertEquals(0, WifiEnable.setting(on = false))
        assertEquals("disabled", WifiEnable.command(on = false))
        assertEquals(
            WifiEnable.Result.SILENT,
            WifiEnable.result(secureAllowed = true, wantedOn = true, radioNow = true),
        )
        assertEquals(
            WifiEnable.Result.SILENT,
            WifiEnable.result(secureAllowed = true, wantedOn = false, radioNow = false),
        )
    }

    @Test
    fun panelOpensWhenTheSilentChangeDoesNotStick() {
        assertEquals(
            WifiEnable.Result.PANEL,
            WifiEnable.result(secureAllowed = true, wantedOn = true, radioNow = false),
        )
        assertEquals(
            WifiEnable.Result.PANEL,
            WifiEnable.result(secureAllowed = true, wantedOn = false, radioNow = true),
        )
    }

    @Test
    fun panelIsTheControlWithoutTheGrant() {
        assertEquals(
            WifiEnable.Result.PANEL,
            WifiEnable.result(secureAllowed = false, wantedOn = true, radioNow = false),
        )
        assertEquals(
            WifiEnable.Result.PANEL,
            WifiEnable.result(secureAllowed = false, wantedOn = false, radioNow = true),
        )
    }
}
