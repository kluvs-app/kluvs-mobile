package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.navigation.Destination
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResolveNotificationDestinationUseCaseTest {

    private val resolve = ResolveNotificationDestinationUseCase()

    private fun payload(type: String, discussionId: String? = "disc-1", clubId: String? = "club-1") =
        buildMap {
            put("type", type)
            clubId?.let { put("club_id", it) }
            put("session_id", "session-1")
            discussionId?.let { put("discussion_id", it) }
        }

    @Test
    fun `discussion reminder 24h opens the discussion`() {
        assertEquals(Destination.Discussion("club-1", "disc-1"), resolve(payload("discussion_reminder_24h")))
    }

    @Test
    fun `discussion reminder 1h opens the discussion`() {
        assertEquals(Destination.Discussion("club-1", "disc-1"), resolve(payload("discussion_reminder_1h")))
    }

    @Test
    fun `new discussion opens the discussion`() {
        assertEquals(Destination.Discussion("club-1", "disc-1"), resolve(payload("new_discussion")))
    }

    @Test
    fun `new discussion post opens the discussion`() {
        assertEquals(Destination.Discussion("club-1", "disc-1"), resolve(payload("new_discussion_post")))
    }

    @Test
    fun `a discussion notification without discussion_id opens the club`() {
        assertEquals(Destination.ClubDetails("club-1"), resolve(payload("new_discussion", discussionId = null)))
        assertEquals(Destination.ClubDetails("club-1"), resolve(payload("discussion_reminder_1h", discussionId = "")))
    }

    @Test
    fun `session started opens the club`() {
        assertEquals(Destination.ClubDetails("club-1"), resolve(payload("session_started", discussionId = null)))
    }

    @Test
    fun `member joined opens the club`() {
        assertEquals(Destination.ClubDetails("club-1"), resolve(payload("member_joined", discussionId = null)))
    }

    @Test
    fun `an unknown type opens nothing`() {
        assertNull(resolve(payload("club_deleted")))
    }

    @Test
    fun `a payload without a type opens nothing`() {
        assertNull(resolve(mapOf("club_id" to "club-1")))
    }

    @Test
    fun `a missing or blank club_id opens nothing`() {
        assertNull(resolve(payload("session_started", clubId = null)))
        assertNull(resolve(payload("new_discussion", clubId = " ")))
    }
}
