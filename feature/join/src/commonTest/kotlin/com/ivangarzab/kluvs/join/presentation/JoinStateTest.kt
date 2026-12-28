package com.ivangarzab.kluvs.join.presentation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JoinStateTest {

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
