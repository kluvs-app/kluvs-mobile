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
    /**
     * The club just joined, until the UI reports it: the full Join screen to [JoinViewModel.onJoined],
     * the Join sheet to the Clubs list's ViewModel, which owns the sheet.
     */
    val joinedClubId: String? = null,
    val joinError: String? = null
)
