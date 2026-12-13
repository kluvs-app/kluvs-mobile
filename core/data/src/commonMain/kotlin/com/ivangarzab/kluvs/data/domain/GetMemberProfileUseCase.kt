package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.Member

/**
 * UseCase for fetching the signed-in member's profile, as shown on the Me screen and edited in
 * Settings.
 *
 * The returned [Member.handle] is never null and always bare (no "@"): a stored handle has its
 * "@" stripped, and a member with none gets one derived from their name ("John Doe" → "johndoe").
 * Screens add their own "@" when displaying it.
 *
 * @param memberRepository Repository for member data
 */
class GetMemberProfileUseCase(
    private val memberRepository: MemberRepository
) {
    /**
     * @param userId The auth user ID of the signed-in member
     * @param forceRefresh If true, bypasses cache and fetches fresh data from remote
     * @return Result containing the [Member] with its handle resolved, or an error
     */
    suspend operator fun invoke(userId: String, forceRefresh: Boolean = false): Result<Member> {
        Bark.d("Fetching member profile (User ID: $userId)")
        return memberRepository.getMemberByUserId(userId, forceRefresh).map { member ->
            val handle = (member.handle ?: member.name.lowercase().replace(" ", "")).removePrefix("@")
            member.copy(handle = handle).also {
                Bark.i("Loaded member profile (Name: ${member.name}, Handle: $handle)")
            }
        }.onFailure { error ->
            Bark.e("Failed to fetch member profile (User ID: $userId).", error)
        }
    }
}
