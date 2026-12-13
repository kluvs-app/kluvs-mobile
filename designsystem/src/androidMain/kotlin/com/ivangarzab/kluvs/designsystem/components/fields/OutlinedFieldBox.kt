package com.ivangarzab.kluvs.designsystem.components.fields

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/** `component.input-field.height` */
private val FIELD_HEIGHT = 48.dp

/** Material makes the text slot at least 24 high, so this makes the field [FIELD_HEIGHT] high. */
private val FIELD_PADDING_V = 12.dp

/**
 * The outlined box [InputField], [PasswordField] and [PickerField] share: 48 high, 8 radius, 14px
 * text (design-system/docs/inputs.md § Anatomy). Material's `OutlinedTextField` with a smaller
 * vertical padding, which that composable doesn't expose: its fixed 16 makes the field 56.
 *
 * @param supportingText shown under the box; also read out as the error when [isError].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OutlinedFieldBox(
    value: String,
    onValueChange: (String) -> Unit,
    colors: TextFieldColors,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    prefix: String? = null,
    suffix: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = 1,
    textStyle: TextStyle = KluvsTheme.typography.body.medium,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val textColor = when {
        !enabled -> colors.disabledTextColor
        isError -> colors.errorTextColor
        isFocused -> colors.focusedTextColor
        else -> colors.unfocusedTextColor
    }
    // The floating label sits on the border, so half of it needs room above the box
    val labelOverhang = with(LocalDensity.current) { 8.sp.toDp() }

    // Material draws the resting label and the placeholder in bodyLarge; match the field's text
    MaterialTheme(typography = MaterialTheme.typography.copy(bodyLarge = textStyle)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .then(
                    if (label != null) {
                        Modifier.semantics(mergeDescendants = true) {}.padding(top = labelOverhang)
                    } else Modifier
                )
                .semantics { if (isError && supportingText != null) error(supportingText) }
                .fillMaxWidth()
                .defaultMinSize(minHeight = FIELD_HEIGHT),
            enabled = enabled,
            readOnly = readOnly,
            textStyle = textStyle.copy(color = textColor),
            cursorBrush = SolidColor(if (isError) colors.errorCursorColor else colors.cursorColor),
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interactionSource,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
        ) { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = innerTextField,
                enabled = enabled,
                singleLine = singleLine,
                visualTransformation = visualTransformation,
                interactionSource = interactionSource,
                isError = isError,
                label = label?.let { { Text(it, fontWeight = FontWeight.Medium) } },
                placeholder = placeholder?.let { { Text(it) } },
                trailingIcon = trailingIcon,
                prefix = prefix?.let { { Text(it) } },
                suffix = suffix?.let { { Text(it) } },
                supportingText = supportingText?.let { { Text(it) } },
                colors = colors,
                contentPadding = OutlinedTextFieldDefaults.contentPadding(
                    top = FIELD_PADDING_V,
                    bottom = FIELD_PADDING_V,
                ),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = enabled,
                        isError = isError,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = RoundedCornerShape(8.dp),
                    )
                },
            )
        }
    }
}
