package com.ivangarzab.kluvs.data.local.source

import com.ivangarzab.kluvs.data.DatabaseMockFixture
import com.ivangarzab.kluvs.database.entities.DiscussionAttendanceEntity
import com.ivangarzab.kluvs.database.entities.DiscussionAttendanceResponseEntity
import com.ivangarzab.kluvs.database.entities.DiscussionDetailEntity
import com.ivangarzab.kluvs.model.AttendanceStatus
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test

class DiscussionAttendanceLocalDataSourceTest {

    private lateinit var fixture: DatabaseMockFixture
    private lateinit var dataSource: DiscussionAttendanceLocalDataSource

    private fun setup() {
        fixture = DatabaseMockFixture()
        dataSource = DiscussionAttendanceLocalDataSourceImpl(fixture.database)
    }

    @Test
    fun `setMyStatus inserts attendance entity`() = runTest {
        setup()
        everySuspend {
            fixture.discussionAttendanceDao.insertAttendance(DiscussionAttendanceEntity("discussion-1", "MAYBE", 0))
        } returns Unit

        dataSource.setMyStatus("discussion-1", AttendanceStatus.MAYBE, "m1")
    }

    @Test
    fun `clearMyStatus deletes existing entry`() = runTest {
        setup()

        dataSource.clearMyStatus("discussion-1", "m1")

        verifySuspend { fixture.discussionAttendanceDao.deleteAttendanceForDiscussion("discussion-1") }
    }

    @Test
    fun `deleteAll clears all cached RSVPs`() = runTest {
        setup()

        dataSource.deleteAll()
    }

    private val cachedDetail = DiscussionDetailEntity(
        discussionId = "discussion-1", clubId = "club-1", sessionId = null, title = "Part One",
        scheduledAt = "2026-08-01T18:00", location = null, bookId = "7", bookTitle = "Dune",
        bookAuthor = null, bookPageCount = null, bookImageUrl = null, myRole = "MEMBER",
        totalMembers = 3, lastFetchedAt = 100
    )

    @Test
    fun `setMyStatus patches my entry in the cached roster and keeps its name`() = runTest {
        setup()
        everySuspend { fixture.discussionDetailDao.getDetail("discussion-1") } returns cachedDetail
        everySuspend { fixture.discussionDetailDao.getResponse("discussion-1", "m1") } returns
            DiscussionAttendanceResponseEntity("discussion-1", "m1", "Me", "YES")

        dataSource.setMyStatus("discussion-1", AttendanceStatus.NO, "m1")

        verifySuspend {
            fixture.discussionDetailDao.insertResponse(DiscussionAttendanceResponseEntity("discussion-1", "m1", "Me", "NO"))
        }
    }

    @Test
    fun `setMyStatus marks a cached detail stale when my member is unknown`() = runTest {
        setup()
        everySuspend { fixture.discussionDetailDao.getDetail("discussion-1") } returns cachedDetail

        dataSource.setMyStatus("discussion-1", AttendanceStatus.NO, null)

        verifySuspend { fixture.discussionDetailDao.markStale("discussion-1") }
        verifySuspend(VerifyMode.not) { fixture.discussionDetailDao.insertResponse(any()) }
    }

    @Test
    fun `setMyStatus leaves the roster alone when the discussion has no cached detail`() = runTest {
        setup()

        dataSource.setMyStatus("discussion-1", AttendanceStatus.NO, "m1")

        verifySuspend(VerifyMode.not) { fixture.discussionDetailDao.insertResponse(any()) }
        verifySuspend(VerifyMode.not) { fixture.discussionDetailDao.markStale(any()) }
    }

    @Test
    fun `clearMyStatus removes my entry from the cached roster`() = runTest {
        setup()
        everySuspend { fixture.discussionDetailDao.getDetail("discussion-1") } returns cachedDetail

        dataSource.clearMyStatus("discussion-1", "m1")

        verifySuspend { fixture.discussionDetailDao.deleteResponse("discussion-1", "m1") }
    }
}
