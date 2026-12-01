package com.ivangarzab.kluvs.data.local.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.local.mappers.toEntity
import com.ivangarzab.kluvs.database.entities.DiscussionAttendanceResponseEntity
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.model.AttendanceStatus

/**
 * Local data source for the member's own discussion attendance (RSVP) status.
 *
 * Keeps the caller's own status, and patches the caller's entry in the cached roster of the
 * discussion's detail (see [DiscussionLocalDataSource.saveDiscussionDetail]) so a reopened screen
 * shows an RSVP made here without waiting on the network.
 *
 * Without [memberId] the roster entry can't be found, so a cached detail is marked stale instead.
 */
interface DiscussionAttendanceLocalDataSource {
    suspend fun setMyStatus(discussionId: String, status: AttendanceStatus, memberId: String?)
    suspend fun clearMyStatus(discussionId: String, memberId: String?)
    suspend fun deleteAll()
}

/**
 * Implementation of [DiscussionAttendanceLocalDataSource] using Room database.
 */
class DiscussionAttendanceLocalDataSourceImpl(
    private val database: KluvsDatabase
) : DiscussionAttendanceLocalDataSource {

    private val discussionAttendanceDao = database.discussionAttendanceDao()
    private val detailDao = database.discussionDetailDao()

    override suspend fun setMyStatus(discussionId: String, status: AttendanceStatus, memberId: String?) {
        Bark.v("Caching RSVP (discussion ID: $discussionId): $status")
        try {
            database.withTransaction {
                discussionAttendanceDao.insertAttendance(status.toEntity(discussionId))
                if (detailDao.getDetail(discussionId) != null) {
                    if (memberId == null) {
                        detailDao.markStale(discussionId)
                    } else {
                        val name = detailDao.getResponse(discussionId, memberId)?.name
                        detailDao.insertResponse(
                            DiscussionAttendanceResponseEntity(discussionId, memberId, name, status.name)
                        )
                    }
                }
            }
            Bark.d("Successfully cached RSVP (discussion ID: $discussionId)")
        } catch (e: Exception) {
            Bark.e("Failed to cache RSVP (discussion ID: $discussionId). Retry on next sync.", e)
            throw e
        }
    }

    override suspend fun clearMyStatus(discussionId: String, memberId: String?) {
        Bark.d("Clearing cached RSVP (discussion ID: $discussionId)")
        try {
            database.withTransaction {
                discussionAttendanceDao.deleteAttendanceForDiscussion(discussionId)
                if (detailDao.getDetail(discussionId) != null) {
                    if (memberId == null) {
                        detailDao.markStale(discussionId)
                    } else {
                        detailDao.deleteResponse(discussionId, memberId)
                    }
                }
            }
            Bark.d("Successfully cleared cached RSVP (discussion ID: $discussionId)")
        } catch (e: Exception) {
            Bark.e("Failed to clear cached RSVP (discussion ID: $discussionId). Retry on next sync.", e)
            throw e
        }
    }

    override suspend fun deleteAll() {
        Bark.d("Clearing all cached RSVPs from database")
        try {
            discussionAttendanceDao.deleteAll()
            Bark.d("Successfully cleared all cached RSVPs from database")
        } catch (e: Exception) {
            Bark.e("Failed to clear all cached RSVPs from database. Retry on next sync.", e)
            throw e
        }
    }
}
