package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.kluvs.api.models.DiscussionCreateRequestDto
import com.ivangarzab.kluvs.api.models.DiscussionUpdateRequestDto
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.source.DiscussionLocalDataSource
import com.ivangarzab.kluvs.data.remote.source.DiscussionRemoteDataSource
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.BookSummary
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.Role
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class DiscussionRepositoryTest {

    private lateinit var remoteDataSource: DiscussionRemoteDataSource
    private lateinit var localDataSource: DiscussionLocalDataSource
    private lateinit var repository: DiscussionRepository

    private val testDiscussion = Discussion(
        id = "discussion-1",
        sessionId = "session-1",
        title = "Introduction",
        date = LocalDateTime.parse("2026-08-01T18:00:00")
    )

    @BeforeTest
    fun setup() {
        remoteDataSource = mock<DiscussionRemoteDataSource>()
        localDataSource = mock<DiscussionLocalDataSource>()
        repository = DiscussionRepositoryImpl(remoteDataSource, localDataSource, CachePolicy())

        everySuspend { localDataSource.getDiscussionDetail(any()) } returns null
        everySuspend { localDataSource.getDetailLastFetchedAt(any()) } returns null
        everySuspend { localDataSource.saveDiscussionDetail(any()) } returns Unit
        everySuspend { localDataSource.updateDetailDiscussion(any()) } returns Unit
        everySuspend { localDataSource.deleteDiscussion(any()) } returns Unit
        everySuspend { localDataSource.upsertDiscussion(any()) } returns true
        everySuspend { localDataSource.markClubStaleForSession(any()) } returns Unit
        everySuspend { localDataSource.markClubStaleForDiscussion(any()) } returns Unit
    }

    private val testDetail = DiscussionDetail(
        discussion = testDiscussion,
        clubId = "club-1",
        book = BookSummary(id = "1", title = "Dune"),
        myRole = Role.MEMBER,
        attendance = AttendanceRoster(responses = emptyList(), totalMembers = 3),
        myNote = null
    )

    private fun now() = Clock.System.now().toEpochMilliseconds()

    private fun cached(lastFetchedAt: Long?) {
        everySuspend { localDataSource.getDiscussionDetail("discussion-1") } returns testDetail
        everySuspend { localDataSource.getDetailLastFetchedAt("discussion-1") } returns lastFetchedAt
    }

    @Test
    fun `getDiscussionDetail success returns the detail and caches it whole`() = runTest {
        everySuspend { remoteDataSource.getDiscussion("discussion-1") } returns Result.success(testDetail)

        val result = repository.getDiscussionDetail("discussion-1")

        assertEquals(testDetail, result.getOrNull())
        verifySuspend { localDataSource.upsertDiscussion(testDiscussion) }
        verifySuspend { localDataSource.saveDiscussionDetail(testDetail) }
    }

    @Test
    fun `getDiscussionDetail still succeeds when caching the detail fails`() = runTest {
        everySuspend { remoteDataSource.getDiscussion("discussion-1") } returns Result.success(testDetail)
        everySuspend { localDataSource.saveDiscussionDetail(any()) } throws IllegalStateException("db")

        assertEquals(testDetail, repository.getDiscussionDetail("discussion-1").getOrNull())
    }

    @Test
    fun `getDiscussionDetail serves a fresh cached detail without the network`() = runTest {
        cached(now())

        val result = repository.getDiscussionDetail("discussion-1")

        assertEquals(testDetail, result.getOrNull())
        verifySuspend(VerifyMode.not) { remoteDataSource.getDiscussion(any()) }
    }

    @Test
    fun `getDiscussionDetail refetches a stale cached detail`() = runTest {
        cached(0L)
        val fresh = testDetail.copy(clubId = "club-2")
        everySuspend { remoteDataSource.getDiscussion("discussion-1") } returns Result.success(fresh)

        val result = repository.getDiscussionDetail("discussion-1")

        assertEquals(fresh, result.getOrNull())
        verifySuspend { localDataSource.saveDiscussionDetail(fresh) }
    }

    @Test
    fun `getDiscussionDetail forceRefresh skips a fresh cache`() = runTest {
        cached(now())
        val fresh = testDetail.copy(clubId = "club-2")
        everySuspend { remoteDataSource.getDiscussion("discussion-1") } returns Result.success(fresh)

        val result = repository.getDiscussionDetail("discussion-1", forceRefresh = true)

        assertEquals(fresh, result.getOrNull())
    }

    @Test
    fun `getDiscussionDetail falls back to the stale cache when the fetch fails`() = runTest {
        cached(0L)
        everySuspend { remoteDataSource.getDiscussion("discussion-1") } returns Result.failure(AppError.NoConnection)

        val result = repository.getDiscussionDetail("discussion-1")

        assertEquals(testDetail, result.getOrNull())
        verifySuspend(VerifyMode.not) { localDataSource.deleteDiscussion(any()) }
    }

    @Test
    fun `getDiscussionDetail offline serves even a stale cache without trying the network`() = runTest {
        repository = DiscussionRepositoryImpl(remoteDataSource, localDataSource, CachePolicy(isOffline = { true }))
        cached(0L)

        val result = repository.getDiscussionDetail("discussion-1")

        assertEquals(testDetail, result.getOrNull())
        verifySuspend(VerifyMode.not) { remoteDataSource.getDiscussion(any()) }
    }

    @Test
    fun `getDiscussionDetail fails when the fetch fails and nothing is cached`() = runTest {
        everySuspend { remoteDataSource.getDiscussion("discussion-1") } returns Result.failure(AppError.NoConnection)

        val result = repository.getDiscussionDetail("discussion-1")

        assertTrue(result.isFailure)
        verifySuspend(VerifyMode.not) { localDataSource.deleteDiscussion(any()) }
    }

    @Test
    fun `getDiscussionDetail not found removes everything cached and never serves it`() = runTest {
        cached(0L)
        everySuspend { remoteDataSource.getDiscussion("discussion-1") } returns Result.failure(AppError.NotFound())

        val result = repository.getDiscussionDetail("discussion-1")

        assertTrue(result.isFailure)
        verifySuspend { localDataSource.deleteDiscussion("discussion-1") }
    }

    @Test
    fun `getDiscussionDetail forbidden removes everything cached and never serves it`() = runTest {
        cached(0L)
        everySuspend { remoteDataSource.getDiscussion("discussion-1") } returns Result.failure(AppError.Forbidden)

        val result = repository.getDiscussionDetail("discussion-1")

        assertTrue(result.isFailure)
        verifySuspend { localDataSource.deleteDiscussion("discussion-1") }
    }

    @Test
    fun `getCachedDiscussionDetail returns the cached detail whatever its age`() = runTest {
        cached(0L)

        assertEquals(testDetail, repository.getCachedDiscussionDetail("discussion-1"))
    }

    @Test
    fun `getCachedDiscussionDetail returns null when the cache read fails`() = runTest {
        everySuspend { localDataSource.getDiscussionDetail("discussion-1") } throws IllegalStateException("db")

        assertNull(repository.getCachedDiscussionDetail("discussion-1"))
    }

    @Test
    fun `createDiscussion success delegates to remote with mapped request`() = runTest {
        everySuspend { remoteDataSource.createDiscussion(any()) } returns Result.success(testDiscussion)
        val date = LocalDateTime.parse("2026-08-01T18:00:00")

        val result = repository.createDiscussion(
            sessionId = "session-1",
            title = "Introduction",
            date = date,
            location = "Discord Voice"
        )

        assertTrue(result.isSuccess)
        assertEquals(testDiscussion, result.getOrNull())
        verifySuspend {
            remoteDataSource.createDiscussion(
                DiscussionCreateRequestDto(
                    sessionId = "session-1",
                    title = "Introduction",
                    scheduledAt = "2026-08-01T18:00",
                    location = "Discord Voice"
                )
            )
        }
    }

    @Test
    fun `updateDiscussion success delegates to remote with mapped request`() = runTest {
        everySuspend { remoteDataSource.updateDiscussion(any()) } returns Result.success(testDiscussion)
        val date = LocalDateTime.parse("2026-08-01T18:00:00")

        val result = repository.updateDiscussion(
            discussionId = "discussion-1",
            title = "New Title",
            date = date,
            location = "New Room"
        )

        assertTrue(result.isSuccess)
        assertEquals(testDiscussion, result.getOrNull())
        verifySuspend {
            remoteDataSource.updateDiscussion(
                DiscussionUpdateRequestDto(
                    id = "discussion-1",
                    title = "New Title",
                    scheduledAt = "2026-08-01T18:00",
                    location = "New Room"
                )
            )
        }
    }

    @Test
    fun `deleteDiscussion success delegates to remote`() = runTest {
        everySuspend { remoteDataSource.deleteDiscussion("discussion-1") } returns Result.success(Unit)

        val result = repository.deleteDiscussion("discussion-1")

        assertTrue(result.isSuccess)
        verifySuspend { remoteDataSource.deleteDiscussion("discussion-1") }
    }

    @Test
    fun `createDiscussion success writes the discussion into the cached session`() = runTest {
        everySuspend { remoteDataSource.createDiscussion(any()) } returns Result.success(testDiscussion.copy(sessionId = null))

        repository.createDiscussion("session-1", "Introduction", LocalDateTime.parse("2026-08-01T18:00:00"))

        // A response without a session ID falls back to the session it was created in
        verifySuspend { localDataSource.upsertDiscussion(testDiscussion.copy(sessionId = "session-1")) }
        verifySuspend(VerifyMode.not) { localDataSource.markClubStaleForSession(any()) }
    }

    @Test
    fun `createDiscussion marks the owning club stale when the cache write fails`() = runTest {
        everySuspend { remoteDataSource.createDiscussion(any()) } returns Result.success(testDiscussion)
        everySuspend { localDataSource.upsertDiscussion(any()) } throws IllegalStateException("disk full")

        val result = repository.createDiscussion("session-1", "Introduction", LocalDateTime.parse("2026-08-01T18:00:00"))

        assertTrue(result.isSuccess)
        verifySuspend { localDataSource.markClubStaleForSession("session-1") }
    }

    @Test
    fun `updateDiscussion success writes the discussion into the cached session`() = runTest {
        everySuspend { remoteDataSource.updateDiscussion(any()) } returns Result.success(testDiscussion)

        repository.updateDiscussion("discussion-1", title = "New Title")

        verifySuspend { localDataSource.upsertDiscussion(testDiscussion) }
        verifySuspend(VerifyMode.not) { localDataSource.markClubStaleForDiscussion(any()) }
    }

    @Test
    fun `deleteDiscussion success removes the cached discussion`() = runTest {
        everySuspend { remoteDataSource.deleteDiscussion("discussion-1") } returns Result.success(Unit)

        repository.deleteDiscussion("discussion-1")

        verifySuspend { localDataSource.deleteDiscussion("discussion-1") }
    }

    @Test
    fun `deleteDiscussion failure leaves the cache alone`() = runTest {
        everySuspend { remoteDataSource.deleteDiscussion("discussion-1") } returns Result.failure(Exception("boom"))

        val result = repository.deleteDiscussion("discussion-1")

        assertTrue(result.isFailure)
        verifySuspend(mode = VerifyMode.not) { localDataSource.deleteDiscussion(any()) }
    }
}
