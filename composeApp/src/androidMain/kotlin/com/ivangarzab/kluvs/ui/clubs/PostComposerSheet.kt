package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.clubs.domain.BoardPostRules
import com.ivangarzab.kluvs.designsystem.components.controls.SwitchRow
import com.ivangarzab.kluvs.designsystem.components.fields.InputField
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.BottomSheetFooter
import com.ivangarzab.kluvs.designsystem.theme.KluvsTheme

/**
 * The Board's composer (design-system/docs/posts.md § 4, mobile): a sheet titled "New Post" (or
 * "Edit Post", with "Save"), the post's field with its character counter, the "Contains spoilers"
 * switch, and Close / Post. Post is disabled while the text is empty or over the limit.
 *
 * Every way of closing (Close, swipe down, back, a tap outside) goes through [onClose] with the
 * text and switch, which a new post keeps as its draft. It never asks first. A successful
 * [onSubmit] closes it from the ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostComposerSheet(
    isEditing: Boolean,
    initialContent: String,
    initialHasSpoilers: Boolean,
    isSubmitting: Boolean,
    onSubmit: (content: String, hasSpoilers: Boolean) -> Unit,
    onClose: (content: String, hasSpoilers: Boolean) -> Unit,
) {
    var content by rememberSaveable { mutableStateOf(initialContent) }
    var hasSpoilers by rememberSaveable { mutableStateOf(initialHasSpoilers) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    BottomSheet(
        header = stringResource(if (isEditing) R.string.post_edit_title else R.string.post_new_title),
        onDismiss = { onClose(content, hasSpoilers) },
        sheetState = sheetState,
        footer = {
            BottomSheetFooter(
                actionLabel = stringResource(if (isEditing) R.string.button_save else R.string.post_submit),
                onAction = { onSubmit(content, hasSpoilers) },
                onCancel = { onClose(content, hasSpoilers) },
                cancelLabel = stringResource(R.string.button_close),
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
                label = stringResource(R.string.post_spoilers),
                supportingText = stringResource(R.string.post_spoilers_hint),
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
