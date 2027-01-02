package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.kluvs.api.models.SessionCreateRequestDto
import com.ivangarzab.kluvs.api.models.SessionMemberFlagInputDto
import com.ivangarzab.kluvs.api.models.SessionUpdateRequestDto
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.cache.recoverWithCache
import com.ivangarzab.kluvs.data.local.cache.CacheTTL
import com.ivangarzab.kluvs.data.local.source.SessionLocalDataSource
import com.ivangarzab.kluvs.data.remote.mappers.toDto
import com.ivangarzab.kluvs.data.remote.source.SessionRemoteDataSource
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.ReadingLog
import com.ivangarzab.kluvs.model.Session
import com.ivangarzab.bark.Bark
import kotlinx.datetime.LocalDateTime

/**
 * Repository for managing Session data.
 *
 * This repository abstracts the data source layer and provides a clean API for accessing
 * session-related data. Currently delegates to remote data source, but can be extended
 * to support local caching and offline capabilities.
 */
interface SessionRepository {

    /**
     * Retrieves a single session by its ID.
     *
     * @param sessionId The ID of the session to retrieve
     * @param forceRefresh If true, bypasses cache and fetches from remote
     * @return Result containing the Session (with nested book, discussions, shame list, etc.)
     *         if successful, or an error if the operation failed
     */
    suspend fun getSession(sessionId: String, forceRefresh: Boolean = false): Result<Session>

    /**
     * Creates a new reading session.
     *
     * @param clubId The ID of the club this session belongs to
     * @param book The book for this reading session (must already be registered — its [Book.id] is used)
     * @param dueDate Optional due date for completing the book
     * @param discussions Optional list of discussions to create with this session
     * @return Result containing the created Session if successful, or an error if the operation failed
     */
    suspend fun createSession(
        clubId: String,
        book: Book,
        dueDate: LocalDateTime?,
        discussions: List<Discussion>? = null
    ): Result<Session>

    /**
     * Replaces a club's active session with a new one for another book, in a single call that
     * either does all of it or changes nothing. The old session and its discussions are deleted,
     * and the members who were reading it are marked as reading the new one.
     *
     * To retry, call it again with the same [newSessionId]: if the replacement already happened,
     * the backend returns the new session instead of creating another.
     *
     * @param sessionId The ID of the active session to replace
     * @param newSessionId The ID the new session will have
     * @param clubId The ID of the club both sessions belong to
     * @param book The new session's book (must already be registered — its [Book.id] is used)
     * @param dueDate Optional due date for the new session
     * @return Result containing the new Session if successful, or an error if the operation failed
     */
    suspend fun replaceSession(
        sessionId: String,
        newSessionId: String,
        clubId: String,
        book: Book,
        dueDate: LocalDateTime?
    ): Result<Session>

    /**
     * Updates an existing session.
     *
     * Uses PATCH semantics - only fields that are non-null will be updated.
     * Pass null for any field you want to leave unchanged.
     *
     * Note: the backend's PUT /session response never includes the updated session, so
     * on success this re-fetches the session via [getSession] to return fresh data.
     *
     * @param sessionId The ID of the session to update
     * @param dueDate Optional new due date (null = don't update due date)
     * @param discussions Reserved for future use by the backend — currently only checked
     *                     for presence to determine the required role; no discussion
     *                     records are created/updated by this endpoint
     * @param discussionIdsToDelete Reserved for future use by the backend — currently only
     *                               checked for presence; no discussion records are deleted
     *                               by this endpoint
     * @return Result containing the updated Session if successful, or an error if the operation failed
     */
    suspend fun updateSession(
        sessionId: String,
        dueDate: LocalDateTime? = null,
        discussions: List<Discussion>? = null,
        discussionIdsToDelete: List<String>? = null
    ): Result<Session>

    /**
     * Finishes an active session.
     *
     * The backend marks the session as finished, credits `books_read` for all
     * session members with `is_reading = true`, and moves their book to the
     * "read" shelf. Requires owner/admin role (enforced server-side).
     *
     * @param sessionId The ID of the session to finish
     * @return Result containing the number of members credited (null if the
     *         backend omits it), or an error if the operation failed
     */
    suspend fun finishSession(sessionId: String): Result<Int?>

