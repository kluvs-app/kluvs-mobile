package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.BookSummaryDto
import com.ivangarzab.kluvs.api.models.DiscussionAttendanceRosterEntryDto
import com.ivangarzab.kluvs.api.models.DiscussionAttendanceRosterResponseDto
import com.ivangarzab.kluvs.api.models.DiscussionDetailDto
import com.ivangarzab.kluvs.api.models.DiscussionDto
import com.ivangarzab.kluvs.api.models.DiscussionNoteDto
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.Role
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DiscussionMappersTest {

    // ========================================
    // toDomain() TESTS
    // ========================================

    @Test
    fun `toDomain maps all fields correctly`() {
        // Given: A DiscussionDto with all fields
        val dto = DiscussionDto(
            id = "disc-1",
            sessionId = "session-123",
            title = "Chapter 1 Discussion",
            scheduledAt = "2024-06-15T18:00:00",
            location = "Discord Voice Channel"
        )

        // When: Mapping to domain
        val domain = dto.toDomain()

        // Then: All fields are mapped correctly
        assertEquals("disc-1", domain.id)
        assertEquals("session-123", domain.sessionId)
        assertEquals("Chapter 1 Discussion", domain.title)
        assertEquals(LocalDateTime(2024, 6, 15, 18, 0, 0), domain.date)
        assertEquals("Discord Voice Channel", domain.location)
    }

    @Test
    fun `toDomain handles nullable location correctly`() {
        // Given: A DiscussionDto with nullable location null
        val dto = DiscussionDto(
            id = "disc-2",
            sessionId = "session-456",
            title = "Final Discussion",
            scheduledAt = "2024-12-31T20:00:00",
            location = null
        )

        // When: Mapping to domain
        val domain = dto.toDomain()

        // Then: Nullable fields are null
        assertEquals("disc-2", domain.id)
        assertEquals("session-456", domain.sessionId)
        assertEquals("Final Discussion", domain.title)
        assertEquals(LocalDateTime(2024, 12, 31, 20, 0, 0), domain.date)
        assertNull(domain.location)
    }

    @Test
    fun `toDomain parses ISO 8601 date correctly`() {
        // Given: A DiscussionDto with various date formats
        val dto1 = DiscussionDto(
            id = "disc-3",
            sessionId = "session-789",
            title = "Test",
            scheduledAt = "2024-01-01T00:00:00",
            location = null
        )

        // When: Mapping to domain
        val domain1 = dto1.toDomain()

        // Then: Date is parsed correctly
        assertEquals(LocalDateTime(2024, 1, 1, 0, 0, 0), domain1.date)
    }

    // ========================================
    // toDto() TESTS
    // ========================================

    @Test
    fun `toDto maps all fields correctly`() {
        // Given: A Discussion domain model with all fields
        val discussion = Discussion(
            id = "disc-1",
            sessionId = "session-123",
            title = "Chapter 1 Discussion",
            date = LocalDateTime(2024, 6, 15, 18, 0, 0),
            location = "Discord Voice Channel"
        )

        // When: Mapping to the request DTO
        val dto = discussion.toDto()

        // Then: Title/date/location are mapped correctly (id/sessionId are server-assigned)
        assertEquals("Chapter 1 Discussion", dto.title)
        assertEquals("2024-06-15T18:00", dto.scheduledAt)
        assertEquals("Discord Voice Channel", dto.location)
    }

    @Test
    fun `toDto handles nullable location correctly`() {
        // Given: A Discussion domain model with nullable location null
        val discussion = Discussion(
            id = "disc-2",
            sessionId = null,
            title = "Final Discussion",
            date = LocalDateTime(2024, 12, 31, 20, 0, 0),
            location = null
        )

        // When: Mapping to the request DTO
        val dto = discussion.toDto()

        // Then: Nullable fields are null
        assertEquals("Final Discussion", dto.title)
        assertEquals("2024-12-31T20:00", dto.scheduledAt)
        assertNull(dto.location)
    }

    @Test
    fun `toDto converts LocalDateTime to ISO 8601 string`() {
        // Given: A Discussion with a specific date
        val discussion = Discussion(
            id = "disc-3",
            sessionId = "session-456",
            title = "Test Discussion",
            date = LocalDateTime(2024, 1, 1, 0, 0, 0),
            location = "Library"
        )

        // When: Mapping to the request DTO
        val dto = discussion.toDto()

        // Then: Date is converted to ISO 8601 string format
        assertEquals("2024-01-01T00:00", dto.scheduledAt)
    }

    @Test
    fun `toDto handles different date times correctly`() {
        // Given: A Discussion with various date/time combinations
        val discussion1 = Discussion(
            id = "disc-4",
            sessionId = "session-789",
            title = "Morning Discussion",
            date = LocalDateTime(2024, 3, 15, 9, 30, 45),
            location = "Coffee Shop"
        )

        val discussion2 = Discussion(
            id = "disc-5",
            sessionId = "session-789",
            title = "Evening Discussion",
            date = LocalDateTime(2024, 11, 25, 23, 59, 59),
            location = "Online"
        )

        // When: Mapping to the request DTO
        val dto1 = discussion1.toDto()
        val dto2 = discussion2.toDto()

        // Then: Dates are converted correctly
        assertEquals("2024-03-15T09:30:45", dto1.scheduledAt)
        assertEquals("2024-11-25T23:59:59", dto2.scheduledAt)
    }

    // ========================================
    // DiscussionDetailDto.toDomain() TESTS
    // ========================================

    private fun detailDto(myRole: DiscussionDetailDto.MyRole, myNote: DiscussionNoteDto? = null) = DiscussionDetailDto(
        id = "disc-1",
        sessionId = "session-1",
        title = "Part One",
        scheduledAt = "2026-08-01T18:00:00+00:00",
        location = null,
        clubId = "club-1",
        book = BookSummaryDto(id = 7, title = "Dune", pageCount = 412, imageUrl = null),
        myRole = myRole,
        attendance = DiscussionAttendanceRosterResponseDto(
            responses = listOf(
                DiscussionAttendanceRosterEntryDto(memberId = 3, name = "Ana", status = DiscussionAttendanceRosterEntryDto.Status.yes)
            ),
            myStatus = DiscussionAttendanceRosterResponseDto.MyStatus.yes,
            totalMembers = 5
        ),
        myNote = myNote
    )

    @Test
    fun `detail toDomain maps discussion book role attendance and note`() {
        val note = DiscussionNoteDto(
            id = "note-1",
            discussionId = "disc-1",
            memberId = 3,
            content = "Thoughts",
            createdAt = "2026-07-01T10:00:00Z",
            updatedAt = "2026-07-01T10:00:00Z"
        )

        val detail = detailDto(DiscussionDetailDto.MyRole.admin, note).toDomain()

        assertEquals("disc-1", detail.discussion.id)
        assertEquals("session-1", detail.discussion.sessionId)
        assertEquals(LocalDateTime(2026, 8, 1, 18, 0), detail.discussion.date)
        assertNull(detail.discussion.location)
        assertEquals("club-1", detail.clubId)
        assertEquals("7", detail.book.id)
        assertEquals("Dune", detail.book.title)
        assertEquals(Role.ADMIN, detail.myRole)
        assertEquals(AttendanceStatus.YES, detail.attendance.myStatus)
        assertEquals("3", detail.attendance.responses.single().memberId)
        assertEquals("Thoughts", detail.myNote?.content)
    }

    @Test
    fun `detail toDomain falls back to member for an unknown role`() {
        val detail = detailDto(DiscussionDetailDto.MyRole.unknown_default_open_api).toDomain()

        assertEquals(Role.MEMBER, detail.myRole)
        assertNull(detail.myNote)
    }
}
