package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeLockTest {
    @Test
    fun swipeLockCanBeDismissed() {
        assertTrue(SwipeLock.dismissSwipe(keyguardSecure = false))
    }

    @Test
    fun secureLockStays() {
        assertFalse(SwipeLock.dismissSwipe(keyguardSecure = true))
    }
}
