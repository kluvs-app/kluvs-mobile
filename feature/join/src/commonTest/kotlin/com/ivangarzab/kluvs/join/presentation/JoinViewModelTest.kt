package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.JoinClubUseCase
import com.ivangarzab.kluvs.data.domain.PreviewInviteUseCase
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.join.domain.JoinAfterSignInUseCase
import com.ivangarzab.kluvs.join.domain.ObserveIsAuthenticatedUseCase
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

    /** Types [token] and previews its club, as the Join button only shows after a preview. */
    private fun JoinViewModel.preview(token: String = "token-1") {
        everySuspend { joinRepository.previewInvite(token) } returns Result.success(testPreview)
        onTokenChanged(token)
        previewInvite()
    }

    @Test
    fun `previewInvite success updates preview`() = runTest {
        val viewModel = createViewModel()

        viewModel.preview()

        val form = viewModel.state.value.form
        assertFalse(form.isLoadingPreview)
        assertEquals(testPreview, form.preview)
        assertNull(form.previewError)
    }

    @Test
    fun `previewInvite failure surfaces invalid or expired error`() = runTest {
        val viewModel = createViewModel()
        everySuspend { joinRepository.previewInvite("bad-token") } returns Result.failure(Exception("404"))

        viewModel.onTokenChanged("bad-token")
        viewModel.previewInvite()

        val form = viewModel.state.value.form
        assertFalse(form.isLoadingPreview)
        assertNull(form.preview)
        assertEquals("This invite link is invalid or has expired.", form.previewError)
    }

    @Test
    fun `onJoinClicked while signed in joins and opens the club`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = true
        val viewModel = createViewModel()
        everySuspend { joinRepository.joinClub("token-1") } returns Result.success("club-1")
        viewModel.preview()

        viewModel.onJoinClicked()

        assertFalse(viewModel.state.value.form.isJoining)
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

        val form = viewModel.state.value.form
        assertFalse(form.isJoining)
        assertEquals("Already a member", form.joinError)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `onJoinClicked does nothing before a preview`() = runTest {
        isAuthenticatedFlow.value = true
        val viewModel = createViewModel()

        viewModel.onTokenChanged("token-1")
        viewModel.onJoinClicked()

        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { joinRepository.joinClub(any()) }
    }

    /** Collects every navigation command sent from here on. */
    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }
}
