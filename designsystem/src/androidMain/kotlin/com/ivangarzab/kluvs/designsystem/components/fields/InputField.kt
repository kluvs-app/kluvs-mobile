package com.ivangarzab.kluvs.designsystem.components.fields

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme
import java.text.NumberFormat

/**
 * Editable form-field primitive covering every real editable shape found across the app
 * (design-system "Inputs", see design-system/docs/inputs.md) — plain text, prefix/suffix-
 * decorated (e.g. "#" page number, "%" percentage), and multiline — as parameter combinations
 * on one component, not separate variant types. For a read-only field that opens a picker or
 * dialog instead of accepting keyboard input, see [PickerField].
 *
 * @param error non-null shows a red border/label and this text below the field (no "Error:"
 * prefix added here — callers supply the full message, matching real usage).
 * @param label null for a field whose screen already names it (e.g. under a "My Notes" eyebrow).
 * @param helperText muted hint text below the field, distinct from [error] — ignored if
 * [error] is also set.
 * @param placeholder hint shown inside the empty field, in the `placeholder` color.
 * @param autosaveStatus for a field with no Save button that saves itself: shows the
 * [AutosaveStatusLine] under the field.
 * @param maxLength a hard character limit: shows the [CharacterCounter] under the field within
 * the last [COUNTER_THRESHOLD] characters, and the danger border once the text is over it. The
 * text past the limit is kept; the form disables its own submit action.
 */
@Composable
fun InputField(
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    suffix: String? = null,
    error: String? = null,
    helperText: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = LocalTextStyle.current,
    autosaveStatus: AutosaveStatus? = null,
    maxLength: Int? = null,
) {
    val isOverLimit = maxLength != null && value.length > maxLength
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        InputFieldBox(
            label = label,
            value = value,
            onValueChange = onValueChange,
            prefix = prefix,
            suffix = suffix,
            error = error,
            isOverLimit = isOverLimit,
            helperText = helperText,
            placeholder = placeholder,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            textStyle = textStyle,
        )
        autosaveStatus?.let { AutosaveStatusLine(it) }
        if (maxLength != null && maxLength - value.length <= COUNTER_THRESHOLD) {
            CharacterCounter(count = value.length, maxLength = maxLength)
        }
    }
}

/** `component.input-field.counter-threshold`: the counter shows once this many characters or fewer remain. */
private const val COUNTER_THRESHOLD = 200

/** "1,962 / 2,000" in Fine print, right-aligned under the field; `danger` once over the limit. */
@Composable
private fun CharacterCounter(count: Int, maxLength: Int) {
    val format = remember { NumberFormat.getIntegerInstance() }
    Text(
        text = "${format.format(count)} / ${format.format(maxLength)}",
        style = KluvsTheme.typography.finePrint,
        color = if (count > maxLength) KluvsTheme.colors.danger else KluvsTheme.colors.contentMuted,
        textAlign = TextAlign.End,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun InputFieldBox(
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    prefix: String?,
    suffix: String?,
    error: String?,
    isOverLimit: Boolean,
    helperText: String?,
    placeholder: String?,
    singleLine: Boolean,
    minLines: Int,
    maxLines: Int,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    textStyle: TextStyle,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        textStyle = textStyle,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        prefix = prefix?.let { { Text(it) } },
        suffix = suffix?.let { { Text(it) } },
        isError = error != null || isOverLimit,
        supportingText = (error ?: helperText)?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = KluvsTheme.colors.card,
            unfocusedContainerColor = KluvsTheme.colors.card,
            disabledContainerColor = KluvsTheme.colors.background,
            errorContainerColor = KluvsTheme.colors.card,
            focusedBorderColor = KluvsTheme.colors.accent,
            unfocusedBorderColor = KluvsTheme.colors.divider,
            errorBorderColor = KluvsTheme.colors.danger,
            focusedLabelColor = KluvsTheme.colors.accent,
            unfocusedLabelColor = KluvsTheme.colors.contentMuted,
            cursorColor = KluvsTheme.colors.accent,
            focusedPlaceholderColor = KluvsTheme.colors.placeholder,
            unfocusedPlaceholderColor = KluvsTheme.colors.placeholder,
        ),
    )
}

@PreviewLightDark
@Composable
private fun Preview_InputField() = KluvsTheme {
    var text by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InputField(
            label = "Email",
            value = text,
            onValueChange = { text = it },
            helperText = "We'll never share this.",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        InputField(label = "Page", value = "42", onValueChange = {}, prefix = "#", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        InputField(label = "Progress", value = "70", onValueChange = {}, suffix = "%", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        InputField(label = "Note", value = "", onValueChange = {}, singleLine = false, minLines = 3)
        var notes by remember { mutableStateOf("Paul's dreams") }
        InputField(
            label = null,
            value = notes,
            onValueChange = { notes = it },
            singleLine = false,
            minLines = 3,
            textStyle = KluvsTheme.typography.body.large,
            autosaveStatus = AutosaveStatus.Saved("just now"),
        )
        var post by remember { mutableStateOf("a".repeat(1_950)) }
        InputField(
            label = null,
            value = post,
            onValueChange = { post = it },
            singleLine = false,
            minLines = 3,
            maxLines = 6,
            maxLength = 2_000,
        )
        InputField(label = "Email", value = "not-an-email", onValueChange = {}, error = "Enter a valid email address.")
        InputField(label = "Email", value = "disabled@kluvs.app", onValueChange = {}, enabled = false)
    }
}
