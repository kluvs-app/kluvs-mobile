package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.model.ClubPreview

/**
 * UI state for the join-by-invite-token screen.
 */
data class JoinState(
    val tokenInput: String = "",
    val isAuthenticated: Boolean = false,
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
}
