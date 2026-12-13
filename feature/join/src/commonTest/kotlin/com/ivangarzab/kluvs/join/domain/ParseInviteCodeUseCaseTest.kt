package com.ivangarzab.kluvs.join.domain

import com.ivangarzab.kluvs.data.domain.ParseInviteLinkUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ParseInviteCodeUseCaseTest {

    private val parse = ParseInviteCodeUseCase(ParseInviteLinkUseCase())
    private val code = "9f8c1e2a-0000-4444-8888-aabbccddeeff"

    @Test
    fun `a code reads as itself`() {
        assertEquals(code, parse(code))
    }

    @Test
    fun `spaces around a code are ignored`() {
        assertEquals(code, parse("  $code \n"))
    }

    @Test
    fun `an uppercase code is accepted`() {
        assertEquals(code.uppercase(), parse(code.uppercase()))
    }

    @Test
    fun `an invite link reads as its token`() {
        assertEquals(code, parse("https://app.kluvs.com/join/$code"))
        assertEquals(code, parse("https://app.kluvs.xyz/join/$code?utm=discord"))
    }

    @Test
    fun `a link that isn't an invite link is not a code`() {
        assertNull(parse("https://kluvs.com/join/$code"))
        assertNull(parse("https://example.com/join/$code"))
    }

    @Test
    fun `text that isn't a UUID is not a code`() {
        assertNull(parse("hello"))
        assertNull(parse("9f8c1e2a-0000-4444-8888"))
        assertNull(parse("${code}x"))
    }

    @Test
    fun `a blank field is not a code`() {
        assertNull(parse("   "))
    }
}
