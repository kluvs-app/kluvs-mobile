package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.presentation.error.DisplayError

data class ClubsState(
    val isLoading: Boolean = true,
    val error: DisplayError? = null,
    val clubs: List<ClubListItem> = emptyList(),
    val isOperationInProgress: Boolean = false
)

/** The Clubs list screen's modals. It has bottom sheets only. */
sealed class ClubsModal

/** Bottom sheets on the Clubs list screen. */
sealed class ClubsSheet : ClubsModal() {
    data object CreateClub : ClubsSheet()
    data object JoinClub : ClubsSheet()
}
