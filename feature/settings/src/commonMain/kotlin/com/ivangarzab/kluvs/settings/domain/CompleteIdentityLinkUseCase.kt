package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.auth.domain.AuthRepository

/**
 * UseCase that finishes linking an OAuth provider: it takes the callback URL the browser came
 * back with, which carries the signed-in user's session, now with the new identity.
 *
 * @param authRepository Repository for the auth session
 */
class CompleteIdentityLinkUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(callbackUrl: String): Result<Unit> =
        authRepository.handleOAuthCallback(callbackUrl).map { }
}
