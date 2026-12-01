package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.DiscussionAttendanceUpsertRequestDto
import com.ivangarzab.kluvs.data.local.source.DiscussionAttendanceLocalDataSource
import com.ivangarzab.kluvs.data.remote.mappers.toDto
import com.ivangarzab.kluvs.data.remote.source.DiscussionAttendanceRemoteDataSource
import com.ivangarzab.kluvs.model.AttendanceStatus

/**
 * Repository for discussion attendance (RSVPs).
 *
 * All operations are member-scoped: the backend resolves the member from the
 * caller's auth token, so a signed-in user session is required.
 */
interface DiscussionAttendanceRepository {

    /**
     * Sets or updates the member's RSVP for a discussion.
     *
     * @param discussionId The ID of the discussion to RSVP to
     * @param status The RSVP answer
     * @param memberId The caller's member ID, to patch their entry in the cached roster. When
     *        null, a cached discussion is marked stale instead.
     * @return Result containing the stored [AttendanceStatus] if successful
     */
    suspend fun setAttendance(discussionId: String, status: AttendanceStatus, memberId: String?): Result<AttendanceStatus>

    /**
     * Clears the member's RSVP for a discussion (back to unanswered).
     *
     * @param discussionId The ID of the discussion
     * @param memberId The caller's member ID, as for [setAttendance]
     * @return Result indicating success or failure
     */
    suspend fun clearAttendance(discussionId: String, memberId: String?): Result<Unit>
}

/**
 * Implementation of [DiscussionAttendanceRepository] with a local mirror of the
 * caller's own RSVP.
 *
 * The attendance roster comes with the discussion itself ([DiscussionRepository.getDiscussionDetail])
 * and is cached with it. [setAttendance]/[clearAttendance] write the caller's change through to the
 * mirrored status and to the cached roster.
 */
internal class DiscussionAttendanceRepositoryImpl(
    private val discussionAttendanceRemoteDataSource: DiscussionAttendanceRemoteDataSource,
    private val discussionAttendanceLocalDataSource: DiscussionAttendanceLocalDataSource
) : DiscussionAttendanceRepository {

    override suspend fun setAttendance(
        discussionId: String,
        status: AttendanceStatus,
        memberId: String?
    ): Result<AttendanceStatus> {
        Bark.d("Setting RSVP for discussion (ID: $discussionId): $status")
        val result = discussionAttendanceRemoteDataSource.upsertAttendance(
            DiscussionAttendanceUpsertRequestDto(
                discussionId = discussionId,
                status = status.toDto()
            )
        )

        result.onSuccess { savedStatus ->
            Bark.v("Persisting RSVP to cache (discussion ID: $discussionId)")
            try {
                discussionAttendanceLocalDataSource.setMyStatus(discussionId, savedStatus, memberId)
                Bark.i("RSVP set and cached (discussion ID: $discussionId)")
            } catch (e: Exception) {
                Bark.e("RSVP cache failed. Will fetch from remote if needed.", e)
            }
        }.onFailure { error ->
            Bark.e("Setting RSVP failed. Check input and retry.", error)
        }

        return result
    }

    override suspend fun clearAttendance(discussionId: String, memberId: String?): Result<Unit> {
        Bark.d("Clearing RSVP for discussion (ID: $discussionId)")
        val result = discussionAttendanceRemoteDataSource.clearAttendance(discussionId)

        result.onSuccess {
            Bark.v("Clearing cached RSVP (discussion ID: $discussionId)")
            try {
                discussionAttendanceLocalDataSource.clearMyStatus(discussionId, memberId)
            } catch (e: Exception) {
                Bark.e("RSVP cache clear failed. Will fetch from remote if needed.", e)
            }
        }.onFailure { error ->
            Bark.e("Clearing RSVP failed. Verify RSVP exists and retry.", error)
        }

        return result
    }
}
