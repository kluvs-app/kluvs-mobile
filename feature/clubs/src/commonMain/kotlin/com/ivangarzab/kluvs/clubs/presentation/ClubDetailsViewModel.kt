package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.presentation.error.toDisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.clubs.domain.CreateDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteClubUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.FinishSessionUseCase
import com.ivangarzab.kluvs.data.domain.GetSessionProgressUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubDetailsUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCurrentMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.LeaveClubUseCase
import com.ivangarzab.kluvs.data.domain.BuildInviteLinkUseCase
import com.ivangarzab.kluvs.data.domain.GetAvatarUrlUseCase
import com.ivangarzab.kluvs.data.domain.ImportBookUseCase
import com.ivangarzab.kluvs.clubs.domain.RemoveMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.ReplaceSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.RotateInviteLinkUseCase
import com.ivangarzab.kluvs.data.domain.SearchBooksUseCase
import com.ivangarzab.kluvs.data.domain.SaveProgressUseCase
import com.ivangarzab.kluvs.presentation.progress.toOwnProgressInfo
import com.ivangarzab.kluvs.clubs.domain.ToggleSessionParticipationUseCase
import com.ivangarzab.kluvs.clubs.domain.TransferOwnershipUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateClubUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateJoinPolicyUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateMemberRoleUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateSessionUseCase
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookSearchResult
import com.ivangarzab.kluvs.model.JoinPolicy
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.model.ProgressType
import com.ivangarzab.kluvs.model.Role
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlin.time.TimeSource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * The purpose of this ViewModel is to serve the club detail screen. It loads everything from the
 * club's ID alone ([load]), so the screen can open from anywhere.
 */
