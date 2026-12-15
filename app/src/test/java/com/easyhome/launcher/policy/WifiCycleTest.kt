package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiCycleTest {
    @Test
    fun grantPathTurnsWifiOffThenOn() {
        val steps = WifiCycle.steps()
        assertEquals(listOf(0, 1), steps.map { it.setting })
        assertEquals(listOf("disabled", "enabled"), steps.map { it.command })
        assertTrue(WifiCycle.GAP_MS >= 500L)
        assertEquals(
            WifiEnable.Result.ENABLED,
            WifiEnable.result(secureAllowed = true, radioAccepted = false),
        )
    }
}
