package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.kluvs.auth.domain.AuthRepository

/**
 * UseCase for reading the signed-in user's auth ID, or null when nobody is signed in.
 *
 * Lets a screen opened with only a discussion ID tell which club member is the caller.
 *
 * @param authRepository Repository for auth state
 */
class GetSignedInUserIdUseCase(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): String? = authRepository.currentUser.value?.id
}
