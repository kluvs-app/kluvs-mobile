package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.Member

/**
 * UseCase for resolving the signed-in user's own [Member]: their member ID, and through
 * [Member.clubs] their role in each of their clubs.
 *
 * Deliberately independent of any specific club's member roster (see
 * [GetClubMembersUseCase]) — "who am I" is a question about the signed-in user, not about a
 * club's roster, and member IDs are global (`memberclubs.member_id` references `members.id`
 * directly — there's no separate per-club membership row). Resolving it this way means a stale
 * or failed roster fetch for one club can no longer silently disable membership-gated actions
 * (the reading opt-in/out toggle, changing a member's role, removing a member) that don't
 * actually depend on that roster at all.
 *
 * @param memberRepository Repository for member data
 */
class GetCurrentMemberUseCase(
    private val memberRepository: MemberRepository
) {
    /**
     * Fetches the signed-in user's own member.
     *
     * @param userId The auth user ID of the signed-in user
     * @param forceRefresh If true, bypasses cache and fetches fresh data from remote
     * @return Result containing the member if successful, or error if failed
     */
    suspend operator fun invoke(userId: String, forceRefresh: Boolean = false): Result<Member> {
        Bark.d("Resolving current member (User ID: $userId)")
        return memberRepository.getMemberByUserId(userId, forceRefresh)
            .onFailure { error ->
                Bark.e("Failed to resolve current member (User ID: $userId).", error)
            }
    }
}
