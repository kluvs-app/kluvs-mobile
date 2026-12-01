package com.ivangarzab.kluvs.data.local.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.local.mappers.toBookSummary
import com.ivangarzab.kluvs.data.local.mappers.toDetailEntity
import com.ivangarzab.kluvs.data.local.mappers.toDiscussion
import com.ivangarzab.kluvs.data.local.mappers.toDomain
import com.ivangarzab.kluvs.data.local.mappers.toEntity
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.Role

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

    /**
     * Removes everything cached for a discussion: its row (so it can't come back on a cached club
     * read) and its detail, roster, own RSVP and note.
     */
    suspend fun deleteDiscussion(discussionId: String)

    /**
     * Reads the cached Discussion screen detail, or null when it isn't cached. A detail row marks
     * a complete one: it is written together with its roster, own RSVP and note.
     */
    suspend fun getDiscussionDetail(discussionId: String): DiscussionDetail?

    /** When the detail was last fetched, or null when it isn't cached. 0 once marked stale. */
    suspend fun getDetailLastFetchedAt(discussionId: String): Long?

    /** Replaces the cached detail, roster, own RSVP and note in one transaction. */
    suspend fun saveDiscussionDetail(detail: DiscussionDetail)

    /** Writes an edited discussion's own fields into its cached detail, if it has one. */
    suspend fun updateDetailDiscussion(discussion: Discussion)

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
    private val detailDao = database.discussionDetailDao()
    private val noteDao = database.discussionNoteDao()
    private val attendanceDao = database.discussionAttendanceDao()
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
            database.withTransaction {
                discussionDao.deleteDiscussionById(discussionId)
                detailDao.deleteDetail(discussionId)
                detailDao.deleteResponses(discussionId)
                attendanceDao.deleteAttendanceForDiscussion(discussionId)
                noteDao.deleteNoteForDiscussion(discussionId)
            }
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

    override suspend fun getDiscussionDetail(discussionId: String): DiscussionDetail? {
        val detail = detailDao.getDetail(discussionId) ?: return null
        Bark.v("Reading cached detail of discussion (ID: $discussionId)")
        return DiscussionDetail(
            // The club cache's row is the newest writer when it exists; the detail's copy covers
            // discussions whose session isn't cached (opened from Me, or from a past session).
            discussion = discussionDao.getDiscussion(discussionId)?.toDomain() ?: detail.toDiscussion(),
            clubId = detail.clubId,
            book = detail.toBookSummary(),
            myRole = Role.fromString(detail.myRole),
            attendance = AttendanceRoster(
                responses = detailDao.getResponses(discussionId).map { it.toDomain() },
                myStatus = attendanceDao.getAttendance(discussionId)?.toDomain(),
                totalMembers = detail.totalMembers
            ),
            myNote = noteDao.getNote(discussionId)?.toDomain()
        )
    }

    override suspend fun getDetailLastFetchedAt(discussionId: String): Long? =
        detailDao.getDetail(discussionId)?.lastFetchedAt

    override suspend fun saveDiscussionDetail(detail: DiscussionDetail) {
        val id = detail.discussion.id
        Bark.v("Caching detail of discussion (ID: $id)")
        try {
            // One transaction: a detail without its roster, status or note would be served as complete
            database.withTransaction {
                detailDao.insertDetail(detail.toDetailEntity())
                detailDao.deleteResponses(id)
                detailDao.insertResponses(detail.attendance.responses.map { it.toEntity(id) })
                val myStatus = detail.attendance.myStatus
                if (myStatus != null) {
                    attendanceDao.insertAttendance(myStatus.toEntity(id))
                } else {
                    attendanceDao.deleteAttendanceForDiscussion(id)
                }
                val note = detail.myNote
                if (note != null) {
                    noteDao.insertNote(note.toEntity())
                } else {
                    noteDao.deleteNoteForDiscussion(id)
                }
            }
        } catch (e: Exception) {
            Bark.e("Failed to cache detail of discussion (ID: $id). It will be fetched again next time.", e)
            throw e
        }
    }

    override suspend fun updateDetailDiscussion(discussion: Discussion) {
        if (detailDao.getDetail(discussion.id) == null) return
        Bark.v("Updating cached detail of discussion (ID: ${discussion.id})")
        detailDao.updateDiscussionFields(
            discussionId = discussion.id,
            title = discussion.title,
            scheduledAt = discussion.date.toString(),
            location = discussion.location
        )
    }
}
