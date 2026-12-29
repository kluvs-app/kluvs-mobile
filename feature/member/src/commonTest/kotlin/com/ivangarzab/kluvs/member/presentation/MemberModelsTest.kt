package com.ivangarzab.kluvs.member.presentation

import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubReading
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.ProgressStatus
import com.ivangarzab.kluvs.model.ProgressType
import com.ivangarzab.kluvs.model.ReadingProgress
import com.ivangarzab.kluvs.model.Session
import com.ivangarzab.kluvs.presentation.progress.ProgressLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MemberModelsTest {

    private val avatarUrl: (String?) -> String? = { path -> path?.let { "https://cdn/$it" } }

    private val member = Member(
        id = "member-456",
        name = "John Doe",
        handle = "johndoe",
        avatarPath = "j.png",
        booksRead = 15,
        createdAt = LocalDateTime(2024, 6, 1, 12, 0),
        clubs = listOf(Club(id = "c1", name = "One"), Club(id = "c2", name = "Two"))
    )

    private val reading = ClubReading(
        club = Club(id = "c1", name = "Sci-Fi Club"),
        session = Session(
            id = "s1",
            clubId = "c1",
            book = Book(id = "b1", title = "Dune", author = "Frank Herbert", edition = null, year = 1965, isbn = null, pageCount = 200, imageUrl = "dune.jpg"),
            dueDate = null
        ),
        ownProgress = ReadingProgress(
            id = "p1",
            memberId = "7",
            bookId = "b1",
            sessionId = "s1",
            type = ProgressType.PAGE,
            status = ProgressStatus.IN_PROGRESS,
            currentPage = 50
        ),
        nextDiscussion = Discussion(id = "d1", sessionId = "s1", title = "Part One", date = LocalDateTime(2099, 3, 1, 19, 0), location = "Library")
    )

    @Test
    fun `toUserProfile has the join year and resolves the avatar`() {
        assertEquals(
            UserProfile(
                memberId = "member-456",
                name = "John Doe",
                handle = "johndoe",
                joinYear = 2024,
                avatarUrl = "https://cdn/j.png"
            ),
            member.toUserProfile(avatarUrl)
        )
    }

    @Test
    fun `toUserProfile has no join year when the member has no join date`() {
        assertNull(member.copy(createdAt = null).toUserProfile(avatarUrl).joinYear)
    }

    @Test
    fun `toUserStatistics counts clubs and books read`() {
        assertEquals(UserStatistics(clubsCount = 2, booksRead = 15), member.toUserStatistics())
        assertEquals(0, member.copy(clubs = null).toUserStatistics().clubsCount)
    }

    @Test
    fun `toShelfItem builds the row with progress and next discussion date`() {
        val item = reading.toShelfItem()

        assertEquals("s1", item.sessionId)
        assertEquals("b1", item.bookId)
        assertEquals("Dune", item.bookTitle)
        assertEquals("Frank Herbert", item.bookAuthor)
        assertEquals("dune.jpg", item.bookCoverUrl)
        assertEquals(200, item.bookPageCount)
        assertEquals("c1", item.clubId)
        assertEquals("Sci-Fi Club", item.clubName)
        assertEquals(LocalDate(2099, 3, 1), item.nextDiscussionDate)
        assertEquals("p1", item.ownProgress?.progressId)
        assertEquals(ProgressLabel.Pages(current = 50, total = 200), item.ownProgress?.label)
    }

    @Test
    fun `toShelfItem has no date or progress when the reading has none`() {
        val item = reading.copy(ownProgress = null, nextDiscussion = null).toShelfItem()

        assertNull(item.nextDiscussionDate)
        assertNull(item.ownProgress)
    }

    @Test
    fun `toUpNextItem builds the item from the next discussion`() {
        assertEquals(
            UpNextItem(
                discussionId = "d1",
                clubId = "c1",
                title = "Part One",
                clubName = "Sci-Fi Club",
                location = "Library",
                date = LocalDate(2099, 3, 1)
            ),
            reading.toUpNextItem()
        )
    }

    @Test
    fun `toUpNextItem is null without a next discussion`() {
        assertNull(reading.copy(nextDiscussion = null).toUpNextItem())
    }
}
