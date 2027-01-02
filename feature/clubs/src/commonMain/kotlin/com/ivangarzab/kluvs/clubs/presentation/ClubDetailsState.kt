package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookSearchResult
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.error.DisplayError
import com.ivangarzab.kluvs.presentation.progress.OwnProgressInfo
import com.ivangarzab.kluvs.presentation.text.UiText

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
    /** Book search state for the Create Session and Change Book sheets' book-selection field. */
    val bookSearchQuery: String = "",
    val bookSearchResults: List<BookSearchResult> = emptyList(),
    /** The last query searched for, which [bookSearchResults] belong to. */
    val searchedBookQuery: String = "",
    val isSearchingBooks: Boolean = false,
    val bookSearchError: UiText? = null,
    /** The book chosen for the new session. It's in the Kluvs library. */
    val selectedBook: Book? = null,
    /** Key of the search result being added to Kluvs, to select it afterwards. */
    val importingBookKey: String? = null
) {
    /** Whether [bookSearchQuery] has no answer yet: it's being searched for, or about to be. */
    val isBookSearchPending: Boolean get() = isSearchingBooks || bookSearchQuery != searchedBookQuery
}

/** The club detail screen's modals: a bottom sheet or a confirmation dialog. At most one is open at a time. */
sealed class ClubDetailsModal

/** Bottom sheets on the club detail screen. */
sealed class ClubDetailsSheet : ClubDetailsModal() {
    data object EditClub : ClubDetailsSheet()
    data object ShareClub : ClubDetailsSheet()
    data object CreateSession : ClubDetailsSheet()
    data object EditSession : ClubDetailsSheet()
    data object ChangeBook : ClubDetailsSheet()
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