package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeDensityTest {
    @Test
    fun everyHomeIconIsTwoOnARow() {
        assertEquals(2, HomeDensity.COLUMNS)
    }
}
