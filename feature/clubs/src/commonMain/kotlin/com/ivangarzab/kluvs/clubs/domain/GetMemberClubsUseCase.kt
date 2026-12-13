package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.Club
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlin.time.ExperimentalTime

/** The clubs of the member [memberId]. */
data class MemberClubs(
    val memberId: String,
    val clubs: List<Club>
)

/**
 * UseCase for fetching the current user's [Club] list for the clubs list screen.
 *
 * Extracts the lightweight club list from the Member model, then replaces each
 * club in parallel with its full fetch (active session and members), keeping the
 * member's [Club.role] (mirrors web's `ClubsPage` per-club detail fetch). A club's
 * fetch failing is non-fatal — it just stays the lightweight club (name + role).
 *
 * The resulting list keeps the order of `member.clubs` as returned by the backend
 * (soonest upcoming discussion first, then alphabetically by club name) — no
 * client-side re-sorting.
 *
 * @param memberRepository Repository for member data
 * @param clubRepository Repository for per-club detail data
 */
@OptIn(ExperimentalTime::class)
class GetMemberClubsUseCase(
    private val memberRepository: MemberRepository,
    private val clubRepository: ClubRepository
) {
    /**
     * Fetches all clubs for a member by their user ID.
     *
     * @param userId The auth user ID to look up
     * @param forceRefresh If true, bypasses cache for each club's full fetch
     *        (e.g. pull-to-refresh) — the member fetch itself is always force-refreshed
     *        regardless (see below)
     * @return Result containing the member's ID and [Club]s, or error if failed
     */
    suspend operator fun invoke(userId: String, forceRefresh: Boolean = false): Result<MemberClubs> {
        Bark.d("Fetching member clubs (User ID: $userId)")
        // Force-refresh: a cached Member's embedded clubs[].role can go stale after a role
        // change, silently hiding admin/owner actions (e.g. kebab menus) until the cache
        // TTL expires. Role correctness matters more than a cache hit here.
        return memberRepository.getMemberByUserId(userId, forceRefresh = true).map { member ->
            val clubs = member.clubs ?: emptyList()
            val fullClubs = coroutineScope {
                clubs.map { club -> async { fetchFullClub(club, forceRefresh) } }.map { it.await() }
            }
            Bark.i("Loaded member clubs (Count: ${fullClubs.size})")
            MemberClubs(memberId = member.id, clubs = fullClubs)
        }.onFailure { error ->
            Bark.e("Failed to fetch member clubs (User ID: $userId) and nothing was cached to fall back on.", error)
        }
    }

    private suspend fun fetchFullClub(club: Club, forceRefresh: Boolean): Club {
        val fullClub = clubRepository.getClub(club.id, forceRefresh = forceRefresh).getOrElse {
            Bark.d("Failed to fetch full club (Club ID: ${club.id}); falling back to name + role only")
            return club
        }
        // A standalone club fetch has no role: it's the member's, from their club list
        return fullClub.copy(role = club.role)
    }
}
