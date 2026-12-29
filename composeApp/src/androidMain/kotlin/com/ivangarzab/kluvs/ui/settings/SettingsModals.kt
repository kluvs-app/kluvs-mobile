package com.ivangarzab.kluvs.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.avatars.Avatar
import com.ivangarzab.kluvs.designsystem.components.buttons.TextButton
import com.ivangarzab.kluvs.designsystem.components.fields.InputField
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheetFooter
import com.ivangarzab.kluvs.designsystem.components.modals.ConfirmationDialog
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import com.ivangarzab.kluvs.settings.presentation.EditProfileForm
import com.ivangarzab.kluvs.settings.presentation.EditableProfile
import com.ivangarzab.kluvs.settings.presentation.SettingsDialog
import com.ivangarzab.kluvs.settings.presentation.SettingsModal
import com.ivangarzab.kluvs.settings.presentation.SettingsSheet
import com.ivangarzab.kluvs.settings.presentation.SettingsState
import com.ivangarzab.kluvs.settings.presentation.SettingsViewModel
import com.ivangarzab.kluvs.ui.components.resolve

/** Draws the Settings screen's open modal. */
@Composable
internal fun SettingsModalHost(
    modal: SettingsModal?,
    state: SettingsState,
    viewModel: SettingsViewModel,
    onChangePhoto: () -> Unit,
) {
    when (modal) {
        is SettingsSheet -> SettingsSheetHost(modal, state, viewModel, onChangePhoto)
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
    onChangePhoto: () -> Unit,
) {
    when (sheet) {
        SettingsSheet.Credits -> CreditsSheet(onDismiss = viewModel::onDismissModal)
        SettingsSheet.EditProfile -> state.profile?.let { profile ->
            EditProfileSheet(
                profile = profile,
                form = state.editProfile,
                isUploadingAvatar = state.isUploadingAvatar,
                onChangePhoto = onChangePhoto,
                onNameChanged = viewModel::onNameChanged,
                onHandleChanged = viewModel::onHandleChanged,
                onSave = viewModel::onSaveProfile,
                onDismiss = viewModel::onDismissModal,
            )
        }
    }
}

/** Confirming calls the action, which closes the dialog. */
@Composable
private fun SettingsDialogHost(
    dialog: SettingsDialog,
    viewModel: SettingsViewModel,
) {
    when (dialog) {
        SettingsDialog.SignOut -> ConfirmationDialog(
            title = stringResource(R.string.logout_confirmation_title),
            message = stringResource(R.string.logout_confirmation_message),
            confirmLabel = stringResource(R.string.sign_out),
            onConfirm = viewModel::onSignOutConfirmed,
            onDismiss = viewModel::onDismissModal,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProfileSheet(
    profile: EditableProfile,
    form: EditProfileForm,
    isUploadingAvatar: Boolean,
    onChangePhoto: () -> Unit,
    onNameChanged: (String) -> Unit,
    onHandleChanged: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    BottomSheet(
        header = stringResource(R.string.edit_profile),
        onDismiss = onDismiss,
        footer = {
            BottomSheetFooter(
                actionLabel = stringResource(R.string.button_save),
                onAction = onSave,
                onCancel = onDismiss,
                actionEnabled = form.hasChanges && !form.isSaving && form.handleError == null,
            )
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Avatar(
                name = form.name.ifBlank { profile.name },
                avatarUrl = profile.avatarUrl,
                size = 88.dp,
                memberId = profile.memberId,
                isOwn = true,
                contentDescription = stringResource(R.string.profile_picture),
                onClick = onChangePhoto,
                isLoading = isUploadingAvatar,
            )
            TextButton(text = stringResource(R.string.settings_change_photo), onClick = onChangePhoto)
        }
        Spacer(Modifier.height(12.dp))
        InputField(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.label_name),
            value = form.name,
            onValueChange = onNameChanged,
        )
        Spacer(Modifier.height(12.dp))
        InputField(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.label_handle),
            value = form.handle,
            onValueChange = onHandleChanged,
            prefix = "@",
            error = form.handleError?.resolve(),
            helperText = stringResource(R.string.settings_handle_helper).takeIf { form.handleError == null },
        )
        form.saveError?.let { error ->
            Spacer(Modifier.height(8.dp))
            Text(text = error.resolve(), color = KluvsTheme.colors.danger, style = KluvsTheme.typography.caption)
        }
    }
}
