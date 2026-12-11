package com.ivangarzab.kluvs.model

/**
 * A [Club] together with its next upcoming discussion: the first one in its active session
 * that hasn't started yet. Null when the club has no active session or no discussion ahead.
 */
data class ClubOverview(
    val club: Club,
    val nextDiscussion: Discussion?
)
