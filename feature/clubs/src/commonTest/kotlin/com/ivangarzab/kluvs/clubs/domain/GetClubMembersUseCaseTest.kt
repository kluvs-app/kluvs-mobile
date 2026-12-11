package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubMember
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.Role
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GetClubMembersUseCaseTest {

    private lateinit var clubRepository: ClubRepository
    private lateinit var useCase: GetClubMembersUseCase

    private val clubId = "club-123"

    @BeforeTest
    fun setup() {
        clubRepository = mock<ClubRepository>()
        useCase = GetClubMembersUseCase(clubRepository)
    }

    private fun clubMember(id: String, name: String, role: Role) =
        ClubMember(role = role, member = Member(id = id, name = name))

    @Test
    fun `returns members sorted by role`() = runTest {
        val club = Club(
            id = clubId,
            name = "Test Club",
            members = listOf(
                clubMember("m1", "Alice", Role.MEMBER),
                clubMember("m2", "Bob", Role.OWNER),
                clubMember("m3", "Charlie", Role.ADMIN)
            )
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        val result = useCase(clubId)

        assertTrue(result.isSuccess)
        assertEquals(listOf("Bob", "Charlie", "Alice"), result.getOrNull()?.map { it.member.name })
        assertEquals(listOf(Role.OWNER, Role.ADMIN, Role.MEMBER), result.getOrNull()?.map { it.role })
    }

    @Test
    fun `keeps the order of members with the same role`() = runTest {
        val club = Club(
            id = clubId,
            name = "Test Club",
            members = listOf(
                clubMember("m1", "Alice", Role.MEMBER),
                clubMember("m2", "Bob", Role.MEMBER),
                clubMember("m3", "Charlie", Role.MEMBER)
            )
        )
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        val result = useCase(clubId)

        assertEquals(listOf("Alice", "Bob", "Charlie"), result.getOrNull()?.map { it.member.name })
    }

    @Test
    fun `returns empty list when club has no members`() = runTest {
        everySuspend { clubRepository.getClub(clubId) } returns
            Result.success(Club(id = clubId, name = "Test Club", members = null))

        val result = useCase(clubId)

        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()!!.isEmpty())
    }

    @Test
    fun `returns failure when repository fails`() = runTest {
        val exception = Exception("Network error")
        everySuspend { clubRepository.getClub(clubId) } returns Result.failure(exception)

        val result = useCase(clubId)

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }

    @Test
    fun `cached reads the sorted members from the cache`() = runTest {
        val club = Club(
            id = clubId,
            name = "Test Club",
            members = listOf(clubMember("m1", "Alice", Role.MEMBER), clubMember("m2", "Bob", Role.OWNER))
        )
        everySuspend { clubRepository.getCachedClub(clubId) } returns club

        assertEquals(listOf("Bob", "Alice"), useCase.cached(clubId)?.map { it.member.name })
    }

    @Test
    fun `cached is null when the club isn't cached`() = runTest {
        everySuspend { clubRepository.getCachedClub(clubId) } returns null

        assertNull(useCase.cached(clubId))
    }
}
