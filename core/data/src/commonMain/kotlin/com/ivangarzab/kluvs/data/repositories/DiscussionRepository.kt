package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.DiscussionCreateRequestDto
import com.ivangarzab.kluvs.api.models.DiscussionUpdateRequestDto
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.cache.CacheTTL
import com.ivangarzab.kluvs.data.local.cache.recoverWithCache
import com.ivangarzab.kluvs.data.local.source.DiscussionLocalDataSource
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
     * Reads one discussion with everything its screen shows: the book, the caller's role,
     * attendance roster, own RSVP and note.
     *
     * Cache-first: a complete cached detail within [CacheTTL.DISCUSSION_DETAIL] is served as is,
     * and so is any cached detail while the app is offline. Otherwise it is fetched and written
     * back, and a failed fetch falls back to the cached detail, even past its TTL. The exceptions
     * are a 404 or 403 (gone, or no longer visible to the caller): those delete what was cached
     * and fail.
     *
     * @param discussionId The ID of the discussion
     * @param forceRefresh If true, skips the cache check and fetches from remote
     * @return Result containing the [DiscussionDetail] if successful
     */
    suspend fun getDiscussionDetail(discussionId: String, forceRefresh: Boolean = false): Result<DiscussionDetail>

    /**
     * Returns the cached detail whatever its age, or null if there is none. Lets a screen show a
     * discussion at once while [getDiscussionDetail] refreshes it.
     */
    suspend fun getCachedDiscussionDetail(discussionId: String): DiscussionDetail?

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
    private val cachePolicy: CachePolicy,
) : DiscussionRepository {

    override suspend fun getDiscussionDetail(discussionId: String, forceRefresh: Boolean): Result<DiscussionDetail> {
        val what = "discussion (ID: $discussionId)"
        val cached = getCachedDiscussionDetail(discussionId)

        if (!forceRefresh && cached != null) {
            val lastFetchedAt = try {
                discussionLocalDataSource.getDetailLastFetchedAt(discussionId)
            } catch (e: Exception) {
                Bark.e("Failed to read the cache age of $what. Fetching it again.", e)
                null
            }
            if (cachePolicy.isFresh(lastFetchedAt, CacheTTL.DISCUSSION_DETAIL)) {
                Bark.d("Cache hit for $what")
                return Result.success(cached)
            }
            Bark.d("Cache miss for $what")
        }

        if (cached != null && cachePolicy.shouldServeCacheOnly(hasServableCache = true, forceRefresh)) {
            Bark.d("Offline: serving cached $what without a network attempt")
            return Result.success(cached)
        }

        Bark.d("Fetching $what from remote")
        val result = cachePolicy.fetchRemote(what, hasFallback = cached != null) {
            timedRemote(what) { discussionRemoteDataSource.getDiscussion(discussionId) }
        }

        result.onSuccess { detail ->
            writeThrough(detail.discussion) {
                discussionLocalDataSource.markClubStaleForDiscussion(discussionId)
            }
            try {
                discussionLocalDataSource.saveDiscussionDetail(detail)
            } catch (e: Exception) {
                Bark.e("Failed to cache $what. It will be fetched again next time.", e)
            }
        }

        val error = result.exceptionOrNull()?.toAppError()
        if (error is AppError.NotFound || error is AppError.Forbidden) {
            // Gone on the server, or the caller can no longer see it: drop everything cached for
            // it, and never serve it from cache.
            invalidate("$what after ${error::class.simpleName}") {
                discussionLocalDataSource.deleteDiscussion(discussionId)
            }
            return result
        }
        return result.recoverWithCache(what) { cached }
    }

    override suspend fun getCachedDiscussionDetail(discussionId: String): DiscussionDetail? {
        return try {
            discussionLocalDataSource.getDiscussionDetail(discussionId)
        } catch (e: Exception) {
            Bark.e("Failed to read cached detail of discussion (ID: $discussionId). Fetching it instead.", e)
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
            invalidate("cached detail of discussion (ID: $discussionId) after update") {
                discussionLocalDataSource.updateDetailDiscussion(discussion)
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
