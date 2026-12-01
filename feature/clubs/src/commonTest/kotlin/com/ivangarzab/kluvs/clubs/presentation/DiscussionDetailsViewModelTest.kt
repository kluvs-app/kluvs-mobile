package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.clubs.domain.ClearAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCachedDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.GetDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.SaveDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.SetAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionAttendanceRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionNoteRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AttendanceResponse
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.BookSummary
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubMember
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.DiscussionNote
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class DiscussionDetailsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val platformEffectHandler = mock<PlatformEffectHandler>(MockMode.autoUnit)

    private lateinit var discussionRepository: DiscussionRepository
    private lateinit var attendanceRepository: DiscussionAttendanceRepository
    private lateinit var noteRepository: DiscussionNoteRepository
    /** The note as the repository's cache has it: seeded by loads, kept current by saves. */
    private var savedNote: DiscussionNote? = null
    private lateinit var clubRepository: ClubRepository
    private lateinit var avatarRepository: AvatarRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var appScope: CoroutineScope
    private lateinit var viewModel: DiscussionDetailsViewModel

    private val discussion = Discussion(
        id = DISCUSSION_ID,
        sessionId = "session-1",
        title = "Part One",
        date = LocalDateTime(2099, 3, 1, 19, 0),
        location = "Library"
    )

    private val club = Club(
        id = "club-1",
        name = "Book Club",
        members = listOf(
            ClubMember(Role.OWNER, Member(id = "m1", name = "Me", handle = "me", userId = USER_ID)),
            ClubMember(Role.MEMBER, Member(id = "m2", name = "Ana", handle = "ana", userId = "u2"))
        )
    )

    private fun detail(
        myRole: Role = Role.MEMBER,
        myStatus: AttendanceStatus? = null,
        responses: List<AttendanceResponse> = listOf(AttendanceResponse("m2", "Ana", AttendanceStatus.YES)),
        myNote: DiscussionNote? = null,
        date: LocalDateTime = discussion.date
    ) = DiscussionDetail(
        discussion = discussion.copy(date = date),
        clubId = "club-1",
        book = BookSummary(id = "7", title = "Dune"),
        myRole = myRole,
        attendance = AttendanceRoster(responses = responses, myStatus = myStatus, totalMembers = 2),
        myNote = myNote
    )

    private fun note(content: String) = DiscussionNote(id = "note-1", discussionId = DISCUSSION_ID, memberId = "m1", content = content)

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        startKoin { modules(module { single<PlatformEffectHandler> { platformEffectHandler } }) }

        discussionRepository = mock<DiscussionRepository>()
        attendanceRepository = mock<DiscussionAttendanceRepository>()
        noteRepository = mock<DiscussionNoteRepository>()
        clubRepository = mock<ClubRepository>()
        avatarRepository = mock<AvatarRepository>()
        authRepository = mock<AuthRepository>()
        appScope = CoroutineScope(SupervisorJob() + testDispatcher)

        everySuspend { discussionRepository.getCachedDiscussionDetail(DISCUSSION_ID) } returns null
        savedNote = null
        everySuspend { noteRepository.getSavedNote(DISCUSSION_ID) } calls { savedNote }
        everySuspend { clubRepository.getClub("club-1", any(), any()) } returns Result.success(club)
        everySuspend { clubRepository.getCachedClub("club-1") } returns club
        every { avatarRepository.getAvatarUrl(any()) } returns null
        every { authRepository.currentUser } returns MutableStateFlow(
            User(id = USER_ID, email = null, displayName = null, avatarUrl = null, provider = AuthProvider.EMAIL)
        )

        viewModel = createViewModel()
    }

    @AfterTest
    fun tearDown() {
        appScope.cancel()
        stopKoin()
        Dispatchers.resetMain()
    }

    private fun createViewModel() = DiscussionDetailsViewModel(
        getDiscussionDetail = GetDiscussionDetailUseCase(discussionRepository),
        getCachedDiscussionDetail = GetCachedDiscussionDetailUseCase(discussionRepository),
        getClubMembers = GetClubMembersUseCase(clubRepository, avatarRepository),
        getSignedInUserId = GetSignedInUserIdUseCase(authRepository),
        setAttendanceUseCase = SetAttendanceUseCase(attendanceRepository),
        clearAttendanceUseCase = ClearAttendanceUseCase(attendanceRepository),
        updateDiscussionUseCase = UpdateDiscussionUseCase(discussionRepository),
        deleteDiscussionUseCase = DeleteDiscussionUseCase(discussionRepository),
        saveDiscussionNote = SaveDiscussionNoteUseCase(noteRepository),
        formatDateTime = FormatDateTimeUseCase(),
        appScope = appScope,
    )

    private fun loadWith(detail: DiscussionDetail) {
        // Loading the discussion caches the member's note, as the repository does
        savedNote = detail.myNote
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.success(detail)
        viewModel.load(DISCUSSION_ID)
    }

    /** A successful note write, which the repository's cache then holds. */
    private fun savesAs(note: DiscussionNote): Result<DiscussionNote> {
        savedNote = note
        return Result.success(note)
    }

    // -------------------------------------------------------------------------
    // Load
    // -------------------------------------------------------------------------

    @Test
    fun `load fills header attendance and note from one discussion call`() = runTest {
        loadWith(detail(myNote = note("Thoughts")))

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals("Part One", state.header?.title)
        assertEquals("Dune", state.header?.bookTitle)
        assertEquals("Library", state.header?.location)
        assertFalse(state.header!!.isPast)
        assertEquals("Thoughts", state.note)
        assertFalse(state.canManage)
        val ana = state.attendance!!.attendees.single()
        assertEquals("ana", ana.handle)
        assertFalse(ana.isMe)
        verifySuspend(VerifyMode.exactly(1)) { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) }
    }

    @Test
    fun `load shows a cached detail at once while the refresh runs`() = runTest {
        everySuspend { discussionRepository.getCachedDiscussionDetail(DISCUSSION_ID) } returns detail(
            myNote = note("Cached thoughts")
        )
        val response = CompletableDeferred<Result<DiscussionDetail>>()
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } calls { response.await() }

        viewModel.load(DISCUSSION_ID)

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals("Part One", state.header?.title)
        assertEquals("Dune", state.header?.bookTitle)
        assertEquals("Cached thoughts", state.note)
        assertNotNull(state.attendance)

        response.complete(Result.success(detail(myNote = note("Fresh thoughts"))))
        assertEquals("Fresh thoughts", viewModel.state.value.note)
    }

    @Test
    fun `load shows the full screen spinner when nothing is cached`() = runTest {
        val response = CompletableDeferred<Result<DiscussionDetail>>()
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } calls { response.await() }

        viewModel.load(DISCUSSION_ID)

        val state = viewModel.state.value
        assertTrue(state.isLoading)
        assertNull(state.header)
        assertNull(state.attendance)
    }

    @Test
    fun `load not found with a cached detail on screen still signals the screen to pop back`() = runTest {
        everySuspend { discussionRepository.getCachedDiscussionDetail(DISCUSSION_ID) } returns detail()
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.failure(AppError.NotFound())

        viewModel.load(DISCUSSION_ID)

        assertTrue(viewModel.state.value.isNotFound)
    }

    @Test
    fun `an RSVP made while the refresh runs is not overwritten by its older response`() = runTest {
        val stale = detail()
        everySuspend { discussionRepository.getCachedDiscussionDetail(DISCUSSION_ID) } returns stale
        val response = CompletableDeferred<Result<DiscussionDetail>>()
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } calls { response.await() }
        everySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.YES, "m1") } returns
            Result.success(AttendanceStatus.YES)
        viewModel.load(DISCUSSION_ID)

        viewModel.onSetAttendance(AttendanceStatus.YES)
        // The load started over: it now reads the cache the RSVP was written through to
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.success(
            detail(myStatus = AttendanceStatus.YES, responses = listOf(AttendanceResponse("m1", "Me", AttendanceStatus.YES)))
        )
        viewModel.onRefresh()
        response.complete(Result.success(stale))

        assertEquals(AttendanceStatus.YES, viewModel.state.value.attendance?.myStatus)
    }

    @Test
    fun `load for the same discussion again makes no new call`() = runTest {
        loadWith(detail())

        viewModel.load(DISCUSSION_ID)

        verifySuspend(VerifyMode.exactly(1)) { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) }
    }

    @Test
    fun `load marks a discussion scheduled before now as past`() = runTest {
        loadWith(detail(date = LocalDateTime(2020, 1, 1, 19, 0)))

        assertTrue(viewModel.state.value.header!!.isPast)
    }

    @Test
    fun `load shows admin actions to owners and admins`() = runTest {
        loadWith(detail(myRole = Role.ADMIN))

        assertTrue(viewModel.state.value.canManage)
    }

    @Test
    fun `load not found signals the screen to pop back`() = runTest {
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.failure(AppError.NotFound())

        viewModel.load(DISCUSSION_ID)

        assertTrue(viewModel.state.value.isNotFound)
        assertNull(viewModel.state.value.deletedDiscussionId)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `load failure shows the full screen error`() = runTest {
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.failure(AppError.NoConnection)

        viewModel.load(DISCUSSION_ID)

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertNotNull(state.error)
        assertTrue(state.error!!.isNoConnection)
    }

    @Test
    fun `refresh failure keeps the content on screen`() = runTest {
        loadWith(detail())
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.failure(AppError.NoConnection)

        viewModel.onRefresh()

        val state = viewModel.state.value
        assertNull(state.error)
        assertFalse(state.isRefreshing)
        assertNotNull(state.attendance)
    }

    // -------------------------------------------------------------------------
    // RSVP
    // -------------------------------------------------------------------------

    @Test
    fun `setting attendance patches my status and adds my entry`() = runTest {
        loadWith(detail())
        everySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.MAYBE, any()) } returns
            Result.success(AttendanceStatus.MAYBE)

        viewModel.onSetAttendance(AttendanceStatus.MAYBE)

        val attendance = viewModel.state.value.attendance!!
        assertEquals(AttendanceStatus.MAYBE, attendance.myStatus)
        val me = attendance.attendees.first()
        assertTrue(me.isMe)
        assertEquals(AttendanceStatus.MAYBE, me.status)
        assertEquals(2, attendance.attendees.size)
        verifySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.MAYBE, "m1") }
        verifySuspend(VerifyMode.exactly(1)) { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) }
    }

    @Test
    fun `changing attendance updates my existing entry`() = runTest {
        loadWith(detail(
            myStatus = AttendanceStatus.YES,
            responses = listOf(AttendanceResponse("m1", "Me", AttendanceStatus.YES), AttendanceResponse("m2", "Ana", AttendanceStatus.YES))
        ))
        everySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.NO, any()) } returns
            Result.success(AttendanceStatus.NO)

        viewModel.onSetAttendance(AttendanceStatus.NO)

        val attendees = viewModel.state.value.attendance!!.attendees
        assertEquals(2, attendees.size)
        assertEquals(AttendanceStatus.NO, attendees.single { it.isMe }.status)
    }

    @Test
    fun `tapping the selected answer clears it and removes my entry`() = runTest {
        loadWith(detail(
            myStatus = AttendanceStatus.YES,
            responses = listOf(AttendanceResponse("m1", "Me", AttendanceStatus.YES), AttendanceResponse("m2", "Ana", AttendanceStatus.YES))
        ))
        everySuspend { attendanceRepository.clearAttendance(DISCUSSION_ID, any()) } returns Result.success(Unit)

        viewModel.onSetAttendance(AttendanceStatus.YES)

        val attendance = viewModel.state.value.attendance!!
        assertNull(attendance.myStatus)
        assertTrue(attendance.attendees.none { it.isMe })
        verifySuspend { attendanceRepository.clearAttendance(DISCUSSION_ID, any()) }
    }

    @Test
    fun `attendance failure leaves the roster unchanged`() = runTest {
        loadWith(detail())
        everySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.YES, any()) } returns
            Result.failure(AppError.NoConnection)

        viewModel.onSetAttendance(AttendanceStatus.YES)

        val attendance = viewModel.state.value.attendance!!
        assertNull(attendance.myStatus)
        assertEquals(1, attendance.attendees.size)
    }

    // -------------------------------------------------------------------------
    // My Notes autosave
    // -------------------------------------------------------------------------

    @Test
    fun `typing saves after the autosave delay by creating the note`() = runTest {
        loadWith(detail())
        everySuspend { noteRepository.createNote(DISCUSSION_ID, "First") } returns Result.success(note("First"))

        viewModel.onNoteChange("First")
        advanceTimeBy(AUTOSAVE_DELAY_MS - 1)
        verifySuspend(VerifyMode.not) { noteRepository.createNote(any(), any()) }

        advanceTimeBy(2)
        runCurrent()

        verifySuspend(VerifyMode.exactly(1)) { noteRepository.createNote(DISCUSSION_ID, "First") }
        assertIs<NoteSaveStatus.Saved>(viewModel.state.value.noteStatus)
    }

    @Test
    fun `later saves update the note that was created`() = runTest {
        loadWith(detail())
        everySuspend { noteRepository.createNote(DISCUSSION_ID, "First") } calls { savesAs(note("First")) }
        everySuspend { noteRepository.updateNote("note-1", "First, then more") } calls { savesAs(note("First, then more")) }

        viewModel.onNoteChange("First")
        advanceTimeBy(AUTOSAVE_DELAY_MS + 1)
        viewModel.onNoteChange("First, then more")
        advanceTimeBy(AUTOSAVE_DELAY_MS + 1)

        verifySuspend(VerifyMode.exactly(1)) { noteRepository.createNote(any(), any()) }
        verifySuspend(VerifyMode.exactly(1)) { noteRepository.updateNote("note-1", "First, then more") }
    }

    @Test
    fun `typing in bursts saves once after the last keystroke`() = runTest {
        loadWith(detail())
        everySuspend { noteRepository.createNote(DISCUSSION_ID, "abc") } returns Result.success(note("abc"))

        viewModel.onNoteChange("a")
        advanceTimeBy(AUTOSAVE_DELAY_MS / 2)
        viewModel.onNoteChange("ab")
        advanceTimeBy(AUTOSAVE_DELAY_MS / 2)
        viewModel.onNoteChange("abc")
        advanceTimeBy(AUTOSAVE_DELAY_MS + 1)

        // Only "abc" is stubbed, so an earlier save of "a" or "ab" would have failed
        verifySuspend(VerifyMode.exactly(1)) { noteRepository.createNote(DISCUSSION_ID, "abc") }
        assertIs<NoteSaveStatus.Saved>(viewModel.state.value.noteStatus)
    }

    @Test
    fun `losing focus saves without waiting for the delay`() = runTest {
        loadWith(detail(myNote = note("Old")))
        everySuspend { noteRepository.updateNote("note-1", "New") } returns Result.success(note("New"))

        viewModel.onNoteChange("New")
        viewModel.onNoteFocusLost()

        verifySuspend(VerifyMode.exactly(1)) { noteRepository.updateNote("note-1", "New") }
    }

    @Test
    fun `clearing the text deletes the existing note`() = runTest {
        loadWith(detail(myNote = note("Old")))
        everySuspend { noteRepository.deleteNote("note-1") } returns Result.success(Unit)

        viewModel.onNoteChange("   ")
        advanceTimeBy(AUTOSAVE_DELAY_MS + 1)

        verifySuspend { noteRepository.deleteNote("note-1") }
        verifySuspend(VerifyMode.not) { noteRepository.updateNote(any(), any()) }
        assertIs<NoteSaveStatus.Saved>(viewModel.state.value.noteStatus)
    }

    @Test
    fun `blank text with no note never creates one`() = runTest {
        loadWith(detail())

        viewModel.onNoteChange("  ")
        advanceTimeBy(AUTOSAVE_DELAY_MS + 1)
        viewModel.onNoteFocusLost()

        verifySuspend(VerifyMode.not) { noteRepository.createNote(any(), any()) }
        assertEquals(NoteSaveStatus.Idle, viewModel.state.value.noteStatus)
    }

    @Test
    fun `a failed save keeps the text and retries on its own`() = runTest {
        loadWith(detail())
        var attempts = 0
        everySuspend { noteRepository.createNote(DISCUSSION_ID, "Draft") } calls {
            attempts++
            if (attempts == 1) Result.failure(AppError.NoConnection) else Result.success(note("Draft"))
        }

        viewModel.onNoteChange("Draft")
        advanceTimeBy(AUTOSAVE_DELAY_MS + 1)

        assertEquals(NoteSaveStatus.Failed, viewModel.state.value.noteStatus)
        assertEquals("Draft", viewModel.state.value.note)

        advanceTimeBy(AUTOSAVE_RETRY_DELAY_MS + 1)

        assertEquals(2, attempts)
        assertIs<NoteSaveStatus.Saved>(viewModel.state.value.noteStatus)
    }

    @Test
    fun `closing the screen saves unsaved text even after the ViewModel is cleared`() = runTest {
        val store = ViewModelStore()
        val factory = viewModelFactory { initializer { createViewModel() } }
        val scoped = ViewModelProvider.create(store, factory)[DiscussionDetailsViewModel::class]
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.success(detail())
        scoped.load(DISCUSSION_ID)
        val response = CompletableDeferred<Result<DiscussionNote>>()
        everySuspend { noteRepository.createNote(DISCUSSION_ID, "Last words") } calls { response.await() }

        scoped.onNoteChange("Last words")
        store.clear()
        response.complete(Result.success(note("Last words")))

        verifySuspend(VerifyMode.exactly(1)) { noteRepository.createNote(DISCUSSION_ID, "Last words") }
        assertIs<NoteSaveStatus.Saved>(scoped.state.value.noteStatus)
    }

    @Test
    fun `a failed save made on close is not retried after the screen is gone`() = runTest {
        val store = ViewModelStore()
        val factory = viewModelFactory { initializer { createViewModel() } }
        val scoped = ViewModelProvider.create(store, factory)[DiscussionDetailsViewModel::class]
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.success(detail())
        scoped.load(DISCUSSION_ID)
        everySuspend { noteRepository.createNote(DISCUSSION_ID, "Last words") } returns Result.failure(AppError.Timeout)

        scoped.onNoteChange("Last words")
        store.clear()
        advanceTimeBy(AUTOSAVE_RETRY_DELAY_MS * 3)

        verifySuspend(VerifyMode.exactly(1)) { noteRepository.createNote(DISCUSSION_ID, "Last words") }
        assertEquals(NoteSaveStatus.Failed, scoped.state.value.noteStatus)
    }

    @Test
    fun `refreshing never replaces text that is not saved yet`() = runTest {
        loadWith(detail(myNote = note("Old")))
        // Fails once, so the text is still unsaved when the refresh lands; the retry then succeeds.
        var attempts = 0
        everySuspend { noteRepository.updateNote("note-1", "Typing") } calls {
            attempts++
            if (attempts == 1) Result.failure(AppError.NoConnection) else Result.success(note("Typing"))
        }
        viewModel.onNoteChange("Typing")
        advanceTimeBy(AUTOSAVE_DELAY_MS + 1)

        viewModel.onRefresh()

        assertEquals("Typing", viewModel.state.value.note)
    }

    // -------------------------------------------------------------------------
    // Admin actions
    // -------------------------------------------------------------------------

    @Test
    fun `deleting the discussion closes the dialog and signals the screen to pop back`() = runTest {
        loadWith(detail(myRole = Role.OWNER))
        everySuspend { discussionRepository.deleteDiscussion(DISCUSSION_ID) } returns Result.success(Unit)
        viewModel.onOpenDialog(DiscussionDetailsDialog.DeleteDiscussion)

        viewModel.onDeleteDiscussion()

        assertNull(viewModel.state.value.activeDialog)
        assertEquals(DISCUSSION_ID, viewModel.state.value.deletedDiscussionId)

        viewModel.onConsumeDeletedDiscussionId()
        assertNull(viewModel.state.value.deletedDiscussionId)
    }

    @Test
    fun `members cannot delete the discussion`() = runTest {
        loadWith(detail(myRole = Role.MEMBER))

        viewModel.onDeleteDiscussion()

        verifySuspend(VerifyMode.not) { discussionRepository.deleteDiscussion(any()) }
        assertNull(viewModel.state.value.deletedDiscussionId)
    }

    @Test
    fun `failed delete keeps the screen open`() = runTest {
        loadWith(detail(myRole = Role.ADMIN))
        everySuspend { discussionRepository.deleteDiscussion(DISCUSSION_ID) } returns Result.failure(AppError.ServerError)

        viewModel.onDeleteDiscussion()

        assertNull(viewModel.state.value.deletedDiscussionId)
        assertFalse(viewModel.state.value.isOperationInProgress)
    }

    @Test
    fun `editing the discussion updates the header and closes the sheet`() = runTest {
        loadWith(detail(myRole = Role.OWNER))
        val newDate = LocalDateTime(2099, 4, 2, 18, 30)
        everySuspend { discussionRepository.updateDiscussion(DISCUSSION_ID, "Part Two", newDate, "Cafe") } returns
            Result.success(discussion.copy(title = "Part Two", date = newDate, location = "Cafe"))
        viewModel.onOpenSheet(DiscussionDetailsSheet.EditDiscussion)

        viewModel.onUpdateDiscussion("Part Two", "Cafe", newDate)

        val state = viewModel.state.value
        assertNull(state.activeSheet)
        assertEquals("Part Two", state.header?.title)
        assertEquals("Cafe", state.header?.location)
        assertEquals("Dune", state.header?.bookTitle)
    }

    // -------------------------------------------------------------------------
    // Saved age label
    // -------------------------------------------------------------------------

    @Test
    fun `savedAgeLabel ages like post timestamps`() {
        val now = 1_800_000_000_000L
        assertEquals("just now", savedAgeLabel(now - 30_000, now))
        assertEquals("5m", savedAgeLabel(now - 5 * 60_000, now))
    }

    private companion object {
        const val DISCUSSION_ID = "disc-1"
        const val USER_ID = "u1"
    }
}
