package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.clubs.domain.BoardPostAction
import com.ivangarzab.kluvs.clubs.domain.BoardPostRules
import com.ivangarzab.kluvs.clubs.domain.ClearAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.ClearReadyUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetBoardPageUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCachedDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCurrentMemberUseCase
import com.ivangarzab.kluvs.clubs.domain.GetDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.SaveDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.SetAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.SetReadyUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.notifications.domain.RecordNotificationPermissionAnswerUseCase
import com.ivangarzab.kluvs.notifications.domain.SnoozeNotificationPromptUseCase
import com.ivangarzab.kluvs.notifications.domain.ShouldPromptForNotificationsUseCase
import com.ivangarzab.kluvs.data.domain.GetAvatarUrlUseCase
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AttendanceResponse
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.BoardFeedPage
import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.BoardPostKind
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.DiscussionNote
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.util.toDisplayText
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** `component.input-field.autosave-delay`: the pause in typing before My Notes saves itself. */
internal const val AUTOSAVE_DELAY_MS = 1_000L

/** How long a failed My Notes save waits before it tries again. */
internal const val AUTOSAVE_RETRY_DELAY_MS = 5_000L

/**
 * The purpose of this ViewModel is to serve the Discussion screen: one discussion's header,
 * attendance and the member's private notes, loaded with a single `GET /discussion`. A detail
 * that's cached is shown at once, and refreshed in the background when it's stale.
 *
 * The Board (posts and Ready entries) loads in parallel from `GET /board-post`, a page at a time,
 * and is never cached: the header and attendance never wait for it.
 *
 * It needs only a discussion ID, so the screen opens from any list of discussions. For My Notes it
 * decides only when to save (a pause in typing, focus lost, the screen closing, a retry) and shows
 * the status; [saveDiscussionNote] decides what a save does.
 *
 * @param appScope outlives this ViewModel. Saves run in it, so the one made when the screen closes
 *        still finishes after [viewModelScope] is cancelled.
 */
