package com.ivangarzab.kluvs.model

/**
 * An active [Session] laid out as a timeline: its discussions sorted by date, and the one
 * that's next.
 *
 * [nextDiscussionId] is the first discussion that hasn't started yet; every discussion before it
 * is past. Null when every discussion is past.
 */
data class SessionTimeline(
    /** The session, with [Session.discussions] sorted by date. */
    val session: Session,
    val nextDiscussionId: String?
) {
    /** The discussion [nextDiscussionId] points to. */
    val nextDiscussion: Discussion?
        get() = session.discussions.find { it.id == nextDiscussionId }
}
