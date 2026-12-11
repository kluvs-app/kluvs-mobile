package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubOverview
import com.ivangarzab.kluvs.model.Session
import com.ivangarzab.kluvs.model.SessionTimeline
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System.now
import kotlin.time.ExperimentalTime

/**
 * UseCase for fetching everything the club screen shows, in one club fetch: the [Club], its
 * members sorted by role, and its active session as a timeline.
 *
 * @param clubRepository Repository for club data
 */
@OptIn(ExperimentalTime::class)
class GetClubDetailsUseCase(
    private val clubRepository: ClubRepository
) {
    /**
     * Fetches the overview for the specified club.
     *
     * @param clubId The ID of the club to retrieve
     * @return Result containing the [ClubOverview] if successful, or error if failed
     */
    suspend operator fun invoke(clubId: String, forceRefresh: Boolean = false): Result<ClubOverview> {
        Bark.d("Fetching club details (Club ID: $clubId)")
        return clubRepository.getClub(clubId, forceRefresh = forceRefresh).map { club: Club ->
            val overview = ClubOverview(
                club = club,
                members = club.membersByRole(),
                activeSession = club.activeSession?.toTimeline()
            )
            Bark.i("Loaded club details (Name: ${club.name}, Members: ${overview.members.size}, Active: ${club.activeSession != null}, Discussions: ${club.activeSession?.discussions?.size ?: 0})")
            overview
        }.onFailure { error ->
            Bark.e("Failed to fetch club details (Club ID: $clubId). User will see error state.", error)
        }
    }

    /** Sorts the discussions by date; the next one is the first that hasn't started yet. */
    private fun Session.toTimeline(): SessionTimeline {
        val now = now().toLocalDateTime(TimeZone.currentSystemDefault())
        val sortedDiscussions = discussions.sortedBy { it.date }
        return SessionTimeline(
            session = copy(discussions = sortedDiscussions),
            nextDiscussionId = sortedDiscussions.firstOrNull { it.date > now }?.id
        )
    }
}
