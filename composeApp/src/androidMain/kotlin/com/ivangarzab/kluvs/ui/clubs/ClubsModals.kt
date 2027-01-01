package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsDialog
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsModal
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsSheet
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsState
import com.ivangarzab.kluvs.clubs.presentation.ClubDetailsViewModel
import com.ivangarzab.kluvs.designsystem.components.ProgressTrackingMode
import com.ivangarzab.kluvs.designsystem.components.ReadingProgressBottomSheet
import com.ivangarzab.kluvs.designsystem.components.modals.ConfirmationDialog
import com.ivangarzab.kluvs.model.ProgressType
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.ui.components.resolve

/** Draws the club detail screen's open modal. */
@Composable
internal fun ClubDetailsModalHost(
    modal: ClubDetailsModal?,
    state: ClubDetailsState,
    viewModel: ClubDetailsViewModel,
) {
    when (modal) {
        is ClubDetailsSheet -> ClubDetailsSheetHost(modal, state, viewModel)
        is ClubDetailsDialog -> ClubDetailsDialogHost(modal, state, viewModel)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun ClubDetailsSheetHost(
    sheet: ClubDetailsSheet,
    state: ClubDetailsState,
    viewModel: ClubDetailsViewModel,
) {
    when (sheet) {
        ClubDetailsSheet.EditClub -> EditClubBottomSheet(
            currentName = state.currentClubDetails?.clubName ?: "",
            onSave = viewModel::onUpdateClubName,
            onDismiss = viewModel::onDismissModal,
            onDeleteClub = {
                viewModel.onDismissModal()
                viewModel.onOpenModal(ClubDetailsDialog.DeleteClub)
            }
        )

        ClubDetailsSheet.ShareClub -> ShareClubBottomSheet(
            joinPolicy = state.currentClubDetails?.joinPolicy,
            inviteUrl = state.currentClubDetails?.inviteUrl,
            canManage = state.userRole == Role.OWNER,
            isLoading = state.isLoading,
            isOperationInProgress = state.isOperationInProgress,
            onRetry = { viewModel.refresh(forceRefresh = true) },
            onTogglePolicy = viewModel::onUpdateJoinPolicy,
            onRotate = viewModel::onRotateInviteLink,
            onCopy = viewModel::onCopyInviteLink,
            onShare = viewModel::onShareInviteLink,
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsSheet.CreateSession -> CreateSessionBottomSheet(
            bookSearchQuery = state.bookSearchQuery,
            bookSearchResults = state.bookSearchResults,
            selectedBook = state.selectedBook,
            isSearchingBooks = state.isBookSearchPending,
            importingBookKey = state.importingBookKey,
            bookSearchError = state.bookSearchError?.resolve(),
            onBookSearchQueryChange = viewModel::onBookSearchQueryChange,
            onSearchBooks = viewModel::onSearchBooks,
            onSelectBook = viewModel::onSelectBook,
            onClearBook = viewModel::onClearSelectedBook,
            onSave = viewModel::onCreateSession,
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsSheet.EditSession -> EditSessionBottomSheet(
            initialDueDate = state.activeSession?.dueDate,
            onSave = viewModel::onUpdateSession,
            onChangeBook = { viewModel.onOpenModal(ClubDetailsSheet.ChangeBook) },
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsSheet.ChangeBook -> ChangeBookBottomSheet(
            currentBookTitle = state.activeSession?.book?.title.orEmpty(),
            bookSearchQuery = state.bookSearchQuery,
            bookSearchResults = state.bookSearchResults,
            selectedBook = state.selectedBook,
            isSearchingBooks = state.isBookSearchPending,
            importingBookKey = state.importingBookKey,
            bookSearchError = state.bookSearchError?.resolve(),
            onBookSearchQueryChange = viewModel::onBookSearchQueryChange,
            onSearchBooks = viewModel::onSearchBooks,
            onSelectBook = viewModel::onSelectBook,
            onClearBook = viewModel::onClearSelectedBook,
            onSave = viewModel::onChangeBook,
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsSheet.UpdateProgress -> state.activeSession?.let { session ->
            // ReadingProgressBottomSheet is hollow (design-system primitives
            // migration) — it reports back in ProgressTrackingMode, translated to the
            // domain ProgressType at this boundary.
            ReadingProgressBottomSheet(
                bookTitle = session.book.title,
                pageCount = session.book.pageCount,
                initialType = (state.ownProgress?.type ?: ProgressType.PAGE).toTrackingMode(),
                initialCurrentPage = state.ownProgress?.currentPage,
                initialPercentComplete = state.ownProgress?.percentComplete,
                initialMarkFinished = state.ownProgress?.isCompleted ?: false,
                onSave = { type, currentPage, percentComplete, markFinished ->
                    viewModel.onSaveProgress(type.toDomain(), currentPage, percentComplete, markFinished)
                },
                onDismiss = viewModel::onDismissModal
            )
        }

        ClubDetailsSheet.CreateDiscussion -> DiscussionBottomSheet(
            bookTitle = state.activeSession?.book?.title,
            onSave = viewModel::onCreateDiscussion,
            onDismiss = viewModel::onDismissModal
        )

        is ClubDetailsSheet.EditDiscussion -> {
            val discussion = state.activeSession?.discussions?.find { it.id == sheet.discussionId }
            DiscussionBottomSheet(
                isEditing = true,
                initialTitle = discussion?.title ?: "",
                initialLocation = discussion?.location ?: "",
                initialDate = discussion?.date,
                bookTitle = state.activeSession?.book?.title,
                onSave = { title, location, date -> viewModel.onUpdateDiscussion(sheet.discussionId, title, location, date) },
                onDismiss = viewModel::onDismissModal
            )
        }

        is ClubDetailsSheet.ChangeRole -> {
            val member = state.members.find { it.memberId == sheet.memberId }
            ChangeRoleBottomSheet(
                memberName = member?.name ?: "",
                currentRole = member?.role ?: Role.MEMBER,
                onSave = { newRole ->
                    state.currentMemberId?.let { viewModel.onUpdateMemberRole(sheet.memberId, it, newRole) }
                },
                onDismiss = viewModel::onDismissModal
            )
        }
    }
}

/** Confirming calls the action, which closes the dialog. */
@Composable
private fun ClubDetailsDialogHost(
    dialog: ClubDetailsDialog,
    state: ClubDetailsState,
    viewModel: ClubDetailsViewModel,
) {
    when (dialog) {
        ClubDetailsDialog.DeleteClub -> ConfirmationDialog(
            title = stringResource(R.string.delete_club_title),
            message = stringResource(R.string.delete_club_message, state.currentClubDetails?.clubName.orEmpty()),
            confirmLabel = stringResource(R.string.button_delete),
            isDestructive = true,
            onConfirm = viewModel::onDeleteClub,
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsDialog.LeaveClub -> ConfirmationDialog(
            title = stringResource(R.string.club_leave),
            message = stringResource(R.string.leave_club_message, state.currentClubDetails?.clubName.orEmpty()),
            confirmLabel = stringResource(R.string.button_leave),
            isDestructive = true,
            onConfirm = viewModel::onLeaveClub,
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsDialog.EndSession -> {
            val readingCount = state.activeSession?.participants?.count { it.isReading } ?: 0
            val creditMessage = if (readingCount > 0) {
                pluralStringResource(R.plurals.end_session_credit_x, readingCount, readingCount)
            } else {
                stringResource(R.string.end_session_no_credit)
            }
            ConfirmationDialog(
                title = stringResource(R.string.session_end),
                message = stringResource(
                    R.string.end_session_message,
                    state.activeSession?.book?.title.orEmpty(),
                    creditMessage
                ),
                confirmLabel = stringResource(R.string.end_session_confirm),
                isDestructive = true,
                onConfirm = viewModel::onEndSession,
                onDismiss = viewModel::onDismissModal
            )
        }

        is ClubDetailsDialog.DeleteDiscussion -> ConfirmationDialog(
            title = stringResource(R.string.delete_discussion_title),
            message = stringResource(R.string.delete_discussion_message),
            confirmLabel = stringResource(R.string.button_delete),
            isDestructive = true,
            onConfirm = { viewModel.onDeleteDiscussion(dialog.discussionId) },
            onDismiss = viewModel::onDismissModal
        )

        is ClubDetailsDialog.RemoveMember -> {
            val member = state.members.find { it.memberId == dialog.memberId }
            ConfirmationDialog(
                title = stringResource(R.string.remove_member_title),
                message = stringResource(
                    R.string.remove_member_message,
                    member?.name ?: stringResource(R.string.member_unknown)
                ),
                confirmLabel = stringResource(R.string.button_remove),
                isDestructive = true,
                onConfirm = {
                    // Without our own member ID there's nothing to send; just close the dialog
                    state.currentMemberId?.let { viewModel.onRemoveMember(dialog.memberId, it) }
                        ?: viewModel.onDismissModal()
                },
                onDismiss = viewModel::onDismissModal
            )
        }

        is ClubDetailsDialog.TransferOwnership -> {
            val member = state.members.find { it.memberId == dialog.memberId }
            ConfirmationDialog(
                title = stringResource(R.string.transfer_ownership_title),
                message = stringResource(
                    R.string.transfer_ownership_message,
                    member?.name ?: stringResource(R.string.member_unknown),
                    state.currentClubDetails?.clubName.orEmpty()
                ),
                confirmLabel = stringResource(R.string.transfer_ownership_confirm),
                isDestructive = true,
                onConfirm = { viewModel.onTransferOwnership(dialog.memberId) },
                onDismiss = viewModel::onDismissModal
            )
        }
    }
}

/** Translation at the boundary into the hollow [ReadingProgressBottomSheet]. */
private fun ProgressType.toTrackingMode(): ProgressTrackingMode = when (this) {
    ProgressType.PAGE -> ProgressTrackingMode.PAGE
    ProgressType.PERCENT -> ProgressTrackingMode.PERCENT
}

private fun ProgressTrackingMode.toDomain(): ProgressType = when (this) {
    ProgressTrackingMode.PAGE -> ProgressType.PAGE
    ProgressTrackingMode.PERCENT -> ProgressType.PERCENT
}
