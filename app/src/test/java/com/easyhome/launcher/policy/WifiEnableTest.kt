package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class WifiEnableTest {
    @Test
    fun radioSuccessDoesNotNeedThePanel() {
        assertEquals(
            WifiEnable.Result.ENABLED,
            WifiEnable.result(radioAccepted = true, secureAllowed = false, secureAccepted = false),
        )
    }

    @Test
    fun secureSettingTurnsWifiOnWhenTheRadioCallIsRefused() {
        assertEquals(
            WifiEnable.Result.ENABLED,
            WifiEnable.result(radioAccepted = false, secureAllowed = true, secureAccepted = true),
        )
    }

    @Test
    fun panelIsLastWhenNothingCanChangeWifi() {
        assertEquals(
            WifiEnable.Result.PANEL,
            WifiEnable.result(radioAccepted = false, secureAllowed = false, secureAccepted = false),
        )
        assertEquals(
            WifiEnable.Result.PANEL,
            WifiEnable.result(radioAccepted = false, secureAllowed = true, secureAccepted = false),
        )
    }
}
