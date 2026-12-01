package com.ivangarzab.kluvs.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ivangarzab.kluvs.database.entities.DiscussionAttendanceResponseEntity
import com.ivangarzab.kluvs.database.entities.DiscussionDetailEntity

/**
 * Data Access Object for the cached Discussion screen detail and its attendance roster.
 */
@Dao
interface DiscussionDetailDao {
    @Query("SELECT * FROM discussion_details WHERE discussionId = :discussionId")
    suspend fun getDetail(discussionId: String): DiscussionDetailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetail(detail: DiscussionDetailEntity)

    @Query("UPDATE discussion_details SET title = :title, scheduledAt = :scheduledAt, location = :location WHERE discussionId = :discussionId")
    suspend fun updateDiscussionFields(discussionId: String, title: String, scheduledAt: String, location: String?)

    /** Forces the next non-forced read to refetch, keeping the cached detail to fall back on. */
    @Query("UPDATE discussion_details SET lastFetchedAt = 0 WHERE discussionId = :discussionId")
    suspend fun markStale(discussionId: String)

    @Query("SELECT * FROM discussion_attendance_responses WHERE discussionId = :discussionId")
    suspend fun getResponses(discussionId: String): List<DiscussionAttendanceResponseEntity>

    @Query("SELECT * FROM discussion_attendance_responses WHERE discussionId = :discussionId AND memberId = :memberId")
    suspend fun getResponse(discussionId: String, memberId: String): DiscussionAttendanceResponseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResponse(response: DiscussionAttendanceResponseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResponses(responses: List<DiscussionAttendanceResponseEntity>)

    @Query("DELETE FROM discussion_attendance_responses WHERE discussionId = :discussionId AND memberId = :memberId")
    suspend fun deleteResponse(discussionId: String, memberId: String)

    @Query("DELETE FROM discussion_attendance_responses WHERE discussionId = :discussionId")
    suspend fun deleteResponses(discussionId: String)

    @Query("DELETE FROM discussion_details WHERE discussionId = :discussionId")
    suspend fun deleteDetail(discussionId: String)

    @Query("DELETE FROM discussion_details")
    suspend fun deleteAllDetails()

    @Query("DELETE FROM discussion_attendance_responses")
    suspend fun deleteAllResponses()
}
