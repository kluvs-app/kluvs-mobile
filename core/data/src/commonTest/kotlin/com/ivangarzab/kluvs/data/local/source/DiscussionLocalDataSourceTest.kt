package com.ivangarzab.kluvs.data.local.source

import com.ivangarzab.kluvs.data.DatabaseMockFixture
import com.ivangarzab.kluvs.database.entities.DiscussionAttendanceEntity
import com.ivangarzab.kluvs.database.entities.DiscussionAttendanceResponseEntity
import com.ivangarzab.kluvs.database.entities.DiscussionDetailEntity
import com.ivangarzab.kluvs.database.entities.DiscussionEntity
import com.ivangarzab.kluvs.database.entities.DiscussionNoteEntity
import com.ivangarzab.kluvs.database.entities.SessionEntity
import com.ivangarzab.kluvs.model.AttendanceResponse
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.BookSummary
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.DiscussionNote
import com.ivangarzab.kluvs.model.Role
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matching
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DiscussionLocalDataSourceTest {

    private lateinit var fixture: DatabaseMockFixture
    private lateinit var dataSource: DiscussionLocalDataSource

    private fun setup() {
        fixture = DatabaseMockFixture()
        dataSource = DiscussionLocalDataSourceImpl(fixture.database)
    }

    @Test
    fun `getDiscussion maps the cached row to domain`() = runTest {
        setup()
        everySuspend { fixture.discussionDao.getDiscussion("disc-1") } returns DiscussionEntity("disc-1", "session-1", "Ch. 1", "2026-08-01T18:00", "Library", 0)

        val discussion = dataSource.getDiscussion("disc-1")

        assertEquals("Ch. 1", discussion?.title)
        assertEquals(LocalDateTime(2026, 8, 1, 18, 0), discussion?.date)
        assertEquals("Library", discussion?.location)
    }

    @Test
    fun `getDiscussion returns null when the discussion isn't cached`() = runTest {
        setup()

        assertNull(dataSource.getDiscussion("disc-1"))
    }

    @Test
    fun `deleteDiscussion removes the cached row`() = runTest {
        setup()

        dataSource.deleteDiscussion("disc-1")

        verifySuspend { fixture.discussionDao.deleteDiscussionById("disc-1") }
    }

    @Test
    fun `markClubStaleForSession marks the owning club stale`() = runTest {
        setup()
        everySuspend { fixture.sessionDao.getSession("session-1") } returns SessionEntity("session-1", "club-1", "book-1", null, 0)

        dataSource.markClubStaleForSession("session-1")

        verifySuspend { fixture.clubDao.markStale("club-1") }
    }

    @Test
    fun `markClubStaleForSession does nothing when the session isn't cached`() = runTest {
        setup()

        dataSource.markClubStaleForSession("session-1")

        verifySuspend(VerifyMode.not) { fixture.clubDao.markStale(any()) }
    }

    @Test
    fun `markClubStaleForDiscussion follows discussion to session to club`() = runTest {
        setup()
        everySuspend { fixture.discussionDao.getDiscussion("disc-1") } returns DiscussionEntity("disc-1", "session-1", "Ch. 1", "2026-08-01T18:00", null, 0)
        everySuspend { fixture.sessionDao.getSession("session-1") } returns SessionEntity("session-1", "club-1", "book-1", null, 0)

        dataSource.markClubStaleForDiscussion("disc-1")

        verifySuspend { fixture.clubDao.markStale("club-1") }
    }

    private val discussion = Discussion(
        id = "disc-1",
        sessionId = "session-1",
        title = "Ch. 1",
        date = LocalDateTime.parse("2026-08-01T18:00:00")
    )

    @Test
    fun `upsertDiscussion writes the discussion into its cached session`() = runTest {
        setup()
        everySuspend { fixture.sessionDao.getSession("session-1") } returns SessionEntity("session-1", "club-1", "book-1", null, 0)

        assertTrue(dataSource.upsertDiscussion(discussion))

        verifySuspend { fixture.discussionDao.insertDiscussion(matching { it.id == "disc-1" && it.sessionId == "session-1" }) }
    }

    @Test
    fun `upsertDiscussion takes the session from the cached row when the discussion has none`() = runTest {
        setup()
        everySuspend { fixture.discussionDao.getDiscussion("disc-1") } returns DiscussionEntity("disc-1", "session-1", "Old", "2026-08-01T18:00", null, 0)
        everySuspend { fixture.sessionDao.getSession("session-1") } returns SessionEntity("session-1", "club-1", "book-1", null, 0)

        assertTrue(dataSource.upsertDiscussion(discussion.copy(sessionId = null)))

        verifySuspend { fixture.discussionDao.insertDiscussion(matching { it.sessionId == "session-1" }) }
    }

    @Test
    fun `upsertDiscussion does nothing when the session isn't cached`() = runTest {
        setup()

        assertFalse(dataSource.upsertDiscussion(discussion))

        verifySuspend(VerifyMode.not) { fixture.discussionDao.insertDiscussion(any()) }
    }

    private val detailEntity = DiscussionDetailEntity(
        discussionId = "disc-1", clubId = "club-1", sessionId = "session-1", title = "Own title",
        scheduledAt = "2026-08-01T18:00", location = null, bookId = "7", bookTitle = "Dune",
        bookAuthor = "Frank Herbert", bookPageCount = 412, bookImageUrl = null, myRole = "ADMIN",
        totalMembers = 5, lastFetchedAt = 100
    )

    private val note = DiscussionNote(id = "n1", discussionId = "disc-1", memberId = "m1", content = "Thoughts")

    @Test
    fun `getDiscussionDetail assembles the detail roster own status and note`() = runTest {
        setup()
        everySuspend { fixture.discussionDetailDao.getDetail("disc-1") } returns detailEntity
        everySuspend { fixture.discussionDetailDao.getResponses("disc-1") } returns
            listOf(DiscussionAttendanceResponseEntity("disc-1", "m2", "Ana", "MAYBE"))
        everySuspend { fixture.discussionAttendanceDao.getAttendance("disc-1") } returns
            DiscussionAttendanceEntity("disc-1", "YES", 0)
        everySuspend { fixture.discussionNoteDao.getNote("disc-1") } returns
            DiscussionNoteEntity("disc-1", "n1", "m1", "Thoughts", "PRIVATE", null, null, 0)

        val detail = dataSource.getDiscussionDetail("disc-1")!!

        assertEquals("Dune", detail.book.title)
        assertEquals(412, detail.book.pageCount)
        assertEquals(Role.ADMIN, detail.myRole)
        assertEquals("club-1", detail.clubId)
        assertEquals(5, detail.attendance.totalMembers)
        assertEquals(AttendanceStatus.YES, detail.attendance.myStatus)
        assertEquals(listOf(AttendanceResponse("m2", "Ana", AttendanceStatus.MAYBE)), detail.attendance.responses)
        assertEquals("Thoughts", detail.myNote?.content)
    }

    @Test
    fun `getDiscussionDetail prefers the club cache's discussion row over its own copy`() = runTest {
        setup()
        everySuspend { fixture.discussionDetailDao.getDetail("disc-1") } returns detailEntity
        everySuspend { fixture.discussionDao.getDiscussion("disc-1") } returns
            DiscussionEntity("disc-1", "session-1", "Newer title", "2026-08-02T18:00", "Library", 0)

        assertEquals("Newer title", dataSource.getDiscussionDetail("disc-1")?.discussion?.title)
    }

    @Test
    fun `getDiscussionDetail falls back to its own copy when the club cache has no row`() = runTest {
        setup()
        everySuspend { fixture.discussionDetailDao.getDetail("disc-1") } returns detailEntity

        assertEquals("Own title", dataSource.getDiscussionDetail("disc-1")?.discussion?.title)
    }

    @Test
    fun `getDiscussionDetail returns null when no detail is cached`() = runTest {
        setup()

        assertNull(dataSource.getDiscussionDetail("disc-1"))
    }

    @Test
    fun `saveDiscussionDetail replaces the detail roster own status and note`() = runTest {
        setup()
        val detail = DiscussionDetail(
            discussion = Discussion("disc-1", "session-1", "Part One", LocalDateTime(2026, 8, 1, 18, 0)),
            clubId = "club-1",
            book = BookSummary(id = "7", title = "Dune"),
            myRole = Role.MEMBER,
            attendance = AttendanceRoster(
                responses = listOf(AttendanceResponse("m2", "Ana", AttendanceStatus.YES)),
                myStatus = AttendanceStatus.NO,
                totalMembers = 3
            ),
            myNote = note
        )

        dataSource.saveDiscussionDetail(detail)

        verifySuspend { fixture.discussionDetailDao.insertDetail(any()) }
        verifySuspend { fixture.discussionDetailDao.deleteResponses("disc-1") }
        verifySuspend {
            fixture.discussionDetailDao.insertResponses(listOf(DiscussionAttendanceResponseEntity("disc-1", "m2", "Ana", "YES")))
        }
        verifySuspend { fixture.discussionAttendanceDao.insertAttendance(any()) }
        verifySuspend { fixture.discussionNoteDao.insertNote(any()) }
    }

    @Test
    fun `saveDiscussionDetail clears an own status and note the server no longer has`() = runTest {
        setup()
        val detail = DiscussionDetail(
            discussion = Discussion("disc-1", "session-1", "Part One", LocalDateTime(2026, 8, 1, 18, 0)),
            clubId = "club-1",
            book = BookSummary(id = "7", title = "Dune"),
            myRole = Role.MEMBER,
            attendance = AttendanceRoster(responses = emptyList(), myStatus = null, totalMembers = 3),
            myNote = null
        )

        dataSource.saveDiscussionDetail(detail)

        verifySuspend { fixture.discussionAttendanceDao.deleteAttendanceForDiscussion("disc-1") }
        verifySuspend { fixture.discussionNoteDao.deleteNoteForDiscussion("disc-1") }
    }

    @Test
    fun `deleteDiscussion also drops the detail roster own status and note`() = runTest {
        setup()

        dataSource.deleteDiscussion("disc-1")

        verifySuspend { fixture.discussionDetailDao.deleteDetail("disc-1") }
        verifySuspend { fixture.discussionDetailDao.deleteResponses("disc-1") }
        verifySuspend { fixture.discussionAttendanceDao.deleteAttendanceForDiscussion("disc-1") }
        verifySuspend { fixture.discussionNoteDao.deleteNoteForDiscussion("disc-1") }
    }

    @Test
    fun `updateDetailDiscussion writes the edited fields into a cached detail`() = runTest {
        setup()
        everySuspend { fixture.discussionDetailDao.getDetail("disc-1") } returns detailEntity

        dataSource.updateDetailDiscussion(Discussion("disc-1", "session-1", "Edited", LocalDateTime(2026, 8, 3, 19, 0), "Cafe"))

        verifySuspend {
            fixture.discussionDetailDao.updateDiscussionFields("disc-1", "Edited", "2026-08-03T19:00", "Cafe")
        }
    }

    @Test
    fun `updateDetailDiscussion does nothing when no detail is cached`() = runTest {
        setup()

        dataSource.updateDetailDiscussion(Discussion("disc-1", "session-1", "Edited", LocalDateTime(2026, 8, 3, 19, 0)))

        verifySuspend(VerifyMode.not) { fixture.discussionDetailDao.updateDiscussionFields(any(), any(), any(), any()) }
    }
}
