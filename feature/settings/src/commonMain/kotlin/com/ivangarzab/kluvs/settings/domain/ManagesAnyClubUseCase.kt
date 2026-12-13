package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.Role

/**
 * UseCase for whether the member owns or runs (admin) at least one club. Only they get the
 * "New members" push, so only they see its setting.
 *
 * @param memberRepository Repository for the member and their clubs
 */
class ManagesAnyClubUseCase(
    private val memberRepository: MemberRepository
) {
    suspend operator fun invoke(userId: String): Result<Boolean> =
        memberRepository.getMemberByUserId(userId).map { member ->
            member.clubs.orEmpty().any { it.role == Role.OWNER || it.role == Role.ADMIN }
        }
}
