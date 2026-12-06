package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.ClubPreviewBookDto
import com.ivangarzab.kluvs.api.models.ClubPreviewDto
import com.ivangarzab.kluvs.api.models.ClubPreviewMemberDto
import com.ivangarzab.kluvs.model.InviteBook
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JoinMappersTest {

    private val fullDto = ClubPreviewDto(
        id = "club-1",
        name = "Freaks & Geeks",
        memberCount = 12,
        membersPreview = listOf(ClubPreviewMemberDto("AB"), ClubPreviewMemberDto("C")),
        currentBook = ClubPreviewBookDto(
            title = "Dune",
            author = "Frank Herbert",
            imageUrl = "https://example.com/dune.jpg"
        ),
        nextDiscussionAt = "2026-12-10T19:00:00+00:00",
        foundedDate = "2019-03-01",
    )

    @Test
    fun `toInvitePreview maps a full preview`() {
        val preview = fullDto.toInvitePreview()

        assertEquals("club-1", preview.id)
        assertEquals("Freaks & Geeks", preview.name)
        assertEquals(12, preview.memberCount)
        assertEquals(listOf("AB", "C"), preview.memberInitials)
        assertEquals(InviteBook("Dune", "Frank Herbert", "https://example.com/dune.jpg"), preview.currentBook)
        assertEquals(LocalDateTime(2026, 12, 10, 19, 0), preview.nextDiscussionAt)
        assertEquals(2019, preview.foundedYear)
    }

    @Test
    fun `toInvitePreview maps a null current book to null`() {
        assertNull(fullDto.copy(currentBook = null).toInvitePreview().currentBook)
    }

    @Test
    fun `toInvitePreview maps a null next discussion to null`() {
        assertNull(fullDto.copy(nextDiscussionAt = null).toInvitePreview().nextDiscussionAt)
    }

    @Test
    fun `toInvitePreview maps an unparseable next discussion to null`() {
        assertNull(fullDto.copy(nextDiscussionAt = "next tuesday").toInvitePreview().nextDiscussionAt)
    }

    @Test
    fun `toInvitePreview maps empty members preview to no initials`() {
        val preview = fullDto.copy(memberCount = 0, membersPreview = emptyList()).toInvitePreview()

        assertTrue(preview.memberInitials.isEmpty())
        assertEquals(0, preview.memberCount)
    }

    @Test
    fun `toInvitePreview maps a null founded date to no year`() {
        assertNull(fullDto.copy(foundedDate = null).toInvitePreview().foundedYear)
    }

    @Test
    fun `toInvitePreview maps an unparseable founded date to no year`() {
        assertNull(fullDto.copy(foundedDate = "long ago").toInvitePreview().foundedYear)
    }

    @Test
    fun `toInvitePreview maps a blank author to null`() {
        val dto = fullDto.copy(currentBook = fullDto.currentBook!!.copy(author = "  "))

        assertNull(dto.toInvitePreview().currentBook?.author)
    }

    @Test
    fun `toInvitePreview keeps a missing cover as null`() {
        val dto = fullDto.copy(currentBook = fullDto.currentBook!!.copy(imageUrl = null))

        assertNull(dto.toInvitePreview().currentBook?.imageUrl)
    }
}
