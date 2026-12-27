package com.supershade.util

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationTextCleanupTest {
    @Test fun dropsInvisiblePaddingAfterTheText() {
        val pad = "\u034F \u200C\u00A0\n".repeat(30)
        assertEquals("Ordered: rack", cleanNotificationText("Ordered: rack \u034F \u200C\n$pad"))
    }

    @Test fun keepsOneBlankLineBetweenParagraphs() {
        assertEquals("Hi\n\nBye", cleanNotificationText("\n\nHi\n\n\u200B\n\n\nBye\n\n"))
    }

    @Test fun leavesEmojiAlone() {
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67"
        assertEquals(family, cleanNotificationText(family))
    }
}
