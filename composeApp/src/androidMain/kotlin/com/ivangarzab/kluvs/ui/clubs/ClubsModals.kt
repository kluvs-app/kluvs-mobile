package com.ivangarzab.kluvs.ui.clubs

import androidx.compose.runtime.Composable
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

/**
 * Draws the Clubs tab's open modal, on the list or a club's detail screen.
 *
 * @param onJoined called once a club is joined with a code, to open it.
 */
@Composable
internal fun ClubsModalHost(
    modal: ClubDetailsModal?,
    state: ClubDetailsState,
    userId: String,
    viewModel: ClubDetailsViewModel,
    onJoined: (clubId: String) -> Unit,
) {
    when (modal) {
        is ClubDetailsSheet -> ClubsSheetHost(modal, state, userId, viewModel, onJoined)
        is ClubDetailsDialog -> ClubsDialogHost(modal, state, viewModel)
        null -> Unit
    }
}

/** Saves close their sheet from the ViewModel once they succeed. */
@Composable
private fun ClubsSheetHost(
    sheet: ClubDetailsSheet,
    state: ClubDetailsState,
    userId: String,
    viewModel: ClubDetailsViewModel,
    onJoined: (clubId: String) -> Unit,
) {
    when (sheet) {
        ClubDetailsSheet.CreateClub -> CreateClubBottomSheet(
            onCreate = { name -> viewModel.onCreateClub(userId, name) },
            onDismiss = viewModel::onDismissModal
        )

        // Joining runs in JoinViewModel, so this screen closes the sheet itself once it reports back
        ClubDetailsSheet.JoinClub -> JoinBottomSheet(
            onDismiss = viewModel::onDismissModal,
            onJoined = { clubId ->
                viewModel.onDismissModal()
                onJoined(clubId)
            }
        )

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
            inviteToken = state.currentClubDetails?.inviteToken,
            canManage = state.userRole == Role.OWNER,
            isOperationInProgress = state.isOperationInProgress,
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
            isSearchingBooks = state.isSearchingBooks,
            isRegisteringBook = state.isRegisteringBook,
            bookSearchError = state.bookSearchError,
            onBookSearchQueryChange = viewModel::onBookSearchQueryChange,
            onSearchBooks = viewModel::onSearchBooks,
            onSelectBook = viewModel::onSelectBook,
            onClearBook = viewModel::onClearSelectedBook,
            onSave = viewModel::onCreateSession,
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsSheet.EditSession -> EditSessionBottomSheet(
            initialDueDate = state.activeSession?.rawDueDate,
            onSave = { dueDate -> viewModel.onUpdateSession(null, dueDate) },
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
                initialDate = discussion?.rawDate,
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
private fun ClubsDialogHost(
    dialog: ClubDetailsDialog,
    state: ClubDetailsState,
    viewModel: ClubDetailsViewModel,
) {
    when (dialog) {
        ClubDetailsDialog.DeleteClub -> ConfirmationDialog(
            title = "Delete Club",
            message = "Are you sure you want to delete \"${state.currentClubDetails?.clubName}\"? This action cannot be undone.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = viewModel::onDeleteClub,
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsDialog.LeaveClub -> ConfirmationDialog(
            title = "Leave Club",
            message = "Are you sure you want to leave \"${state.currentClubDetails?.clubName}\"? You'll need a new invite to rejoin.",
            confirmLabel = "Leave",
            isDestructive = true,
            onConfirm = viewModel::onLeaveClub,
            onDismiss = viewModel::onDismissModal
        )

        ClubDetailsDialog.EndSession -> {
            val readingCount = state.activeSession?.participants?.count { it.isReading } ?: 0
            val creditMessage = if (readingCount > 0) {
                "$readingCount member${if (readingCount != 1) "s" else ""} will receive credit."
            } else {
                "No members are marked as reading — no credit will be awarded."
            }
            ConfirmationDialog(
                title = "End Session",
                message = "Are you sure you want to end the current reading session for " +
                    "\"${state.activeSession?.book?.title}\"?\n\n$creditMessage",
                confirmLabel = "Confirm End",
                isDestructive = true,
                onConfirm = viewModel::onEndSession,
                onDismiss = viewModel::onDismissModal
            )
        }

        is ClubDetailsDialog.DeleteDiscussion -> ConfirmationDialog(
            title = "Delete Discussion",
            message = "Are you sure you want to delete this discussion?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = { viewModel.onDeleteDiscussion(dialog.discussionId) },
            onDismiss = viewModel::onDismissModal
        )

        is ClubDetailsDialog.RemoveMember -> {
            val member = state.members.find { it.memberId == dialog.memberId }
            ConfirmationDialog(
                title = "Remove Member",
                message = "Are you sure you want to remove ${member?.name ?: "this member"} from the club?",
                confirmLabel = "Remove",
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
                title = "Transfer Ownership",
                message = "Make ${member?.name ?: "this member"} the new owner of \"${state.currentClubDetails?.clubName}\"? You'll be demoted to Admin.",
                confirmLabel = "Transfer",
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
