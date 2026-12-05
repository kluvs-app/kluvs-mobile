package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.presentation.error.DisplayError
import com.ivangarzab.kluvs.presentation.join.JoinFormState

data class ClubsState(
    val isLoading: Boolean = true,
    val error: DisplayError? = null,
    val clubs: List<ClubListItem> = emptyList(),
    val isOperationInProgress: Boolean = false,
    /** The Join sheet's form; reset whenever the sheet closes. */
    val joinForm: JoinFormState = JoinFormState()
)

/** The Clubs list screen's modals. It has bottom sheets only. */
sealed class ClubsModal

/** Bottom sheets on the Clubs list screen. */
sealed class ClubsSheet : ClubsModal() {
    data object CreateClub : ClubsSheet()
    data object JoinClub : ClubsSheet()
}
