package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.kluvs.api.models.BoardPostCreateRequestDto
import com.ivangarzab.kluvs.api.models.BoardPostUpdateRequestDto
import com.ivangarzab.kluvs.api.models.DiscussionReadyRequestDto
import com.ivangarzab.kluvs.data.remote.source.BoardRemoteDataSource
import com.ivangarzab.kluvs.model.BoardFeedPage
import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.BoardPostAuthor
import com.ivangarzab.kluvs.model.BoardPostKind
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardRepositoryTest {

    private lateinit var remoteDataSource: BoardRemoteDataSource
    private lateinit var repository: BoardRepository

    private val post = BoardPost(
        id = "p1",
        clubId = "club-1",
        discussionId = "d1",
        kind = BoardPostKind.POST,
        content = "Text",
        hasSpoilers = true,
        author = BoardPostAuthor(memberId = "1", name = "Ana", handle = "ana", avatarPath = null),
        createdAt = null,
        editedAt = null
    )

    @BeforeTest
    fun setup() {
        remoteDataSource = mock<BoardRemoteDataSource>()
        repository = BoardRepositoryImpl(remoteDataSource)
    }

    @Test
    fun `getFeedPage always goes to the network`() = runTest {
        val page = BoardFeedPage(posts = listOf(post), nextCursor = null, myReady = false)
        everySuspend { remoteDataSource.getFeedPage("d1", 20, null) } returns Result.success(page)

        assertEquals(page, repository.getFeedPage("d1", 20, null).getOrNull())
        repository.getFeedPage("d1", 20, null)
        verifySuspend(VerifyMode.exactly(2)) { remoteDataSource.getFeedPage("d1", 20, null) }
    }

    @Test
    fun `createPost sends the spoiler flag`() = runTest {
        val request = BoardPostCreateRequestDto(discussionId = "d1", content = "Text", hasSpoilers = true)
        everySuspend { remoteDataSource.createPost(request) } returns Result.success(post)

        assertEquals(post, repository.createPost("d1", "Text", hasSpoilers = true).getOrNull())
    }

    @Test
    fun `updatePost sends content and spoiler flag`() = runTest {
        val request = BoardPostUpdateRequestDto(id = "p1", content = "Changed", hasSpoilers = false)
        everySuspend { remoteDataSource.updatePost(request) } returns Result.success(post)

        assertTrue(repository.updatePost("p1", "Changed", hasSpoilers = false).isSuccess)
    }

    @Test
    fun `deletePost propagates failure`() = runTest {
        everySuspend { remoteDataSource.deletePost("p1") } returns Result.failure(RuntimeException("Forbidden"))

        assertTrue(repository.deletePost("p1").isFailure)
    }

    @Test
    fun `setReady and clearReady call the Ready endpoint`() = runTest {
        everySuspend { remoteDataSource.setReady(DiscussionReadyRequestDto(discussionId = "d1")) } returns Result.success(post)
        everySuspend { remoteDataSource.clearReady("d1") } returns Result.success(Unit)

        assertTrue(repository.setReady("d1").isSuccess)
        assertTrue(repository.clearReady("d1").isSuccess)
    }
}
