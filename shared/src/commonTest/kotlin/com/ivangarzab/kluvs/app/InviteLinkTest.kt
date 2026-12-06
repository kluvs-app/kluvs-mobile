package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.join.domain.ParseInviteLinkUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InviteLinkTest {

    @Test
    fun `build produces a join URL for the flavored origin`() {
        val url = InviteLink.build("abc-123")

        assertTrue(url.endsWith("/join/abc-123"), "unexpected URL: $url")
        assertTrue(url.startsWith("https://app.kluvs."), "unexpected origin: $url")
    }

    @Test
    fun `build output round-trips back through ParseInviteLinkUseCase`() {
        assertEquals("abc-123", ParseInviteLinkUseCase()(InviteLink.build("abc-123")))
    }
}
