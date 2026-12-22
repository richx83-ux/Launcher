package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactActionsTest {
    @Test
    fun whatsAppChatUsesDigitsOnly() {
        assertEquals("447700900123", ContactActions.digits("+44 7700 900123"))
        assertEquals(
            "https://api.whatsapp.com/send?phone=447700900123",
            ContactActions.whatsAppChatUrl("447700900123"),
        )
    }

    @Test
    fun messagesOpensTheComposerForThatNumber() {
        assertEquals("smsto:07700 900123", ContactActions.smsUri(" 07700 900123 "))
    }

    @Test
    fun whatsAppBusinessUsesItsOwnCallType() {
        assertEquals(ContactActions.WHATSAPP_VOICE, ContactActions.voiceMime("com.whatsapp"))
        assertEquals(ContactActions.WHATSAPP_BUSINESS_VOICE, ContactActions.voiceMime("com.whatsapp.w4b"))
    }
}
