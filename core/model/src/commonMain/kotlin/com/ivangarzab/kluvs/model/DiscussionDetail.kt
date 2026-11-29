package com.ivangarzab.kluvs.model

/**
 * Domain model for everything the Discussion screen shows about one discussion, returned by a
 * single `GET /discussion` call.
 */
data class DiscussionDetail(
    val discussion: Discussion,
    /** The club the discussion's session belongs to. **/
    val clubId: String,
    /** The book the discussion's session is reading. **/
    val book: BookSummary,
    /** The caller's role in the discussion's club. **/
    val myRole: Role,
    val attendance: AttendanceRoster,
    /** The caller's own private note, or null if they haven't written one. **/
    val myNote: DiscussionNote?
)
