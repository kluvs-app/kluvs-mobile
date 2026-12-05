package com.ivangarzab.kluvs.presentation.join

import com.ivangarzab.kluvs.model.ClubPreview
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage

/**
 * The invite-code form: type a code, preview the club behind it, then join. Shared by the full
 * Join screen and the Join sheet on the Clubs list. Each screen's ViewModel keeps one in its own
 * state, calls `PreviewInviteUseCase` and `JoinClubUseCase` with [tokenInput], and moves the form
 * along with the transitions below. What happens after a join differs per screen, so it stays in
 * the ViewModel.
 */
data class JoinFormState(
    val tokenInput: String = "",
    val isLoadingPreview: Boolean = false,
    val preview: ClubPreview? = null,
    val previewError: String? = null,
    val isJoining: Boolean = false,
    val joinError: String? = null
) {
    /** Whether Preview can be tapped: there's a code and no preview loading. */
    val canPreview: Boolean get() = tokenInput.isNotBlank() && !isLoadingPreview

    /** Whether Join can be tapped: the club is previewed and no join is running. */
    val canJoin: Boolean get() = preview != null && !isJoining

    /** A new code clears the preview of the old one. */
    fun withTokenInput(input: String) = copy(tokenInput = input, preview = null, previewError = null)

    fun previewStarted() = copy(isLoadingPreview = true, previewError = null)

    fun previewFinished(result: Result<ClubPreview>) = result.fold(
        onSuccess = { preview -> copy(isLoadingPreview = false, preview = preview) },
        onFailure = { copy(isLoadingPreview = false, preview = null, previewError = INVALID_INVITE_MESSAGE) }
    )

    fun joinStarted() = copy(isJoining = true, joinError = null)

    fun joinFinished() = copy(isJoining = false)

    fun joinFailed(error: Throwable) = copy(isJoining = false, joinError = error.toDisplayMessage())

    private companion object {
        const val INVALID_INVITE_MESSAGE = "This invite link is invalid or has expired."
    }
}
