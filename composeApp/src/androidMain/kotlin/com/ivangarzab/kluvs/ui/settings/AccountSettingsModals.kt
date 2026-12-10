package com.ivangarzab.kluvs.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.modals.ConfirmationDialog
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsDialog
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsModal
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsSheet
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsState
import com.ivangarzab.kluvs.settings.presentation.AccountSettingsViewModel

/** Draws the Account page's open modal. */
@Composable
internal fun AccountSettingsModalHost(
    modal: AccountSettingsModal?,
    state: AccountSettingsState,
    viewModel: AccountSettingsViewModel,
) {
    when (modal) {
        is AccountSettingsSheet -> AccountSettingsSheetHost(modal, state, viewModel)
        is AccountSettingsDialog -> AccountSettingsDialogHost(modal, viewModel)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun AccountSettingsSheetHost(
    sheet: AccountSettingsSheet,
    state: AccountSettingsState,
    viewModel: AccountSettingsViewModel,
) {
    when (sheet) {
        AccountSettingsSheet.Password -> PasswordSheet(
            form = state.password,
            onNewPasswordFieldChange = viewModel::onNewPasswordChanged,
            onConfirmPasswordFieldChange = viewModel::onConfirmPasswordChanged,
            onSubmit = viewModel::onSubmitPassword,
            onDismiss = viewModel::onDismissModal,
        )
    }
}

/** Confirming calls the action, which closes the dialog. */
@Composable
private fun AccountSettingsDialogHost(
    dialog: AccountSettingsDialog,
    viewModel: AccountSettingsViewModel,
) {
    when (dialog) {
        is AccountSettingsDialog.Unlink -> {
            val name = stringResource(dialog.provider.labelRes())
            ConfirmationDialog(
                title = stringResource(R.string.account_unlink_title, name),
                message = if (dialog.provider == AuthProvider.DISCORD) {
                    stringResource(R.string.account_unlink_message_discord)
                } else {
                    stringResource(R.string.account_unlink_message, name)
                },
                confirmLabel = stringResource(R.string.account_unlink),
                isDestructive = true,
                onConfirm = { viewModel.onUnlinkConfirmed(dialog.provider) },
                onDismiss = viewModel::onDismissModal,
            )
        }
        AccountSettingsDialog.DeleteAccount -> ConfirmationDialog(
            title = stringResource(R.string.delete_account),
            message = stringResource(R.string.delete_account_confirmation_message),
            confirmLabel = stringResource(R.string.delete_account),
            isDestructive = true,
            onConfirm = viewModel::onDeleteAccountConfirmed,
            onDismiss = viewModel::onDismissModal,
        )
    }
}
