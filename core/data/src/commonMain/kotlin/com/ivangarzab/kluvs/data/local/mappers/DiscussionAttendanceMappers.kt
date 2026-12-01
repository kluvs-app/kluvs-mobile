package com.ivangarzab.kluvs.data.local.mappers

import com.ivangarzab.kluvs.database.entities.DiscussionAttendanceEntity
import com.ivangarzab.kluvs.database.entities.DiscussionAttendanceResponseEntity
import com.ivangarzab.kluvs.model.AttendanceResponse
import com.ivangarzab.kluvs.model.AttendanceStatus
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * Maps a [DiscussionAttendanceEntity] from the local database to an [AttendanceStatus].
 */
fun DiscussionAttendanceEntity.toDomain(): AttendanceStatus = AttendanceStatus.valueOf(status)

/**
 * Maps an [AttendanceStatus] to a [DiscussionAttendanceEntity] for local database storage.
 * Sets lastFetchedAt to current time.
 */
@OptIn(ExperimentalTime::class)
fun AttendanceStatus.toEntity(discussionId: String): DiscussionAttendanceEntity {
    return DiscussionAttendanceEntity(
        discussionId = discussionId,
        status = name,
        lastFetchedAt = Clock.System.now().toEpochMilliseconds()
    )
}

/** Maps a cached roster row to an [AttendanceResponse]. */
fun DiscussionAttendanceResponseEntity.toDomain(): AttendanceResponse = AttendanceResponse(
    memberId = memberId,
    name = name,
    status = AttendanceStatus.valueOf(status)
)

/** Maps an [AttendanceResponse] to a roster row for local database storage. */
fun AttendanceResponse.toEntity(discussionId: String): DiscussionAttendanceResponseEntity =
    DiscussionAttendanceResponseEntity(
        discussionId = discussionId,
        memberId = memberId,
        name = name,
        status = status.name
    )
