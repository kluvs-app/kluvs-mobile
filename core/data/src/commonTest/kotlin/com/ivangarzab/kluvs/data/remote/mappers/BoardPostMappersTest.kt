package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.BoardFeedResponseDto
import com.ivangarzab.kluvs.api.models.BoardPostAuthorDto
import com.ivangarzab.kluvs.api.models.BoardPostDto
import com.ivangarzab.kluvs.model.BoardPostKind
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardPostMappersTest {

    private val postDto = BoardPostDto(
        id = "p1",
        clubId = "club-1",
        discussionId = "d1",
        kind = BoardPostDto.Kind.post,
        content = "Loved it",
        hasSpoilers = true,
        author = BoardPostAuthorDto(memberId = 7, name = "Ana", handle = "ana", avatarPath = "7/a.png"),
        createdAt = "2026-11-30T10:15:00+00:00",
        editedAt = "2026-11-30T11:00:00.123+00:00"
    )

    @Test
    fun `post maps every field`() {
        val post = assertNotNull(postDto.toDomain())

        assertEquals("p1", post.id)
        assertEquals("club-1", post.clubId)
        assertEquals("d1", post.discussionId)
        assertEquals(BoardPostKind.POST, post.kind)
        assertEquals("Loved it", post.content)
        assertTrue(post.hasSpoilers)
        assertEquals("7", post.author.memberId)
        assertEquals("ana", post.author.handle)
        assertEquals("7/a.png", post.author.avatarPath)
        assertEquals(LocalDateTime(2026, 11, 30, 10, 15), post.createdAt)
        assertNotNull(post.editedAt)
    }

    @Test
    fun `ready entry maps with no content and no edit`() {
        val entry = assertNotNull(
            postDto.copy(kind = BoardPostDto.Kind.ready, content = null, hasSpoilers = false, editedAt = null).toDomain()
        )

        assertEquals(BoardPostKind.READY, entry.kind)
        assertNull(entry.content)
        assertFalse(entry.hasSpoilers)
        assertNull(entry.editedAt)
    }

    @Test
    fun `feed keeps the cursor and my ready flag`() {
        val page = BoardFeedResponseDto(posts = listOf(postDto), nextCursor = "c1", myReady = true).toDomain()

        assertEquals(1, page.posts.size)
        assertEquals("c1", page.nextCursor)
        assertTrue(page.myReady)
    }

    @Test
    fun `an unknown kind on the wire is dropped from the feed`() {
        val json = """
            {"posts":[{"id":"x1","club_id":"c","discussion_id":"d1","kind":"progress","content":null,
            "has_spoilers":false,"author":{"member_id":1,"name":"Ana","handle":"ana","avatar_path":null},
            "created_at":"2026-11-30T10:15:00+00:00","edited_at":null}],"next_cursor":null,"my_ready":false}
        """.trimIndent()

        val page = Json.decodeFromString<BoardFeedResponseDto>(json).toDomain()

        assertTrue(page.posts.isEmpty())
    }
}
