package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubMember

/**
 * UseCase for fetching a club's [ClubMember]s sorted by role (owners first, then admins,
 * then members), for MembersTab and the discussion screen.
 *
 * @param clubRepository Repository for club data
 */
class GetClubMembersUseCase(
    private val clubRepository: ClubRepository
) {
    /**
     * Fetches club members sorted by role.
     *
     * Members are returned sorted by role: owners first, then admins, then members.
     * Returns empty list if club has no members.
     *
     * @param clubId The ID of the club to retrieve members for
     * @return Result containing the sorted [ClubMember]s if successful, or error if failed
     */
    suspend operator fun invoke(clubId: String, forceRefresh: Boolean = false): Result<List<ClubMember>> {
        Bark.d("Fetching club members (Club ID: $clubId)")
        return clubRepository.getClub(clubId, forceRefresh = forceRefresh).map { club: Club ->
            val members = club.membersByRole()
            Bark.i("Loaded club members (Count: ${members.size})")
            members
        }.onFailure { error ->
            Bark.e("Failed to fetch club members (Club ID: $clubId). User will see empty members list.", error)
        }
    }

    /**
     * Reads the members from the cache only, whatever its age, so a screen opening from its own
     * cache doesn't wait on a club refetch. Null when the club isn't cached.
     */
    suspend fun cached(clubId: String): List<ClubMember>? =
        clubRepository.getCachedClub(clubId)?.membersByRole()
}

/** The club's members sorted by role: OWNER (0), ADMIN (1), MEMBER (2). Also used by [GetClubDetailsUseCase]. */
internal fun Club.membersByRole(): List<ClubMember> = members?.sortedBy { it.role.ordinal }.orEmpty()
