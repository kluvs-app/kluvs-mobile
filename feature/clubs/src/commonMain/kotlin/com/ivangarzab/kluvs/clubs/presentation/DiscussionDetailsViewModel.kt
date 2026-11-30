package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.clubs.domain.ClearAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.DiscussionNoteAutosaver
import com.ivangarzab.kluvs.clubs.domain.GetCachedDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.GetDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.SetAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AttendanceResponse
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * The purpose of this ViewModel is to serve the Discussion screen: one discussion's header,
 * attendance and the member's private notes, loaded with a single `GET /discussion`.
 *
 * It needs only a discussion ID, so the screen opens from any list of discussions. My Notes saves
 * itself through [noteAutosaver]; this ViewModel only feeds it the text and shows its status.
 */
@OptIn(ExperimentalTime::class)
class DiscussionDetailsViewModel(
    private val getDiscussionDetail: GetDiscussionDetailUseCase,
    private val getCachedDiscussion: GetCachedDiscussionUseCase,
    private val getClubMembers: GetClubMembersUseCase,
    private val getSignedInUserId: GetSignedInUserIdUseCase,
    private val setAttendanceUseCase: SetAttendanceUseCase,
    private val clearAttendanceUseCase: ClearAttendanceUseCase,
    private val updateDiscussionUseCase: UpdateDiscussionUseCase,
    private val deleteDiscussionUseCase: DeleteDiscussionUseCase,
    private val formatDateTime: FormatDateTimeUseCase,
    private val noteAutosaver: DiscussionNoteAutosaver,
) : BaseViewModel<DiscussionDetailsState>(DiscussionDetailsState()) {

    /**
     * What the last `GET /discussion` returned that the screen doesn't show as is: the inputs for
     * role checks, header rebuilds and patching attendance in place.
     */
    private data class LoadedDiscussion(
        val role: Role,
        val bookTitle: String,
        val roster: AttendanceRoster,
        val members: Map<String, MemberListItemInfo>,
        val myMemberId: String?,
    )

    private var discussionId: String? = null
    private var loaded: LoadedDiscussion? = null
    private var isSettingAttendance = false
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            noteAutosaver.status.collect { status -> updateState { it.copy(noteStatus = status) } }
        }
    }

    /** Loads the discussion. Calling it again for the same discussion does nothing; refresh with [onRefresh]. */
    fun load(discussionId: String) {
        if (this.discussionId == discussionId) return
        this.discussionId = discussionId
        noteAutosaver.start(discussionId)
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
                            noteAutosaver.stop()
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
        val loaded = LoadedDiscussion(
            role = detail.myRole,
            bookTitle = detail.book.title,
            roster = detail.attendance,
            members = clubMembers.associateBy { it.memberId },
            myMemberId = clubMembers.find { userId != null && it.userId == userId }?.memberId
                ?: detail.myNote?.memberId,
        )
        this.loaded = loaded

        // Never replace what the member is typing with the server's copy
        val keepsTypedText = noteAutosaver.sync(detail.myNote)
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
        noteAutosaver.onTextChange(text)
    }

    /** My Notes lost focus: save now instead of waiting for the pause. */
    fun onNoteFocusLost() {
        noteAutosaver.saveNow()
    }

    /** Leaving the screen saves whatever is unsaved; the save outlives this ViewModel. */
    override fun onCleared() {
        noteAutosaver.flush()
        super.onCleared()
    }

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
                    noteAutosaver.stop()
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
