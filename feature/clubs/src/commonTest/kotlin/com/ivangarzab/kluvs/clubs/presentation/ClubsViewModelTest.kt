package com.ivangarzab.kluvs.clubs.presentation

import com.ivangarzab.kluvs.clubs.domain.CreateClubUseCase
import com.ivangarzab.kluvs.clubs.domain.GetMemberClubsUseCase
import com.ivangarzab.kluvs.data.domain.JoinClubUseCase
import com.ivangarzab.kluvs.data.domain.PreviewInviteUseCase
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.ClubRepository
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.ClubPreview
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarTone
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClubsViewModelTest {

    private lateinit var clubRepository: ClubRepository
    private lateinit var memberRepository: MemberRepository
    private lateinit var avatarRepository: AvatarRepository
    private lateinit var joinRepository: JoinRepository
    private lateinit var viewModel: ClubsViewModel
    private val platformEffectHandler = mock<PlatformEffectHandler>(MockMode.autoUnit)
    private val navigator = Navigator()
    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its PlatformEffectHandler and Navigator from Koin
        startKoin {
            modules(module {
                single<PlatformEffectHandler> { platformEffectHandler }
                single { navigator }
            })
        }
        clubRepository = mock<ClubRepository>()
        memberRepository = mock<MemberRepository>()
        avatarRepository = mock<AvatarRepository>()
        joinRepository = mock<JoinRepository>()
        every { avatarRepository.getAvatarUrl(any()) } returns null

        // Use REAL UseCases with mocked repositories
        viewModel = ClubsViewModel(
            GetMemberClubsUseCase(memberRepository, clubRepository, avatarRepository),
            CreateClubUseCase(clubRepository, memberRepository),
            PreviewInviteUseCase(joinRepository),
            JoinClubUseCase(joinRepository)
        )
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    private val clubA = Club(id = "club-a", name = "Club A", members = emptyList())
    private val clubB = Club(id = "club-b", name = "Club B", members = emptyList())

    /** The signed-in member "u1" belongs to [clubs]. */
    private fun memberOf(vararg clubs: Club) {
        clubs.forEach { club -> everySuspend { clubRepository.getClub(club.id, any(), any()) } returns Result.success(club) }
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns
            Result.success(Member(id = "m1", userId = "u1", name = "Alice", clubs = clubs.toList()))
    }

    @Test
    fun `initial state is loading with no clubs`() {
        val state = viewModel.state.value
        assertTrue(state.isLoading)
        assertTrue(state.clubs.isEmpty())
        assertNull(state.error)
    }

    @Test
    fun `loadUserClubs shows the member's clubs`() = runTest {
        memberOf(clubA, clubB)

        viewModel.loadUserClubs("u1")

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(listOf("club-a", "club-b"), state.clubs.map { it.id })
    }

    @Test
    fun `loadUserClubs with no clubs leaves an empty list`() = runTest {
        memberOf()

        viewModel.loadUserClubs("u1")

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.clubs.isEmpty())
    }

    @Test
    fun `a failed first load shows the error page`() = runTest {
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.failure(Exception("offline"))

        viewModel.loadUserClubs("u1")

        assertNotNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `a failed reload keeps the list on screen without an error`() = runTest {
        memberOf(clubA)
        viewModel.loadUserClubs("u1")
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.failure(Exception("offline"))

        viewModel.loadUserClubs("u1")

        assertEquals(listOf("club-a"), viewModel.state.value.clubs.map { it.id })
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `a failed pull to refresh keeps the list and reports via snackbar`() = runTest {
        val effects = collectScreenEffects()
        memberOf(clubA)
        viewModel.loadUserClubs("u1")
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } returns Result.failure(Exception("offline"))

        viewModel.loadUserClubs("u1", forceRefresh = true)

        assertEquals(listOf("club-a"), viewModel.state.value.clubs.map { it.id })
        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `a newer loadUserClubs cancels the older one so the latest list wins`() = runTest {
        memberOf(clubA, clubB)
        val stale = Member(id = "m1", userId = "u1", name = "Alice", clubs = listOf(Club(id = "club-old", name = "Old")))
        val fresh = Member(id = "m1", userId = "u1", name = "Alice", clubs = listOf(clubA, clubB))
        var calls = 0
        everySuspend { memberRepository.getMemberByUserId("u1", any()) } calls {
            if (calls++ == 0) { delay(1_000); Result.success(stale) } else Result.success(fresh)
        }

        viewModel.loadUserClubs("u1")
        viewModel.loadUserClubs("u1")
        advanceUntilIdle()

        assertEquals(listOf("club-a", "club-b"), viewModel.state.value.clubs.map { it.id })
    }

    @Test
    fun `onCreateClub adds the club and opens it`() = runTest {
        val effects = collectScreenEffects()
        val commands = collectNavCommands()
        memberOf(clubA)
        everySuspend { clubRepository.createClub(name = "New Club", creatorMemberId = "m1") } returns
            Result.success(Club(id = "club-new", name = "New Club"))
        viewModel.loadUserClubs("u1")
        viewModel.onOpenModal(ClubsSheet.CreateClub)

        viewModel.onCreateClub("u1", "New Club")

        val state = viewModel.state.value
        assertEquals(listOf<NavCommand>(NavCommand.Navigate(Destination.ClubDetails("club-new"))), commands)
        assertTrue(state.clubs.any { it.id == "club-new" })
        assertNull(viewModel.activeModal.value)
        assertEquals(SnackbarTone.SUCCESS, effects.lastSnackbar().tone)
    }

    @Test
    fun `a failed create leaves the sheet open`() = runTest {
        val effects = collectScreenEffects()
        val commands = collectNavCommands()
        memberOf(clubA)
        everySuspend { clubRepository.createClub(name = "New Club", creatorMemberId = "m1") } returns
            Result.failure(RuntimeException("Network error"))
        viewModel.onOpenModal(ClubsSheet.CreateClub)

        viewModel.onCreateClub("u1", "New Club")

        assertTrue(commands.isEmpty())
        assertEquals(ClubsSheet.CreateClub, viewModel.activeModal.value)
        assertEquals(SnackbarTone.DANGER, effects.lastSnackbar().tone)
    }

    @Test
    fun `onClubClicked opens the club`() = runTest {
        val commands = collectNavCommands()

        viewModel.onClubClicked("club-a")

        assertEquals(listOf<NavCommand>(NavCommand.Navigate(Destination.ClubDetails("club-a"))), commands)
    }

    @Test
    fun `onPreviewInvite loads the club behind the code into the Join sheet`() = runTest {
        val preview = ClubPreview(id = "club-b", name = "Weird Fiction Club")
        everySuspend { joinRepository.previewInvite("abc123") } returns Result.success(preview)
        viewModel.onOpenModal(ClubsSheet.JoinClub)

        viewModel.onJoinTokenChanged(" abc123 ")
        viewModel.onPreviewInvite()

        val form = viewModel.state.value.joinForm
        assertEquals(preview, form.preview)
        assertFalse(form.isLoadingPreview)
        assertTrue(form.canJoin)
    }

    @Test
    fun `onJoinClicked joins the club then opens it and closes the Join sheet`() = runTest {
        val commands = collectNavCommands()
        everySuspend { joinRepository.previewInvite("abc123") } returns
            Result.success(ClubPreview(id = "club-b", name = "Weird Fiction Club"))
        everySuspend { joinRepository.joinClub("abc123") } returns Result.success("club-b")
        viewModel.onOpenModal(ClubsSheet.JoinClub)
        viewModel.onJoinTokenChanged("abc123")
        viewModel.onPreviewInvite()

        viewModel.onJoinClicked()

        assertEquals(listOf<NavCommand>(NavCommand.Navigate(Destination.ClubDetails("club-b"))), commands)
        assertNull(viewModel.activeModal.value)
        assertEquals("", viewModel.state.value.joinForm.tokenInput)
    }

    @Test
    fun `a failed join leaves the Join sheet open with the error`() = runTest {
        val commands = collectNavCommands()
        everySuspend { joinRepository.previewInvite("abc123") } returns
            Result.success(ClubPreview(id = "club-b", name = "Weird Fiction Club"))
        everySuspend { joinRepository.joinClub("abc123") } returns Result.failure(AppError.Conflict("Already a member"))
        viewModel.onOpenModal(ClubsSheet.JoinClub)
        viewModel.onJoinTokenChanged("abc123")
        viewModel.onPreviewInvite()

        viewModel.onJoinClicked()

        assertTrue(commands.isEmpty())
        assertEquals(ClubsSheet.JoinClub, viewModel.activeModal.value)
        assertEquals("Already a member", viewModel.state.value.joinForm.joinError)
        assertFalse(viewModel.state.value.joinForm.isJoining)
    }

    @Test
    fun `closing the Join sheet clears its form`() = runTest {
        viewModel.onOpenModal(ClubsSheet.JoinClub)
        viewModel.onJoinTokenChanged("abc123")

        viewModel.onDismissModal()
        viewModel.onOpenModal(ClubsSheet.JoinClub)

        assertEquals("", viewModel.state.value.joinForm.tokenInput)
    }

    /** Collects every screen effect the ViewModel sends from here on. */
    private fun TestScope.collectScreenEffects(): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }

    /** Collects every navigation command sent from here on. */
    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }

    private fun List<ScreenEffect>.lastSnackbar() = last() as ScreenEffect.ShowSnackbar
}
