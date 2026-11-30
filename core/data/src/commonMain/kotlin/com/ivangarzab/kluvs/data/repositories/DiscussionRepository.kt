package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.DiscussionCreateRequestDto
import com.ivangarzab.kluvs.api.models.DiscussionUpdateRequestDto
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.data.local.source.DiscussionLocalDataSource
import com.ivangarzab.kluvs.data.local.source.DiscussionNoteLocalDataSource
import com.ivangarzab.kluvs.data.remote.source.DiscussionRemoteDataSource
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import kotlinx.datetime.LocalDateTime

/**
 * Repository for managing Discussion data.
 *
 * Lists of discussions are read through their parent session (see [SessionRepository.getSession]);
 * this repository reads one discussion for its own screen and covers create/update/delete.
 */
interface DiscussionRepository {

    /**
     * Fetches one discussion with everything its screen shows. Always remote: the caller's
     * attendance and note aren't cached as part of it.
     *
     * @param discussionId The ID of the discussion
     * @return Result containing the [DiscussionDetail] if successful
     */
    suspend fun getDiscussionDetail(discussionId: String): Result<DiscussionDetail>

    /**
     * Returns the discussion from the club cache, or null if it isn't cached. Lets a screen
     * show the discussion's title, date and location while [getDiscussionDetail] runs.
     */
    suspend fun getCachedDiscussion(discussionId: String): Discussion?

    /**
     * Creates a new discussion on a session.
     *
     * @param sessionId The ID of the session the discussion belongs to
     * @param title The discussion's title
     * @param date When the discussion is scheduled for
     * @param location Optional location (physical or virtual)
     * @return Result containing the created [Discussion] if successful
     */
    suspend fun createDiscussion(
        sessionId: String,
        title: String,
        date: LocalDateTime,
        location: String? = null
    ): Result<Discussion>

    /**
     * Updates an existing discussion.
     *
     * Uses PATCH semantics — only non-null fields are updated.
     *
     * @param discussionId The ID of the discussion to update
     * @param title New title (null = don't update)
     * @param date New scheduled date (null = don't update)
     * @param location New location (null = don't update)
     * @return Result containing the updated [Discussion] if successful
     */
    suspend fun updateDiscussion(
        discussionId: String,
        title: String? = null,
        date: LocalDateTime? = null,
        location: String? = null
    ): Result<Discussion>

    /**
     * Deletes a discussion.
     *
     * @param discussionId The ID of the discussion to delete
     * @return Result indicating success or failure
     */
    suspend fun deleteDiscussion(discussionId: String): Result<Unit>
}

internal class DiscussionRepositoryImpl(
    private val discussionRemoteDataSource: DiscussionRemoteDataSource,
    private val discussionLocalDataSource: DiscussionLocalDataSource,
    private val discussionNoteLocalDataSource: DiscussionNoteLocalDataSource,
) : DiscussionRepository {

    override suspend fun getDiscussionDetail(discussionId: String): Result<DiscussionDetail> {
        Bark.d("Fetching discussion detail (ID: $discussionId)")
        return discussionRemoteDataSource.getDiscussion(discussionId)
            .onSuccess { detail ->
                writeThrough(detail.discussion) {
                    discussionLocalDataSource.markClubStaleForDiscussion(discussionId)
                }
                // The member's note as the server has it: saving My Notes builds on this copy
                try {
                    discussionNoteLocalDataSource.replaceNote(discussionId, detail.myNote)
                } catch (e: Exception) {
                    Bark.e("Failed to cache the note for discussion (ID: $discussionId). The next save may fail and retry.", e)
                }
            }
            .onFailure { error ->
                // Gone on the server: drop it from the cached club so lists stop showing it.
                if (error.toAppError() is AppError.NotFound) {
                    invalidate("discussion (ID: $discussionId) not found remotely") {
                        discussionLocalDataSource.deleteDiscussion(discussionId)
                    }
                }
            }
    }

    override suspend fun getCachedDiscussion(discussionId: String): Discussion? {
        return try {
            discussionLocalDataSource.getDiscussion(discussionId)
        } catch (e: Exception) {
            Bark.e("Failed to read cached discussion (ID: $discussionId). Showing the loading state instead.", e)
            null
        }
    }

    override suspend fun createDiscussion(
        sessionId: String,
        title: String,
        date: LocalDateTime,
        location: String?
    ): Result<Discussion> {
        Bark.d("Creating discussion for session (ID: $sessionId): $title")
        return discussionRemoteDataSource.createDiscussion(
            DiscussionCreateRequestDto(
                sessionId = sessionId,
                title = title,
                scheduledAt = date.toString(),
                location = location
            )
        ).onSuccess { discussion ->
            writeThrough(discussion.copy(sessionId = discussion.sessionId ?: sessionId)) {
                discussionLocalDataSource.markClubStaleForSession(sessionId)
            }
        }
    }

    override suspend fun updateDiscussion(
        discussionId: String,
        title: String?,
        date: LocalDateTime?,
        location: String?
    ): Result<Discussion> {
        Bark.d("Updating discussion (ID: $discussionId)")
        return discussionRemoteDataSource.updateDiscussion(
            DiscussionUpdateRequestDto(
                id = discussionId,
                title = title,
                scheduledAt = date?.toString(),
                location = location
            )
        ).onSuccess { discussion ->
            writeThrough(discussion) {
                discussionLocalDataSource.markClubStaleForDiscussion(discussionId)
            }
        }
    }

    override suspend fun deleteDiscussion(discussionId: String): Result<Unit> {
        Bark.d("Deleting discussion (ID: $discussionId)")
        return discussionRemoteDataSource.deleteDiscussion(discussionId).onSuccess {
            invalidate("discussion (ID: $discussionId) after deletion") {
                discussionLocalDataSource.deleteDiscussion(discussionId)
            }
        }
    }

    /**
     * Writes a mutated discussion into the cached club, so the club screen can show it from the
     * cache instead of refetching the whole club. If the write fails, [markStale] makes the next
     * read refetch instead.
     */
    private suspend fun writeThrough(discussion: Discussion, markStale: suspend () -> Unit) {
        try {
            if (discussionLocalDataSource.upsertDiscussion(discussion)) {
                Bark.v("Wrote discussion (ID: ${discussion.id}) through to cache")
            }
        } catch (e: Exception) {
            Bark.e("Failed to write discussion (ID: ${discussion.id}) to cache. Marking its club stale instead.", e)
            invalidate("club of discussion (ID: ${discussion.id})", markStale)
        }
    }

    /**
     * Runs a post-mutation cache cleanup. The mutation already succeeded remotely, so a cache
     * failure is logged rather than surfaced; the next forced refresh corrects the cache.
     */
    private suspend fun invalidate(what: String, block: suspend () -> Unit) {
        try {
            block()
            Bark.v("Invalidated cache for $what")
        } catch (e: Exception) {
            Bark.e("Failed to invalidate cache for $what. Pull to refresh will correct it.", e)
        }
    }
}
