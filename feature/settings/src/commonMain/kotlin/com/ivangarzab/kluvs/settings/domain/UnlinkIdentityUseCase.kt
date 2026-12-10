package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity
import com.ivangarzab.kluvs.model.UserFacingException

/**
 * UseCase that unlinks a sign-in method from the signed-in member.
 *
 * The last linked method can't be unlinked, so nobody locks themselves out, and Email isn't
 * unlinked at all: it's the account's own address.
 *
 * @param authRepository Repository for the auth user's identities
 */
class UnlinkIdentityUseCase(
    private val authRepository: AuthRepository
) {
    /**
     * @param identity The method to unlink
     * @param linked Every method the member has linked, [identity] included
     */
    suspend operator fun invoke(identity: LinkedIdentity, linked: List<LinkedIdentity>): Result<Unit> {
        if (!canUnlink(identity, linked)) {
            return Result.failure(UserFacingException("You need at least one way to sign in."))
        }
        return authRepository.unlinkIdentity(identity)
    }

    companion object {
        /** Whether [identity] can be unlinked, given every method in [linked]. */
        fun canUnlink(identity: LinkedIdentity, linked: List<LinkedIdentity>): Boolean =
            identity.provider != AuthProvider.EMAIL && linked.size > 1
    }
}