@OptIn(ExperimentalTime::class)
class DiscussionDetailsViewModel(
    private val getDiscussionDetail: GetDiscussionDetailUseCase,
    private val getCachedDiscussionDetail: GetCachedDiscussionDetailUseCase,
    private val getClubMembers: GetClubMembersUseCase,
    private val getSignedInUserId: GetSignedInUserIdUseCase,
    private val getCurrentMember: GetCurrentMemberUseCase,
    private val setAttendanceUseCase: SetAttendanceUseCase,
    private val clearAttendanceUseCase: ClearAttendanceUseCase,
    private val updateDiscussionUseCase: UpdateDiscussionUseCase,
    private val deleteDiscussionUseCase: DeleteDiscussionUseCase,
    private val saveDiscussionNote: SaveDiscussionNoteUseCase,
    private val getBoardPage: GetBoardPageUseCase,
    private val createBoardPost: CreateBoardPostUseCase,
    private val updateBoardPost: UpdateBoardPostUseCase,
    private val deleteBoardPost: DeleteBoardPostUseCase,
    private val setReady: SetReadyUseCase,
    private val clearReady: ClearReadyUseCase,
    private val getAvatarUrl: GetAvatarUrlUseCase,
    private val shouldPromptForNotifications: ShouldPromptForNotificationsUseCase,
    private val snoozeNotificationPrompt: SnoozeNotificationPromptUseCase,
    private val recordNotificationPermissionAnswer: RecordNotificationPermissionAnswerUseCase,
    private val appScope: CoroutineScope,
) : BaseViewModel<DiscussionDetailsState, DiscussionDetailsModal>(DiscussionDetailsState()) {

    /**
     * What the last `GET /discussion` returned that the screen doesn't show as is: the inputs for
     * role checks, header rebuilds, patching attendance in place, and telling typed-but-unsaved
     * My Notes text apart from the [savedNote].
     */
    private data class LoadedDiscussion(
        val role: Role,
        val bookTitle: String,
        val roster: AttendanceRoster,
        val members: Map<String, MemberListItemInfo>,
        val myMemberId: String?,
        val savedNote: DiscussionNote?,
    )

    private var discussionId: String? = null
    private var loaded: LoadedDiscussion? = null
    private var isSettingAttendance = false
    /** The Board's entries as loaded; [DiscussionDetailsState.posts] is built from these and [loaded]. */
    private var boardPosts: List<BoardPost> = emptyList()
    private var boardJob: Job? = null
    private var loadMoreJob: Job? = null
    private var isSettingReady = false
    /** Deleted here or gone on the server: My Notes never saves again. */
    private var isGone = false
    private var loadJob: Job? = null

    // When My Notes saves; what a save does is [saveDiscussionNote]'s job.
    private var debounceJob: Job? = null
    private var retryJob: Job? = null

    /** Loads the discussion. Calling it again for the same discussion does nothing; refresh with [onRefresh]. */
    fun load(discussionId: String) {
        if (this.discussionId == discussionId) return
        this.discussionId = discussionId
        fetch(discussionId, forceRefresh = false)
        fetchBoard(discussionId)
    }

    /**
     * Pull to refresh: calls `GET /discussion` and the Board's first page again, and keeps what's
     * on screen meanwhile.
     */
    fun onRefresh() {
        val id = discussionId ?: return
        fetch(id, forceRefresh = true)
        fetchBoard(id)
    }

    /** @param showsRefreshing whether a forced refresh shows the pull-to-refresh indicator. */
    private fun fetch(id: String, forceRefresh: Boolean, showsRefreshing: Boolean = forceRefresh) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (currentState.header == null) {
                updateState { it.copy(isLoading = true, error = null) }
                // Opened before: show it from the cache while the refresh below runs, or not at all
                getCachedDiscussionDetail(id)?.let { cached -> onDetailLoaded(cached, fromCache = true) }
            } else if (showsRefreshing) {
                updateState { it.copy(isRefreshing = true) }
            }

            getDiscussionDetail(id, forceRefresh)
                .onSuccess { detail -> onDetailLoaded(detail, fromCache = false) }
                .onFailure { error ->
                    Bark.e("Failed to load discussion (ID: $id).", error)
                    when {
                        error.toAppError() is AppError.NotFound -> {
                            stopSaving()
                            updateState { it.copy(isLoading = false, isRefreshing = false) }
                            // Gone on the server: leave, with no confirmation
                            back()
                        }
                        // Content is already on screen: keep it and report the failure
                        currentState.attendance != null && error.toAppError() !is AppError.Forbidden -> {
                            updateState { it.copy(isRefreshing = false) }
                            send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                        }
                        else -> updateState {
                            it.copy(isLoading = false, isRefreshing = false, error = error.toDisplayError())
                        }
                    }
                }
        }
    }

    /**
     * Shows [detail]. One from the cache takes the club's members from the cache too, so it
     * paints without waiting on the network.
     */
    private suspend fun onDetailLoaded(detail: DiscussionDetail, fromCache: Boolean) {
        // Avatars and handles are a nicety: without the club's members the roster shows names only.
        val clubMembers = if (fromCache) {
            getClubMembers.cached(detail.clubId).orEmpty()
        } else {
            getClubMembers(detail.clubId).getOrNull().orEmpty()
        }.map { it.toMemberListItemInfo(getAvatarUrl::invoke) }
        val userId = getSignedInUserId()
        val loaded = LoadedDiscussion(
            role = detail.myRole,
            bookTitle = detail.book.title,
            roster = detail.attendance,
            members = clubMembers.associateBy { it.memberId },
            // A club fetched from the server lists its members without their user IDs
            myMemberId = clubMembers.find { userId != null && it.userId == userId }?.memberId
                ?: detail.myNote?.memberId
                ?: userId?.let { getCurrentMember(it).getOrNull()?.id },
            savedNote = detail.myNote,
        )
        // Never replace what the member is typing with the server's copy
        val keepsTypedText = isNoteUnsaved(currentState.note, this.loaded?.savedNote)
        this.loaded = loaded
        updateState {
            it.copy(
                posts = boardInfo(),
                me = loaded.myMemberId?.let { id -> loaded.members[id] }?.toAuthorInfo(),
                isLoading = false,
                isRefreshing = false,
                error = null,
                header = detail.discussion.toHeader(detail.book.title),
                attendance = loaded.attendanceInfo(),
                canManage = detail.myRole == Role.OWNER || detail.myRole == Role.ADMIN,
                note = if (keepsTypedText) it.note else detail.myNote?.content.orEmpty()
            )
        }
    }

    /**
     * A change made while a load is running would be overwritten by that load's older response, so
     * the load starts over. It then reads the cache, which the change was already written through to.
     */
    private fun reloadIfLoading() {
        val id = discussionId ?: return
        if (loadJob?.isActive == true) fetch(id, forceRefresh = false)
    }

    // -------------------------------------------------------------------------
    // Board
    // -------------------------------------------------------------------------

    /** The Board's section-level error: Retry loads its first page again. */
    fun onRetryBoard() {
        val id = discussionId ?: return
        fetchBoard(id)
    }

    /**
     * Loads the Board's first page, replacing what's loaded. With entries already on screen (a pull
     * to refresh) they stay up meanwhile, and a failure only shows a snackbar.
     */
    private fun fetchBoard(id: String) {
        boardJob?.cancel()
        loadMoreJob?.cancel()
        boardJob = viewModelScope.launch {
            val hasContent = !currentState.isLoadingBoard && currentState.boardError == null
            updateState {
                if (hasContent) it.copy(isLoadingMore = false)
                else it.copy(isLoadingBoard = true, boardError = null, isLoadingMore = false)
            }
            getBoardPage(GetBoardPageUseCase.Params(discussionId = id))
                .onSuccess { page ->
                    boardPosts = page.posts
                    updateState {
                        it.copy(
                            posts = boardInfo(),
                            nextCursor = page.nextCursor,
                            myReady = page.myReady,
                            isLoadingBoard = false,
                            boardError = null,
                            // A load or refresh never animates its entries in or out
                            enteringPostIds = emptySet(),
                            leavingPostIds = emptySet()
                        )
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to load the Board (Discussion ID: $id).", error)
                    if (hasContent) {
                        send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                    } else {
                        updateState { it.copy(isLoadingBoard = false, boardError = error.toDisplayError()) }
                    }
                }
        }
    }

    /** The end of the feed is near: loads the next page, unless it's loading or there's none. */
    fun onLoadMoreBoard() {
        val id = discussionId ?: return
        val cursor = currentState.nextCursor ?: return
        // A first-page load (or refresh) replaces the feed: a page from the old cursor would be stale
        if (currentState.isLoadingBoard || currentState.isLoadingMore || boardJob?.isActive == true) return
        loadMoreJob = viewModelScope.launch {
            updateState { it.copy(isLoadingMore = true) }
            getBoardPage(GetBoardPageUseCase.Params(discussionId = id, cursor = cursor))
                .onSuccess { page: BoardFeedPage ->
                    boardPosts = (boardPosts + page.posts).distinctBy { it.id }
                    updateState {
                        it.copy(posts = boardInfo(), nextCursor = page.nextCursor, isLoadingMore = false)
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to load the next Board page (Discussion ID: $id).", error)
                    updateState { it.copy(isLoadingMore = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /**
     * Posts the composer's text: a new post from [DiscussionDetailsSheet.ComposePost], or the
     * edited one from [DiscussionDetailsSheet.EditPost]. A new post goes at the top (animating in)
     * and clears the draft; an edited one is replaced in place. Then the sheet closes. A failure
     * keeps the sheet and its text.
     */
    fun onSubmitPost(content: String, hasSpoilers: Boolean) {
        val id = discussionId ?: return
        val sheet = currentModal
        if (sheet != DiscussionDetailsSheet.ComposePost && sheet !is DiscussionDetailsSheet.EditPost) return
        // The sheet stays open while posting, so ignore a second tap on Post
        if (currentState.isOperationInProgress) return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            val result = if (sheet is DiscussionDetailsSheet.EditPost) {
                updateBoardPost(UpdateBoardPostUseCase.Params(sheet.postId, content, hasSpoilers))
            } else {
                createBoardPost(CreateBoardPostUseCase.Params(id, content, hasSpoilers))
            }
            result
                .onSuccess { post ->
                    if (sheet is DiscussionDetailsSheet.EditPost) {
                        boardPosts = boardPosts.map { if (it.id == post.id) post else it }
                        updateState { it.copy(isOperationInProgress = false, posts = boardInfo()) }
                    } else {
                        boardPosts = listOf(post) + boardPosts.filterNot { it.id == post.id }
                        updateState {
                            it.copy(
                                isOperationInProgress = false,
                                posts = boardInfo(),
                                enteringPostIds = it.enteringPostIds + post.id,
                                postDraft = "",
                                postDraftHasSpoilers = false
                            )
                        }
                    }
                    closeModal(ifShowing = sheet)
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Submit Board post. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /**
     * The composer is closing (Close, swipe down, back, a tap outside) with [content] and
     * [hasSpoilers] in it. It never asks first: a new post's text and switch are kept as the draft
     * the composer reopens with, and an edit is simply dropped, leaving that draft alone.
     */
    fun onCloseComposer(content: String, hasSpoilers: Boolean) {
        if (currentModal == DiscussionDetailsSheet.ComposePost) {
            updateState { it.copy(postDraft = content, postDraftHasSpoilers = hasSpoilers) }
        }
        onDismissModal()
    }

    /**
     * Deletes the post that [DiscussionDetailsDialog.DeletePost] asked about, then removes it from
     * the feed. It's marked as leaving before the call, so it animates out once gone.
     */
    fun onDeletePost() {
        val dialog = currentModal as? DiscussionDetailsDialog.DeletePost ?: return
        onDismissModal()
        viewModelScope.launch {
            updateState {
                it.copy(isOperationInProgress = true, leavingPostIds = it.leavingPostIds + dialog.postId)
            }
            deleteBoardPost(dialog.postId)
                .onSuccess { removePost(dialog.postId) }
                .onFailure { error ->
                    Bark.e("Operation failed: Delete Board post. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    // Already gone on the server: it goes from the feed too
                    if (error.toAppError() is AppError.NotFound) {
                        removePost(dialog.postId)
                    } else {
                        updateState { it.copy(leavingPostIds = it.leavingPostIds - dialog.postId) }
                        send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                    }
                }
        }
    }

    private fun removePost(postId: String) {
        boardPosts = boardPosts.filterNot { it.id == postId }
        updateState {
            it.copy(
                isOperationInProgress = false,
                posts = boardInfo(),
                revealedSpoilerIds = it.revealedSpoilerIds - postId,
                expandedPostIds = it.expandedPostIds - postId
            )
        }
    }

    /**
     * The Ready pill: on adds the member's Ready entry at the top of the feed, off removes it; both
     * animate. A 409 means the discussion just started: it reloads the discussion, which hides the
     * Ready row, and leaves the entry as it was.
     */
    fun onToggleReady() {
        val id = discussionId ?: return
        if (isSettingReady) return
        isSettingReady = true
        val turningOn = !currentState.myReady
        val myMemberId = loaded?.myMemberId
        val myReadyIds = boardPosts
            .filter { it.kind == BoardPostKind.READY && it.author.memberId == myMemberId }
            .map { it.id }
            .toSet()
        viewModelScope.launch {
            val result = if (turningOn) {
                setReady(id).map { entry ->
                    boardPosts = listOf(entry) + boardPosts.filterNot { it.id == entry.id }
                    setOf(entry.id)
                }
            } else {
                // Marked before the call so the entry can animate out once gone
                updateState { it.copy(leavingPostIds = it.leavingPostIds + myReadyIds) }
                clearReady(id).map {
                    boardPosts = boardPosts.filterNot { it.id in myReadyIds }
                    emptySet<String>()
                }
            }
            isSettingReady = false
            result
                .onSuccess { added ->
                    updateState {
                        it.copy(
                            myReady = turningOn,
                            posts = boardInfo(),
                            enteringPostIds = it.enteringPostIds + added
                        )
                    }
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Set ready. ${error.message}", error)
                    updateState { it.copy(leavingPostIds = it.leavingPostIds - myReadyIds) }
                    if (error.toAppError() is AppError.Conflict) {
                        fetch(id, forceRefresh = true, showsRefreshing = false)
                    } else {
                        send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                    }
                }
        }
    }

    /** The reader tapped a spoiler cover: the post shows, for this reader and this visit only. */
    fun onRevealSpoiler(postId: String) {
        updateState { it.copy(revealedSpoilerIds = it.revealedSpoilerIds + postId) }
    }

    /** "Hide" on a revealed spoiler post: covers it again. */
    fun onHideSpoiler(postId: String) {
        updateState { it.copy(revealedSpoilerIds = it.revealedSpoilerIds - postId) }
    }

    /** "Read more" on a long post: expands it in place. There is no collapsing back. */
    fun onExpandPost(postId: String) {
        updateState { it.copy(expandedPostIds = it.expandedPostIds + postId) }
    }

    // -------------------------------------------------------------------------
    // Attendance
    // -------------------------------------------------------------------------

    /**
     * Sets the member's RSVP, or clears it when [status] is the one already selected. On success
     * the attendance on screen is patched in place, without reloading the discussion.
     */
    fun onSetAttendance(status: AttendanceStatus) {
        val id = discussionId ?: return
        val current = loaded?.roster ?: return
        val memberId = loaded?.myMemberId
        if (isSettingAttendance) return
        isSettingAttendance = true
        val isClearing = current.myStatus == status
        viewModelScope.launch {
            val result: Result<AttendanceStatus?> = if (isClearing) {
                clearAttendanceUseCase(id, memberId).map { null }
            } else {
                setAttendanceUseCase(SetAttendanceUseCase.Params(id, status, memberId))
            }
            isSettingAttendance = false
            result
                .onSuccess { newStatus ->
                    patchMyAttendance(newStatus)
                    reloadIfLoading()
                    if (newStatus != null) promptForNotificationsIfDue()
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Set attendance. ${error.message}", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /**
     * Right after an RSVP, offers notifications when [shouldPromptForNotifications] says so. Never
     * replaces a modal the user opened meanwhile.
     */
    private fun promptForNotificationsIfDue() {
        viewModelScope.launch {
            if (shouldPromptForNotifications() && currentModal == null) {
                onOpenModal(DiscussionDetailsDialog.NotificationPrompt)
            }
        }
    }

    /**
     * "Yes" on the notification pre-prompt: the platform goes on to the system permission prompt,
     * whose answer keeps the pre-prompt from showing again.
     */
    fun onAcceptNotificationPrompt() {
        onDismissModal()
    }

    /**
     * "Not now" on the notification pre-prompt, or closing it: it holds off for a while. Saved in
     * [appScope], so it holds even if the screen closes meanwhile.
     */
    fun onDeclineNotificationPrompt() {
        onDismissModal()
        appScope.launch { snoozeNotificationPrompt() }
    }

    /**
     * The member answered the system notification prompt that "Yes" led to. Runs in [appScope],
     * so a grant still registers the device's push token if the screen closes meanwhile.
     */
    fun onNotificationPermissionAnswered(granted: Boolean) {
        appScope.launch { recordNotificationPermissionAnswer(granted) }
    }

    /** Sets `my_status` and adds, updates or removes the member's own entry in the responses. */
    private fun patchMyAttendance(newStatus: AttendanceStatus?) {
        val loaded = loaded ?: return
        val current = loaded.roster
        val memberId = loaded.myMemberId
        val responses = if (memberId == null) {
            current.responses
        } else {
            val mine = current.responses.find { it.memberId == memberId }
            val others = current.responses.filterNot { it.memberId == memberId }
            if (newStatus == null) {
                others
            } else {
                others + AttendanceResponse(
                    memberId = memberId,
                    name = mine?.name ?: loaded.members[memberId]?.name,
                    status = newStatus
                )
            }
        }
        val patched = loaded.copy(roster = current.copy(myStatus = newStatus, responses = responses))
        this.loaded = patched
        updateState { it.copy(attendance = patched.attendanceInfo()) }
    }

    // -------------------------------------------------------------------------
    // My Notes autosave
    // -------------------------------------------------------------------------

    /** The member typed in My Notes: it saves after a pause in typing. */
    fun onNoteChange(text: String) {
        updateState { it.copy(note = text) }
        retryJob?.cancel()
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MS)
            launchSave()
        }
    }

    /** My Notes lost focus: save now instead of waiting for the pause. */
    fun onNoteFocusLost() {
        debounceJob?.cancel()
        launchSave()
    }

    /** Leaving the screen saves whatever is unsaved; the save outlives this ViewModel. */
    override fun onCleared() {
        debounceJob?.cancel()
        retryJob?.cancel()
        launchSave()
        super.onCleared()
    }

    /**
     * Saves the field's current text in [appScope]. A failure shows [NoteSaveStatus.Failed] and
     * retries while the screen is open; the retry timer runs in [viewModelScope], so a save that
     * fails after the screen closed isn't retried.
     */
    private fun launchSave() {
        val id = discussionId ?: return
        if (isGone) return
        appScope.launch {
            val content = currentState.note
            val before = currentState.noteStatus
            if (isNoteUnsaved(content, loaded?.savedNote)) {
                updateState { it.copy(noteStatus = NoteSaveStatus.Saving) }
            }
            saveDiscussionNote(SaveDiscussionNoteUseCase.Params(id, content))
                .onSuccess { outcome ->
                    when (outcome) {
                        is SaveDiscussionNoteUseCase.Outcome.Saved -> {
                            loaded = loaded?.copy(savedNote = outcome.note)
                            updateState {
                                it.copy(noteStatus = NoteSaveStatus.Saved(Clock.System.now().toEpochMilliseconds()))
                            }
                            reloadIfLoading()
                        }
                        // Nothing to save: a Failed status is resolved, anything else stays as it was
                        SaveDiscussionNoteUseCase.Outcome.Unchanged -> updateState {
                            it.copy(noteStatus = if (before == NoteSaveStatus.Failed) NoteSaveStatus.Idle else before)
                        }
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to save discussion note (Discussion ID: $id). Retrying.", error)
                    updateState { it.copy(noteStatus = NoteSaveStatus.Failed) }
                    scheduleRetry()
                }
        }
    }

    private fun scheduleRetry() {
        retryJob?.cancel()
        retryJob = viewModelScope.launch {
            delay(AUTOSAVE_RETRY_DELAY_MS)
            launchSave()
        }
    }

    private fun stopSaving() {
        isGone = true
        debounceJob?.cancel()
        retryJob?.cancel()
    }

    /** Whether [text] differs from what's saved. Blank text with no note saved is nothing to save. */
    private fun isNoteUnsaved(text: String, saved: DiscussionNote?): Boolean =
        if (text.isBlank()) saved != null else text != saved?.content

    // -------------------------------------------------------------------------
    // Admin actions
    // -------------------------------------------------------------------------

    fun onUpdateDiscussion(title: String?, location: String?, date: LocalDateTime?) {
        val id = discussionId ?: return
        val loaded = loaded ?: return
        // The sheet stays open while saving, so ignore a second tap on Save
        if (currentState.isOperationInProgress) return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            updateDiscussionUseCase(UpdateDiscussionUseCase.Params(id, title, location, date), loaded.role)
                .onSuccess { discussion ->
                    updateState {
                        it.copy(
                            isOperationInProgress = false,
                            header = discussion.toHeader(loaded.bookTitle)
                        )
                    }
                    closeModal(ifShowing = DiscussionDetailsSheet.EditDiscussion)
                    send(ScreenEffect.ShowSnackbar.success(TextKey.DiscussionUpdated))
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Update discussion. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /** Deletes the discussion, confirms it, and leaves its now-gone screen. */
    fun onDeleteDiscussion() {
        onDismissModal()
        val id = discussionId ?: return
        val role = loaded?.role ?: return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            deleteDiscussionUseCase(DeleteDiscussionUseCase.Params(id), role)
                .onSuccess {
                    stopSaving()
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.success(TextKey.DiscussionDeleted))
                    back()
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Delete discussion. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    // -------------------------------------------------------------------------
    // Mapping
    // -------------------------------------------------------------------------

    private fun Discussion.toHeader(bookTitle: String): DiscussionHeaderInfo {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        return DiscussionHeaderInfo(
            discussionId = id,
            title = title,
            formattedDate = date.toDisplayText(DateTimeFormat.FULL),
            rawDate = date,
            location = location?.takeIf { it.isNotBlank() },
            bookTitle = bookTitle,
            isPast = date < now
        )
    }

    /** The Board's entries for the screen, with what the member may do to each. */
    private fun boardInfo(): List<BoardPostInfo> {
        val myMemberId = loaded?.myMemberId
        val role = loaded?.role
        return boardPosts.map { post ->
            val actions = BoardPostRules.actionsFor(post, myMemberId, role)
            val member = loaded?.members?.get(post.author.memberId)
            BoardPostInfo(
                id = post.id,
                kind = post.kind,
                author = BoardAuthorInfo(
                    memberId = post.author.memberId,
                    name = post.author.name,
                    handle = post.author.handle.takeIf { it.isNotBlank() },
                    avatarUrl = member?.avatarUrl ?: getAvatarUrl(post.author.avatarPath)
                ),
                content = post.content,
                hasSpoilers = post.hasSpoilers,
                createdAtEpochMillis = post.createdAt?.toInstant(TimeZone.UTC)?.toEpochMilliseconds(),
                isEdited = post.editedAt != null,
                isMine = myMemberId != null && post.author.memberId == myMemberId,
                canEdit = BoardPostAction.EDIT in actions,
                canDelete = BoardPostAction.DELETE in actions
            )
        }
    }

    private fun MemberListItemInfo.toAuthorInfo() = BoardAuthorInfo(
        memberId = memberId,
        name = name,
        handle = handle.takeIf { it.isNotBlank() },
        avatarUrl = avatarUrl
    )

    private fun LoadedDiscussion.attendanceInfo(): DiscussionAttendanceInfo {
        val attendees = roster.responses.map { response ->
            val member = members[response.memberId]
            AttendeeInfo(
                memberId = response.memberId,
                name = member?.name ?: response.name.orEmpty(),
                handle = member?.handle?.takeIf { it.isNotBlank() },
                avatarUrl = member?.avatarUrl,
                status = response.status,
                isMe = response.memberId == myMemberId
            )
        }.sortedWith(compareByDescending<AttendeeInfo> { it.isMe }.thenBy { it.name.lowercase() })
        return DiscussionAttendanceInfo(myStatus = roster.myStatus, attendees = attendees)
    }
}
