package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.BoardPostCreateRequestDto
import com.ivangarzab.kluvs.api.models.BoardPostDto
import com.ivangarzab.kluvs.api.models.BoardPostUpdateRequestDto
import com.ivangarzab.kluvs.api.models.DiscussionReadyRequestDto
import com.ivangarzab.kluvs.data.remote.api.BoardPostService
import com.ivangarzab.kluvs.data.remote.api.DiscussionReadyService
import com.ivangarzab.kluvs.data.remote.mappers.toDomain
import com.ivangarzab.kluvs.model.BoardFeedPage
import com.ivangarzab.kluvs.model.BoardPost

/**
 * Remote data source for a discussion's Board: its posts and the members' Ready entries.
 *
 * Responsibilities:
 * - Calls [com.ivangarzab.kluvs.data.remote.api.BoardPostService] and
 *   [com.ivangarzab.kluvs.data.remote.api.DiscussionReadyService] to fetch/mutate Board data from Supabase
 * - Maps DTOs to domain models using mappers
 * - Wraps results in [Result] for error handling
 */
interface BoardRemoteDataSource {

    /**
     * Fetches one page of the Board, newest first. A null [cursor] fetches the first page.
     */
    suspend fun getFeedPage(discussionId: String, limit: Int, cursor: String?): Result<BoardFeedPage>

    /**
     * Creates a written post.
     */
    suspend fun createPost(request: BoardPostCreateRequestDto): Result<BoardPost>

    /**
     * Edits a written post.
     */
    suspend fun updatePost(request: BoardPostUpdateRequestDto): Result<BoardPost>

    /**
     * Deletes a written post by ID.
     */
    suspend fun deletePost(postId: String): Result<Unit>

    /**
     * Adds the caller's Ready entry, returning it.
     */
    suspend fun setReady(request: DiscussionReadyRequestDto): Result<BoardPost>

    /**
     * Removes the caller's Ready entry.
     */
    suspend fun clearReady(discussionId: String): Result<Unit>
}

class BoardRemoteDataSourceImpl(
    private val boardPostService: BoardPostService,
    private val discussionReadyService: DiscussionReadyService
) : BoardRemoteDataSource {

    override suspend fun getFeedPage(discussionId: String, limit: Int, cursor: String?): Result<BoardFeedPage> {
        return try {
            val page = boardPostService.list(discussionId, limit, cursor).toDomain()
            Bark.i("Board page loaded (Discussion ID: $discussionId, Entries: ${page.posts.size}, Has more: ${page.nextCursor != null})")
            Result.success(page)
        } catch (e: Exception) {
            Bark.e("Failed to load Board page (Discussion ID: $discussionId). Please retry.", e)
            Result.failure(e)
        }
    }

    override suspend fun createPost(request: BoardPostCreateRequestDto): Result<BoardPost> {
        return try {
            val post = boardPostService.create(request).toKnownPost()
            Bark.i("Board post created (ID: ${post.id})")
            Result.success(post)
        } catch (e: Exception) {
            Bark.e("Failed to create Board post (Discussion ID: ${request.discussionId}). Please retry.", e)
            Result.failure(e)
        }
    }

    override suspend fun updatePost(request: BoardPostUpdateRequestDto): Result<BoardPost> {
        return try {
            val post = boardPostService.update(request).toKnownPost()
            Bark.i("Board post updated (ID: ${post.id})")
            Result.success(post)
        } catch (e: Exception) {
            Bark.e("Failed to update Board post (ID: ${request.id}). Please retry.", e)
            Result.failure(e)
        }
    }

    override suspend fun deletePost(postId: String): Result<Unit> {
        return try {
            boardPostService.delete(postId)
            Bark.i("Board post deleted (ID: $postId)")
            Result.success(Unit)
        } catch (e: Exception) {
            Bark.e("Failed to delete Board post (ID: $postId). Please retry.", e)
            Result.failure(e)
        }
    }

    override suspend fun setReady(request: DiscussionReadyRequestDto): Result<BoardPost> {
        return try {
            val entry = discussionReadyService.set(request).toKnownPost()
            Bark.i("Marked ready (Discussion ID: ${request.discussionId}, Entry ID: ${entry.id})")
            Result.success(entry)
        } catch (e: Exception) {
            Bark.e("Failed to mark ready (Discussion ID: ${request.discussionId}). Please retry.", e)
            Result.failure(e)
        }
    }

    override suspend fun clearReady(discussionId: String): Result<Unit> {
        return try {
            discussionReadyService.clear(discussionId)
            Bark.i("Ready cleared (Discussion ID: $discussionId)")
            Result.success(Unit)
        } catch (e: Exception) {
            Bark.e("Failed to clear ready (Discussion ID: $discussionId). Please retry.", e)
            Result.failure(e)
        }
    }

    /** The echo of a write is always a post or a Ready entry; anything else is a broken response. */
    private fun BoardPostDto.toKnownPost(): BoardPost =
        toDomain() ?: throw IllegalStateException("Board entry of unknown kind in a write response (ID: $id)")
}
