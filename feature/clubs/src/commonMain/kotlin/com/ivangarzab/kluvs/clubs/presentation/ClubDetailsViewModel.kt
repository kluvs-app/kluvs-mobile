package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.presentation.error.DisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.clubs.domain.CreateDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteClubUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.FinishSessionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetActiveSessionUseCase
import com.ivangarzab.kluvs.presentation.progress.GetSessionProgressUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubDetailsUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCurrentMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.LeaveClubUseCase
import com.ivangarzab.kluvs.data.domain.RegisterBookUseCase
import com.ivangarzab.kluvs.clubs.domain.RemoveMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.RotateInviteLinkUseCase
import com.ivangarzab.kluvs.data.domain.SearchBooksUseCase
import com.ivangarzab.kluvs.presentation.progress.SaveProgressUseCase
import com.ivangarzab.kluvs.clubs.domain.ToggleSessionParticipationUseCase
import com.ivangarzab.kluvs.clubs.domain.TransferOwnershipUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateClubUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateJoinPolicyUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateMemberRoleUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateSessionUseCase
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.JoinPolicy
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.model.ProgressType
import com.ivangarzab.kluvs.model.Role
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlin.time.TimeSource

/**
 * The purpose of this ViewModel is to serve the club detail screen. It loads everything from the
 * club's ID alone ([load]), so the screen can open from anywhere.
 */
