package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubMember
import com.ivangarzab.kluvs.model.ClubOverview
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.model.Session
import com.ivangarzab.kluvs.model.SessionMember
import com.ivangarzab.kluvs.model.SessionTimeline
import kotlin.test.assertNotNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ClubModelsTest {

    private val avatarUrl: (String?) -> String? = { path -> path?.let { "https://cdn/$it" } }

    private val book = Book(
        id = "book-1",
        title = "The Hobbit",
        author = "J.R.R. Tolkien",
        edition = null,
        year = 1937,
        isbn = null,
        pageCount = 310,
        imageUrl = "https://covers/hobbit.jpg"
    )

    private fun discussion(id: String, date: LocalDateTime, location: String? = null) =
        Discussion(id = id, sessionId = "session-1", title = "Discussion $id", date = date, location = location)

    private fun session(discussions: List<Discussion> = emptyList(), dueDate: LocalDateTime? = null) = Session(
        id = "session-1",
        clubId = "club-1",
        book = book,
        dueDate = dueDate,
        discussions = discussions
    )

    private val members = listOf(
        ClubMember(role = Role.OWNER, member = Member(id = "m1", name = "Alice", handle = "alice", avatarPath = "a.png", userId = "u1")),
        ClubMember(role = Role.MEMBER, member = Member(id = "m2", name = "Bob"))
    )

    // toClubDetails

    @Test
    fun `toClubDetails builds the overview with the current book and formatted next discussion`() {
        val next = discussion("d1", LocalDateTime(2099, 12, 31, 19, 0), location = "Library")
        val club = Club(
            id = "club-1",
            name = "Test Club",
            foundedDate = LocalDate(2020, 5, 1),
            members = members,
            activeSession = session(listOf(next))
        )

        val details = ClubOverview(club, members = emptyList(), activeSession = SessionTimeline(club.activeSession!!, nextDiscussionId = next.id)).toClubDetails { "link/$it" }

        assertEquals("club-1", details.clubId)
        assertEquals("Test Club", details.clubName)
        assertEquals(2, details.memberCount)
        assertEquals("2020", details.foundedYear)
        assertEquals("The Hobbit", details.currentBook?.title)
        assertEquals("1937", details.currentBook?.year)
        assertEquals(310, details.currentBook?.pageCount)
        assertEquals("Discussion d1", details.nextDiscussion?.title)
        assertEquals("Library", details.nextDiscussion?.location)
        assertEquals("December 31, 2099 at 7:00 PM", details.nextDiscussion?.formattedDate)
    }

    @Test
    fun `toClubDetails has a null location for a next discussion without one`() {
        val next = discussion("d1", LocalDateTime(2099, 12, 31, 19, 0))
        val club = Club(id = "club-1", name = "Test Club", activeSession = session(listOf(next)))

        val details = ClubOverview(club, members = emptyList(), activeSession = SessionTimeline(club.activeSession!!, nextDiscussionId = next.id)).toClubDetails { "link/$it" }

        assertNotNull(details.nextDiscussion)
        assertNull(details.nextDiscussion?.location)
    }

    @Test
    fun `toClubDetails has no book or discussion and zero members for a bare club`() {
        val details = ClubOverview(Club(id = "club-1", name = "Empty Club"), members = emptyList(), activeSession = null).toClubDetails { "link/$it" }

        assertEquals(0, details.memberCount)
        assertNull(details.foundedYear)
        assertNull(details.currentBook)
        assertNull(details.nextDiscussion)
    }

    // toActiveSessionDetails

    @Test
    fun `toActiveSessionDetails formats the book and due date and lists participants`() {
        val timeline = SessionTimeline(
            session = session(dueDate = LocalDateTime(2026, 3, 15, 0, 0)).copy(
                members = listOf(SessionMember(memberId = "m1", isReading = true))
            ),
            nextDiscussionId = null
        )

        val details = timeline.toActiveSessionDetails()

        assertEquals("session-1", details.sessionId)
        assertEquals("book-1", details.bookId)
        assertEquals("The Hobbit", details.book.title)
        assertEquals("1937", details.book.year)
        assertEquals("March 15, 2026", details.dueDate)
        assertEquals(LocalDateTime(2026, 3, 15, 0, 0), details.rawDueDate)
        assertEquals(listOf(SessionParticipantInfo(memberId = "m1", isReading = true)), details.participants)
    }

    @Test
    fun `toActiveSessionDetails has a null due date without one`() {
        val details = SessionTimeline(session(dueDate = null), nextDiscussionId = null).toActiveSessionDetails()

        assertNull(details.dueDate)
        assertNull(details.rawDueDate)
    }

    @Test
    fun `toActiveSessionDetails marks discussions before the next one as past`() {
        val discussions = listOf(
            discussion("d1", LocalDateTime(2024, 1, 1, 19, 0), location = "Cafe"),
            discussion("d2", LocalDateTime(2099, 6, 1, 19, 0)),
            discussion("d3", LocalDateTime(2099, 7, 1, 19, 0))
        )

        val timeline = SessionTimeline(session(discussions), nextDiscussionId = "d2").toActiveSessionDetails().discussions

        assertEquals(listOf(true, false, false), timeline.map { it.isPast })
        assertEquals(listOf(false, true, false), timeline.map { it.isNext })
        assertEquals("Cafe", timeline[0].location)
        assertNull(timeline[1].location)
        assertEquals("June 1, 2099 at 7:00 PM", timeline[1].date)
        assertEquals(LocalDateTime(2099, 6, 1, 19, 0), timeline[1].rawDate)
    }

    @Test
    fun `toActiveSessionDetails marks every discussion past when none is next`() {
        val discussions = listOf(
            discussion("d1", LocalDateTime(2024, 1, 1, 19, 0)),
            discussion("d2", LocalDateTime(2024, 2, 1, 19, 0))
        )

        val timeline = SessionTimeline(session(discussions), nextDiscussionId = null).toActiveSessionDetails().discussions

        assertTrue(timeline.all { it.isPast })
        assertFalse(timeline.any { it.isNext })
    }

    // toClubListItem

    @Test
    fun `toClubListItem includes the book and member avatars of a full club and marks the own member`() {
        val club = Club(id = "club-1", name = "Test Club", role = Role.ADMIN, members = members, activeSession = session())

        val item = club.toClubListItem(currentMemberId = "m1", avatarUrl = avatarUrl)

        assertEquals("club-1", item.id)
        assertEquals("Test Club", item.name)
        assertEquals(Role.ADMIN, item.role)
        assertEquals("The Hobbit", item.bookTitle)
        assertEquals("https://covers/hobbit.jpg", item.bookCoverUrl)
        assertEquals(2, item.memberCount)
        assertEquals(
            listOf(
                MemberAvatarInfo(memberId = "m1", name = "Alice", avatarUrl = "https://cdn/a.png", isOwn = true),
                MemberAvatarInfo(memberId = "m2", name = "Bob", avatarUrl = null)
            ),
            item.memberAvatarUrls
        )
    }

    @Test
    fun `toClubListItem shows name and role only for a lightweight club`() {
        val item = Club(id = "club-1", name = "Test Club", role = Role.MEMBER)
            .toClubListItem(currentMemberId = "m1", avatarUrl = avatarUrl)

        assertEquals(ClubListItem(id = "club-1", name = "Test Club", role = Role.MEMBER), item)
    }

    // toMemberListItemInfo

    @Test
    fun `toMemberListItemInfo copies the member and resolves the avatar`() {
        val item = members[0].toMemberListItemInfo(avatarUrl)

        assertEquals(
            MemberListItemInfo(
                memberId = "m1",
                name = "Alice",
                handle = "alice",
                avatarUrl = "https://cdn/a.png",
                role = Role.OWNER,
                userId = "u1"
            ),
            item
        )
    }

    @Test
    fun `toMemberListItemInfo uses an empty handle when the member has none`() {
        val item = members[1].toMemberListItemInfo(avatarUrl)

        assertEquals("", item.handle)
        assertNull(item.avatarUrl)
    }
}