    /**
     * Updates a single member's participation flag (opt in/out of reading) on a session.
     *
     * Any club member may call this for themselves; acting on another member
     * requires owner/admin (enforced server-side).
     *
     * @param sessionId The ID of the session to update
     * @param memberId The ID of the member whose participation flag is being set
     * @param isReading Whether the member is opting in (true) or out (false)
     * @return Result indicating success, or an error if the operation failed
     */
    suspend fun updateParticipation(sessionId: String, memberId: String, isReading: Boolean): Result<Unit>

    /**
     * Deletes a session by its ID.
     *
     * @param sessionId The ID of the session to delete
     * @return Result containing success message if deletion was successful, or an error if the operation failed
     */
    suspend fun deleteSession(sessionId: String): Result<String>

    /**
     * Retrieves the authenticated member's reading log — all their sessions
     * grouped into active and finished. Requires a signed-in user session.
     *
     * @return Result containing the [ReadingLog] if successful, or an error if the operation failed
     */
    suspend fun getReadingLog(): Result<ReadingLog>
}

/**
 * Implementation of [SessionRepository] with TTL-based caching.
 *
 * Implements a cache-aside pattern:
 * - Read operations check local cache first (6h TTL)
 * - Cache misses fetch from remote and populate cache
 * - Write operations invalidate cache and delegate to remote
 *
 * Note: The API returns nested data (book, discussions, shame list) with Session responses.
 * Future implementations may decompose this nested data and coordinate with other
 * repositories for caching purposes.
 */
