package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallConfirmTest {
    @Test
    fun secondTapOnTheSameCallConfirms() {
        assertFalse(CallConfirm.confirmed(null, null, 4, "phone"))
        assertFalse(CallConfirm.confirmed(4, "phone", 4, "whatsapp"))
        assertFalse(CallConfirm.confirmed(4, "phone", 5, "phone"))
        assertTrue(CallConfirm.confirmed(4, "phone", 4, "phone"))
    }
}
