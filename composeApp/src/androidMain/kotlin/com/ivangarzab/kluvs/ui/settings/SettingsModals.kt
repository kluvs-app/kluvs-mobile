package com.ivangarzab.kluvs.ui.settings

import androidx.compose.runtime.Composable
import com.ivangarzab.kluvs.settings.presentation.SettingsDialog
import com.ivangarzab.kluvs.settings.presentation.SettingsModal
import com.ivangarzab.kluvs.settings.presentation.SettingsSheet
import com.ivangarzab.kluvs.settings.presentation.SettingsState
import com.ivangarzab.kluvs.settings.presentation.SettingsViewModel

/** Draws the Settings screen's open modal. */
@Composable
internal fun SettingsModalHost(
    modal: SettingsModal?,
    state: SettingsState,
    viewModel: SettingsViewModel,
) {
    when (modal) {
        is SettingsSheet -> SettingsSheetHost(modal, state, viewModel)
        is SettingsDialog -> SettingsDialogHost(modal, viewModel)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun SettingsSheetHost(
    sheet: SettingsSheet,
    state: SettingsState,
    viewModel: SettingsViewModel,
) {
    when (sheet) {
        SettingsSheet.Credits -> CreditsSheet(onDismiss = viewModel::onDismissModal)
        SettingsSheet.ChangePassword -> ChangePasswordSheet(
            state = state,
            onNewPasswordFieldChange = viewModel::onNewPasswordFieldChanged,
            onConfirmPasswordFieldChange = viewModel::onConfirmPasswordFieldChanged,
            onSubmit = viewModel::onSubmitChangePassword,
            onDismiss = viewModel::onDismissModal,
        )
    }
}

/** Confirming calls the action, which closes the dialog. */
@Composable
private fun SettingsDialogHost(
    dialog: SettingsDialog,
    viewModel: SettingsViewModel,
) {
    when (dialog) {
        SettingsDialog.DeleteAccount -> DeleteAccountConfirmationDialog(
            onConfirm = viewModel::onDeleteAccountConfirmed,
            onDismiss = viewModel::onDismissModal,
        )
    }
}
