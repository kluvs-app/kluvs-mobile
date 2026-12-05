package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.runtime.Composable
import com.ivangarzab.kluvs.clubs.presentation.ClubsModal
import com.ivangarzab.kluvs.clubs.presentation.ClubsSheet
import com.ivangarzab.kluvs.clubs.presentation.ClubsState
import com.ivangarzab.kluvs.clubs.presentation.ClubsViewModel

/** Draws the Clubs list screen's open modal. */
@Composable
internal fun ClubsListModalHost(
    modal: ClubsModal?,
    state: ClubsState,
    userId: String,
    viewModel: ClubsViewModel,
) {
    when (modal) {
        is ClubsSheet -> ClubsListSheetHost(modal, state, userId, viewModel)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun ClubsListSheetHost(
    sheet: ClubsSheet,
    state: ClubsState,
    userId: String,
    viewModel: ClubsViewModel,
) {
    when (sheet) {
        ClubsSheet.CreateClub -> CreateClubBottomSheet(
            onCreate = { name -> viewModel.onCreateClub(userId, name) },
            onDismiss = viewModel::onDismissModal
        )

        // Joining opens the club, which closes the sheet
        ClubsSheet.JoinClub -> JoinBottomSheet(
            form = state.joinForm,
            onTokenChanged = viewModel::onJoinTokenChanged,
            onPreviewInvite = viewModel::onPreviewInvite,
            onJoinClicked = viewModel::onJoinClicked,
            onDismiss = viewModel::onDismissModal
        )
    }
}
