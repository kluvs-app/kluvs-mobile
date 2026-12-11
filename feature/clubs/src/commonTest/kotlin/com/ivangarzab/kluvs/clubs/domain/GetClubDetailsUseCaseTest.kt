package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.Session
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GetClubDetailsUseCaseTest {

    private lateinit var clubRepository: ClubRepository
    private lateinit var useCase: GetClubDetailsUseCase

    private val clubId = "club-123"

    @BeforeTest
    fun setup() {
        clubRepository = mock<ClubRepository>()
        useCase = GetClubDetailsUseCase(clubRepository)
    }

    private fun discussion(id: String, date: LocalDateTime) =
        Discussion(id = id, sessionId = "session-1", title = "Discussion $id", date = date)

    private fun clubWith(vararg discussions: Discussion) = Club(
        id = clubId,
        name = "Test Club",
        activeSession = Session(
            id = "session-1",
            clubId = clubId,
            book = Book(id = "b1", title = "Book", author = "Author", edition = null, year = null, isbn = null),
            dueDate = null,
            discussions = discussions.toList()
        )
    )

    @Test
    fun `returns the club with no next discussion when it has no active session`() = runTest {
        val club = Club(id = clubId, name = "Test Club")
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(club)

        val result = useCase(clubId)

        assertTrue(result.isSuccess)
        assertEquals(club, result.getOrNull()?.club)
        assertNull(result.getOrNull()?.nextDiscussion)
        verifySuspend { clubRepository.getClub(clubId) }
    }

    @Test
    fun `next discussion is the earliest one that hasn't started`() = runTest {
        val past = discussion("past", LocalDateTime(2024, 1, 1, 19, 0))
        val later = discussion("later", LocalDateTime(2099, 7, 1, 19, 0))
        val sooner = discussion("sooner", LocalDateTime(2099, 6, 1, 19, 0))
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(clubWith(past, later, sooner))

        val result = useCase(clubId)

        assertEquals("sooner", result.getOrNull()?.nextDiscussion?.id)
    }

    @Test
    fun `no next discussion when every discussion has passed`() = runTest {
        val past = discussion("past", LocalDateTime(2024, 1, 1, 19, 0))
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(clubWith(past))

        val result = useCase(clubId)

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull()?.nextDiscussion)
    }

    @Test
    fun `returns failure when repository fails`() = runTest {
        val exception = Exception("Club not found")
        everySuspend { clubRepository.getClub(clubId) } returns Result.failure(exception)

        val result = useCase(clubId)

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }
}
