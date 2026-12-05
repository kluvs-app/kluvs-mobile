package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.JoinRepository

/**
 * UseCase for joining the club behind an invite token. Shared by the full Join screen and the
 * Join sheet on the Clubs list.
 *
 * @param joinRepository Repository for the invite-link join flow
 */
class JoinClubUseCase(
    private val joinRepository: JoinRepository
) {
    /** @param token The code as typed: surrounding spaces are ignored. */
    suspend operator fun invoke(token: String): Result<String> {
        Bark.d("Joining club via use case")
        return joinRepository.joinClub(token.trim())
            .onSuccess { clubId -> Bark.i("Joined club (ID: $clubId)") }
            .onFailure { error -> Bark.e("Failed to join club. Showing the error in the form.", error) }
    }
}
