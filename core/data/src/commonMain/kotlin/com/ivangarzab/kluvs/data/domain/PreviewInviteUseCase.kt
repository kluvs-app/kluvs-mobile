package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.model.ClubPreview

/**
 * UseCase for previewing the club behind an invite token, without joining it. Shared by the full
 * Join screen and the Join sheet on the Clubs list.
 *
 * @param joinRepository Repository for the invite-link join flow
 */
class PreviewInviteUseCase(
    private val joinRepository: JoinRepository
) {
    /** @param token The code as typed: surrounding spaces are ignored. */
    suspend operator fun invoke(token: String): Result<ClubPreview> {
        Bark.d("Previewing invite via use case")
        return joinRepository.previewInvite(token.trim())
            .onSuccess { preview -> Bark.i("Loaded invite preview (club ID: ${preview.id})") }
            .onFailure { error -> Bark.e("Failed to load invite preview. Showing the invalid-invite message.", error) }
    }
}
