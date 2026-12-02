package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.data.repositories.BoardRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.BoardFeedPage
import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.BoardPostAuthor
import com.ivangarzab.kluvs.model.BoardPostKind
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The pass-through Board use cases: list, delete, and setting and clearing Ready. */
class BoardUseCasesTest {

    private val boardRepository = mock<BoardRepository>()

    private val readyEntry = BoardPost(
        id = "r1",
        clubId = "club-1",
        discussionId = "d1",
        kind = BoardPostKind.READY,
        content = null,
        hasSpoilers = false,
        author = BoardPostAuthor(memberId = "1", name = "Ana", handle = "ana", avatarPath = null),
        createdAt = null,
        editedAt = null
    )

    @Test
    fun `getBoardPage asks for a page of the default size`() = runTest {
        val page = BoardFeedPage(posts = listOf(readyEntry), nextCursor = "c1", myReady = true)
        everySuspend { boardRepository.getFeedPage("d1", GetBoardPageUseCase.PAGE_SIZE, null) } returns Result.success(page)

        val result = GetBoardPageUseCase(boardRepository)(GetBoardPageUseCase.Params("d1"))

        assertEquals(page, result.getOrNull())
    }

    @Test
    fun `deleteBoardPost succeeds`() = runTest {
        everySuspend { boardRepository.deletePost("p1") } returns Result.success(Unit)

        assertTrue(DeleteBoardPostUseCase(boardRepository)("p1").isSuccess)
    }

    @Test
    fun `setReady returns the Ready entry`() = runTest {
        everySuspend { boardRepository.setReady("d1") } returns Result.success(readyEntry)

        assertEquals(readyEntry, SetReadyUseCase(boardRepository)("d1").getOrNull())
    }

    @Test
    fun `setReady propagates a conflict once the discussion started`() = runTest {
        everySuspend { boardRepository.setReady("d1") } returns Result.failure(AppError.Conflict())

        assertIs<AppError.Conflict>(SetReadyUseCase(boardRepository)("d1").exceptionOrNull())
    }

    @Test
    fun `clearReady succeeds`() = runTest {
        everySuspend { boardRepository.clearReady("d1") } returns Result.success(Unit)

        assertTrue(ClearReadyUseCase(boardRepository)("d1").isSuccess)
    }
}
