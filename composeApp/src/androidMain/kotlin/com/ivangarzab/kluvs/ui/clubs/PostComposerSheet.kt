package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.clubs.domain.BoardPostRules
import com.ivangarzab.kluvs.designsystem.components.controls.SwitchRow
import com.ivangarzab.kluvs.designsystem.components.fields.InputField
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheetFooter
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * The Board's composer (design-system/docs/posts.md § 4, mobile): a sheet titled "New Post" (or
 * "Edit Post", with "Save"), the post's field with its character counter, the "Contains spoilers"
 * switch, and Cancel / Post. Post is disabled while the text is empty or over the limit.
 *
 * Every way of closing (Cancel, swipe down, back, a tap outside) goes through [onClose] with the
 * text, so the screen can ask "Discard this post?" first; the sheet stays up until the screen
 * closes it. A successful [onSubmit] closes it from the ViewModel too.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostComposerSheet(
    isEditing: Boolean,
    initialContent: String,
    initialHasSpoilers: Boolean,
    isSubmitting: Boolean,
    onSubmit: (content: String, hasSpoilers: Boolean) -> Unit,
    onClose: (content: String) -> Unit,
) {
    var content by rememberSaveable { mutableStateOf(initialContent) }
    var hasSpoilers by rememberSaveable { mutableStateOf(initialHasSpoilers) }
    val currentContent by rememberUpdatedState(content)
    val currentOnClose by rememberUpdatedState(onClose)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        // Swipe down, back and a tap outside all try to hide the sheet: hand that to the screen
        confirmValueChange = { target ->
            if (target == SheetValue.Hidden) {
                currentOnClose(currentContent)
                false
            } else {
                true
            }
        },
    )
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    BottomSheet(
        header = if (isEditing) "Edit Post" else "New Post",
        onDismiss = { onClose(content) },
        sheetState = sheetState,
        footer = {
            BottomSheetFooter(
                actionLabel = if (isEditing) "Save" else "Post",
                onAction = { onSubmit(content, hasSpoilers) },
                onCancel = { onClose(content) },
                actionEnabled = !isSubmitting && BoardPostRules.isValidContent(content),
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            InputField(
                label = null,
                value = content,
                onValueChange = { content = it },
                singleLine = false,
                minLines = 4,
                maxLines = 12,
                textStyle = KluvsTheme.typography.body.medium,
                maxLength = BoardPostRules.MAX_LENGTH,
                modifier = Modifier.focusRequester(focusRequester),
            )
            SwitchRow(
                label = "Contains spoilers",
                supportingText = "Hidden until each reader taps to reveal",
                checked = hasSpoilers,
                onCheckedChange = { hasSpoilers = it },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun Preview_PostComposerContent() = KluvsTheme {
    var content by remember { mutableStateOf("The desert chapters are the best part.") }
    var hasSpoilers by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        InputField(
            label = null,
            value = content,
            onValueChange = { content = it },
            singleLine = false,
            minLines = 4,
            textStyle = KluvsTheme.typography.body.medium,
            maxLength = BoardPostRules.MAX_LENGTH,
        )
        SwitchRow(
            label = "Contains spoilers",
            supportingText = "Hidden until each reader taps to reveal",
            checked = hasSpoilers,
            onCheckedChange = { hasSpoilers = it },
        )
    }
}
