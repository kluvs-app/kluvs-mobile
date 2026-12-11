package com.ivangarzab.kluvs.model

/**
 * Everything the club screen shows about a club, from one fetch: the [Club], its members and
 * its active session laid out as a timeline.
 */
data class ClubOverview(
    val club: Club,
    /** Sorted by role: owners first, then admins, then members. */
    val members: List<ClubMember>,
    /** Null when the club has no active session. */
    val activeSession: SessionTimeline?
)
