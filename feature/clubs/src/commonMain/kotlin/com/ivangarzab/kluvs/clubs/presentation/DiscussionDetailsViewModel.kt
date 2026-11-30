package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.clubs.domain.ClearAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCachedDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.GetDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.SetAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionNoteUseCase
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** `component.input-field.autosave-delay`: the pause in typing before My Notes saves itself. */
internal const val AUTOSAVE_DELAY_MS = 1_000L

/** How long a failed My Notes save waits before it tries again. */
internal const val AUTOSAVE_RETRY_DELAY_MS = 5_000L

/**
 * The purpose of this ViewModel is to serve the Discussion screen: one discussion's header,
 * attendance and the member's private notes, loaded with a single `GET /discussion`.
 *
 * It needs only a discussion ID, so the screen opens from any list of discussions.
 *
 * @param appScope outlives this ViewModel. My Notes saves run in it, so the save made when the
 *        screen closes still finishes after [viewModelScope] is cancelled.
 */
@OptIn(ExperimentalTime::class)
class DiscussionDetailsViewModel(
    private val getDiscussionDetail: GetDiscussionDetailUseCase,
    private val getCachedDiscussion: GetCachedDiscussionUseCase,
    private val getClubMembers: GetClubMembersUseCase,
    private val getSignedInUserId: GetSignedInUserIdUseCase,
    private val setAttendanceUseCase: SetAttendanceUseCase,
    private val clearAttendanceUseCase: ClearAttendanceUseCase,
    private val createDiscussionNoteUseCase: CreateDiscussionNoteUseCase,
    private val updateDiscussionNoteUseCase: UpdateDiscussionNoteUseCase,
    private val deleteDiscussionNoteUseCase: DeleteDiscussionNoteUseCase,
    private val updateDiscussionUseCase: UpdateDiscussionUseCase,
    private val deleteDiscussionUseCase: DeleteDiscussionUseCase,
    private val formatDateTime: FormatDateTimeUseCase,
    private val appScope: CoroutineScope
) : BaseViewModel<DiscussionDetailsState>(DiscussionDetailsState()) {

    private var discussionId: String? = null
    private var role: Role? = null
    private var bookTitle: String? = null
    private var roster: AttendanceRoster? = null
    private var members: Map<String, MemberListItemInfo> = emptyMap()
    private var myMemberId: String? = null
    private var isDeleted = false
    private var isSettingAttendance = false
    private var loadJob: Job? = null

    // My Notes autosave. [savedNote] is the server's copy, guarded by [saveMutex] so saves run one
    // at a time: the first creates the note, later ones update it.
    private val saveMutex = Mutex()
    private var savedNote: DiscussionNote? = null
    private var debounceJob: Job? = null
    private var retryJob: Job? = null

    /** Loads the discussion. Calling it again for the same discussion does nothing; refresh with [onRefresh]. */
    fun load(discussionId: String) {
        if (this.discussionId == discussionId) return
        this.discussionId = discussionId
        fetch(discussionId, isRefresh = false)
    }

    /** Pull to refresh: calls `GET /discussion` again and keeps what's on screen meanwhile. */
    fun onRefresh() {
        val id = discussionId ?: return
        fetch(id, isRefresh = currentState.attendance != null)
    }

    private fun fetch(id: String, isRefresh: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (isRefresh) {
                updateState { it.copy(isRefreshing = true) }
            } else {
                updateState { it.copy(isLoading = true, error = null) }
                if (currentState.header == null) {
                    getCachedDiscussion(id)?.let { cached ->
                        updateState { it.copy(header = cached.toHeader(bookTitle = null)) }
                    }
                }
            }

            getDiscussionDetail(id)
                .onSuccess { detail -> onDetailLoaded(detail) }
                .onFailure { error ->
                    Bark.e("Failed to load discussion (ID: $id).", error)
                    when {
                        error.toAppError() is AppError.NotFound -> {
                            isDeleted = true
                            updateState { it.copy(isLoading = false, isRefreshing = false, isNotFound = true) }
                        }
                        isRefresh -> {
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

    private suspend fun onDetailLoaded(detail: DiscussionDetail) {
        // Avatars and handles are a nicety: without the club's members the roster shows names only.
        val clubMembers = getClubMembers(detail.clubId).getOrNull().orEmpty()
        val userId = getSignedInUserId()
        members = clubMembers.associateBy { it.memberId }
        myMemberId = clubMembers.find { userId != null && it.userId == userId }?.memberId
            ?: detail.myNote?.memberId
        role = detail.myRole
        bookTitle = detail.book.title
        roster = detail.attendance

        val wasUnsaved = isNoteUnsaved(currentState.note, savedNote)
        saveMutex.withLock { savedNote = detail.myNote }
        updateState {
            it.copy(
                isLoading = false,
                isRefreshing = false,
                error = null,
                header = detail.discussion.toHeader(detail.book.title),
                attendance = detail.attendance.toInfo(),
                canManage = detail.myRole == Role.OWNER || detail.myRole == Role.ADMIN,
                // Never replace what the member is typing with the server's copy
                note = if (wasUnsaved) it.note else detail.myNote?.content.orEmpty()
            )
        }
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
        val current = roster ?: return
        if (isSettingAttendance) return
        isSettingAttendance = true
        val isClearing = current.myStatus == status
        viewModelScope.launch {
            val result: Result<AttendanceStatus?> = if (isClearing) {
                clearAttendanceUseCase(id).map { null }
            } else {
                setAttendanceUseCase(SetAttendanceUseCase.Params(id, status))
            }
            isSettingAttendance = false
            result
                .onSuccess { newStatus -> patchMyAttendance(newStatus) }
                .onFailure { error ->
                    Bark.e("Operation failed: Set attendance. ${error.message}", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /** Sets `my_status` and adds, updates or removes the member's own entry in the responses. */
    private fun patchMyAttendance(newStatus: AttendanceStatus?) {
        val current = roster ?: return
        val memberId = myMemberId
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
                    name = mine?.name ?: members[memberId]?.name,
                    status = newStatus
                )
            }
        }
        val patched = current.copy(myStatus = newStatus, responses = responses)
        roster = patched
        updateState { it.copy(attendance = patched.toInfo()) }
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

    private fun launchSave() {
        if (discussionId == null || isDeleted) return
        appScope.launch { saveNote() }
    }

    /**
     * Saves the field's current text, one save at a time. Creates the note when there's none yet
     * and updates it after that. Text that's empty after trimming deletes an existing note (the
     * API rejects empty content) and never creates one.
     */
    private suspend fun saveNote() = saveMutex.withLock {
        val id = discussionId ?: return@withLock
        if (isDeleted) return@withLock
        // Read inside the lock: a save that waited its turn sends the latest text.
        val text = currentState.note
        val existing = savedNote
        if (!isNoteUnsaved(text, existing)) {
            if (currentState.noteStatus == NoteSaveStatus.Failed) {
                updateState { it.copy(noteStatus = NoteSaveStatus.Idle) }
            }
            return@withLock
        }

        updateState { it.copy(noteStatus = NoteSaveStatus.Saving) }
        val result: Result<DiscussionNote?> = when {
            text.isBlank() && existing != null ->
                deleteDiscussionNoteUseCase(DeleteDiscussionNoteUseCase.Params(existing.id)).map { null }
            existing == null ->
                createDiscussionNoteUseCase(CreateDiscussionNoteUseCase.Params(id, text))
            else ->
                updateDiscussionNoteUseCase(UpdateDiscussionNoteUseCase.Params(existing.id, text))
        }
        result
            .onSuccess { note ->
                savedNote = note
                updateState {
                    it.copy(noteStatus = NoteSaveStatus.Saved(Clock.System.now().toEpochMilliseconds()))
                }
            }
            .onFailure { error ->
                Bark.e("Failed to save discussion note (Discussion ID: $id). Retrying.", error)
                updateState { it.copy(noteStatus = NoteSaveStatus.Failed) }
                scheduleRetry()
            }
    }

    private fun scheduleRetry() {
        retryJob?.cancel()
        retryJob = viewModelScope.launch {
            delay(AUTOSAVE_RETRY_DELAY_MS)
            launchSave()
        }
    }

    /** Whether [text] differs from what's saved. Blank text with no note saved is nothing to save. */
    private fun isNoteUnsaved(text: String, saved: DiscussionNote?): Boolean =
        if (text.isBlank()) saved != null else text != saved?.content

    // -------------------------------------------------------------------------
    // Admin actions
    // -------------------------------------------------------------------------

    fun onUpdateDiscussion(title: String?, location: String?, date: LocalDateTime?) {
        val id = discussionId ?: return
        val role = role ?: return
        // The sheet stays open while saving, so ignore a second tap on Save
        if (currentState.isOperationInProgress) return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            updateDiscussionUseCase(UpdateDiscussionUseCase.Params(id, title, location, date), role)
                .onSuccess { discussion ->
                    updateState {
                        it.copy(
                            isOperationInProgress = false,
                            header = discussion.toHeader(bookTitle),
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
        val role = role ?: return
        viewModelScope.launch {
            updateState { it.copy(isOperationInProgress = true) }
            deleteDiscussionUseCase(DeleteDiscussionUseCase.Params(id), role)
                .onSuccess {
                    isDeleted = true
                    debounceJob?.cancel()
                    retryJob?.cancel()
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

    private fun Discussion.toHeader(bookTitle: String?): DiscussionHeaderInfo {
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

    private fun AttendanceRoster.toInfo(): DiscussionAttendanceInfo {
        val attendees = responses.map { response ->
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
        return DiscussionAttendanceInfo(myStatus = myStatus, attendees = attendees)
    }
}