class ClubDetailsViewModel(
    private val getClubDetails: GetClubDetailsUseCase,
    private val getActiveSession: GetActiveSessionUseCase,
    private val getClubMembers: GetClubMembersUseCase,
    private val getCurrentMember: GetCurrentMemberUseCase,
    private val getSignedInUserId: GetSignedInUserIdUseCase,
    private val searchBooksUseCase: SearchBooksUseCase,
    private val registerBookUseCase: RegisterBookUseCase,
    private val updateClubUseCase: UpdateClubUseCase,
    private val updateJoinPolicyUseCase: UpdateJoinPolicyUseCase,
    private val rotateInviteLinkUseCase: RotateInviteLinkUseCase,
    private val deleteClubUseCase: DeleteClubUseCase,
    private val createSessionUseCase: CreateSessionUseCase,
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

    /**
     * Opens [clubId]. Opening the club that's already loaded (or loading) does nothing, so the
     * screen can call this every time it appears; a club that failed to load loads again.
     */
    fun load(clubId: String) {
        val alreadyOpen = clubId == currentClubId &&
            (currentState.currentClubDetails != null || loadClubDataJob?.isActive == true)
        if (alreadyOpen) return
        loadClub(clubId, forceRefresh = false, isReload = false)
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
                    it.copy(isLoading = true, error = null)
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

            // Launch all UseCase calls in parallel
            val deferredDetails = async { getClubDetails(clubId, forceRefresh) }
            val deferredSession = async { getActiveSession(clubId, forceRefresh) }
            val deferredMembers = async { getClubMembers(clubId, forceRefresh) }
            // Independent of the club roster fetch above on purpose — see
            // GetCurrentMemberUseCase's doc for why this can't just be read off `members`.
            val deferredMe = getSignedInUserId()?.let { uid -> async { getCurrentMember(uid, forceRefresh) } }

            // Await all results
            val detailsResult = deferredDetails.await()
            val sessionResult = deferredSession.await()
            val membersResult = deferredMembers.await()

            // Own progress depends on the session being known; failures are
            // non-blocking (the progress row simply stays empty, like the web app)
            val ownProgress = sessionResult.getOrNull()?.let { session ->
                getSessionProgressUseCase(session.sessionId, session.book.pageCount).getOrNull()
            }

            // Like ownProgress, a failure here is non-blocking — membership-gated actions
            // simply stay hidden rather than the whole club screen erroring out over it.
            val me = deferredMe?.await()?.getOrNull()
            val currentMemberId = me?.id

            // Aggregate errors
            val errors = listOfNotNull(
                detailsResult.exceptionOrNull()?.toDisplayError(),
                sessionResult.exceptionOrNull()?.toDisplayError(),
                membersResult.exceptionOrNull()?.toDisplayError()
            )
            val error = when {
                errors.isEmpty() -> null
                errors.distinct().size == 1 -> errors.first() // All errors are identical
                else -> DisplayError("Multiple things went wrong. Please try again.")
            }
            error?.let { e ->
                Bark.e("Failed to fetch club details (ID: $clubId). ${if (keepContent) "Keeping what's on screen." else "Showing error."}", Exception(e.message))
            } ?: Bark.i("Successfully loaded club details (ID: $clubId)")
            Bark.d("Club load took ${loadStart.elapsedNow().inWholeMilliseconds} ms (ID: $clubId, forceRefresh=$forceRefresh)")

            if (currentClubId != clubId) return@launch

            // The signed-in member's role: from the freshly-fetched roster when it lists them, so
            // a role change (e.g. ownership transfer) shows right after the refresh; otherwise from
            // their own membership in this club.
            val members = membersResult.getOrNull() ?: if (keepContent) currentState.members else emptyList()
            val role = currentMemberId?.let { id -> members.find { it.memberId == id }?.role }
                ?: me?.clubs?.find { it.id == clubId }?.role

            // Update state with all results. When keeping content, each piece only changes if its
            // fetch succeeded (a successful "no active session" is still a change).
            updateState {
                it.copy(
                    isLoading = false,
                    error = if (keepContent) null else error,
                    currentClubDetails = detailsResult.getOrNull() ?: if (keepContent) it.currentClubDetails else null,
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
        launchMutation("Club name updated", closingSheet = ClubDetailsSheet.EditClub) {
            updateClubUseCase(UpdateClubUseCase.Params(clubId, newName), role)
        }
    }

    /**
     * Deletes the current club. Unlike other mutations, this doesn't go through
     * [launchMutation] — refreshing a club that was just deleted would just error out.
     * Instead it signals [ClubDetailsState.deletedClubId] so the UI navigates back out of
     * the now-gone club's detail screen. The Clubs list confirms the delete once it's back
     * ([ClubsViewModel.onClubDeleted]).
     */
    fun onDeleteClub() {
        onDismissModal()
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            deleteClubUseCase(DeleteClubUseCase.Params(clubId), role)
                .onSuccess {
                    updateState { it.copy(isOperationInProgress = false, deletedClubId = clubId) }
                    onDismissModal()
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Delete club. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    fun onConsumeDeletedClubId() {
        updateState { it.copy(deletedClubId = null) }
    }

    fun onConsumeLeftClubId() {
        updateState { it.copy(leftClubId = null) }
    }

    /**
     * Toggles the club's join policy (invite link on/off). Owner-only.
     *
     * [joinPolicy]/[com.ivangarzab.kluvs.clubs.presentation.ClubDetails.inviteToken] are
     * never cached locally, so this triggers a force refresh on success like any other
     * mutation via [launchMutation] — the share sheet should also force-refresh on open
     * to avoid showing stale (absent) invite data from a cache hit.
     */
    fun onUpdateJoinPolicy(joinPolicy: JoinPolicy) {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation("Join policy updated") {
            updateJoinPolicyUseCase(UpdateJoinPolicyUseCase.Params(clubId, joinPolicy), role)
        }
    }

    /** Rotates the club's active invite token. Owner-only. See [RotateInviteLinkUseCase]. */
    fun onRotateInviteLink() {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation("Invite link rotated") {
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
        updateState { it.copy(bookSearchQuery = query) }
    }

    /** Searches for books matching [query]; a blank query just clears any prior results. */
    fun onSearchBooks(query: String) {
        if (query.isBlank()) {
            updateState { it.copy(bookSearchResults = emptyList(), bookSearchError = null, isSearchingBooks = false) }
            return
        }
        viewModelScope.launch {
            updateState { it.copy(isSearchingBooks = true, bookSearchError = null) }
            searchBooksUseCase(query)
                .onSuccess { result ->
                    updateState { it.copy(isSearchingBooks = false, bookSearchResults = result.books) }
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
     * Selects a book from search results and registers it with the backend to obtain a
     * real, server-assigned ID — registration is unconditional (idempotent upsert) on every
     * selection, matching web's `BookSearchInput`, not just for not-yet-registered books.
     */
    fun onSelectBook(book: Book) {
        viewModelScope.launch {
            updateState { it.copy(isRegisteringBook = true) }
            registerBookUseCase(book)
                .onSuccess { registered ->
                    updateState {
                        it.copy(
                            isRegisteringBook = false,
                            selectedBook = registered,
                            bookSearchResults = emptyList(),
                            bookSearchQuery = registered.title
                        )
                    }
                }
                .onFailure { error ->
                    Bark.e("Book registration failed. Please retry.", error)
                    updateState {
                        it.copy(isRegisteringBook = false, bookSearchError = error.toDisplayMessage())
                    }
                }
        }
    }

    /** Clears the selected book, returning the Create Session sheet's book field to search mode. */
    fun onClearSelectedBook() {
        updateState { it.copy(selectedBook = null, bookSearchQuery = "", bookSearchResults = emptyList()) }
    }

    /** Resets book-search state; call when the Create Session sheet opens and when it closes. */
    fun onResetBookSearch() {
        updateState {
            it.copy(
                bookSearchQuery = "",
                bookSearchResults = emptyList(),
                isSearchingBooks = false,
                bookSearchError = null,
                selectedBook = null,
                isRegisteringBook = false
            )
        }
    }

    fun onCreateSession(book: Book, dueDate: LocalDateTime?) {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation("Session created", closingSheet = ClubDetailsSheet.CreateSession) {
            createSessionUseCase(CreateSessionUseCase.Params(clubId, book, dueDate), role)
        }
    }

    fun onUpdateSession(book: Book?, dueDate: LocalDateTime?) {
        val role = currentState.userRole ?: return
        val sessionId = currentState.activeSession?.sessionId ?: return
        launchMutation("Session updated", closingSheet = ClubDetailsSheet.EditSession) {
            updateSessionUseCase(UpdateSessionUseCase.Params(sessionId, book, dueDate), role)
        }
    }

    fun onDeleteSession() {
        val role = currentState.userRole ?: return
        val sessionId = currentState.activeSession?.sessionId ?: return
        launchMutation("Session deleted") {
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
                    pageCount = session.book.pageCount,
                    type = type,
                    currentPage = currentPage,
                    percentComplete = percentComplete,
                    markFinished = markFinished
                )
            )
                .onSuccess { updated ->
                    updateState {
                        it.copy(
                            isOperationInProgress = false,
                            ownProgress = updated
                        )
                    }
                    send(ScreenEffect.ShowSnackbar.success("Progress updated"))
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
                    val message = when (credited) {
                        null -> "Session ended"
                        1 -> "Session ended — 1 member credited"
                        else -> "Session ended — $credited members credited"
                    }
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.success(message))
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
                    send(ScreenEffect.ShowSnackbar.success(if (isReading) "Joined this read" else "Opted out"))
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
            "Discussion created",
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
            "Discussion updated",
            refreshFromCache = true,
            closingSheet = ClubDetailsSheet.EditDiscussion(discussionId)
        ) {
            updateDiscussionUseCase(UpdateDiscussionUseCase.Params(discussionId, title, location, date), role)
        }
    }

    /**
     * The Discussion screen deleted a discussion and closed, landing back here. The delete already
     * dropped it from the cache, so reload from there, then confirm once the timeline shows it gone.
     */
    fun onDiscussionDeleted() {
        viewModelScope.launch {
            refresh(forceRefresh = false)
            loadClubDataJob?.join()
            send(ScreenEffect.ShowSnackbar.success("Discussion deleted"))
        }
    }

    fun onDeleteDiscussion(discussionId: String) {
        onDismissModal()
        val role = currentState.userRole ?: return
        currentState.activeSession ?: return
        launchMutation("Discussion deleted", refreshFromCache = true) {
            deleteDiscussionUseCase(DeleteDiscussionUseCase.Params(discussionId), role)
        }
    }

    // -------------------------------------------------------------------------
    // Member operations
    // -------------------------------------------------------------------------

    fun onUpdateMemberRole(memberId: String, currentMemberId: String, newRole: Role) {
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation("Member role updated", closingSheet = ClubDetailsSheet.ChangeRole(memberId)) {
            updateMemberRoleUseCase(UpdateMemberRoleUseCase.Params(memberId, clubId, currentMemberId, newRole), role)
        }
    }

    fun onRemoveMember(memberId: String, currentMemberId: String) {
        onDismissModal()
        val role = currentState.userRole ?: return
        val clubId = currentClubId ?: return
        launchMutation("Member removed") {
            removeMemberUseCase(RemoveMemberUseCase.Params(memberId, clubId, currentMemberId), role)
        }
    }

    /**
     * Removes the signed-in member from the current club. Unlike other mutations, this doesn't
     * go through [launchMutation] — refreshing a club just left would just error out. Instead it
     * signals [ClubDetailsState.leftClubId] so the UI navigates back out of the now-departed
     * club's detail screen, mirroring [onDeleteClub]; the Clubs list confirms it
     * ([ClubsViewModel.onClubLeft]).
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
                    updateState { it.copy(isOperationInProgress = false, leftClubId = clubId) }
                    onDismissModal()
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
        launchMutation("Ownership transferred") {
            transferOwnershipUseCase(TransferOwnershipUseCase.Params(currentMemberId, newOwnerId, clubId), role)
        }
    }

    // -------------------------------------------------------------------------
    // Modals
    // -------------------------------------------------------------------------

    /** Create Session always opens with a fresh book search. */
    override fun onModalOpened(modal: ClubDetailsModal) {
        if (modal == ClubDetailsSheet.CreateSession) onResetBookSearch()
    }

    /** Create Session leaves no book search behind, however it closed. */
    override fun onModalClosed(modal: ClubDetailsModal) {
        if (modal == ClubDetailsSheet.CreateSession) onResetBookSearch()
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
        successMessage: String,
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
                    send(ScreenEffect.ShowSnackbar.success(successMessage))
                    closingSheet?.let { closeModal(ifShowing = it) }
                    refresh(forceRefresh = !refreshFromCache)
                    loadClubDataJob?.join()
                    updateState { it.copy(isOperationInProgress = false) }
                }
                .onFailure { error ->
                    Bark.e("Operation failed: $successMessage. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }
}
