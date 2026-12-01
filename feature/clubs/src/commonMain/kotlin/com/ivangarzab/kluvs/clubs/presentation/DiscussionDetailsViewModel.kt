package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.clubs.domain.ClearAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCachedDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.GetDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.SaveDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.SetAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AttendanceResponse
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.DiscussionNote
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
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
    private val setAttendanceUseCase: SetAttendanceUseCase,
    private val clearAttendanceUseCase: ClearAttendanceUseCase,
    private val updateDiscussionUseCase: UpdateDiscussionUseCase,
    private val deleteDiscussionUseCase: DeleteDiscussionUseCase,
    private val saveDiscussionNote: SaveDiscussionNoteUseCase,
    private val formatDateTime: FormatDateTimeUseCase,
    private val appScope: CoroutineScope,
) : BaseViewModel<DiscussionDetailsState>(DiscussionDetailsState()) {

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
    }

    /** Pull to refresh: calls `GET /discussion` again and keeps what's on screen meanwhile. */
    fun onRefresh() {
        val id = discussionId ?: return
        fetch(id, forceRefresh = true)
    }

    private fun fetch(id: String, forceRefresh: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (currentState.header == null) {
                updateState { it.copy(isLoading = true, error = null) }
                // Opened before: show it from the cache while the refresh below runs, or not at all
                getCachedDiscussionDetail(id)?.let { cached -> onDetailLoaded(cached, fromCache = true) }
            } else if (forceRefresh) {
                updateState { it.copy(isRefreshing = true) }
            }

            getDiscussionDetail(id, forceRefresh)
                .onSuccess { detail -> onDetailLoaded(detail, fromCache = false) }
                .onFailure { error ->
                    Bark.e("Failed to load discussion (ID: $id).", error)
                    when {
                        error.toAppError() is AppError.NotFound -> {
                            stopSaving()
                            updateState { it.copy(isLoading = false, isRefreshing = false, isNotFound = true) }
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
        }
        val userId = getSignedInUserId()
        val loaded = LoadedDiscussion(
            role = detail.myRole,
            bookTitle = detail.book.title,
            roster = detail.attendance,
            members = clubMembers.associateBy { it.memberId },
            myMemberId = clubMembers.find { userId != null && it.userId == userId }?.memberId
                ?: detail.myNote?.memberId,
            savedNote = detail.myNote,
        )
        // Never replace what the member is typing with the server's copy
        val keepsTypedText = isNoteUnsaved(currentState.note, this.loaded?.savedNote)
        this.loaded = loaded
        updateState {
            it.copy(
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
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Set attendance. ${error.message}", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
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
                            header = discussion.toHeader(loaded.bookTitle),
                            activeSheet = if (it.activeSheet == DiscussionDetailsSheet.EditDiscussion) null else it.activeSheet
                        )
                    }
                    send(ScreenEffect.ShowSnackbar.success("Discussion updated"))
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Update discussion. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /**
     * Deletes the discussion, then sets [DiscussionDetailsState.deletedDiscussionId] so the UI pops
     * back. The success snackbar belongs to the screen it returns to: this one is gone by then.
     */
    fun onDeleteDiscussion() {
        onDismissDialog()
        val id = discussionId ?: return
        val role = loaded?.role ?: return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            deleteDiscussionUseCase(DeleteDiscussionUseCase.Params(id), role)
                .onSuccess {
                    stopSaving()
                    updateState { it.copy(isOperationInProgress = false, deletedDiscussionId = id) }
                }
                .onFailure { error ->
                    Bark.e("Operation failed: Delete discussion. ${error.message}", error)
                    updateState { it.copy(isOperationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    fun onConsumeDeletedDiscussionId() {
        updateState { it.copy(deletedDiscussionId = null) }
    }

    // -------------------------------------------------------------------------
    // Sheets and dialogs
    // -------------------------------------------------------------------------

    fun onOpenSheet(sheet: DiscussionDetailsSheet) {
        updateState { it.copy(activeSheet = sheet) }
    }

    fun onDismissSheet() {
        updateState { it.copy(activeSheet = null) }
    }

    fun onOpenDialog(dialog: DiscussionDetailsDialog) {
        updateState { it.copy(activeDialog = dialog) }
    }

    fun onDismissDialog() {
        updateState { it.copy(activeDialog = null) }
    }

    // -------------------------------------------------------------------------
    // Mapping
    // -------------------------------------------------------------------------

    private fun Discussion.toHeader(bookTitle: String): DiscussionHeaderInfo {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        return DiscussionHeaderInfo(
            discussionId = id,
            title = title,
            formattedDate = formatDateTime(date, DateTimeFormat.FULL),
            rawDate = date,
            location = location?.takeIf { it.isNotBlank() },
            bookTitle = bookTitle,
            isPast = date < now
        )
    }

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
