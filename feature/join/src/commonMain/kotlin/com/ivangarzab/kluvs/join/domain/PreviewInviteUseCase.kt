package com.ivangarzab.kluvs.join.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.model.InvitePreview

/**
 * UseCase for previewing the club behind an invite token, without joining it.
 *
 * @param joinRepository Repository for the invite-link join flow
 */
class PreviewInviteUseCase(
    private val joinRepository: JoinRepository
) {
    /**
     * @param token The code as typed: surrounding spaces are ignored.
     * @return The preview, or a failure: [com.ivangarzab.kluvs.model.AppError.NotFound] when the
     *         invite doesn't work, any other `AppError` when it couldn't be loaded.
     */
    suspend operator fun invoke(token: String): Result<InvitePreview> {
        Bark.d("Previewing invite via use case")
        return joinRepository.previewInvite(token.trim())
    }
}
