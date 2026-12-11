package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.SessionTimeline
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System.now
import kotlin.time.ExperimentalTime

/**
 * UseCase for fetching a club's active reading session as a timeline for ActiveSessionTab:
 * its discussions sorted by date, and which one is next.
 *
 * @param clubRepository Repository for club data
 */
@OptIn(ExperimentalTime::class)
class GetActiveSessionUseCase(
    private val clubRepository: ClubRepository
) {
    /**
     * Fetches the active session timeline for the specified club.
     *
     * @param clubId The ID of the club to retrieve the active session for
     * @return Result containing the [SessionTimeline] if successful, null if no active session, or error if failed
     */
    suspend operator fun invoke(clubId: String, forceRefresh: Boolean = false): Result<SessionTimeline?> {
        Bark.d("Fetching active session (Club ID: $clubId)")
        return clubRepository.getClub(clubId, forceRefresh = forceRefresh).map { club: Club ->
            club.activeSession?.let { session ->
                Bark.d("Found active session (Session ID: ${session.id})")
                val now = now().toLocalDateTime(TimeZone.currentSystemDefault())
                val sortedDiscussions = session.discussions.sortedBy { it.date }

                // Same rule as GetClubDetailsUseCase: next is the first discussion that hasn't started yet
                val nextDiscussion = sortedDiscussions.firstOrNull { it.date > now }

                Bark.i("Loaded active session details (Book: ${session.book.title}, Discussions: ${sortedDiscussions.size})")
                SessionTimeline(
                    session = session.copy(discussions = sortedDiscussions),
                    nextDiscussionId = nextDiscussion?.id
                )
            } ?: run {
                Bark.d("No active session found for club (Club ID: $clubId)")
                null
            }
        }.onFailure { error ->
            Bark.e("Failed to fetch active session (Club ID: $clubId). Returning null on error.", error)
        }
    }
}
