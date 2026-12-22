package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactEditGestureTest {
    @Test
    fun fifthTapOnTheSameContactOpensEdit() {
        var count = 0
        repeat(4) {
            count = ContactEditGesture.nextCount(count, sameContact = true, sinceLastMs = 400)
            assertFalse(ContactEditGesture.ready(count))
        }
        count = ContactEditGesture.nextCount(count, sameContact = true, sinceLastMs = 400)
        assertTrue(ContactEditGesture.ready(count))
    }

    @Test
    fun anotherContactOrASlowTapStartsAgain() {
        assertEquals(1, ContactEditGesture.nextCount(4, sameContact = false, sinceLastMs = 200))
        assertEquals(1, ContactEditGesture.nextCount(4, sameContact = true, sinceLastMs = 5_001))
    }
}
