package com.ivangarzab.kluvs.clubs.presentation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.clubs.domain.ClearAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.ClearReadyUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetAvatarUrlUseCase
import com.ivangarzab.kluvs.clubs.domain.GetBoardPageUseCase
import com.ivangarzab.kluvs.clubs.domain.GetCachedDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.GetDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.SaveDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.SetAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.SetReadyUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateBoardPostUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.data.domain.RecordNotificationPermissionAnswerUseCase
import com.ivangarzab.kluvs.data.domain.RecordNotificationPromptAnswerUseCase
import com.ivangarzab.kluvs.data.domain.RegisterPushTokenUseCase
import com.ivangarzab.kluvs.data.domain.ShouldPromptForNotificationsUseCase
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.BoardRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionAttendanceRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionNoteRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.data.repositories.NotificationPromptRepository
import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AttendanceResponse
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.AttendanceStatus
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.BoardFeedPage
import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.BoardPostAuthor
import com.ivangarzab.kluvs.model.BoardPostKind
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookSummary
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubMember
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.DiscussionNote
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.model.Session
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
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
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlin.time.ExperimentalTime
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class DiscussionDetailsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val platformEffectHandler = mock<PlatformEffectHandler>(MockMode.autoUnit)
    private val navigator = Navigator()

    private lateinit var discussionRepository: DiscussionRepository
    private lateinit var attendanceRepository: DiscussionAttendanceRepository
    private lateinit var noteRepository: DiscussionNoteRepository
    /** The note as the repository's cache has it: seeded by loads, kept current by saves. */
    private var savedNote: DiscussionNote? = null
    private lateinit var clubRepository: ClubRepository
    private lateinit var boardRepository: BoardRepository
    private lateinit var avatarRepository: AvatarRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var memberRepository: MemberRepository
    private lateinit var notificationPromptRepository: NotificationPromptRepository
    private lateinit var pushTokenRepository: PushTokenRepository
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
        startKoin {
            modules(module {
                single<PlatformEffectHandler> { platformEffectHandler }
                single { navigator }
            })
        }

        discussionRepository = mock<DiscussionRepository>()
        attendanceRepository = mock<DiscussionAttendanceRepository>()
        noteRepository = mock<DiscussionNoteRepository>()
        clubRepository = mock<ClubRepository>()
        boardRepository = mock<BoardRepository>()
        avatarRepository = mock<AvatarRepository>()
        authRepository = mock<AuthRepository>()
        memberRepository = mock<MemberRepository>()
        notificationPromptRepository = mock<NotificationPromptRepository>(MockMode.autoUnit)
        pushTokenRepository = mock<PushTokenRepository>()
        appScope = CoroutineScope(SupervisorJob() + testDispatcher)

        everySuspend { discussionRepository.getCachedDiscussionDetail(DISCUSSION_ID) } returns null
        everySuspend { boardRepository.getFeedPage(DISCUSSION_ID, any(), any()) } returns
            Result.success(BoardFeedPage(posts = emptyList(), nextCursor = null, myReady = false))
        savedNote = null
        everySuspend { noteRepository.getSavedNote(DISCUSSION_ID) } calls { savedNote }
        everySuspend { clubRepository.getClub("club-1", any(), any()) } returns Result.success(club)
        everySuspend { clubRepository.getCachedClub("club-1") } returns club
        every { avatarRepository.getAvatarUrl(any()) } returns null
        every { authRepository.currentUser } returns MutableStateFlow(
            User(id = USER_ID, email = null, displayName = null, avatarUrl = null, provider = AuthProvider.EMAIL)
        )

        // Notifications already granted: no pre-prompt unless a test sets it up
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.GRANTED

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
        getBoardPage = GetBoardPageUseCase(boardRepository),
        createBoardPost = CreateBoardPostUseCase(boardRepository),
        updateBoardPost = UpdateBoardPostUseCase(boardRepository),
        deleteBoardPost = DeleteBoardPostUseCase(boardRepository),
        setReady = SetReadyUseCase(boardRepository),
        clearReady = ClearReadyUseCase(boardRepository),
        getAvatarUrl = GetAvatarUrlUseCase(avatarRepository),
        formatDateTime = FormatDateTimeUseCase(),
        shouldPromptForNotifications = ShouldPromptForNotificationsUseCase(
            authRepository,
            memberRepository,
            clubRepository,
            notificationPromptRepository,
            pushTokenRepository
        ),
        recordNotificationPromptAnswer = RecordNotificationPromptAnswerUseCase(notificationPromptRepository),
        recordNotificationPermissionAnswer = RecordNotificationPermissionAnswerUseCase(
            pushTokenRepository,
            RegisterPushTokenUseCase(pushTokenRepository)
        ),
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
    fun `load not found with a cached detail on screen still leaves the screen`() = runTest {
        val commands = collectNavCommands()
        everySuspend { discussionRepository.getCachedDiscussionDetail(DISCUSSION_ID) } returns detail()
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.failure(AppError.NotFound())

        viewModel.load(DISCUSSION_ID)

        assertEquals(listOf<NavCommand>(NavCommand.Back), commands)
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
    fun `load not found leaves the screen with no confirmation`() = runTest {
        val commands = collectNavCommands()
        val effects = collectScreenEffects()
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns Result.failure(AppError.NotFound())

        viewModel.load(DISCUSSION_ID)

        assertEquals(listOf<NavCommand>(NavCommand.Back), commands)
        assertTrue(effects.isEmpty())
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
    // Notification pre-prompt
    // -------------------------------------------------------------------------

    /** The pre-prompt is due: permission never asked, never answered, and a discussion is coming up. */
    private fun givenNotificationPromptDue() {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.NOT_DETERMINED
        every { notificationPromptRepository.hasAccepted() } returns false
        every { notificationPromptRepository.getSnoozedAt() } returns null
        everySuspend { memberRepository.getMemberByUserId(USER_ID, any()) } returns
            Result.success(Member(id = "m1", name = "Me", userId = USER_ID, clubs = listOf(Club(id = "club-2", name = "Upcoming"))))
        everySuspend { clubRepository.getClub("club-2", any(), any()) } returns Result.success(
            Club(
                id = "club-2",
                name = "Upcoming",
                activeSession = Session(
                    id = "session-2",
                    clubId = "club-2",
                    book = Book(id = "b2", title = "Book", author = "Author", isbn = null),
                    dueDate = null,
                    discussions = listOf(discussion.copy(id = "disc-2", date = LocalDateTime(2099, 1, 1, 19, 0)))
                )
            )
        )
    }

    @Test
    fun `an RSVP opens the notification pre-prompt when it is due`() = runTest {
        loadWith(detail())
        givenNotificationPromptDue()
        everySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.YES, any()) } returns
            Result.success(AttendanceStatus.YES)

        viewModel.onSetAttendance(AttendanceStatus.YES)

        assertEquals(DiscussionDetailsDialog.NotificationPrompt, viewModel.activeModal.value)
    }

    @Test
    fun `an RSVP does not open the pre-prompt when it is not due`() = runTest {
        loadWith(detail())
        everySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.YES, any()) } returns
            Result.success(AttendanceStatus.YES)

        viewModel.onSetAttendance(AttendanceStatus.YES)

        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `an RSVP does not open the pre-prompt without an upcoming discussion`() = runTest {
        loadWith(detail())
        givenNotificationPromptDue()
        everySuspend { memberRepository.getMemberByUserId(USER_ID, any()) } returns
            Result.success(Member(id = "m1", name = "Me", userId = USER_ID, clubs = emptyList()))
        everySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.YES, any()) } returns
            Result.success(AttendanceStatus.YES)

        viewModel.onSetAttendance(AttendanceStatus.YES)

        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `clearing an RSVP does not open the pre-prompt`() = runTest {
        loadWith(detail(
            myStatus = AttendanceStatus.YES,
            responses = listOf(AttendanceResponse("m1", "Me", AttendanceStatus.YES))
        ))
        givenNotificationPromptDue()
        everySuspend { attendanceRepository.clearAttendance(DISCUSSION_ID, any()) } returns Result.success(Unit)

        viewModel.onSetAttendance(AttendanceStatus.YES)

        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `a failed RSVP does not open the pre-prompt`() = runTest {
        loadWith(detail())
        givenNotificationPromptDue()
        everySuspend { attendanceRepository.setAttendance(DISCUSSION_ID, AttendanceStatus.YES, any()) } returns
            Result.failure(AppError.NoConnection)

        viewModel.onSetAttendance(AttendanceStatus.YES)

        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `accepting the pre-prompt records it and closes it`() = runTest {
        viewModel.onOpenModal(DiscussionDetailsDialog.NotificationPrompt)

        viewModel.onAcceptNotificationPrompt()

        assertNull(viewModel.activeModal.value)
        verify { notificationPromptRepository.setAccepted() }
        verify(VerifyMode.not) { notificationPromptRepository.setSnoozedAt(any()) }
    }

    @Test
    fun `declining the pre-prompt snoozes it and closes it`() = runTest {
        viewModel.onOpenModal(DiscussionDetailsDialog.NotificationPrompt)

        viewModel.onDeclineNotificationPrompt()

        assertNull(viewModel.activeModal.value)
        verify { notificationPromptRepository.setSnoozedAt(any()) }
        verify(VerifyMode.not) { notificationPromptRepository.setAccepted() }
    }

    @Test
    fun `allowing notifications records the answer and registers the device token`() = runTest {
        givenPermissionAnswerRecordable()

        viewModel.onNotificationPermissionAnswered(granted = true)

        verify { pushTokenRepository.onNotificationPermissionAnswered() }
        verifySuspend { pushTokenRepository.register("device-token", PushPlatform.ANDROID) }
    }

    @Test
    fun `denying notifications records the answer and registers nothing`() = runTest {
        givenPermissionAnswerRecordable()
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.DENIED

        viewModel.onNotificationPermissionAnswered(granted = false)

        verify { pushTokenRepository.onNotificationPermissionAnswered() }
        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    private fun givenPermissionAnswerRecordable() {
        every { pushTokenRepository.onNotificationPermissionAnswered() } returns Unit
        every { pushTokenRepository.devicePlatform } returns PushPlatform.ANDROID
        everySuspend { pushTokenRepository.getDeviceToken() } returns "device-token"
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.success(Unit)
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
    fun `deleting the discussion closes the dialog confirms it and leaves the screen`() = runTest {
        val commands = collectNavCommands()
        val effects = collectScreenEffects()
        loadWith(detail(myRole = Role.OWNER))
        everySuspend { discussionRepository.deleteDiscussion(DISCUSSION_ID) } returns Result.success(Unit)
        viewModel.onOpenModal(DiscussionDetailsDialog.DeleteDiscussion)

        viewModel.onDeleteDiscussion()

        assertNull(viewModel.activeModal.value)
        assertEquals(ScreenEffect.ShowSnackbar.success("Discussion deleted"), effects.last())
        assertEquals(listOf<NavCommand>(NavCommand.Back), commands)
    }

    @Test
    fun `members cannot delete the discussion`() = runTest {
        val commands = collectNavCommands()
        loadWith(detail(myRole = Role.MEMBER))

        viewModel.onDeleteDiscussion()

        verifySuspend(VerifyMode.not) { discussionRepository.deleteDiscussion(any()) }
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `failed delete keeps the screen open`() = runTest {
        val commands = collectNavCommands()
        loadWith(detail(myRole = Role.ADMIN))
        everySuspend { discussionRepository.deleteDiscussion(DISCUSSION_ID) } returns Result.failure(AppError.ServerError)

        viewModel.onDeleteDiscussion()

        assertTrue(commands.isEmpty())
        assertFalse(viewModel.state.value.isOperationInProgress)
    }

    @Test
    fun `editing the discussion updates the header and closes the sheet`() = runTest {
        loadWith(detail(myRole = Role.OWNER))
        val newDate = LocalDateTime(2099, 4, 2, 18, 30)
        everySuspend { discussionRepository.updateDiscussion(DISCUSSION_ID, "Part Two", newDate, "Cafe") } returns
            Result.success(discussion.copy(title = "Part Two", date = newDate, location = "Cafe"))
        viewModel.onOpenModal(DiscussionDetailsSheet.EditDiscussion)

        viewModel.onUpdateDiscussion("Part Two", "Cafe", newDate)

        val state = viewModel.state.value
        assertNull(viewModel.activeModal.value)
        assertEquals("Part Two", state.header?.title)
        assertEquals("Cafe", state.header?.location)
        assertEquals("Dune", state.header?.bookTitle)
    }

    // -------------------------------------------------------------------------
    // Board
    // -------------------------------------------------------------------------

    private fun boardPost(
        id: String,
        authorId: String = "m2",
        kind: BoardPostKind = BoardPostKind.POST,
        content: String? = if (kind == BoardPostKind.POST) "Post $id" else null,
        editedAt: LocalDateTime? = null
    ) = BoardPost(
        id = id,
        clubId = "club-1",
        discussionId = DISCUSSION_ID,
        kind = kind,
        content = content,
        hasSpoilers = false,
        author = BoardPostAuthor(memberId = authorId, name = if (authorId == "m1") "Me" else "Ana", handle = "h", avatarPath = null),
        createdAt = LocalDateTime(2026, 11, 30, 10, 0),
        editedAt = editedAt
    )

    private fun page(vararg posts: BoardPost, nextCursor: String? = null, myReady: Boolean = false) =
        Result.success(BoardFeedPage(posts = posts.toList(), nextCursor = nextCursor, myReady = myReady))

    private fun boardReturns(result: Result<BoardFeedPage>, cursor: String? = null) {
        everySuspend { boardRepository.getFeedPage(DISCUSSION_ID, any(), cursor) } returns result
    }

    @Test
    fun `load shows the header and attendance without waiting for the Board`() = runTest {
        val board = CompletableDeferred<Result<BoardFeedPage>>()
        everySuspend { boardRepository.getFeedPage(DISCUSSION_ID, any(), null) } calls { board.await() }

        loadWith(detail())

        val state = viewModel.state.value
        assertEquals("Part One", state.header?.title)
        assertNotNull(state.attendance)
        assertTrue(state.isLoadingBoard)

        board.complete(page(boardPost("p1")))
        assertFalse(viewModel.state.value.isLoadingBoard)
        assertEquals(listOf("p1"), viewModel.state.value.posts.map { it.id })
    }

    @Test
    fun `load fetches the Board while the discussion is still loading`() = runTest {
        boardReturns(page(boardPost("p1"), myReady = true))
        val response = CompletableDeferred<Result<DiscussionDetail>>()
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } calls { response.await() }

        viewModel.load(DISCUSSION_ID)

        val state = viewModel.state.value
        assertTrue(state.isLoading)
        assertEquals(listOf("p1"), state.posts.map { it.id })
        assertTrue(state.myReady)
        verifySuspend(VerifyMode.exactly(1)) { boardRepository.getFeedPage(DISCUSSION_ID, GetBoardPageUseCase.PAGE_SIZE, null) }
    }

    @Test
    fun `a Board failure shows a section error and keeps the rest of the screen`() = runTest {
        boardReturns(Result.failure(AppError.NoConnection))

        loadWith(detail())

        val state = viewModel.state.value
        assertNotNull(state.boardError)
        assertFalse(state.isLoadingBoard)
        assertNull(state.error)
        assertNotNull(state.header)
    }

    @Test
    fun `retrying the Board loads its first page again`() = runTest {
        boardReturns(Result.failure(AppError.NoConnection))
        loadWith(detail())
        boardReturns(page(boardPost("p1")))

        viewModel.onRetryBoard()

        assertNull(viewModel.state.value.boardError)
        assertEquals(listOf("p1"), viewModel.state.value.posts.map { it.id })
    }

    @Test
    fun `loading more appends the next page until there is no cursor`() = runTest {
        boardReturns(page(boardPost("p1"), nextCursor = "c1"))
        boardReturns(page(boardPost("p2"), nextCursor = null), cursor = "c1")
        loadWith(detail())

        viewModel.onLoadMoreBoard()
        viewModel.onLoadMoreBoard()

        val state = viewModel.state.value
        assertEquals(listOf("p1", "p2"), state.posts.map { it.id })
        assertNull(state.nextCursor)
        assertFalse(state.isLoadingMore)
        verifySuspend(VerifyMode.exactly(1)) { boardRepository.getFeedPage(DISCUSSION_ID, any(), "c1") }
    }

    @Test
    fun `pull to refresh reloads the discussion and the Board from the first page`() = runTest {
        boardReturns(page(boardPost("p1"), nextCursor = "c1"))
        boardReturns(page(boardPost("p2")), cursor = "c1")
        loadWith(detail())
        viewModel.onLoadMoreBoard()
        boardReturns(page(boardPost("p3"), boardPost("p1")))

        viewModel.onRefresh()

        assertEquals(listOf("p3", "p1"), viewModel.state.value.posts.map { it.id })
        verifySuspend(VerifyMode.exactly(2)) { boardRepository.getFeedPage(DISCUSSION_ID, any(), null) }
        verifySuspend(VerifyMode.exactly(2)) { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) }
    }

    @Test
    fun `a failed Board refresh keeps the posts on screen`() = runTest {
        boardReturns(page(boardPost("p1")))
        loadWith(detail())
        boardReturns(Result.failure(AppError.NoConnection))

        viewModel.onRefresh()

        assertNull(viewModel.state.value.boardError)
        assertEquals(listOf("p1"), viewModel.state.value.posts.map { it.id })
    }

    @Test
    fun `posting puts the new post at the top and closes the composer`() = runTest {
        boardReturns(page(boardPost("p1")))
        loadWith(detail())
        everySuspend { boardRepository.createPost(DISCUSSION_ID, "Hello", true) } returns
            Result.success(boardPost("p2", authorId = "m1", content = "Hello"))
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)

        viewModel.onSubmitPost("Hello", hasSpoilers = true)

        val state = viewModel.state.value
        assertNull(viewModel.activeModal.value)
        assertEquals(listOf("p2", "p1"), state.posts.map { it.id })
        assertTrue(state.posts.first().isMine)
    }

    @Test
    fun `a failed post keeps the composer open`() = runTest {
        loadWith(detail())
        everySuspend { boardRepository.createPost(any(), any(), any()) } returns Result.failure(AppError.ServerError)
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)

        viewModel.onSubmitPost("Hello", hasSpoilers = false)

        assertEquals(DiscussionDetailsSheet.ComposePost, viewModel.activeModal.value)
        assertFalse(viewModel.state.value.isOperationInProgress)
    }

    @Test
    fun `posting empty or too long text makes no call`() = runTest {
        loadWith(detail())
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)

        viewModel.onSubmitPost("   ", hasSpoilers = false)
        viewModel.onSubmitPost("a".repeat(2_001), hasSpoilers = false)

        verifySuspend(VerifyMode.not) { boardRepository.createPost(any(), any(), any()) }
        assertEquals(DiscussionDetailsSheet.ComposePost, viewModel.activeModal.value)
    }

    @Test
    fun `editing a post replaces it in place and marks it edited`() = runTest {
        boardReturns(page(boardPost("p1"), boardPost("p2", authorId = "m1"), boardPost("p3")))
        loadWith(detail())
        everySuspend { boardRepository.updatePost("p2", "Changed", false) } returns
            Result.success(boardPost("p2", authorId = "m1", content = "Changed", editedAt = LocalDateTime(2026, 12, 1, 9, 0)))
        viewModel.onOpenModal(DiscussionDetailsSheet.EditPost("p2"))

        viewModel.onSubmitPost("Changed", hasSpoilers = false)

        val state = viewModel.state.value
        assertNull(viewModel.activeModal.value)
        assertEquals(listOf("p1", "p2", "p3"), state.posts.map { it.id })
        assertEquals("Changed", state.posts[1].content)
        assertTrue(state.posts[1].isEdited)
    }

    @Test
    fun `deleting a post asks first then removes it from the feed`() = runTest {
        boardReturns(page(boardPost("p1", authorId = "m1"), boardPost("p2")))
        loadWith(detail())
        everySuspend { boardRepository.deletePost("p1") } returns Result.success(Unit)
        viewModel.onOpenModal(DiscussionDetailsDialog.DeletePost("p1"))

        viewModel.onDeletePost()

        val state = viewModel.state.value
        assertNull(viewModel.activeModal.value)
        assertEquals(listOf("p2"), state.posts.map { it.id })
    }

    @Test
    fun `a failed delete keeps the post`() = runTest {
        boardReturns(page(boardPost("p1", authorId = "m1")))
        loadWith(detail())
        everySuspend { boardRepository.deletePost("p1") } returns Result.failure(AppError.ServerError)
        viewModel.onOpenModal(DiscussionDetailsDialog.DeletePost("p1"))

        viewModel.onDeletePost()

        assertEquals(listOf("p1"), viewModel.state.value.posts.map { it.id })
    }

    @Test
    fun `closing the new post composer keeps the text and spoiler switch as a draft`() = runTest {
        loadWith(detail())
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)

        viewModel.onCloseComposer("Half a thought", hasSpoilers = true)

        var state = viewModel.state.value
        assertNull(viewModel.activeModal.value)
        assertEquals("Half a thought", state.postDraft)
        assertTrue(state.postDraftHasSpoilers)

        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)

        state = viewModel.state.value
        assertEquals(DiscussionDetailsSheet.ComposePost, viewModel.activeModal.value)
        assertEquals("Half a thought", state.postDraft)
        assertTrue(state.postDraftHasSpoilers)
    }

    @Test
    fun `posting clears the draft`() = runTest {
        loadWith(detail())
        everySuspend { boardRepository.createPost(DISCUSSION_ID, "Hello", true) } returns
            Result.success(boardPost("p2", authorId = "m1", content = "Hello"))
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)
        viewModel.onCloseComposer("Hello", hasSpoilers = true)
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)

        viewModel.onSubmitPost("Hello", hasSpoilers = true)

        val state = viewModel.state.value
        assertEquals("", state.postDraft)
        assertFalse(state.postDraftHasSpoilers)
    }

    @Test
    fun `a failed post keeps the draft`() = runTest {
        loadWith(detail())
        everySuspend { boardRepository.createPost(any(), any(), any()) } returns Result.failure(AppError.ServerError)
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)
        viewModel.onCloseComposer("Hello", hasSpoilers = false)
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)

        viewModel.onSubmitPost("Hello", hasSpoilers = false)

        assertEquals("Hello", viewModel.state.value.postDraft)
    }

    @Test
    fun `closing an edit just closes and leaves the new post draft alone`() = runTest {
        boardReturns(page(boardPost("p1", authorId = "m1", content = "Original")))
        loadWith(detail())
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)
        viewModel.onCloseComposer("My draft", hasSpoilers = true)
        viewModel.onOpenModal(DiscussionDetailsSheet.EditPost("p1"))

        viewModel.onCloseComposer("Original but changed", hasSpoilers = false)

        val state = viewModel.state.value
        assertNull(viewModel.activeModal.value)
        assertEquals("My draft", state.postDraft)
        assertTrue(state.postDraftHasSpoilers)
        assertEquals("Original", state.posts.single().content)
    }

    @Test
    fun `turning Ready on puts my entry at the top`() = runTest {
        boardReturns(page(boardPost("p1")))
        loadWith(detail())
        everySuspend { boardRepository.setReady(DISCUSSION_ID) } returns
            Result.success(boardPost("r1", authorId = "m1", kind = BoardPostKind.READY))

        viewModel.onToggleReady()

        val state = viewModel.state.value
        assertTrue(state.myReady)
        assertEquals(listOf("r1", "p1"), state.posts.map { it.id })
        assertTrue(state.posts.first().isMine)
    }

    @Test
    fun `turning Ready off removes my entry`() = runTest {
        boardReturns(page(boardPost("r1", authorId = "m1", kind = BoardPostKind.READY), boardPost("r2", kind = BoardPostKind.READY), myReady = true))
        loadWith(detail())
        everySuspend { boardRepository.clearReady(DISCUSSION_ID) } returns Result.success(Unit)

        viewModel.onToggleReady()

        val state = viewModel.state.value
        assertFalse(state.myReady)
        assertEquals(listOf("r2"), state.posts.map { it.id })
    }

    @Test
    fun `a new post and Ready on animate in`() = runTest {
        boardReturns(page(boardPost("p1")))
        loadWith(detail())
        everySuspend { boardRepository.createPost(DISCUSSION_ID, "Hello", false) } returns
            Result.success(boardPost("p2", authorId = "m1", content = "Hello"))
        everySuspend { boardRepository.setReady(DISCUSSION_ID) } returns
            Result.success(boardPost("r1", authorId = "m1", kind = BoardPostKind.READY))
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)

        var before = viewModel.state.value.posts
        viewModel.onSubmitPost("Hello", hasSpoilers = false)
        assertTrue(viewModel.state.value.animatesBoardChange(from = before))

        before = viewModel.state.value.posts
        viewModel.onToggleReady()
        assertTrue(viewModel.state.value.animatesBoardChange(from = before))
        assertEquals(setOf("p2", "r1"), viewModel.state.value.enteringPostIds)
    }

    @Test
    fun `a deleted post is marked as leaving before the call and animates out`() = runTest {
        boardReturns(page(boardPost("p1", authorId = "m1"), boardPost("p2")))
        loadWith(detail())
        val response = CompletableDeferred<Result<Unit>>()
        everySuspend { boardRepository.deletePost("p1") } calls { response.await() }
        viewModel.onOpenModal(DiscussionDetailsDialog.DeletePost("p1"))
        val before = viewModel.state.value.posts

        viewModel.onDeletePost()
        assertEquals(setOf("p1"), viewModel.state.value.leavingPostIds)
        assertEquals(listOf("p1", "p2"), viewModel.state.value.posts.map { it.id })

        response.complete(Result.success(Unit))
        assertEquals(listOf("p2"), viewModel.state.value.posts.map { it.id })
        assertTrue(viewModel.state.value.animatesBoardChange(from = before))
    }

    @Test
    fun `a failed delete unmarks the post`() = runTest {
        boardReturns(page(boardPost("p1", authorId = "m1")))
        loadWith(detail())
        everySuspend { boardRepository.deletePost("p1") } returns Result.failure(AppError.ServerError)
        viewModel.onOpenModal(DiscussionDetailsDialog.DeletePost("p1"))

        viewModel.onDeletePost()

        assertTrue(viewModel.state.value.leavingPostIds.isEmpty())
    }

    @Test
    fun `Ready off animates my entry out and a failed one unmarks it`() = runTest {
        boardReturns(page(boardPost("r1", authorId = "m1", kind = BoardPostKind.READY), myReady = true))
        loadWith(detail())
        everySuspend { boardRepository.clearReady(DISCUSSION_ID) } returns Result.failure(AppError.ServerError)

        viewModel.onToggleReady()
        assertTrue(viewModel.state.value.leavingPostIds.isEmpty())

        everySuspend { boardRepository.clearReady(DISCUSSION_ID) } returns Result.success(Unit)
        val before = viewModel.state.value.posts
        viewModel.onToggleReady()

        assertTrue(viewModel.state.value.posts.isEmpty())
        assertTrue(viewModel.state.value.animatesBoardChange(from = before))
    }

    @Test
    fun `refresh paging and edits never animate`() = runTest {
        boardReturns(page(boardPost("p1", authorId = "m1"), nextCursor = "c1"))
        boardReturns(page(boardPost("p2")), cursor = "c1")
        loadWith(detail())
        everySuspend { boardRepository.createPost(DISCUSSION_ID, "Hello", false) } returns
            Result.success(boardPost("p3", authorId = "m1", content = "Hello"))
        everySuspend { boardRepository.updatePost("p1", "Changed", false) } returns
            Result.success(boardPost("p1", authorId = "m1", content = "Changed"))
        viewModel.onOpenModal(DiscussionDetailsSheet.ComposePost)
        viewModel.onSubmitPost("Hello", hasSpoilers = false)

        var before = viewModel.state.value.posts
        viewModel.onLoadMoreBoard()
        assertFalse(viewModel.state.value.animatesBoardChange(from = before))

        viewModel.onOpenModal(DiscussionDetailsSheet.EditPost("p1"))
        before = viewModel.state.value.posts
        viewModel.onSubmitPost("Changed", hasSpoilers = false)
        assertFalse(viewModel.state.value.animatesBoardChange(from = before))

        boardReturns(page(boardPost("p4"), boardPost("p1", authorId = "m1")))
        before = viewModel.state.value.posts
        viewModel.onRefresh()
        val state = viewModel.state.value
        assertFalse(state.animatesBoardChange(from = before))
        assertTrue(state.enteringPostIds.isEmpty())
        assertTrue(state.leavingPostIds.isEmpty())
    }

    @Test
    fun `a Ready conflict reloads the discussion and keeps the entry as it was`() = runTest {
        boardReturns(page(boardPost("r1", authorId = "m1", kind = BoardPostKind.READY), myReady = true))
        loadWith(detail())
        everySuspend { boardRepository.clearReady(DISCUSSION_ID) } returns Result.failure(AppError.Conflict())
        everySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, any()) } returns
            Result.success(detail(date = LocalDateTime(2020, 1, 1, 19, 0)))

        viewModel.onToggleReady()

        val state = viewModel.state.value
        assertTrue(state.myReady)
        assertEquals(listOf("r1"), state.posts.map { it.id })
        assertTrue(state.header!!.isPast)
        assertFalse(state.isRefreshing)
        verifySuspend { discussionRepository.getDiscussionDetail(DISCUSSION_ID, true) }
    }

    @Test
    fun `a member gets the overflow only on their own written posts`() = runTest {
        boardReturns(page(boardPost("mine", authorId = "m1"), boardPost("theirs"), boardPost("ready", authorId = "m1", kind = BoardPostKind.READY)))
        loadWith(detail(myRole = Role.MEMBER))

        val posts = viewModel.state.value.posts.associateBy { it.id }
        assertTrue(posts.getValue("mine").canEdit)
        assertTrue(posts.getValue("mine").canDelete)
        assertFalse(posts.getValue("theirs").canEdit)
        assertFalse(posts.getValue("theirs").canDelete)
        assertFalse(posts.getValue("ready").canEdit)
        assertFalse(posts.getValue("ready").canDelete)
    }

    @Test
    fun `owners and admins can delete other members posts but not edit them`() = runTest {
        boardReturns(page(boardPost("theirs"), boardPost("ready", kind = BoardPostKind.READY)))
        loadWith(detail(myRole = Role.ADMIN))

        val posts = viewModel.state.value.posts.associateBy { it.id }
        assertFalse(posts.getValue("theirs").canEdit)
        assertTrue(posts.getValue("theirs").canDelete)
        assertFalse(posts.getValue("ready").canDelete)
    }

    @Test
    fun `revealed spoilers and expanded posts are kept per post`() = runTest {
        loadWith(detail())

        viewModel.onRevealSpoiler("p1")
        viewModel.onExpandPost("p2")
        assertEquals(setOf("p1"), viewModel.state.value.revealedSpoilerIds)
        assertEquals(setOf("p2"), viewModel.state.value.expandedPostIds)

        viewModel.onHideSpoiler("p1")
        assertTrue(viewModel.state.value.revealedSpoilerIds.isEmpty())
    }

    @Test
    fun `postTimeLabel capitalizes just now`() {
        val now = 1_800_000_000_000L
        assertEquals("Just now", postTimeLabel(now - 30_000, now))
        assertEquals("5m", postTimeLabel(now - 5 * 60_000, now))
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

    /** Collects every navigation command sent from here on. */
    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }

    /** Collects every screen effect the ViewModel sends from here on. */
    private fun TestScope.collectScreenEffects(): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }
}
