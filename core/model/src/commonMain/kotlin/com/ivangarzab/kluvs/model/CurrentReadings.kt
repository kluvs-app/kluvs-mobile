package com.ivangarzab.kluvs.model

/**
 * What the signed-in member is reading right now: one [ClubReading] per club of theirs with an
 * active session, in the order of their clubs, plus the one whose next discussion comes first.
 */
data class CurrentReadings(
    val readings: List<ClubReading>,
    /** The reading with the nearest upcoming discussion across all clubs; null when none has one. */
    val upNext: ClubReading?
)

/**
 * A club's active session as one of the member's current reads.
 */
data class ClubReading(
    /** The club, as listed in the member's clubs. */
    val club: Club,
    val session: Session,
    /** The member's own progress on [session]; null when they have none or it failed to load. */
    val ownProgress: ReadingProgress?,
    /** The session's next discussion that hasn't started yet; null when none is ahead. */
    val nextDiscussion: Discussion?
)
