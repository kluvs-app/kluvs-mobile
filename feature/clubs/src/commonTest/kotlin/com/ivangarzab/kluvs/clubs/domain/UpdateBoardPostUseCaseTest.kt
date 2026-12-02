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

class UpdateBoardPostUseCaseTest {

    private val boardRepository = mock<BoardRepository>()
    private val useCase = UpdateBoardPostUseCase(boardRepository)

    @Test
    fun `invoke updates the post`() = runTest {
        val post = BoardPost(
            id = "p1",
            clubId = "club-1",
            discussionId = "d1",
            kind = BoardPostKind.POST,
            content = "Changed",
            hasSpoilers = false,
            author = BoardPostAuthor(memberId = "1", name = "Ana", handle = "ana", avatarPath = null),
            createdAt = null,
            editedAt = null
        )
        everySuspend { boardRepository.updatePost("p1", "Changed", false) } returns Result.success(post)

        val result = useCase(UpdateBoardPostUseCase.Params("p1", "Changed", hasSpoilers = false))

        assertEquals(post, result.getOrNull())
    }

    @Test
    fun `invoke rejects blank content without a call`() = runTest {
        val result = useCase(UpdateBoardPostUseCase.Params("p1", "", hasSpoilers = false))

        assertIs<UserFacingException>(result.exceptionOrNull())
        verifySuspend(VerifyMode.not) { boardRepository.updatePost(any(), any(), any()) }
    }
}
