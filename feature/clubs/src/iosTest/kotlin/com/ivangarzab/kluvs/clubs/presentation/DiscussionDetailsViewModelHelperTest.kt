package com.ivangarzab.kluvs.clubs.presentation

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
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.BoardFeedPage
import com.ivangarzab.kluvs.model.BookSummary
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlin.time.ExperimentalTime
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class DiscussionDetailsViewModelHelperTest {

    private lateinit var discussionRepository: DiscussionRepository
    private lateinit var notificationPromptRepository: NotificationPromptRepository
    private lateinit var pushTokenRepository: PushTokenRepository
    private lateinit var viewModel: DiscussionDetailsViewModel
    private lateinit var testScope: CoroutineScope
    private lateinit var helper: DiscussionDetailsViewModelHelper
    private val testDispatcher = UnconfinedTestDispatcher()

    private val detail = DiscussionDetail(
        discussion = Discussion(id = "d1", sessionId = "s1", title = "Part One", date = LocalDateTime(2099, 3, 1, 19, 0)),
        clubId = "club-1",
        book = BookSummary(id = "1", title = "Dune"),
        myRole = Role.OWNER,
        attendance = AttendanceRoster(responses = emptyList(), totalMembers = 1),
        myNote = null
    )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        discussionRepository = mock<DiscussionRepository>()
        val clubRepository = mock<ClubRepository>()
        val avatarRepository = mock<AvatarRepository>()
        val attendanceRepository = mock<DiscussionAttendanceRepository>()
        val noteRepository = mock<DiscussionNoteRepository>()
        val authRepository = mock<AuthRepository>()
        val boardRepository = mock<BoardRepository>()
        notificationPromptRepository = mock<NotificationPromptRepository>(MockMode.autoUnit)
        pushTokenRepository = mock<PushTokenRepository>(MockMode.autoUnit)
        everySuspend { boardRepository.getFeedPage(any(), any(), any()) } returns
            Result.success(BoardFeedPage(posts = emptyList(), nextCursor = null, myReady = false))
        everySuspend { discussionRepository.getCachedDiscussionDetail(any()) } returns null
        everySuspend { clubRepository.getClub(any(), any(), any()) } returns Result.success(Club(id = "club-1", name = "Club"))
        every { authRepository.currentUser } returns MutableStateFlow(null)

        testScope = CoroutineScope(testDispatcher + Job())

        viewModel = DiscussionDetailsViewModel(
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
                mock<MemberRepository>(),
                clubRepository,
                notificationPromptRepository,
                pushTokenRepository
            ),
            recordNotificationPromptAnswer = RecordNotificationPromptAnswerUseCase(notificationPromptRepository),
            recordNotificationPermissionAnswer = RecordNotificationPermissionAnswerUseCase(
                pushTokenRepository,
                RegisterPushTokenUseCase(pushTokenRepository)
            ),
            appScope = testScope,
        )

        startKoin {
            modules(
                module {
                    single<DiscussionDetailsViewModel> { viewModel }
                    single<CoroutineScope> { testScope }
                }
            )
        }

        helper = DiscussionDetailsViewModelHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `onDeclineNotificationPrompt records Not now and closes the prompt`() {
        helper.onOpenModal(DiscussionDetailsDialog.NotificationPrompt)

        helper.onDeclineNotificationPrompt()

        assertNull(viewModel.activeModal.value)
        verify { notificationPromptRepository.setSnoozedAt(any()) }
    }

    @Test
    fun `onNotificationPermissionAnswered records the answer`() {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.DENIED

        helper.onNotificationPermissionAnswered(false)

        verify { pushTokenRepository.onNotificationPermissionAnswered() }
    }

    @Test
    fun `observeState immediately calls callback with current state`() = runTest {
        var receivedState: DiscussionDetailsState? = null

        val closeable = helper.observeState { receivedState = it }

        assertTrue(receivedState!!.isLoading)
        closeable.close()
    }

    @Test
    fun `load passes through to the ViewModel`() = runTest {
        everySuspend { discussionRepository.getDiscussionDetail("d1", any()) } returns Result.success(detail)

        helper.load("d1")

        assertEquals("Part One", viewModel.state.value.header?.title)
        assertTrue(viewModel.state.value.canManage)
    }

    @Test
    fun `discussionDateIso returns the loaded discussion date`() = runTest {
        everySuspend { discussionRepository.getDiscussionDetail("d1", any()) } returns Result.success(detail)
        helper.load("d1")

        assertEquals("2099-03-01T19:00:00", helper.discussionDateIso())
    }

    @Test
    fun `onCloseComposer keeps the new post draft in the ViewModel`() = runTest {
        helper.onOpenModal(DiscussionDetailsSheet.ComposePost)

        helper.onCloseComposer(content = "Half a thought", hasSpoilers = true)

        val state = viewModel.state.value
        assertNull(viewModel.activeModal.value)
        assertEquals("Half a thought", state.postDraft)
        assertTrue(state.postDraftHasSpoilers)
    }

    @Test
    fun `Board spoiler and expand intents pass through to the ViewModel`() = runTest {
        helper.onRevealSpoiler("p1")
        helper.onExpandPost("p2")
        assertEquals(setOf("p1"), viewModel.state.value.revealedSpoilerIds)
        assertEquals(setOf("p2"), viewModel.state.value.expandedPostIds)

        helper.onHideSpoiler("p1")
        assertTrue(viewModel.state.value.revealedSpoilerIds.isEmpty())
    }

    @Test
    fun `canPost follows the post rules`() {
        assertTrue(helper.canPost("Hello"))
        assertFalse(helper.canPost("   "))
        assertFalse(helper.canPost("a".repeat(helper.postMaxLength() + 1)))
    }

    @Test
    fun `postTimeLabel shows just now under a minute`() {
        val now = 1_800_000_000_000L
        assertEquals("Just now", helper.postTimeLabel(now - 10_000, now))
    }
}
