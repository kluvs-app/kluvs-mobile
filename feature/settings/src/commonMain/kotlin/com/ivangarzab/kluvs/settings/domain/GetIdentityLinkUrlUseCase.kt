package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.model.AuthProvider

/**
 * UseCase that starts linking an OAuth [AuthProvider] to the signed-in member: it returns the URL
 * to open in the browser. The browser comes back to the app's OAuth callback, which
 * [CompleteIdentityLinkUseCase] finishes.
 *
 * @param authRepository Repository for the auth user's identities
 */
class GetIdentityLinkUrlUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(provider: AuthProvider): Result<String> {
        require(provider != AuthProvider.EMAIL) { "Email is added with a password, not linked" }
        return authRepository.getIdentityLinkUrl(provider)
    }
}
