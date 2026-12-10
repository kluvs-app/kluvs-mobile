package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.auth.domain.AuthRepository

/**
 * UseCase that links Apple to the signed-in member with an ID token from native Apple Sign In,
 * on iOS. Android doesn't offer Apple.
 *
 * @param authRepository Repository for the auth user's identities
 */
class LinkAppleIdentityUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(idToken: String): Result<Unit> = authRepository.linkAppleIdentity(idToken)
}
