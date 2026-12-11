package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubOverview
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System.now
import kotlin.time.ExperimentalTime

/**
 * UseCase for fetching a club's overview for the GeneralTab: the [Club] and its next upcoming
 * discussion (the earliest one in the active session that hasn't started yet).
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
            val now = now().toLocalDateTime(TimeZone.currentSystemDefault())
            val upcoming = club.activeSession?.discussions?.filter { it.date > now }.orEmpty()
            Bark.i("Loaded club details (Name: ${club.name}, Members: ${club.members?.size ?: 0}, Active: ${club.activeSession != null}, Next Discussions: ${upcoming.size})")
            ClubOverview(club = club, nextDiscussion = upcoming.minByOrNull { it.date })
        }.onFailure { error ->
            Bark.e("Failed to fetch club details (Club ID: $clubId). User will see error state.", error)
        }
    }
}
