package com.ivangarzab.kluvs.data.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class BuildInviteLinkUseCaseTest {

    private val buildLink = BuildInviteLinkUseCase("https://app.kluvs.xyz")

    @Test
    fun `builds a join URL on the given origin`() {
        assertEquals("https://app.kluvs.xyz/join/abc-123", buildLink("abc-123"))
    }

    @Test
    fun `built link round-trips back through the parser`() {
        assertEquals("abc-123", ParseInviteLinkUseCase()(buildLink("abc-123")))
    }
}