internal class SessionRepositoryImpl(
    private val sessionRemoteDataSource: SessionRemoteDataSource,
    private val sessionLocalDataSource: SessionLocalDataSource,
    private val cachePolicy: CachePolicy
) : SessionRepository {

    override suspend fun getSession(sessionId: String, forceRefresh: Boolean): Result<Session> {
        val what = "session (ID: $sessionId)"
        val cachedSession = sessionLocalDataSource.getSession(sessionId)
        if (!forceRefresh) {
            val lastFetchedAt = sessionLocalDataSource.getLastFetchedAt(sessionId)

            if (cachedSession != null && !cachePolicy.isStale(lastFetchedAt, CacheTTL.SESSION)) {
                Bark.d("Cache hit for $what")
                return Result.success(cachedSession)
            }
            Bark.d("Cache miss for $what")
        }

        if (cachedSession != null && cachePolicy.shouldServeCacheOnly(hasServableCache = true, forceRefresh)) {
            Bark.d("Offline: serving cached $what without a network attempt")
            return Result.success(cachedSession)
        }

        Bark.d("Fetching $what from remote")
        val result = cachePolicy.fetchRemote(what, hasFallback = cachedSession != null) {
            timedRemote(what) { sessionRemoteDataSource.getSession(sessionId) }
        }

        result.onSuccess { session ->
            Bark.v("Persisting session to cache (ID: ${session.id})")
            try {
                sessionLocalDataSource.insertSession(session)
                Bark.d("Session cached (ID: ${session.id})")
            } catch (e: Exception) {
                Bark.e("Session cache failed. Will use remote data on next fetch.", e)
            }
        }

        return result.recoverWithCache(what) { cachedSession }
    }

    override suspend fun createSession(
        clubId: String,
        book: Book,
        dueDate: LocalDateTime?,
        discussions: List<Discussion>?
    ): Result<Session> {
        Bark.d("Creating session for club (ID: $clubId): ${book.title}")
        val result = sessionRemoteDataSource.createSession(
            SessionCreateRequestDto(
                clubId = clubId,
                // book_id is genuinely optional here: CreateSessionBottomSheet currently only
                // supports manual book entry (id = ""), since search-driven book registration
                // isn't wired up yet. A non-numeric id is expected, not a failure to guard against.
                bookId = book.id.toIntOrNull(),
                dueDate = dueDate?.toString(),
                discussions = discussions?.map { it.toDto() }
            )
        )

        result.onSuccess { session ->
            Bark.v("Persisting new session to cache (ID: ${session.id})")
            try {
                sessionLocalDataSource.insertSession(session)
                Bark.i("Session created and cached (ID: ${session.id})")
            } catch (e: Exception) {
                Bark.e("Session cache failed. Will fetch from remote if needed.", e)
            }
        }.onFailure { error ->
            Bark.e("Session creation failed. Check input and retry.", error)
        }

        return result
    }

    override suspend fun replaceSession(
        sessionId: String,
        newSessionId: String,
        clubId: String,
        book: Book,
        dueDate: LocalDateTime?
    ): Result<Session> {
        Bark.d("Replacing session (ID: $sessionId, New ID: $newSessionId): ${book.title}")
        val bookId = book.id.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid book ID: ${book.id}"))
        val result = sessionRemoteDataSource.createSession(
            SessionCreateRequestDto(
                clubId = clubId,
                id = newSessionId,
                replacesSessionId = sessionId,
                bookId = bookId,
                dueDate = dueDate?.toString()
            )
        )

        result.onSuccess { session ->
            Bark.v("Swapping replaced session in cache (ID: $sessionId, New ID: ${session.id})")
            try {
                sessionLocalDataSource.deleteSession(sessionId)
                sessionLocalDataSource.insertSession(session)
                Bark.i("Session replaced and cached (ID: $sessionId, New ID: ${session.id})")
            } catch (e: Exception) {
                Bark.e("Session cache failed. Will fetch from remote if needed.", e)
            }
        }.onFailure { error ->
            Bark.e("Session replacement failed. Retry with the same new session ID.", error)
        }

        return result
    }

    override suspend fun updateSession(
        sessionId: String,
        dueDate: LocalDateTime?,
        discussions: List<Discussion>?,
        discussionIdsToDelete: List<String>?
    ): Result<Session> {
        Bark.d("Updating session (ID: $sessionId)")
        val updateResult = sessionRemoteDataSource.updateSession(
            SessionUpdateRequestDto(
                id = sessionId,
                dueDate = dueDate?.toString(),
                discussions = discussions?.map { it.id },
                discussionIdsToDelete = discussionIdsToDelete
            )
        )

        if (updateResult.isFailure) {
            Bark.e("Session update failed. Verify input and retry.", updateResult.exceptionOrNull())
            return Result.failure(updateResult.exceptionOrNull() ?: Exception("Session update failed"))
        }

        // PUT /session never returns the updated session, so re-fetch it for fresh data.
        val result = sessionRemoteDataSource.getSession(sessionId)

        result.onSuccess { session ->
            Bark.v("Persisting updated session to cache (ID: ${session.id})")
            try {
                sessionLocalDataSource.insertSession(session)
                Bark.i("Session updated and cached (ID: ${session.id})")
            } catch (e: Exception) {
                Bark.e("Session cache failed. Will fetch updated data from remote.", e)
            }
        }.onFailure { error ->
            Bark.e("Session updated, but re-fetching fresh data failed.", error)
        }

        return result
    }

    override suspend fun finishSession(sessionId: String): Result<Int?> {
        Bark.d("Finishing session (ID: $sessionId)")
        val result = sessionRemoteDataSource.finishSession(sessionId)

        result.onSuccess { membersCredited ->
            Bark.v("Removing finished session from cache (ID: $sessionId)")
            sessionLocalDataSource.deleteSession(sessionId)
            Bark.i("Session finished (ID: $sessionId, members credited: $membersCredited)")
        }.onFailure { error ->
            Bark.e("Session finish failed. Verify session is still active and retry.", error)
        }

        return result
    }

    override suspend fun updateParticipation(sessionId: String, memberId: String, isReading: Boolean): Result<Unit> {
        Bark.d("Updating session participation (ID: $sessionId, Member ID: $memberId, isReading: $isReading)")
        val memberIdInt = memberId.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid member ID: $memberId"))
        val result = sessionRemoteDataSource.updateSession(
            SessionUpdateRequestDto(
                id = sessionId,
                sessionMembers = listOf(SessionMemberFlagInputDto(memberIdInt, isReading))
            )
        )

        result.onSuccess {
            Bark.i("Session participation updated (ID: $sessionId, Member ID: $memberId, isReading: $isReading)")
        }.onFailure { error ->
            Bark.e("Session participation update failed. Verify input and retry.", error)
        }

        return result
    }

    override suspend fun deleteSession(sessionId: String): Result<String> {
        Bark.d("Deleting session (ID: $sessionId)")
        val result = sessionRemoteDataSource.deleteSession(sessionId)

        result.onSuccess {
            Bark.v("Removing session from cache (ID: $sessionId)")
            sessionLocalDataSource.deleteSession(sessionId)
            Bark.i("Session deleted (ID: $sessionId)")
        }.onFailure { error ->
            Bark.e("Session deletion failed. Verify session exists and retry.", error)
        }

        return result
    }

    override suspend fun getReadingLog(): Result<ReadingLog> {
        Bark.d("Fetching reading log from remote")
        return sessionRemoteDataSource.getReadingLog()
    }
}
