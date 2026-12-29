package com.ivangarzab.kluvs.ui.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.fields.PasswordField
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheetFooter
import com.ivangarzab.kluvs.settings.presentation.PasswordForm
import com.ivangarzab.kluvs.ui.auth.ErrorBanner
import com.ivangarzab.kluvs.ui.components.resolve
import com.ivangarzab.kluvs.ui.extensions.toLocalizedMessage

/**
 * "Change Password" as a bottom sheet extending [com.ivangarzab.kluvs.settings.presentation.SettingsViewModel]
 * rather than a dedicated sheet view model, per the shared-VM pattern for sheets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordSheet(
    form: PasswordForm,
    onNewPasswordFieldChange: (String) -> Unit,
    onConfirmPasswordFieldChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val errorMessage = form.generalError?.toLocalizedMessage()

    BottomSheet(
        header = stringResource(R.string.change_password),
        onDismiss = onDismiss,
        footer = {
            BottomSheetFooter(
                actionLabel = stringResource(R.string.update_password),
                onAction = onSubmit,
                onCancel = onDismiss,
                actionEnabled = !form.isSaving,
            )
        },
    ) {
        PasswordField(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.new_password),
            value = form.newPassword,
            onValueChange = onNewPasswordFieldChange,
            error = form.newPasswordError?.resolve(),
            helperText = if (form.newPasswordError == null) {
                stringResource(R.string.min_eight_characters)
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
        )

        Spacer(modifier = Modifier.height(12.dp))

        PasswordField(
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.confirm_new_password),
            value = form.confirmPassword,
            onValueChange = onConfirmPasswordFieldChange,
            error = form.confirmPasswordError?.resolve(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Go
            ),
            keyboardActions = KeyboardActions(
                onGo = { onSubmit() },
            ),
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            ErrorBanner(message = errorMessage)
        }
    }
}
