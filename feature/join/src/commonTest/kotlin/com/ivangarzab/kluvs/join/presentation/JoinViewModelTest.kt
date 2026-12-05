package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.join.domain.JoinAfterSignInUseCase
import com.ivangarzab.kluvs.join.domain.JoinClubUseCase
import com.ivangarzab.kluvs.join.domain.ObserveIsAuthenticatedUseCase
import com.ivangarzab.kluvs.join.domain.PreviewInviteUseCase
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.ClubPreview
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class JoinViewModelTest {

    private lateinit var joinRepository: JoinRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var previewInvite: PreviewInviteUseCase
    private lateinit var joinClub: JoinClubUseCase
    private lateinit var isAuthenticatedFlow: MutableStateFlow<Boolean>

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testPreview = ClubPreview(id = "club-1", name = "Sci-Fi Club")
    private val navigator = Navigator()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its Navigator from Koin
        startKoin { modules(module { single { navigator } }) }
        joinRepository = mock<JoinRepository>()
        authRepository = mock<AuthRepository>()

        isAuthenticatedFlow = MutableStateFlow(false)
        every { authRepository.isAuthenticated } returns isAuthenticatedFlow

        previewInvite = PreviewInviteUseCase(joinRepository)
        joinClub = JoinClubUseCase(joinRepository)
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    private fun createViewModel() =
        JoinViewModel(previewInvite, joinClub, JoinAfterSignInUseCase(joinRepository), ObserveIsAuthenticatedUseCase(authRepository))

    /** Types [typed] and previews its club, as Join is ignored until a club is previewed. */
    private fun JoinViewModel.preview(typed: String = "token-1") {
        everySuspend { joinRepository.previewInvite(typed.trim()) } returns Result.success(testPreview)
        onTokenChanged(typed)
        previewInvite()
    }

    @Test
    fun `previewInvite success updates preview`() = runTest {
        val viewModel = createViewModel()

        viewModel.preview()

        val state = viewModel.state.value
        assertFalse(state.isLoadingPreview)
        assertEquals(testPreview, state.preview)
        assertNull(state.previewError)
        assertTrue(state.canJoin)
    }

    @Test
    fun `previewInvite failure surfaces invalid or expired error`() = runTest {
        val viewModel = createViewModel()
        everySuspend { joinRepository.previewInvite("bad-token") } returns Result.failure(Exception("404"))

        viewModel.onTokenChanged("bad-token")
        viewModel.previewInvite()

        val state = viewModel.state.value
        assertFalse(state.isLoadingPreview)
        assertNull(state.preview)
        assertEquals("This invite link is invalid or has expired.", state.previewError)
        assertFalse(state.canJoin)
    }

    @Test
    fun `previewInvite does nothing for a blank code`() = runTest {
        val viewModel = createViewModel()

        viewModel.onTokenChanged("   ")
        viewModel.previewInvite()

        assertFalse(viewModel.state.value.canPreview)
        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { joinRepository.previewInvite(any()) }
    }

    @Test
    fun `onTokenChanged clears the previewed club`() = runTest {
        val viewModel = createViewModel()
        viewModel.preview()

        viewModel.onTokenChanged("token-2")

        assertNull(viewModel.state.value.preview)
        assertFalse(viewModel.state.value.canJoin)
    }

    @Test
    fun `onJoinClicked while signed in joins and opens the club`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = true
        val viewModel = createViewModel()
        everySuspend { joinRepository.joinClub("token-1") } returns Result.success("club-1")
        viewModel.preview()

        viewModel.onJoinClicked()

        assertFalse(viewModel.state.value.isJoining)
        assertEquals(listOf<NavCommand>(NavCommand.Open(Destination.ClubDetails("club-1"))), commands)
    }

    @Test
    fun `a code with surrounding spaces previews and joins`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = true
        val viewModel = createViewModel()
        everySuspend { joinRepository.joinClub("token-1") } returns Result.success("club-1")
        viewModel.preview(" token-1 ")

        viewModel.onJoinClicked()

        assertEquals(testPreview, viewModel.state.value.preview)
        verifySuspend { joinRepository.joinClub("token-1") }
        assertEquals(listOf<NavCommand>(NavCommand.Open(Destination.ClubDetails("club-1"))), commands)
    }

    @Test
    fun `onJoinClicked while signed out keeps the invite and pushes Login without joining`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = false
        every { joinRepository.setPendingInvite("token-1") } returns Unit
        val viewModel = createViewModel()
        viewModel.preview()

        viewModel.onJoinClicked()

        verify { joinRepository.setPendingInvite("token-1") }
        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { joinRepository.joinClub(any()) }
        assertEquals(listOf<NavCommand>(NavCommand.Navigate(Destination.Login)), commands)
    }

    @Test
    fun `onJoinClicked failure surfaces error message`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = true
        val viewModel = createViewModel()
        everySuspend { joinRepository.joinClub("token-1") } returns Result.failure(AppError.Conflict("Already a member"))
        viewModel.preview()

        viewModel.onJoinClicked()

        val state = viewModel.state.value
        assertFalse(state.isJoining)
        assertEquals("Already a member", state.joinError)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `onJoinClicked does nothing before a preview`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = true
        val viewModel = createViewModel()

        viewModel.onTokenChanged("token-1")
        viewModel.onJoinClicked()

        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { joinRepository.joinClub(any()) }
        assertTrue(commands.isEmpty())
    }

    /** Collects every navigation command sent from here on. */
    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }
}
