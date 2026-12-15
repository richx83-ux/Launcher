package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class WifiEnableTest {
    @Test
    fun grantNeverOpensThePanel() {
        assertEquals(
            WifiEnable.Result.ENABLED,
            WifiEnable.result(secureAllowed = true, radioAccepted = false),
        )
    }

    @Test
    fun radioSuccessDoesNotNeedThePanel() {
        assertEquals(
            WifiEnable.Result.ENABLED,
            WifiEnable.result(secureAllowed = false, radioAccepted = true),
        )
    }

    @Test
    fun panelIsLastWhenTheAppCannotChangeWifi() {
        assertEquals(
            WifiEnable.Result.PANEL,
            WifiEnable.result(secureAllowed = false, radioAccepted = false),
        )
    }
}
