package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.AvatarRepository

/**
 * UseCase for turning a member's stored avatar path into a URL the screen can load.
 *
 * @param avatarRepository Repository for avatar storage
 */
class GetAvatarUrlUseCase(
    private val avatarRepository: AvatarRepository
) {
    operator fun invoke(avatarPath: String?): String? = avatarRepository.getAvatarUrl(avatarPath)
}
