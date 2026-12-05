package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.kluvs.api.models.BoardFeedResponseDto
import com.ivangarzab.kluvs.api.models.BoardPostAuthorDto
import com.ivangarzab.kluvs.api.models.BoardPostCreateRequestDto
import com.ivangarzab.kluvs.api.models.BoardPostDto
import com.ivangarzab.kluvs.api.models.DiscussionReadyRequestDto
import com.ivangarzab.kluvs.data.remote.api.BoardPostService
import com.ivangarzab.kluvs.data.remote.api.DiscussionReadyService
import com.ivangarzab.kluvs.model.BoardPostKind
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardRemoteDataSourceTest {

    private lateinit var boardPostService: BoardPostService
    private lateinit var discussionReadyService: DiscussionReadyService
    private lateinit var dataSource: BoardRemoteDataSource

    private fun dto(id: String, kind: BoardPostDto.Kind) = BoardPostDto(
        id = id,
        clubId = "club-1",
        discussionId = "d1",
        kind = kind,
        content = if (kind == BoardPostDto.Kind.post) "Text" else null,
        hasSpoilers = false,
        author = BoardPostAuthorDto(memberId = 1, name = "Ana", handle = "ana", avatarPath = null),
        createdAt = "2026-11-30T10:15:00+00:00",
        editedAt = null
    )

    @BeforeTest
    fun setup() {
        boardPostService = mock<BoardPostService>()
        discussionReadyService = mock<DiscussionReadyService>()
        dataSource = BoardRemoteDataSourceImpl(boardPostService, discussionReadyService)
    }

    @Test
    fun `getFeedPage maps the page and passes the cursor`() = runTest {
        everySuspend { boardPostService.list("d1", 20, "c1") } returns BoardFeedResponseDto(
            posts = listOf(dto("p1", BoardPostDto.Kind.post)),
            nextCursor = null,
            myReady = true
        )

        val page = dataSource.getFeedPage("d1", 20, "c1").getOrThrow()

        assertEquals(listOf("p1"), page.posts.map { it.id })
        assertTrue(page.myReady)
    }

    @Test
    fun `getFeedPage returns failure when service throws`() = runTest {
        everySuspend { boardPostService.list("d1", 20, null) } throws Exception("Network error")

        assertTrue(dataSource.getFeedPage("d1", 20, null).isFailure)
    }

    @Test
    fun `createPost maps the created post`() = runTest {
        val request = BoardPostCreateRequestDto(discussionId = "d1", content = "Text", hasSpoilers = false)
        everySuspend { boardPostService.create(request) } returns dto("p1", BoardPostDto.Kind.post)

        assertEquals("Text", dataSource.createPost(request).getOrNull()?.content)
    }

    @Test
    fun `a write echo of an unknown kind is a failure not a crash`() = runTest {
        val request = BoardPostCreateRequestDto(discussionId = "d1", content = "Text")
        everySuspend { boardPostService.create(request) } returns dto("x1", BoardPostDto.Kind.unknown_default_open_api)

        assertTrue(dataSource.createPost(request).isFailure)
    }

    @Test
    fun `deletePost delegates to service`() = runTest {
        everySuspend { boardPostService.delete("p1") } returns Unit

        assertTrue(dataSource.deletePost("p1").isSuccess)
        verifySuspend { boardPostService.delete("p1") }
    }

    @Test
    fun `setReady maps the Ready entry`() = runTest {
        val request = DiscussionReadyRequestDto(discussionId = "d1")
        everySuspend { discussionReadyService.set(request) } returns dto("r1", BoardPostDto.Kind.ready)

        assertEquals(BoardPostKind.READY, dataSource.setReady(request).getOrNull()?.kind)
    }

    @Test
    fun `clearReady returns failure when service throws`() = runTest {
        everySuspend { discussionReadyService.clear("d1") } throws Exception("Conflict")

        assertTrue(dataSource.clearReady("d1").isFailure)
    }
}
