package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.Session
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class GetActiveSessionUseCaseTest {

    private lateinit var clubRepository: ClubRepository
    private lateinit var useCase: GetActiveSessionUseCase

    private val clubId = "club-123"

    @BeforeTest
    fun setup() {
        clubRepository = mock<ClubRepository>()
        useCase = GetActiveSessionUseCase(clubRepository)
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
    fun `returns null when club has no active session`() = runTest {
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(Club(id = clubId, name = "Test Club"))

        val result = useCase(clubId)

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun `sorts discussions chronologically`() = runTest {
        val third = discussion("third", LocalDateTime(2026, 3, 1, 19, 0))
        val first = discussion("first", LocalDateTime(2026, 1, 15, 19, 0))
        val second = discussion("second", LocalDateTime(2026, 2, 1, 19, 0))
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(clubWith(third, first, second))

        val result = useCase(clubId)

        assertEquals(listOf("first", "second", "third"), result.getOrNull()?.session?.discussions?.map { it.id })
    }

    @Test
    fun `next discussion is the first one that has not started yet`() = runTest {
        val past = discussion("past", LocalDateTime(2024, 1, 1, 19, 0))
        val sooner = discussion("sooner", LocalDateTime(2099, 6, 1, 19, 0))
        val later = discussion("later", LocalDateTime(2099, 7, 1, 19, 0))
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(clubWith(later, past, sooner))

        val result = useCase(clubId)

        assertEquals("sooner", result.getOrNull()?.nextDiscussionId)
    }

    @Test
    fun `a discussion later today is next and one earlier today is past`() = runTest {
        val now = Clock.System.now()
        val earlierToday = discussion("earlier", (now - 1.minutes).toLocalDateTime(TimeZone.currentSystemDefault()))
        val laterToday = discussion("later", (now + 1.hours).toLocalDateTime(TimeZone.currentSystemDefault()))
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(clubWith(laterToday, earlierToday))

        val result = useCase(clubId)

        assertEquals("later", result.getOrNull()?.nextDiscussionId)
    }

    @Test
    fun `no next discussion when every discussion has passed`() = runTest {
        val first = discussion("first", LocalDateTime(2024, 1, 1, 19, 0))
        val second = discussion("second", LocalDateTime(2024, 2, 1, 19, 0))
        everySuspend { clubRepository.getClub(clubId) } returns Result.success(clubWith(first, second))

        val result = useCase(clubId)

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull()?.nextDiscussionId)
    }

    @Test
    fun `returns failure when repository fails`() = runTest {
        val exception = Exception("Network error")
        everySuspend { clubRepository.getClub(clubId) } returns Result.failure(exception)

        val result = useCase(clubId)

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }
}