class ClubDetailsViewModel(
    private val getClubDetails: GetClubDetailsUseCase,
    private val getAvatarUrl: GetAvatarUrlUseCase,
    private val buildInviteLink: BuildInviteLinkUseCase,
    private val getCurrentMember: GetCurrentMemberUseCase,
    private val getSignedInUserId: GetSignedInUserIdUseCase,
    private val searchBooksUseCase: SearchBooksUseCase,
    private val importBookUseCase: ImportBookUseCase,
    private val updateClubUseCase: UpdateClubUseCase,
    private val updateJoinPolicyUseCase: UpdateJoinPolicyUseCase,
    private val rotateInviteLinkUseCase: RotateInviteLinkUseCase,
    private val deleteClubUseCase: DeleteClubUseCase,
    private val createSessionUseCase: CreateSessionUseCase,
    private val replaceSessionUseCase: ReplaceSessionUseCase,
    private val updateSessionUseCase: UpdateSessionUseCase,
    private val deleteSessionUseCase: DeleteSessionUseCase,
    private val createDiscussionUseCase: CreateDiscussionUseCase,
    private val updateDiscussionUseCase: UpdateDiscussionUseCase,
    private val deleteDiscussionUseCase: DeleteDiscussionUseCase,
    private val updateMemberRoleUseCase: UpdateMemberRoleUseCase,
    private val removeMemberUseCase: RemoveMemberUseCase,
    private val leaveClubUseCase: LeaveClubUseCase,
    private val transferOwnershipUseCase: TransferOwnershipUseCase,
    private val getSessionProgressUseCase: GetSessionProgressUseCase,
    private val saveProgressUseCase: SaveProgressUseCase,
    private val finishSessionUseCase: FinishSessionUseCase,
    private val toggleSessionParticipationUseCase: ToggleSessionParticipationUseCase
) : BaseViewModel<ClubDetailsState, ClubDetailsModal>(ClubDetailsState()) {

    private var currentClubId: String? = null
    private var loadClubDataJob: Job? = null
    private var bookSearchJob: Job? = null
    private var bookImportJob: Job? = null
    private var bookChange: BookChange? = null

    /**
     * Opens [clubId]. The screen calls this every time it appears. Coming back to the club already
     * on screen reloads it behind what's shown (cache first), so a change made on a screen pushed
     * above it (a discussion deleted) shows up; a club still loading is left alone, and a club
     * that failed to load loads again.
     */
    fun load(clubId: String) {
        if (clubId == currentClubId && loadClubDataJob?.isActive == true) return
        val isOpen = clubId == currentClubId && currentState.currentClubDetails != null
        loadClub(clubId, forceRefresh = false, isReload = isOpen)
    }

    /**
     * @param isReload true when reloading the club already on screen (a refresh), which keeps
     *        its content up instead of starting from a clean slate
     */
    private fun loadClub(clubId: String, forceRefresh: Boolean, isReload: Boolean) {
        currentClubId = clubId

        // Cancel any still-in-flight load for a previously-selected club — without this, a
        // slower fetch for club A can resolve after the user has already navigated into club
        // B and overwrite B's state with A's data (the exact "wrong club" bug this guards
        // against). The `currentClubId != clubId` check below is defense-in-depth for the
        // narrow window where cancellation races with completion.
        loadClubDataJob?.cancel()
        loadClubDataJob = viewModelScope.launch {
            // A reload of the club already on screen (a forced refresh, or the cache-backed
            // reload after a discussion change) keeps its content up while it runs; if it then
            // fails (e.g. offline) the content stays and the failure is reported through a
            // snackbar instead of an error page.
            // Any other load (first load, switching clubs) starts from a clean slate.
            val keepContent = isReload &&
                currentState.currentClubDetails?.clubId == clubId
            updateState {
                if (keepContent) {
                    // Only a pull shows the refresh indicator; other reloads run quietly
                    it.copy(isLoading = forceRefresh, error = null)
                } else {
                    it.copy(
                        isLoading = true,
                        error = null,
                        currentClubDetails = null,
                        activeSession = null,
                        ownProgress = null,
                        members = emptyList(),
                        currentMemberId = null
                    )
                }
            }

            val loadStart = TimeSource.Monotonic.markNow()

            // Launch both UseCase calls in parallel
            val deferredOverview = async { getClubDetails(clubId, forceRefresh) }
            // Independent of the club roster fetch above on purpose — see
            // GetCurrentMemberUseCase's doc for why this can't just be read off `members`.
            val deferredMe = getSignedInUserId()?.let { uid -> async { getCurrentMember(uid, forceRefresh) } }

            val overviewResult = deferredOverview.await()
            val detailsResult = overviewResult.map { it.toClubDetails(buildInviteLink::invoke) }
            val sessionResult = overviewResult.map { it.activeSession?.toActiveSessionDetails() }
            val membersResult = overviewResult.map { overview ->
                overview.members.map { it.toMemberListItemInfo(getAvatarUrl::invoke) }
            }

            // Own progress depends on the session being known; failures are
            // non-blocking (the progress row simply stays empty, like the web app)
            val ownProgress = sessionResult.getOrNull()?.let { session ->
                getSessionProgressUseCase(session.sessionId).getOrNull()?.toOwnProgressInfo(session.book.pageCount)
            }

            // Like ownProgress, a failure here is non-blocking — membership-gated actions
            // simply stay hidden rather than the whole club screen erroring out over it.
            val me = deferredMe?.await()?.getOrNull()
            val currentMemberId = me?.id

            val error = overviewResult.exceptionOrNull()?.toDisplayError()
            error?.let {
                Bark.e("Failed to fetch club details (ID: $clubId). ${if (keepContent) "Keeping what's on screen." else "Showing error."}", overviewResult.exceptionOrNull())
            } ?: Bark.i("Successfully loaded club details (ID: $clubId)")
            Bark.d("Club load took ${loadStart.elapsedNow().inWholeMilliseconds} ms (ID: $clubId, forceRefresh=$forceRefresh)")

            if (currentClubId != clubId) return@launch

            // The signed-in member's role: from the freshly-fetched roster when it lists them, so
            // a role change (e.g. ownership transfer) shows right after the refresh; otherwise from
            // their own membership in this club.
            val members = membersResult.getOrNull() ?: if (keepContent) currentState.members else emptyList()
            val role = currentMemberId?.let { id -> members.find { it.memberId == id }?.role }
                ?: me?.clubs?.find { it.id == clubId }?.role

            // The cache never has the join policy and invite link, so a quiet reload keeps the ones
            // already loaded. A forced one doesn't: it may follow a change to them, and if it fell
            // back to the cache, the old link could be dead.
            val details = detailsResult.getOrNull()?.let { loaded ->
                val shown = currentState.currentClubDetails
                if (keepContent && !forceRefresh && loaded.joinPolicy == null && shown != null) {
                    loaded.copy(joinPolicy = shown.joinPolicy, inviteUrl = shown.inviteUrl)
                } else {
                    loaded
                }
            }

            // Update state with all results. When keeping content, nothing changes unless the fetch
            // succeeded (a successful "no active session" is still a change).
            updateState {
                it.copy(
                    isLoading = false,
                    error = if (keepContent) null else error,
                    currentClubDetails = details ?: if (keepContent) it.currentClubDetails else null,
                    activeSession = if (sessionResult.isSuccess) sessionResult.getOrNull() else if (keepContent) it.activeSession else null,
                    ownProgress = if (sessionResult.isSuccess) ownProgress else if (keepContent) it.ownProgress else null,
                    members = members,
                    currentMemberId = currentMemberId ?: if (keepContent) it.currentMemberId else null,
                    userRole = role ?: if (keepContent) it.userRole else null
                )
            }
            if (keepContent && error != null) send(ScreenEffect.ShowSnackbar.error(error.message))
        }
    }

    fun refresh(forceRefresh: Boolean = false) {
        Bark.d("Refreshing club data (forceRefresh=$forceRefresh)")
        currentClubId?.let { loadClub(it, forceRefresh, isReload = true) }
    }

    // -------------------------------------------------------------------------
    // General tab operations
    // -------------------------------------------------------------------------

    fun onUpdateClubName(newName: String) {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation(TextKey.ClubNameUpdated, closingSheet = ClubDetailsSheet.EditClub) {
            updateClubUseCase(UpdateClubUseCase.Params(clubId, newName), role)
        }
    }

    /**
     * Deletes the current club. Unlike other mutations, this doesn't go through
     * [launchMutation] — refreshing a club that was just deleted would just error out.
     * Instead it confirms and leaves the now-gone club's detail screen.
     */
    fun onDeleteClub() {
        onDismissModal()
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            deleteClubUseCase(DeleteClubUseCase.Params(clubId), role)
                .onSuccess {
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.success(TextKey.ClubDeleted))
                    back()
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Delete club. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /**
     * Toggles the club's join policy (invite link on/off). Owner-only.
     *
     * [joinPolicy]/[com.ivangarzab.kluvs.clubs.presentation.ClubDetails.inviteUrl] are
     * never cached locally, so this triggers a force refresh on success like any other
     * mutation via [launchMutation].
     */
    fun onUpdateJoinPolicy(joinPolicy: JoinPolicy) {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation(TextKey.JoinPolicyUpdated) {
            updateJoinPolicyUseCase(UpdateJoinPolicyUseCase.Params(clubId, joinPolicy), role)
        }
    }

    /** Rotates the club's active invite token. Owner-only. See [RotateInviteLinkUseCase]. */
    fun onRotateInviteLink() {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation(TextKey.InviteLinkRotated) {
            rotateInviteLinkUseCase(RotateInviteLinkUseCase.Params(clubId), role)
        }
    }

    /** Copies the club's [inviteUrl] to the clipboard. */
    fun onCopyInviteLink(inviteUrl: String) {
        Bark.i("Copying invite link (Club ID: $currentClubId)")
        send(PlatformEffect.CopyToClipboard(inviteUrl))
    }

    /** Opens the system share sheet with the club's [inviteUrl]. */
    fun onShareInviteLink(inviteUrl: String) {
        Bark.i("Sharing invite link (Club ID: $currentClubId)")
        send(PlatformEffect.ShareText(inviteUrl))
    }

    // -------------------------------------------------------------------------
    // Session tab operations
    // -------------------------------------------------------------------------

    fun onBookSearchQueryChange(query: String) {
        val newQuery = query.take(SearchBooksUseCase.MAX_QUERY_LENGTH)
        if (newQuery == currentState.bookSearchQuery) return
        cancelBookImport()
        updateState { it.copy(bookSearchQuery = newQuery) }
        if (newQuery.isBlank()) onSearchBooks(newQuery)
    }

    /**
     * Searches for books matching [query]; a blank query just clears any prior results. Only the
     * latest search may update the results. A query already searched for isn't searched again,
     * unless it failed.
     */
    fun onSearchBooks(query: String) {
        if (query == currentState.searchedBookQuery && currentState.bookSearchError == null) return
        bookSearchJob?.cancel()
        updateState {
            it.copy(
                searchedBookQuery = query,
                isSearchingBooks = query.isNotBlank(),
                bookSearchError = null,
                bookSearchResults = if (query.isBlank()) emptyList() else it.bookSearchResults
            )
        }
        if (query.isBlank()) return
        bookSearchJob = viewModelScope.launch {
            val result = searchBooksUseCase(query, BOOK_SEARCH_LIMIT)
            ensureActive()
            result
                .onSuccess { page ->
                    updateState { it.copy(isSearchingBooks = false, bookSearchResults = page.results) }
                }
                .onFailure { error ->
                    Bark.e("Book search failed. Please retry.", error)
                    updateState {
                        it.copy(
                            isSearchingBooks = false,
                            bookSearchResults = emptyList(),
                            bookSearchError = error.toDisplayMessage()
                        )
                    }
                }
        }
    }

    /**
     * Selects a search result for the session. One that isn't in Kluvs yet is imported first;
     * only the last book tapped is selected.
     */
    fun onSelectBook(result: BookSearchResult) {
        if (currentState.importingBookKey == result.key) return
        cancelBookImport()
        // Until this book is ready, saving mustn't use the one before it
        updateState { it.copy(selectedBook = null, bookSearchError = null) }
        val bookId = result.bookId
        if (bookId != null) {
            selectBook(
                Book(
                    id = bookId,
                    title = result.title,
                    author = result.author,
                    year = result.releaseYear,
                    isbn = null,
                    imageUrl = result.coverUrl
                )
            )
            return
        }
        updateState { it.copy(importingBookKey = result.key) }
        bookImportJob = viewModelScope.launch {
            val import = importBookUseCase(result.hardcoverBookId, result.googleVolumeId)
            ensureActive()
            updateState { it.copy(importingBookKey = null) }
            import
                .onSuccess { imported ->
                    // Keep the cover that's already on screen: the import returns it under another URL
                    selectBook(imported.book.copy(imageUrl = result.coverUrl ?: imported.book.imageUrl))
                }
                .onFailure { error ->
                    Bark.e("Failed to import book (title: \"${result.title}\"). Tapping it again retries.", error)
                    updateState { it.copy(bookSearchError = error.toDisplayMessage()) }
                }
        }
    }

    private fun selectBook(book: Book) {
        bookSearchJob?.cancel()
        updateState {
            it.copy(
                selectedBook = book,
                bookSearchQuery = book.title,
                searchedBookQuery = book.title,
                bookSearchResults = emptyList(),
                isSearchingBooks = false,
                bookSearchError = null
            )
        }
    }

    private fun cancelBookImport() {
        bookImportJob?.cancel()
        updateState { it.copy(importingBookKey = null) }
    }

    /** Clears the selected book, returning the sheet's book field to search mode. */
    fun onClearSelectedBook() = onResetBookSearch()

    /** Resets book-search state; call when a sheet with a book field opens and when it closes. */
    fun onResetBookSearch() {
        bookSearchJob?.cancel()
        cancelBookImport()
        updateState {
            it.copy(
                bookSearchQuery = "",
                searchedBookQuery = "",
                bookSearchResults = emptyList(),
                isSearchingBooks = false,
                bookSearchError = null,
                selectedBook = null
            )
        }
    }

    fun onCreateSession(book: Book, dueDate: LocalDateTime?) {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation(TextKey.SessionCreated, closingSheet = ClubDetailsSheet.CreateSession) {
            createSessionUseCase(CreateSessionUseCase.Params(clubId, book, dueDate), role)
        }
    }

    /** Replaces the active session with a new one for [book]. A retry sends the same session IDs. */
    fun onChangeBook(book: Book, dueDate: LocalDateTime?) {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        val change = bookChange ?: return
        launchMutation(TextKey.SessionUpdated, closingSheet = ClubDetailsSheet.ChangeBook) {
            replaceSessionUseCase(
                ReplaceSessionUseCase.Params(change.sessionId, change.newSessionId, clubId, book, dueDate),
                role
            )
        }
    }

    fun onUpdateSession(dueDate: LocalDateTime?) {
        val role = currentState.userRole ?: return
        val sessionId = currentState.activeSession?.sessionId ?: return
        launchMutation(TextKey.SessionUpdated, closingSheet = ClubDetailsSheet.EditSession) {
            updateSessionUseCase(UpdateSessionUseCase.Params(sessionId, dueDate), role)
        }
    }

    fun onDeleteSession() {
        val role = currentState.userRole ?: return
        val sessionId = currentState.activeSession?.sessionId ?: return
        launchMutation(TextKey.SessionDeleted) {
            deleteSessionUseCase(DeleteSessionUseCase.Params(sessionId), role)
        }
    }

    /**
     * Saves the signed-in member's own reading progress on the active session.
     *
     * Unlike the other mutations, this does not refresh the whole club — the
     * saved progress is applied to state immediately (progress is not part of
     * the club payload).
     */
    fun onSaveProgress(
        type: ProgressType,
        currentPage: Int?,
        percentComplete: Float?,
        markFinished: Boolean
    ) {
        val session = currentState.activeSession ?: return
        // The sheet stays open while saving, so ignore a second tap on Save
        if (currentState.isOperationInProgress) return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            saveProgressUseCase(
                SaveProgressUseCase.Params(
                    progressId = currentState.ownProgress?.progressId,
                    bookId = session.bookId,
                    sessionId = session.sessionId,
                    type = type,
                    currentPage = currentPage,
                    percentComplete = percentComplete,
                    markFinished = markFinished
                )
            )
                .onSuccess { saved ->
                    updateState {
                        it.copy(
                            isOperationInProgress = false,
                            ownProgress = saved.toOwnProgressInfo(session.book.pageCount)
                        )
                    }
                    send(ScreenEffect.ShowSnackbar.success(TextKey.ProgressUpdated))
                    closeModal(ifShowing = ClubDetailsSheet.UpdateProgress)
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Progress update. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /**
     * Ends the active session (admin/owner only). Surfaces the number of
     * credited readers in the success message and refreshes the club into
     * its no-active-session state.
     */
    fun onEndSession() {
        onDismissModal()
        val role = currentState.userRole ?: return
        val sessionId = currentState.activeSession?.sessionId ?: return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            finishSessionUseCase(FinishSessionUseCase.Params(sessionId), role)
                .onSuccess { credited ->
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.success(TextKey.SessionEnded(creditedCount = credited)))
                    refresh(forceRefresh = true)
                }
                .onFailure { error ->
                    Bark.e("Operation failed: End session. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /**
     * Opts the given member in/out of the active session's reading ("Join this
     * Read" / "Opt out" on the Overview tab). Self-serve — any member may call
     * this for themselves.
     *
     * Unlike the other session mutations, this does not trigger a full club
     * refresh — [launchMutation]'s reload resets [ClubDetailsState.isLoading],
     * which tears down and rebuilds the whole tab pager, causing a visible
     * flash/limbo state for what should be a lightweight, frequent toggle.
     * Instead, the participant list is patched directly, same as [onSaveProgress].
     */
    fun onToggleParticipation(memberId: String, isReading: Boolean) {
        val session = currentState.activeSession ?: return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            toggleSessionParticipationUseCase(
                ToggleSessionParticipationUseCase.Params(session.sessionId, memberId, isReading)
            )
                .onSuccess {
                    val updatedParticipants = session.participants.filterNot { it.memberId == memberId } +
                        SessionParticipantInfo(memberId, isReading)
                    updateState {
                        it.copy(
                            isOperationInProgress = false,
                            activeSession = it.activeSession?.copy(participants = updatedParticipants)
                        )
                    }
                    send(ScreenEffect.ShowSnackbar.success(if (isReading) TextKey.ReadJoined else TextKey.ReadOptedOut))
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Toggle participation. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    // -------------------------------------------------------------------------
    // Discussion operations
    // -------------------------------------------------------------------------

    fun onCreateDiscussion(title: String, location: String, date: LocalDateTime) {
        val role = currentState.userRole ?: return
        val sessionId = currentState.activeSession?.sessionId ?: return
        launchMutation(
            TextKey.DiscussionCreated,
            refreshFromCache = true,
            closingSheet = ClubDetailsSheet.CreateDiscussion
        ) {
            createDiscussionUseCase(CreateDiscussionUseCase.Params(sessionId, title, location, date), role)
        }
    }

    fun onUpdateDiscussion(discussionId: String, title: String?, location: String?, date: LocalDateTime?) {
        val role = currentState.userRole ?: return
        currentState.activeSession ?: return
        launchMutation(
            TextKey.DiscussionUpdated,
            refreshFromCache = true,
            closingSheet = ClubDetailsSheet.EditDiscussion(discussionId)
        ) {
            updateDiscussionUseCase(UpdateDiscussionUseCase.Params(discussionId, title, location, date), role)
        }
    }

    fun onDiscussionClicked(discussionId: String) {
        val clubId = currentClubId ?: return
        navigate(Destination.Discussion(clubId, discussionId))
    }

    fun onDeleteDiscussion(discussionId: String) {
        onDismissModal()
        val role = currentState.userRole ?: return
        currentState.activeSession ?: return
        launchMutation(TextKey.DiscussionDeleted, refreshFromCache = true) {
            deleteDiscussionUseCase(DeleteDiscussionUseCase.Params(discussionId), role)
        }
    }

    // -------------------------------------------------------------------------
    // Member operations
    // -------------------------------------------------------------------------

    fun onUpdateMemberRole(memberId: String, currentMemberId: String, newRole: Role) {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation(TextKey.MemberRoleUpdated, closingSheet = ClubDetailsSheet.ChangeRole(memberId)) {
            updateMemberRoleUseCase(UpdateMemberRoleUseCase.Params(memberId, clubId, currentMemberId, newRole), role)
        }
    }

    fun onRemoveMember(memberId: String, currentMemberId: String) {
        onDismissModal()
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation(TextKey.MemberRemoved) {
            removeMemberUseCase(RemoveMemberUseCase.Params(memberId, clubId, currentMemberId), role)
        }
    }

    /**
     * Removes the signed-in member from the current club. Unlike other mutations, this doesn't
     * go through [launchMutation] — refreshing a club just left would just error out. Instead it
     * confirms and leaves the now-departed club's detail screen, mirroring [onDeleteClub].
     */
    fun onLeaveClub() {
        onDismissModal()
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        val memberId = currentState.currentMemberId ?: return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            leaveClubUseCase(LeaveClubUseCase.Params(memberId, clubId), role)
                .onSuccess {
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.success(TextKey.ClubLeft))
                    back()
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Leave club. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    fun onTransferOwnership(newOwnerId: String) {
        onDismissModal()
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        val currentMemberId = currentState.currentMemberId ?: return
        launchMutation(TextKey.OwnershipTransferred) {
            transferOwnershipUseCase(TransferOwnershipUseCase.Params(currentMemberId, newOwnerId, clubId), role)
        }
    }

    // -------------------------------------------------------------------------
    // Modals
    // -------------------------------------------------------------------------

    /**
     * Create Session and Change Book always open with a fresh book search. Change Book also picks
     * its session IDs here, so every retry from the open sheet sends the same ones. Share Club
     * fetches the join policy and invite link when the club came from the cache, which doesn't
     * have them.
     */
    @OptIn(ExperimentalUuidApi::class)
    override fun onModalOpened(modal: ClubDetailsModal) {
        if (modal == ClubDetailsSheet.CreateSession || modal == ClubDetailsSheet.ChangeBook) onResetBookSearch()
        if (modal == ClubDetailsSheet.ChangeBook) {
            bookChange = currentState.activeSession?.let { BookChange(it.sessionId, Uuid.random().toString()) }
        }
        if (modal == ClubDetailsSheet.ShareClub && currentState.currentClubDetails?.joinPolicy == null) {
            refresh(forceRefresh = true)
        }
    }

    /** Create Session and Change Book leave no book search behind, however they closed. */
    override fun onModalClosed(modal: ClubDetailsModal) {
        if (modal == ClubDetailsSheet.CreateSession || modal == ClubDetailsSheet.ChangeBook) onResetBookSearch()
    }

    // -------------------------------------------------------------------------
    // UI event consumption
    // -------------------------------------------------------------------------


    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Shared mutation runner: sets loading flags, invokes [block], and handles
     * success/failure with a snackbar and triggering a refresh.
     *
     * [refreshFromCache] is for mutations whose repository writes the result into the cache
     * (discussions): the reload reads the cache instead of forcing a full refetch. Every other
     * mutation forces one.
     *
     * [closingSheet] is the sheet the save came from; it closes on success (see [closeModal]).
     * Sheets stay open while saving, so a sheet save is ignored while another operation runs,
     * which stops a double tap from creating something twice.
     */
    private fun launchMutation(
        successKey: TextKey,
        refreshFromCache: Boolean = false,
        closingSheet: ClubDetailsSheet? = null,
        block: suspend () -> Result<*>
    ) {
        if (closingSheet != null && currentState.isOperationInProgress) return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            val result = block()
            result
                .onSuccess {
                    // The success message shows right away, but the in-progress indicator stays
                    // on until the follow-up refetch lands; otherwise the screen sits unchanged
                    // (and looks like nothing happened) while the club reloads.
                    send(ScreenEffect.ShowSnackbar.success(successKey))
                    closingSheet?.let { closeModal(ifShowing = it) }
                    refresh(forceRefresh = !refreshFromCache)
                    loadClubDataJob?.join()
                    updateState { it.copy(isOperationInProgress = false) }
                }
                .onFailure { error ->
                    Bark.e("Operation failed: $successKey. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /** The session the open Change Book sheet replaces, and the ID its replacement will have. */
    private data class BookChange(val sessionId: String, val newSessionId: String)
}

private const val BOOK_SEARCH_LIMIT = 10
