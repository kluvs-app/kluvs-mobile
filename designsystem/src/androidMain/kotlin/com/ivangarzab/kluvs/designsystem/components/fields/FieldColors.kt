package com.ivangarzab.kluvs.designsystem.components.fields

import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * The colors [InputField], [PasswordField] and [PickerField] share (docs/inputs.md § States). Only
 * the background differs between them, so each passes its own.
 */
@Composable
internal fun fieldColors(container: Color, disabledContainer: Color): TextFieldColors {
    val colors = KluvsTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        errorContainerColor = container,
        disabledContainerColor = disabledContainer,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.divider,
        errorBorderColor = colors.danger,
        disabledBorderColor = colors.divider,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.contentMuted,
        disabledLabelColor = colors.disabled,
        cursorColor = colors.accent,
        focusedPlaceholderColor = colors.placeholder,
        unfocusedPlaceholderColor = colors.placeholder,
        disabledPlaceholderColor = colors.disabled,
        disabledTextColor = colors.disabled,
        disabledPrefixColor = colors.disabled,
        disabledSuffixColor = colors.disabled,
        disabledSupportingTextColor = colors.disabled,
    )
}
