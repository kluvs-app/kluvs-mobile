package com.ivangarzab.kluvs.database.entities

import androidx.room.Entity

/**
 * Room entity for one member's RSVP in a discussion's attendance roster.
 * The caller's own status is mirrored separately in `discussion_attendance`.
 */
@Entity(
    tableName = "discussion_attendance_responses",
    primaryKeys = ["discussionId", "memberId"]
)
data class DiscussionAttendanceResponseEntity(
    val discussionId: String,
    val memberId: String,
    val name: String?,
    val status: String // AttendanceStatus enum name
)
