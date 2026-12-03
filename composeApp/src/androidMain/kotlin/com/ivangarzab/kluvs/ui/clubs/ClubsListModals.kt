package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.runtime.Composable
import com.ivangarzab.kluvs.clubs.presentation.ClubsModal
import com.ivangarzab.kluvs.clubs.presentation.ClubsSheet
import com.ivangarzab.kluvs.clubs.presentation.ClubsViewModel

/**
 * Draws the Clubs list screen's open modal.
 *
 * @param onJoined called once a club is joined with a code, to open it.
 */
@Composable
internal fun ClubsListModalHost(
    modal: ClubsModal?,
    userId: String,
    viewModel: ClubsViewModel,
    onJoined: (clubId: String) -> Unit,
) {
    when (modal) {
        is ClubsSheet -> ClubsListSheetHost(modal, userId, viewModel, onJoined)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun ClubsListSheetHost(
    sheet: ClubsSheet,
    userId: String,
    viewModel: ClubsViewModel,
    onJoined: (clubId: String) -> Unit,
) {
    when (sheet) {
        ClubsSheet.CreateClub -> CreateClubBottomSheet(
            onCreate = { name -> viewModel.onCreateClub(userId, name) },
            onDismiss = viewModel::onDismissModal
        )

        // Joining runs in JoinViewModel, so this screen closes the sheet itself once it reports back
        ClubsSheet.JoinClub -> JoinBottomSheet(
            onDismiss = viewModel::onDismissModal,
            onJoined = { clubId ->
                viewModel.onDismissModal()
                onJoined(clubId)
            }
        )
    }
}
