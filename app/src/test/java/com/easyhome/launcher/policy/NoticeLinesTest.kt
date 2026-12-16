package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeLinesTest {
    @Test
    fun ringingUsesTheCallerName() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = "com.samsung.android.incallui",
                    category = "call",
                    title = "Ada Lovelace",
                    text = "Incoming call",
                ),
            ),
        )
        assertTrue(feed.ringing)
        assertEquals("Ada Lovelace", feed.ringingName)
    }

    @Test
    fun missedCallIsNotRinging() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = "com.google.android.dialer",
                    category = "missed_call",
                    title = "Ada Lovelace",
                    text = "Missed call",
                ),
            ),
        )
        assertFalse(feed.ringing)
    }

    @Test
    fun unknownCallerHasNoName() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = "com.android.dialer",
                    category = "call",
                    title = "Incoming call",
                    text = null,
                    callStyle = true,
                ),
            ),
        )
        assertTrue(feed.ringing)
        assertNull(feed.ringingName)
    }

    @Test
    fun unreadWhatsAppKeepsThePersonAndSkipsTheSummary() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    title = "WhatsApp",
                    text = "2 new messages",
                    groupSummary = true,
                ),
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    title = "Grace Hopper",
                    text = "Hello",
                ),
                notice(
                    packageName = NoticeLines.WHATSAPP_BUSINESS,
                    title = "Shop",
                    text = "Ready",
                ),
            ),
        )
        assertEquals(listOf("Grace Hopper", "Shop"), feed.whatsAppNames)
        assertFalse(feed.whatsAppSummary)
    }

    @Test
    fun alreadyPostedWhatsAppMessageShowsThePerson() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "msg",
                    title = "Doreen Stafford",
                    text = "Hello",
                ),
            ),
        )
        assertEquals(listOf("Doreen Stafford"), feed.whatsAppNames)
        assertFalse(feed.whatsAppSummary)
    }

    @Test
    fun whatsAppCallIsRingingNotAMessage() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "call",
                    title = "Grace Hopper",
                    text = "Incoming voice call",
                ),
            ),
        )
        assertTrue(feed.ringing)
        assertEquals("Grace Hopper", feed.ringingName)
        assertTrue(feed.whatsAppNames.isEmpty())
    }

    @Test
    fun pixelWhatsAppChatStillShowsWhenTheTitleIsGeneric() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "msg",
                    title = "WhatsApp",
                    text = "2 messages",
                    groupSummary = false,
                    channelId = "individual_chat_defaults_13",
                    ongoing = true,
                    count = 2,
                ),
            ),
        )
        assertTrue(feed.whatsAppNames.isEmpty())
        assertTrue(feed.whatsAppSummary)
        assertFalse(feed.ringing)
    }

    @Test
    fun senderNameShowsWhenTheTitleIsOnlyWhatsApp() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "msg",
                    title = "WhatsApp",
                    text = "Hello",
                    channelId = "individual_chat_defaults_13",
                    senders = listOf("Doreen Stafford", "You"),
                    count = 2,
                ),
            ),
        )
        assertEquals(listOf("Doreen Stafford"), feed.whatsAppNames)
        assertFalse(feed.whatsAppSummary)
    }

    @Test
    fun otherAppsDoNotLookLikeWhatsApp() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = "com.google.android.apps.messaging",
                    category = "msg",
                    title = "Ada Lovelace",
                    text = "Hello",
                    channelId = "individual_chat_defaults_13",
                    count = 2,
                ),
            ),
        )
        assertTrue(feed.whatsAppNames.isEmpty())
        assertFalse(feed.whatsAppSummary)
    }

    @Test
    fun bundledWhatsAppWithoutNamesIsASummary() {
        val feed = NoticeLines.from(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    title = "WhatsApp",
                    text = "3 messages",
                    groupSummary = true,
                ),
            ),
        )
        assertTrue(feed.whatsAppNames.isEmpty())
        assertTrue(feed.whatsAppSummary)
    }

    private fun notice(
        packageName: String,
        category: String? = null,
        title: String? = null,
        text: String? = null,
        groupSummary: Boolean = false,
        callStyle: Boolean = false,
        channelId: String? = null,
        ongoing: Boolean = false,
        count: Int = 0,
        senders: List<String> = emptyList(),
    ) = NoticeLines.Posted(
        packageName = packageName,
        category = category,
        title = title,
        text = text,
        groupSummary = groupSummary,
        callStyle = callStyle,
        senders = senders,
        channelId = channelId,
        ongoing = ongoing,
        count = count,
    )
}
