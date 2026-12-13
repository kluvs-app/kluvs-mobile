package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.auth.domain.AuthRepository

/**
 * UseCase for the signed-in account's email address, or null when the account has none.
 *
 * @param authRepository Repository for the signed-in user
 */
class GetAccountEmailUseCase(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): String? = authRepository.currentUser.value?.email
}
