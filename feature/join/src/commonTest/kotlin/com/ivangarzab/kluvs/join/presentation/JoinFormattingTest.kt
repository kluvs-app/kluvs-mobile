package com.ivangarzab.kluvs.join.presentation

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class JoinFormattingTest {

    private val now = LocalDateTime(2026, 12, 5, 10, 0)

    @Test
    fun `count line reads one member in the singular`() {
        assertEquals("1 member", memberCountLine(1, null))
    }

    @Test
    fun `count line reads several members in the plural`() {
        assertEquals("12 members", memberCountLine(12, null))
        assertEquals("0 members", memberCountLine(0, null))
    }

    @Test
    fun `count line adds the founding year when known`() {
        assertEquals("12 members · since 2019", memberCountLine(12, 2019))
        assertEquals("1 member · since 2024", memberCountLine(1, 2024))
    }

    @Test
    fun `a discussion later today reads Today at`() {
        val text = nextDiscussionText(LocalDateTime(2026, 12, 5, 19, 0), now)

        assertEquals(NextDiscussionText("Today at 7:00 PM", "Next discussion"), text)
    }

    @Test
    fun `a discussion tomorrow reads Tomorrow at`() {
        val text = nextDiscussionText(LocalDateTime(2026, 12, 6, 9, 30), now)

        assertEquals(NextDiscussionText("Tomorrow at 9:30 AM", "Next discussion"), text)
    }

    @Test
    fun `a later discussion reads its date and time with the days to go`() {
        val text = nextDiscussionText(LocalDateTime(2026, 12, 10, 19, 0), now)

        assertEquals(NextDiscussionText("December 10, 2026 at 7:00 PM", "Next discussion · in 5 days"), text)
    }

    @Test
    fun `a discussion in two days counts days by calendar date`() {
        val text = nextDiscussionText(LocalDateTime(2026, 12, 7, 0, 30), LocalDateTime(2026, 12, 5, 23, 0))

        assertEquals("Next discussion · in 2 days", text.hint)
    }

    @Test
    fun `a long code is shortened in the middle`() {
        assertEquals("9f8c1e2a…eeff", shortenCodeInMiddle("9f8c1e2a-0000-4444-8888-aabbccddeeff"))
    }

    @Test
    fun `a short code is left whole`() {
        assertEquals("abc123", shortenCodeInMiddle("abc123"))
        assertEquals("1234567890123", shortenCodeInMiddle("1234567890123"))
    }
}
