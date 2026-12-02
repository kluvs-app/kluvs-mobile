package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.BoardPostCreateRequestDto
import com.ivangarzab.kluvs.api.models.BoardPostUpdateRequestDto
import com.ivangarzab.kluvs.api.models.DiscussionReadyRequestDto
import com.ivangarzab.kluvs.data.remote.source.BoardRemoteDataSource
import com.ivangarzab.kluvs.model.BoardFeedPage
import com.ivangarzab.kluvs.model.BoardPost

/**
 * Repository for a discussion's Board: written posts and the members' Ready entries.
 *
 * All operations are member-scoped, so a signed-in user session is required. Ready calls fail
 * with a 409 ([com.ivangarzab.kluvs.model.AppError.Conflict]) once the discussion has started.
 */
interface BoardRepository {

    /**
     * Fetches one page of the Board, newest first.
     *
     * @param discussionId The ID of the discussion
     * @param limit Max entries in the page
     * @param cursor The previous page's [BoardFeedPage.nextCursor], or null for the first page
     * @return Result containing the [BoardFeedPage] if successful
     */
    suspend fun getFeedPage(discussionId: String, limit: Int, cursor: String?): Result<BoardFeedPage>

    /**
     * Creates a written post on a discussion's Board.
     *
     * @return Result containing the created [BoardPost] if successful
     */
    suspend fun createPost(discussionId: String, content: String, hasSpoilers: Boolean): Result<BoardPost>

    /**
     * Edits the caller's written post.
     *
     * @return Result containing the updated [BoardPost] (with its edited time set) if successful
     */
    suspend fun updatePost(postId: String, content: String, hasSpoilers: Boolean): Result<BoardPost>

    /**
     * Deletes a written post.
     *
     * @return Result indicating success or failure
     */
    suspend fun deletePost(postId: String): Result<Unit>

    /**
     * Adds the caller's Ready entry to a discussion's Board, or returns the one they have.
     *
     * @return Result containing the caller's Ready entry if successful
     */
    suspend fun setReady(discussionId: String): Result<BoardPost>

    /**
     * Removes the caller's Ready entry from a discussion's Board.
     *
     * @return Result indicating success or failure
     */
    suspend fun clearReady(discussionId: String): Result<Unit>
}

/**
 * Implementation of [BoardRepository]. Network only: the Board isn't cached, so every read
 * goes to the server.
 */
internal class BoardRepositoryImpl(
    private val boardRemoteDataSource: BoardRemoteDataSource
) : BoardRepository {

    override suspend fun getFeedPage(discussionId: String, limit: Int, cursor: String?): Result<BoardFeedPage> {
        Bark.d("Fetching Board page (Discussion ID: $discussionId, First page: ${cursor == null})")
        return boardRemoteDataSource.getFeedPage(discussionId, limit, cursor)
            .onFailure { error -> Bark.e("Board page fetch failed. Check network and retry.", error) }
    }

    override suspend fun createPost(discussionId: String, content: String, hasSpoilers: Boolean): Result<BoardPost> {
        Bark.d("Creating Board post (Discussion ID: $discussionId)")
        return boardRemoteDataSource.createPost(
            BoardPostCreateRequestDto(
                discussionId = discussionId,
                content = content,
                hasSpoilers = hasSpoilers
            )
        ).onFailure { error -> Bark.e("Board post creation failed. Check input and retry.", error) }
    }

    override suspend fun updatePost(postId: String, content: String, hasSpoilers: Boolean): Result<BoardPost> {
        Bark.d("Updating Board post (ID: $postId)")
        return boardRemoteDataSource.updatePost(
            BoardPostUpdateRequestDto(
                id = postId,
                content = content,
                hasSpoilers = hasSpoilers
            )
        ).onFailure { error -> Bark.e("Board post update failed. Verify input and retry.", error) }
    }

    override suspend fun deletePost(postId: String): Result<Unit> {
        Bark.d("Deleting Board post (ID: $postId)")
        return boardRemoteDataSource.deletePost(postId)
            .onFailure { error -> Bark.e("Board post deletion failed. Verify post exists and retry.", error) }
    }

    override suspend fun setReady(discussionId: String): Result<BoardPost> {
        Bark.d("Marking ready (Discussion ID: $discussionId)")
        return boardRemoteDataSource.setReady(DiscussionReadyRequestDto(discussionId = discussionId))
            .onFailure { error -> Bark.e("Marking ready failed. Retry.", error) }
    }

    override suspend fun clearReady(discussionId: String): Result<Unit> {
        Bark.d("Clearing ready (Discussion ID: $discussionId)")
        return boardRemoteDataSource.clearReady(discussionId)
            .onFailure { error -> Bark.e("Clearing ready failed. Retry.", error) }
    }
}
