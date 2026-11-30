package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.clubs.domain.ClearAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.CreateDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.DeleteDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.DiscussionNoteAutosaver
import com.ivangarzab.kluvs.clubs.domain.GetCachedDiscussionUseCase
import com.ivangarzab.kluvs.clubs.domain.GetClubMembersUseCase
import com.ivangarzab.kluvs.clubs.domain.GetDiscussionDetailUseCase
import com.ivangarzab.kluvs.clubs.domain.GetSignedInUserIdUseCase
import com.ivangarzab.kluvs.clubs.domain.SetAttendanceUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionNoteUseCase
import com.ivangarzab.kluvs.clubs.domain.UpdateDiscussionUseCase
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionAttendanceRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionNoteRepository
import com.ivangarzab.kluvs.data.repositories.DiscussionRepository
import com.ivangarzab.kluvs.model.AttendanceRoster
import com.ivangarzab.kluvs.model.BookSummary
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.Discussion
import com.ivangarzab.kluvs.model.DiscussionDetail
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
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
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class DiscussionDetailsViewModelHelperTest {

    private lateinit var discussionRepository: DiscussionRepository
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
        everySuspend { discussionRepository.getCachedDiscussion(any()) } returns null
        everySuspend { clubRepository.getClub(any(), any(), any()) } returns Result.success(Club(id = "club-1", name = "Club"))
        every { authRepository.currentUser } returns MutableStateFlow(null)

        testScope = CoroutineScope(testDispatcher + Job())

        viewModel = DiscussionDetailsViewModel(
            getDiscussionDetail = GetDiscussionDetailUseCase(discussionRepository),
            getCachedDiscussion = GetCachedDiscussionUseCase(discussionRepository),
            getClubMembers = GetClubMembersUseCase(clubRepository, avatarRepository),
            getSignedInUserId = GetSignedInUserIdUseCase(authRepository),
            setAttendanceUseCase = SetAttendanceUseCase(attendanceRepository),
            clearAttendanceUseCase = ClearAttendanceUseCase(attendanceRepository),
            updateDiscussionUseCase = UpdateDiscussionUseCase(discussionRepository),
            deleteDiscussionUseCase = DeleteDiscussionUseCase(discussionRepository),
            formatDateTime = FormatDateTimeUseCase(),
            noteAutosaver = DiscussionNoteAutosaver(
                createDiscussionNoteUseCase = CreateDiscussionNoteUseCase(noteRepository),
                updateDiscussionNoteUseCase = UpdateDiscussionNoteUseCase(noteRepository),
                deleteDiscussionNoteUseCase = DeleteDiscussionNoteUseCase(noteRepository),
                appScope = testScope,
            ),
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
    fun `observeState immediately calls callback with current state`() = runTest {
        var receivedState: DiscussionDetailsState? = null

        val closeable = helper.observeState { receivedState = it }

        assertTrue(receivedState!!.isLoading)
        closeable.close()
    }

    @Test
    fun `load passes through to the ViewModel`() = runTest {
        everySuspend { discussionRepository.getDiscussionDetail("d1") } returns Result.success(detail)

        helper.load("d1")

        assertEquals("Part One", viewModel.state.value.header?.title)
        assertTrue(viewModel.state.value.canManage)
    }

    @Test
    fun `discussionDateIso returns the loaded discussion date`() = runTest {
        everySuspend { discussionRepository.getDiscussionDetail("d1") } returns Result.success(detail)
        helper.load("d1")

        assertEquals("2099-03-01T19:00:00", helper.discussionDateIso())
    }

    @Test
    fun `onOpenSheet and onDismissSheet pass through to the ViewModel`() = runTest {
        helper.onOpenSheet(DiscussionDetailsSheet.Roster)
        assertEquals(DiscussionDetailsSheet.Roster, viewModel.state.value.activeSheet)

        helper.onDismissSheet()
        assertNull(viewModel.state.value.activeSheet)
    }

    @Test
    fun `onOpenDialog and onDismissDialog pass through to the ViewModel`() = runTest {
        helper.onOpenDialog(DiscussionDetailsDialog.DeleteDiscussion)
        assertEquals(DiscussionDetailsDialog.DeleteDiscussion, viewModel.state.value.activeDialog)

        helper.onDismissDialog()
        assertNull(viewModel.state.value.activeDialog)
    }
}
