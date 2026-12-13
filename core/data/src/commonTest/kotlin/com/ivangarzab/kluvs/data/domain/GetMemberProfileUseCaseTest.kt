package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.Member
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GetMemberProfileUseCaseTest {

    private val memberRepository = mock<MemberRepository>()
    private val useCase = GetMemberProfileUseCase(memberRepository)

    private val userId = "user-123"

    private suspend fun profileOf(member: Member): Member {
        everySuspend { memberRepository.getMemberByUserId(userId, false) } returns Result.success(member)
        return useCase(userId).getOrThrow()
    }

    @Test
    fun `returns the member with its stored handle`() = runTest {
        val member = Member(id = "member-456", name = "John Doe", handle = "johnny", userId = userId, booksRead = 15)

        assertEquals(member, profileOf(member))
    }

    @Test
    fun `derives a handle from the name when the member has none`() = runTest {
        assertEquals("johndoe", profileOf(Member(id = "m1", name = "John Doe")).handle)
    }

    @Test
    fun `derives a handle from a name with several words`() = runTest {
        assertEquals("janemarysmith", profileOf(Member(id = "m1", name = "Jane Mary Smith")).handle)
    }

    @Test
    fun `strips the at sign from a stored handle`() = runTest {
        assertEquals("johnny", profileOf(Member(id = "m1", name = "John Doe", handle = "@johnny")).handle)
    }

    @Test
    fun `passes forceRefresh to the repository`() = runTest {
        everySuspend { memberRepository.getMemberByUserId(userId, true) } returns
            Result.success(Member(id = "m1", name = "John Doe"))

        useCase(userId, forceRefresh = true)

        verifySuspend { memberRepository.getMemberByUserId(userId, true) }
    }

    @Test
    fun `propagates repository failure`() = runTest {
        val exception = Exception("Member not found")
        everySuspend { memberRepository.getMemberByUserId(userId, false) } returns Result.failure(exception)

        val result = useCase(userId)

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }
}
