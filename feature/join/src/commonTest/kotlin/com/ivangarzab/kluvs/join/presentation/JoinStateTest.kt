package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.model.InvitePreview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JoinStateTest {

    private fun loaded(memberCount: Int, foundedYear: Int?) = InvitationStatus.Loaded(
        preview = InvitePreview(
            id = "club-1",
            name = "Sci-Fi Club",
            memberCount = memberCount,
            memberInitials = emptyList(),
            currentBook = null,
            nextDiscussionAt = null,
            foundedYear = foundedYear
        ),
        nextDiscussion = null
    )

    @Test
    fun `count line reads one member in the singular`() {
        assertEquals("1 member", loaded(1, null).countLine)
    }

    @Test
    fun `count line reads several members in the plural`() {
        assertEquals("12 members", loaded(12, null).countLine)
        assertEquals("0 members", loaded(0, null).countLine)
    }

    @Test
    fun `count line adds the founding year when known`() {
        assertEquals("12 members · since 2019", loaded(12, 2019).countLine)
        assertEquals("1 member · since 2024", loaded(1, 2024).countLine)
    }

    @Test
    fun `a long code is shortened in the middle`() {
        assertEquals("9f8c1e2a…eeff", JoinState(token = "9f8c1e2a-0000-4444-8888-aabbccddeeff").shortCode)
    }

    @Test
    fun `a short code shows whole`() {
        assertEquals("abc123", JoinState(token = "abc123").shortCode)
        assertEquals("1234567890123", JoinState(token = "1234567890123").shortCode)
    }

    @Test
    fun `no token means no short code`() {
        assertNull(JoinState().shortCode)
    }
}
