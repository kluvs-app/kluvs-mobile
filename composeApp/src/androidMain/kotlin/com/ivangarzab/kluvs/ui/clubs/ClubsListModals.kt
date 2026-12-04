package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.runtime.Composable
import com.ivangarzab.kluvs.clubs.presentation.ClubsModal
import com.ivangarzab.kluvs.clubs.presentation.ClubsSheet
import com.ivangarzab.kluvs.clubs.presentation.ClubsViewModel

/** Draws the Clubs list screen's open modal. */
@Composable
internal fun ClubsListModalHost(
    modal: ClubsModal?,
    userId: String,
    viewModel: ClubsViewModel,
) {
    when (modal) {
        is ClubsSheet -> ClubsListSheetHost(modal, userId, viewModel)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun ClubsListSheetHost(
    sheet: ClubsSheet,
    userId: String,
    viewModel: ClubsViewModel,
) {
    when (sheet) {
        ClubsSheet.CreateClub -> CreateClubBottomSheet(
            onCreate = { name -> viewModel.onCreateClub(userId, name) },
            onDismiss = viewModel::onDismissModal
        )

        // Joining runs in JoinViewModel, which reports the club back to this screen's ViewModel:
        // opening it closes the sheet
        ClubsSheet.JoinClub -> JoinBottomSheet(
            onDismiss = viewModel::onDismissModal,
            onJoined = viewModel::onClubJoined
        )
    }
}
