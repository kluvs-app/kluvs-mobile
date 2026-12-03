package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.error.DisplayError
import com.ivangarzab.kluvs.presentation.progress.OwnProgressInfo

data class ClubDetailsState(
    val isLoading: Boolean = true,
    val error: DisplayError? = null,
    val currentClubDetails: ClubDetails? = null,
    val activeSession: ActiveSessionDetails? = null,
    val ownProgress: OwnProgressInfo? = null,
    val members: List<MemberListItemInfo> = emptyList(),
    /**
     * The signed-in user's own member ID, resolved independently of [members] (see
     * [com.ivangarzab.kluvs.clubs.domain.GetCurrentMemberUseCase]) — a stale/failed roster
     * fetch no longer silently hides membership-gated actions that don't actually need the
     * roster at all (opt-in/out, change role, remove member).
     */
    val currentMemberId: String? = null,
    val userRole: Role? = null,
    val isOperationInProgress: Boolean = false,
    /** ID of a just-deleted club, consumed by the UI to navigate back out of its detail screen. */
    val deletedClubId: String? = null,
    /** ID of a club the signed-in member just left, consumed by the UI to navigate back out of its detail screen. */
    val leftClubId: String? = null,
    /** Book search state for the Create Session sheet's book-selection field. */
    val bookSearchQuery: String = "",
    val bookSearchResults: List<Book> = emptyList(),
    val isSearchingBooks: Boolean = false,
    val bookSearchError: String? = null,
    /** The book chosen (and registered, with a real server-assigned ID) for the session being created. */
    val selectedBook: Book? = null,
    val isRegisteringBook: Boolean = false
)

/** The club detail screen's modals: a bottom sheet or a confirmation dialog. At most one is open at a time. */
sealed class ClubDetailsModal

/** Bottom sheets on the club detail screen. */
sealed class ClubDetailsSheet : ClubDetailsModal() {
    data object EditClub : ClubDetailsSheet()
    data object ShareClub : ClubDetailsSheet()
    data object CreateSession : ClubDetailsSheet()
    data object EditSession : ClubDetailsSheet()
    data object UpdateProgress : ClubDetailsSheet()
    data object CreateDiscussion : ClubDetailsSheet()
    data class EditDiscussion(val discussionId: String) : ClubDetailsSheet()
    data class ChangeRole(val memberId: String) : ClubDetailsSheet()
}

/** Confirmation dialogs on the club detail screen. */
sealed class ClubDetailsDialog : ClubDetailsModal() {
    data object DeleteClub : ClubDetailsDialog()
    data object LeaveClub : ClubDetailsDialog()
    data object EndSession : ClubDetailsDialog()
    data class DeleteDiscussion(val discussionId: String) : ClubDetailsDialog()
    data class RemoveMember(val memberId: String) : ClubDetailsDialog()
    data class TransferOwnership(val memberId: String) : ClubDetailsDialog()
}