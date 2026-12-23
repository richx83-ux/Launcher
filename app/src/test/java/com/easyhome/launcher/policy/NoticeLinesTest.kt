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
    fun unreadSmsIsItsOwnNotice() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = NoticeLines.GOOGLE_MESSAGES,
                    category = "msg",
                    title = "Ada Lovelace",
                    text = "Hello",
                    count = 1,
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.SMS, pick?.kind)
        assertEquals("Ada Lovelace", pick?.name)
        assertEquals(NoticeLines.GOOGLE_MESSAGES, pick?.packageName)
    }

    @Test
    fun samsungSmsAlsoShows() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = NoticeLines.SAMSUNG_MESSAGES,
                    category = "msg",
                    title = "Grace Hopper",
                    text = "On my way",
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.SMS, pick?.kind)
        assertEquals("Grace Hopper", pick?.name)
    }

    @Test
    fun whatsAppWinsOverSms() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = NoticeLines.GOOGLE_MESSAGES,
                    category = "msg",
                    title = "Ada Lovelace",
                    text = "Hello",
                ),
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "msg",
                    title = "Doreen Stafford",
                    text = "Hi",
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.WHATSAPP, pick?.kind)
    }

    @Test
    fun missedCallWinsOverSms() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = NoticeLines.SAMSUNG_MESSAGES,
                    category = "msg",
                    title = "Ada Lovelace",
                    text = "Hello",
                ),
                notice(
                    packageName = "com.android.dialer",
                    category = "missed_call",
                    title = "Grace Hopper",
                    text = "Missed call",
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.MISSED, pick?.kind)
    }

    @Test
    fun noNoticeLeavesTheMiddleEmpty() {
        assertNull(NoticeLines.pick(emptyList()))
    }

    @Test
    fun missedCallIsItsOwnNotice() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = "com.google.android.dialer",
                    category = "missed_call",
                    title = "Ada Lovelace",
                    text = "Missed call",
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.MISSED, pick?.kind)
        assertEquals("Ada Lovelace", pick?.name)
    }

    @Test
    fun ringingWinsOverAMissedCall() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = "com.android.dialer",
                    category = "missed_call",
                    title = "Ada Lovelace",
                    text = "Missed call",
                ),
                notice(
                    packageName = "com.android.dialer",
                    category = "call",
                    title = "Grace Hopper",
                    text = "Incoming call",
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.CALL, pick?.kind)
        assertEquals("Grace Hopper", pick?.name)
    }

    @Test
    fun aChatThatMentionsAMissedCallStaysWhatsApp() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "msg",
                    title = "Doreen Stafford",
                    text = "I missed your call",
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.WHATSAPP, pick?.kind)
    }

    @Test
    fun missedCallWinsOverWhatsApp() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "msg",
                    title = "Doreen Stafford",
                    text = "Hello",
                ),
                notice(
                    packageName = "com.android.dialer",
                    category = "call",
                    title = "Ada Lovelace",
                    text = "Missed call",
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.MISSED, pick?.kind)
    }

    @Test
    fun whatsAppIsTheIconWhenNobodyIsRinging() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "msg",
                    title = "Doreen Stafford",
                    text = "Hello",
                    channelId = "individual_chat_defaults_13",
                    count = 2,
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.WHATSAPP, pick?.kind)
        assertEquals("Doreen Stafford", pick?.name)
        assertEquals(0, pick?.index)
    }

    @Test
    fun aRingingCallReplacesTheWhatsAppIcon() {
        val pick = NoticeLines.pick(
            listOf(
                notice(
                    packageName = NoticeLines.WHATSAPP,
                    category = "msg",
                    title = "Doreen Stafford",
                    text = "Hello",
                ),
                notice(
                    packageName = "com.android.dialer",
                    category = "call",
                    title = "Ada Lovelace",
                    text = "Incoming call",
                ),
            ),
        )
        assertEquals(NoticeLines.Kind.CALL, pick?.kind)
        assertEquals("Ada Lovelace", pick?.name)
        assertEquals("com.android.dialer", pick?.packageName)
        assertEquals(1, pick?.index)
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
