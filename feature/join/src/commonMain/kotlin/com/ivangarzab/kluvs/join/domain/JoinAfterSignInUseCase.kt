package com.ivangarzab.kluvs.join.domain

import com.ivangarzab.kluvs.data.repositories.JoinRepository

/**
 * Keeps an invite to join once the user signs in. The join itself happens after the switch to
 * the signed-in app (`PendingJoinCoordinator` in `:shared`), since the Join screen doesn't
 * survive it.
 *
 * @param joinRepository Repository for the invite-link join flow
 */
class JoinAfterSignInUseCase(
    private val joinRepository: JoinRepository
) {
    /** @param token The code as typed: surrounding spaces are ignored. */
    operator fun invoke(token: String) = joinRepository.setPendingInvite(token.trim())
}
