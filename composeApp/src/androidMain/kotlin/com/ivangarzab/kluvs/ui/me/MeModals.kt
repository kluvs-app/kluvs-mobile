package com.ivangarzab.kluvs.ui.me

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.ProgressTrackingMode
import com.ivangarzab.kluvs.designsystem.components.ReadingProgressBottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.ConfirmationDialog
import com.ivangarzab.kluvs.member.presentation.MeDialog
import com.ivangarzab.kluvs.member.presentation.MeModal
import com.ivangarzab.kluvs.member.presentation.MeSheet
import com.ivangarzab.kluvs.member.presentation.MeState
import com.ivangarzab.kluvs.member.presentation.MeViewModel
import com.ivangarzab.kluvs.model.ProgressType

/** Draws the Me screen's open modal. */
@Composable
internal fun MeModalHost(
    modal: MeModal?,
    state: MeState,
    viewModel: MeViewModel,
) {
    when (modal) {
        is MeSheet -> MeSheetHost(modal, state, viewModel)
        is MeDialog -> MeDialogHost(modal, viewModel)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun MeSheetHost(
    sheet: MeSheet,
    state: MeState,
    viewModel: MeViewModel,
) {
    when (sheet) {
        is MeSheet.UpdateProgress -> state.shelf.find { it.sessionId == sheet.sessionId }?.let { item ->
            // ReadingProgressBottomSheet is hollow (design-system primitives migration) — it
            // reports back in ProgressTrackingMode, translated to the domain ProgressType here.
            ReadingProgressBottomSheet(
                bookTitle = item.bookTitle,
                pageCount = item.bookPageCount,
                initialType = (item.ownProgress?.type ?: ProgressType.PAGE).toTrackingMode(),
                initialCurrentPage = item.ownProgress?.currentPage,
                initialPercentComplete = item.ownProgress?.percentComplete,
                initialMarkFinished = item.ownProgress?.isCompleted ?: false,
                onSave = { type, currentPage, percentComplete, markFinished ->
                    viewModel.onSaveProgress(item.sessionId, type.toDomain(), currentPage, percentComplete, markFinished)
                },
                onDismiss = viewModel::onDismissModal
            )
        }

        MeSheet.ReadingLog -> ReadingLogBottomSheet(
            log = state.readingLog,
            isLoading = state.isReadingLogLoading,
            onDismiss = viewModel::onDismissModal
        )
    }
}

/** Confirming calls the action, which closes the dialog. */
@Composable
private fun MeDialogHost(
    dialog: MeDialog,
    viewModel: MeViewModel,
) {
    when (dialog) {
        MeDialog.SignOut -> LogoutConfirmationDialog(
            onConfirm = viewModel::onSignOutDialogConfirmed,
            onDismiss = viewModel::onDismissModal
        )
    }
}

@Composable
fun LogoutConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfirmationDialog(
        title = stringResource(R.string.logout_confirmation_title),
        message = stringResource(R.string.logout_confirmation_message),
        confirmLabel = stringResource(R.string.sign_out),
        isDestructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

/** Translation at the boundary into the hollow [ReadingProgressBottomSheet]. */
private fun ProgressType.toTrackingMode(): ProgressTrackingMode = when (this) {
    ProgressType.PAGE -> ProgressTrackingMode.PAGE
    ProgressType.PERCENT -> ProgressTrackingMode.PERCENT
}

private fun ProgressTrackingMode.toDomain(): ProgressType = when (this) {
    ProgressTrackingMode.PAGE -> ProgressType.PAGE
    ProgressTrackingMode.PERCENT -> ProgressType.PERCENT
}
