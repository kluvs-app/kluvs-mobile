package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity

/**
 * UseCase that loads the signed-in member's sign-in methods, one per provider, in the order
 * Settings lists them: Email, Google, Discord, Apple.
 *
 * @param authRepository Repository for the auth user's identities
 */
class GetSignInMethodsUseCase(
    private val authRepository: AuthRepository
) {
    /** @param forceRefresh If true, reads them from the server instead of the local session */
    suspend operator fun invoke(forceRefresh: Boolean = false): Result<List<LinkedIdentity>> =
        authRepository.getLinkedIdentities(forceRefresh).map { identities ->
            identities
                .distinctBy { it.provider }
                .sortedBy { SIGN_IN_METHOD_ORDER.indexOf(it.provider) }
        }

    companion object {
        /** The fixed order of sign-in methods wherever Settings lists them. */
        val SIGN_IN_METHOD_ORDER = listOf(AuthProvider.EMAIL, AuthProvider.GOOGLE, AuthProvider.DISCORD, AuthProvider.APPLE)
    }
}
