package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsDialog
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsModal
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsSheet
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsState
import com.ivangarzab.kluvs.clubs.presentation.DiscussionDetailsViewModel
import com.ivangarzab.kluvs.designsystem.components.attendance.AttendanceRosterSheet
import com.ivangarzab.kluvs.designsystem.components.modals.ConfirmationDialog

/** Draws the Discussion screen's open modal. */
@Composable
internal fun DiscussionModalHost(
    modal: DiscussionDetailsModal?,
    state: DiscussionDetailsState,
    viewModel: DiscussionDetailsViewModel,
    onRequestNotificationPermission: () -> Unit,
) {
    when (modal) {
        is DiscussionDetailsSheet -> DiscussionSheetHost(modal, state, viewModel)
        is DiscussionDetailsDialog -> DiscussionDialogHost(modal, viewModel, onRequestNotificationPermission)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun DiscussionSheetHost(
    sheet: DiscussionDetailsSheet,
    state: DiscussionDetailsState,
    viewModel: DiscussionDetailsViewModel,
) {
    when (sheet) {
        DiscussionDetailsSheet.EditDiscussion -> state.header?.let {
            DiscussionBottomSheet(
                isEditing = true,
                initialTitle = it.title,
                initialLocation = it.location.orEmpty(),
                initialDate = it.rawDate,
                bookTitle = it.bookTitle,
                onSave = viewModel::onUpdateDiscussion,
                onDismiss = viewModel::onDismissModal
            )
        }
        DiscussionDetailsSheet.Roster -> AttendanceRosterSheet(
            attendees = state.attendance?.attendees.orEmpty().map { it.toAttendee() },
            onDismiss = viewModel::onDismissModal
        )
        DiscussionDetailsSheet.ComposePost -> PostComposerSheet(
            isEditing = false,
            initialContent = state.postDraft,
            initialHasSpoilers = state.postDraftHasSpoilers,
            isSubmitting = state.isOperationInProgress,
            onSubmit = viewModel::onSubmitPost,
            onClose = viewModel::onCloseComposer,
        )
        is DiscussionDetailsSheet.EditPost -> state.posts.find { it.id == sheet.postId }?.let { post ->
            PostComposerSheet(
                isEditing = true,
                initialContent = post.content.orEmpty(),
                initialHasSpoilers = post.hasSpoilers,
                isSubmitting = state.isOperationInProgress,
                onSubmit = viewModel::onSubmitPost,
                onClose = viewModel::onCloseComposer,
            )
        }
    }
}

/** Confirming calls the action, which closes the dialog. */
@Composable
private fun DiscussionDialogHost(
    dialog: DiscussionDetailsDialog,
    viewModel: DiscussionDetailsViewModel,
    onRequestNotificationPermission: () -> Unit,
) {
    when (dialog) {
        DiscussionDetailsDialog.DeleteDiscussion -> ConfirmationDialog(
            title = stringResource(R.string.delete_discussion_title),
            message = stringResource(R.string.delete_discussion_message),
            confirmLabel = stringResource(R.string.button_delete),
            isDestructive = true,
            onConfirm = viewModel::onDeleteDiscussion,
            onDismiss = viewModel::onDismissModal
        )
        is DiscussionDetailsDialog.DeletePost -> ConfirmationDialog(
            title = stringResource(R.string.delete_post_title),
            message = stringResource(R.string.delete_post_message),
            confirmLabel = stringResource(R.string.button_delete),
            isDestructive = true,
            onConfirm = viewModel::onDeletePost,
            onDismiss = viewModel::onDismissModal
        )
        // "Yes" goes on to the system prompt; closing it any other way counts as "Not now"
        DiscussionDetailsDialog.NotificationPrompt -> ConfirmationDialog(
            title = stringResource(R.string.notification_prompt_title),
            message = stringResource(R.string.notification_prompt_message),
            confirmLabel = stringResource(R.string.notification_prompt_accept),
            dismissLabel = stringResource(R.string.notification_prompt_decline),
            onConfirm = {
                viewModel.onAcceptNotificationPrompt()
                onRequestNotificationPermission()
            },
            onDismiss = viewModel::onDeclineNotificationPrompt
        )
    }
}
