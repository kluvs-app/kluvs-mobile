package com.ivangarzab.kluvs.join.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ParseInviteLinkUseCaseTest {

    private val parseToken = ParseInviteLinkUseCase()

    @Test
    fun `parses a production invite link`() {
        assertEquals(
            "9f8c1e2a-0000-4444-8888-aabbccddeeff",
            parseToken("https://app.kluvs.com/join/9f8c1e2a-0000-4444-8888-aabbccddeeff")
        )
    }

    @Test
    fun `parses an integration invite link regardless of build flavor`() {
        assertEquals("tok", parseToken("https://app.kluvs.xyz/join/tok"))
    }

    @Test
    fun `parses despite host casing`() {
        assertEquals("tok", parseToken("https://APP.KLUVS.COM/join/tok"))
    }

    @Test
    fun `ignores query string and fragment`() {
        assertEquals("tok", parseToken("https://app.kluvs.com/join/tok?utm=discord"))
        assertEquals("tok", parseToken("https://app.kluvs.com/join/tok#section"))
    }

    @Test
    fun `tolerates a trailing slash`() {
        assertEquals("tok", parseToken("https://app.kluvs.com/join/tok/"))
    }

    @Test
    fun `rejects the marketing domain that has no join route`() {
        assertNull(parseToken("https://kluvs.com/join/tok"))
    }

    @Test
    fun `rejects an unrelated host`() {
        assertNull(parseToken("https://evil.example.com/join/tok"))
    }

    @Test
    fun `rejects a host that merely ends with a known host`() {
        assertNull(parseToken("https://notapp.kluvs.com/join/tok"))
    }

    @Test
    fun `rejects non-https schemes`() {
        assertNull(parseToken("http://app.kluvs.com/join/tok"))
        assertNull(parseToken("kluvs://auth/callback"))
    }

    @Test
    fun `rejects a different path on a known host`() {
        assertNull(parseToken("https://app.kluvs.com/clubs/tok"))
        assertNull(parseToken("https://app.kluvs.com/joinery/tok"))
    }

    @Test
    fun `rejects a missing token`() {
        assertNull(parseToken("https://app.kluvs.com/join/"))
        assertNull(parseToken("https://app.kluvs.com/join"))
    }

    @Test
    fun `rejects extra path segments after the token`() {
        assertNull(parseToken("https://app.kluvs.com/join/tok/extra"))
    }

    @Test
    fun `rejects garbage`() {
        assertNull(parseToken(""))
        assertNull(parseToken("not a url"))
        assertNull(parseToken("https://app.kluvs.com"))
    }
}
