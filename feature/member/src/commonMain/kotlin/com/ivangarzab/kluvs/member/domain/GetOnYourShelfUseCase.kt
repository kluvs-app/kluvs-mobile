package com.ivangarzab.kluvs.member.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.domain.GetSessionProgressUseCase
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.ClubReading
import com.ivangarzab.kluvs.model.CurrentReadings
import com.ivangarzab.kluvs.model.Member
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * UseCase for fetching what the member is currently reading, for the Me screen's "On Your Shelf"
 * rows and "Up Next" discussion. For each club the member belongs to, reads the active
 * session, the member's own reading progress on it (via [GetSessionProgressUseCase]) and its
 * next upcoming discussion; separately picks the reading whose next discussion is nearest
 * across all clubs. Mirrors web's ProfilePage `ShelfRow` and "Up Next" band data.
 *
 * @param memberRepository Repository for member data
 * @param clubRepository Repository for club data
 * @param getSessionProgress UseCase for the member's own progress on a session
 */
@OptIn(ExperimentalTime::class)
class GetOnYourShelfUseCase(
    private val memberRepository: MemberRepository,
    private val clubRepository: ClubRepository,
    private val getSessionProgress: GetSessionProgressUseCase
) {
    /**
     * Fetches the member's current readings across their clubs with active sessions.
     *
     * @param userId The auth user ID of the current user
     * @param forceRefresh If true, bypasses cache and fetches fresh data from remote
     * @return Result containing the [CurrentReadings] if successful, or error if failed
     */
    suspend operator fun invoke(userId: String, forceRefresh: Boolean = false): Result<CurrentReadings> {
        Bark.d("Fetching on-your-shelf items (User ID: $userId)")
        return memberRepository.getMemberByUserId(userId, forceRefresh).mapCatching { member: Member ->
            val clubs = member.clubs ?: emptyList()
            Bark.d("Found ${clubs.size} clubs for user (User ID: $userId)")
            val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

            // Each club's read (and its progress read) is independent, so they run concurrently
            // instead of one after another. Order is that of `member.clubs` as returned by the
            // backend (soonest upcoming discussion first, then alphabetically by club name) —
            // no client-side re-sorting.
            val readings = coroutineScope {
                clubs.map { club ->
                    async {
                        val fullClub = clubRepository.getClub(club.id, forceRefresh = forceRefresh).getOrNull()
                        fullClub?.activeSession?.let { session ->
                            Bark.d("Added shelf item (Title: ${session.book.title}, Club: ${club.name})")
                            ClubReading(
                                club = club,
                                session = session,
                                ownProgress = getSessionProgress(session.id).getOrNull(),
                                nextDiscussion = session.discussions
                                    .filter { it.date > now }
                                    .minByOrNull { it.date }
                            )
                        }
                    }
                }.awaitAll().filterNotNull()
            }

            // Nearest upcoming discussion across all clubs; on a tie the earlier club in
            // `member.clubs` order wins.
            val upNext = readings
                .mapNotNull { reading -> reading.nextDiscussion?.let { it.date to reading } }
                .minByOrNull { (date, _) -> date }
                ?.second

            Bark.i("Loaded on-your-shelf items (Count: ${readings.size}, Up next: ${upNext != null})")
            CurrentReadings(readings = readings, upNext = upNext)
        }.onFailure { error ->
            Bark.e("Failed to fetch on-your-shelf items (User ID: $userId). User will see empty shelf.", error)
        }
    }
}
