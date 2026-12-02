package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.data.repositories.BoardRepository
import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.BoardPostAuthor
import com.ivangarzab.kluvs.model.BoardPostKind
import com.ivangarzab.kluvs.model.UserFacingException
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CreateBoardPostUseCaseTest {

    private val boardRepository = mock<BoardRepository>()
    private val useCase = CreateBoardPostUseCase(boardRepository)

    private val post = BoardPost(
        id = "p1",
        clubId = "club-1",
        discussionId = "d1",
        kind = BoardPostKind.POST,
        content = "Hello",
        hasSpoilers = true,
        author = BoardPostAuthor(memberId = "1", name = "Ana", handle = "ana", avatarPath = null),
        createdAt = null,
        editedAt = null
    )

    @Test
    fun `invoke creates the post`() = runTest {
        everySuspend { boardRepository.createPost("d1", "Hello", true) } returns Result.success(post)

        val result = useCase(CreateBoardPostUseCase.Params("d1", "Hello", hasSpoilers = true))

        assertEquals(post, result.getOrNull())
    }

    @Test
    fun `invoke rejects blank content without a call`() = runTest {
        val result = useCase(CreateBoardPostUseCase.Params("d1", "  ", hasSpoilers = false))

        assertIs<UserFacingException>(result.exceptionOrNull())
        verifySuspend(VerifyMode.not) { boardRepository.createPost(any(), any(), any()) }
    }

    @Test
    fun `invoke rejects content over the limit without a call`() = runTest {
        val result = useCase(CreateBoardPostUseCase.Params("d1", "a".repeat(2_001), hasSpoilers = false))

        assertIs<UserFacingException>(result.exceptionOrNull())
        verifySuspend(VerifyMode.not) { boardRepository.createPost(any(), any(), any()) }
    }

    @Test
    fun `invoke propagates failure`() = runTest {
        everySuspend { boardRepository.createPost(any(), any(), any()) } returns Result.failure(RuntimeException("Network"))

        val result = useCase(CreateBoardPostUseCase.Params("d1", "Hello", hasSpoilers = false))

        assertTrue(result.isFailure)
    }
}
