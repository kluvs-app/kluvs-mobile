package com.ivangarzab.kluvs.data.local.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.local.mappers.toDomain
import com.ivangarzab.kluvs.data.local.mappers.toEntity
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.model.Discussion

/**
 * Local data source for Discussion cache maintenance.
 *
 * Discussions are cached as part of their club (see [ClubLocalDataSource.insertClub]) and read
 * back through it; this source reads one of them on its own and keeps that cache honest after
 * discussion changes.
 */
interface DiscussionLocalDataSource {

    /** Returns the cached discussion, or null if it isn't cached. */
    suspend fun getDiscussion(discussionId: String): Discussion?

    /**
     * Writes a created or updated discussion into its cached session, so the owning club's next
     * cached read shows it without a refetch. Its session comes from [Discussion.sessionId], or
     * else from the discussion's existing cached row.
     *
     * @return false when that session isn't cached, so there is nothing to update
     */
    suspend fun upsertDiscussion(discussion: Discussion): Boolean

    /** Removes a deleted discussion's cached row so it can't come back on a cached club read. */
    suspend fun deleteDiscussion(discussionId: String)

    /** Marks the club that owns [sessionId] stale, so its next read picks up a new discussion. */
    suspend fun markClubStaleForSession(sessionId: String)

    /** Marks the club that owns [discussionId] stale, so its next read picks up the change. */
    suspend fun markClubStaleForDiscussion(discussionId: String)
}

/**
 * Implementation of [DiscussionLocalDataSource] using Room database.
 */
class DiscussionLocalDataSourceImpl(
    private val database: KluvsDatabase
) : DiscussionLocalDataSource {

    private val discussionDao = database.discussionDao()
    private val sessionDao = database.sessionDao()
    private val clubDao = database.clubDao()

    override suspend fun getDiscussion(discussionId: String): Discussion? {
        Bark.v("Reading cached discussion (ID: $discussionId)")
        return discussionDao.getDiscussion(discussionId)?.toDomain()
    }

    override suspend fun upsertDiscussion(discussion: Discussion): Boolean {
        val sessionId = discussion.sessionId ?: discussionDao.getDiscussion(discussion.id)?.sessionId
        if (sessionId == null || sessionDao.getSession(sessionId) == null) {
            Bark.v("No cached session for discussion (ID: ${discussion.id}); nothing to update")
            return false
        }
        Bark.v("Writing discussion (ID: ${discussion.id}) into cached session (ID: $sessionId)")
        discussionDao.insertDiscussion(discussion.toEntity().copy(sessionId = sessionId))
        return true
    }

    override suspend fun deleteDiscussion(discussionId: String) {
        Bark.v("Removing discussion (ID: $discussionId) from database")
        try {
            discussionDao.deleteDiscussionById(discussionId)
        } catch (e: Exception) {
            Bark.e("Failed to remove discussion (ID: $discussionId) from database. Retry on next sync.", e)
            throw e
        }
    }

    override suspend fun markClubStaleForSession(sessionId: String) {
        val clubId = sessionDao.getSession(sessionId)?.clubId
        if (clubId == null) {
            Bark.v("No cached club for session (ID: $sessionId); nothing to mark stale")
            return
        }
        Bark.v("Marking club (ID: $clubId) stale after a discussion change on session (ID: $sessionId)")
        clubDao.markStale(clubId)
    }

    override suspend fun markClubStaleForDiscussion(discussionId: String) {
        val sessionId = discussionDao.getDiscussion(discussionId)?.sessionId
        if (sessionId == null) {
            Bark.v("No cached session for discussion (ID: $discussionId); nothing to mark stale")
            return
        }
        markClubStaleForSession(sessionId)
    }
}
