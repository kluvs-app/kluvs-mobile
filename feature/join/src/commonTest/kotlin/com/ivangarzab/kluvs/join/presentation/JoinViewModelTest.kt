package com.ivangarzab.kluvs.join.presentation

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.join.domain.JoinAfterSignInUseCase
import com.ivangarzab.kluvs.join.domain.JoinClubUseCase
import com.ivangarzab.kluvs.join.domain.ObserveIsAuthenticatedUseCase
import com.ivangarzab.kluvs.join.domain.ParseInviteCodeUseCase
import com.ivangarzab.kluvs.join.domain.ParseInviteLinkUseCase
import com.ivangarzab.kluvs.join.domain.PreviewInviteUseCase
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.InviteBook
import com.ivangarzab.kluvs.model.InvitePreview
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarMessage
import com.ivangarzab.kluvs.presentation.effect.SnackbarTone
import com.ivangarzab.kluvs.presentation.state.DateTimeFormat
import com.ivangarzab.kluvs.presentation.util.FormatDateTimeUseCase
import dev.mokkery.answering.returns
import dev.mokkery.answering.calls
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalCoroutinesApi::class)
class JoinViewModelTest {

    private lateinit var joinRepository: JoinRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var isAuthenticatedFlow: MutableStateFlow<Boolean>

    private val testDispatcher = UnconfinedTestDispatcher()
    private val navigator = Navigator()
    private val formatDateTime = FormatDateTimeUseCase()

    private val code = "9f8c1e2a-0000-4444-8888-aabbccddeeff"
    private val otherCode = "11111111-2222-3333-4444-555555555555"
    private val testPreview = InvitePreview(
        id = "club-1",
        name = "Sci-Fi Club",
        memberCount = 12,
        memberInitials = listOf("AB", "CD"),
        currentBook = InviteBook("Dune", "Frank Herbert", null),
        nextDiscussionAt = null,
        foundedYear = 2019
    )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its Navigator from Koin
        startKoin { modules(module { single { navigator } }) }
        joinRepository = mock<JoinRepository>()
        authRepository = mock<AuthRepository>()

        isAuthenticatedFlow = MutableStateFlow(false)
        every { authRepository.isAuthenticated } returns isAuthenticatedFlow
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    private fun createViewModel() = JoinViewModel(
        PreviewInviteUseCase(joinRepository),
        ParseInviteCodeUseCase(ParseInviteLinkUseCase()),
        JoinClubUseCase(joinRepository),
        JoinAfterSignInUseCase(joinRepository),
        ObserveIsAuthenticatedUseCase(authRepository),
        formatDateTime
    )

    /** Types [typed] and waits out the pause, so its preview loads. */
    private fun TestScope.typeCode(viewModel: JoinViewModel, typed: String = code) {
        viewModel.onCodeChanged(typed)
        advanceUntilIdle()
    }

    /** Opens code entry and previews [code] successfully. */
    private fun TestScope.loadedViewModel(): JoinViewModel {
        everySuspend { joinRepository.previewInvite(code) } returns Result.success(testPreview)
        val viewModel = createViewModel()
        viewModel.onStart(null)
        typeCode(viewModel)
        return viewModel
    }

    /** [days] from today, at [hour]:[minute], wall-clock. */
    @OptIn(ExperimentalTime::class)
    private fun daysFromToday(days: Int, hour: Int = 19, minute: Int = 0): LocalDateTime {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        return LocalDateTime(today.plus(days, DateTimeUnit.DAY), LocalTime(hour, minute))
    }

    /** Previews [preview] from a link, so it loads right away. */
    private fun TestScope.loadedFromLink(preview: InvitePreview): InvitationStatus.Loaded {
        everySuspend { joinRepository.previewInvite(code) } returns Result.success(preview)
        val viewModel = createViewModel()
        viewModel.onStart(code)
        advanceUntilIdle()
        return assertIs<InvitationStatus.Loaded>(viewModel.state.value.invitation)
    }

    // Next discussion

    @Test
    fun `a discussion today reads Today at`() = runTest {
        val at = daysFromToday(0, 23, 59)
        val loaded = loadedFromLink(testPreview.copy(nextDiscussionAt = at))

        val expected = "Today at ${formatDateTime(at, DateTimeFormat.TIME_ONLY)}"
        assertEquals(NextDiscussionText(expected, "Next discussion"), loaded.nextDiscussion)
    }

    @Test
    fun `a discussion tomorrow reads Tomorrow at`() = runTest {
        val at = daysFromToday(1, 9, 30)
        val loaded = loadedFromLink(testPreview.copy(nextDiscussionAt = at))

        val expected = "Tomorrow at ${formatDateTime(at, DateTimeFormat.TIME_ONLY)}"
        assertEquals(NextDiscussionText(expected, "Next discussion"), loaded.nextDiscussion)
    }

    @Test
    fun `a later discussion reads its date and time with the days to go`() = runTest {
        val at = daysFromToday(5)
        val loaded = loadedFromLink(testPreview.copy(nextDiscussionAt = at))

        val expected = formatDateTime(at, DateTimeFormat.FULL)
        assertEquals(NextDiscussionText(expected, "Next discussion · in 5 days"), loaded.nextDiscussion)
    }

    @Test
    fun `days to go count by calendar date`() = runTest {
        val loaded = loadedFromLink(testPreview.copy(nextDiscussionAt = daysFromToday(2, 0, 30)))

        assertEquals("Next discussion · in 2 days", loaded.nextDiscussion?.hint)
    }

    @Test
    fun `there is no discussion line without a current book`() = runTest {
        val loaded = loadedFromLink(testPreview.copy(currentBook = null, nextDiscussionAt = daysFromToday(1)))

        assertNull(loaded.nextDiscussion)
    }

    // Code entry

    @Test
    fun `code entry starts in phase 1 with nothing loaded`() = runTest {
        val viewModel = createViewModel()
        viewModel.onStart(null)

        val state = viewModel.state.value
        assertEquals(JoinPhase.CODE_ENTRY, state.phase)
        assertTrue(state.showsCodeField)
        assertEquals(InvitationStatus.Idle, state.invitation)
        assertFalse(state.canJoin)
        assertEquals("Join", state.joinLabel)
    }

    @Test
    fun `a valid code loads its preview after the pause`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.success(testPreview)
        val viewModel = createViewModel()

        viewModel.onCodeChanged(code)
        verifySuspend(VerifyMode.not) { joinRepository.previewInvite(any()) }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(JoinPhase.INVITATION, state.phase)
        val loaded = assertIs<InvitationStatus.Loaded>(state.invitation)
        assertEquals(testPreview, loaded.preview)
        assertEquals("12 members · since 2019", loaded.countLine)
        assertEquals(code, state.token)
        assertTrue(state.showsCodeLine)
        assertEquals("9f8c1e2a…eeff", state.shortCode)
        assertTrue(state.canJoin)
    }

    @Test
    fun `the preview shows loading in phase 1 with the field disabled`() = runTest {
        val response = CompletableDeferred<Result<InvitePreview>>()
        everySuspend { joinRepository.previewInvite(code) } calls { response.await() }
        val viewModel = createViewModel()

        typeCode(viewModel)

        val state = viewModel.state.value
        assertEquals(InvitationStatus.Loading, state.invitation)
        assertEquals(JoinPhase.CODE_ENTRY, state.phase)
        assertTrue(state.showsCodeField)
        assertFalse(state.isCodeFieldEnabled)
        assertFalse(state.canJoin)
        response.complete(Result.success(testPreview))
    }

    @Test
    fun `a pasted invite link previews its token`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.success(testPreview)
        val viewModel = createViewModel()

        typeCode(viewModel, "https://app.kluvs.com/join/$code")

        verifySuspend { joinRepository.previewInvite(code) }
        assertEquals(code, viewModel.state.value.token)
        assertIs<InvitationStatus.Loaded>(viewModel.state.value.invitation)
    }

    @Test
    fun `text that can't be a code shows the inline error without a request`() = runTest {
        val viewModel = createViewModel()

        typeCode(viewModel, "hello there")

        val state = viewModel.state.value
        assertEquals(JoinViewModel.NOT_A_CODE, state.codeError)
        assertEquals(InvitationStatus.Idle, state.invitation)
        verifySuspend(VerifyMode.not) { joinRepository.previewInvite(any()) }
    }

    @Test
    fun `the inline error waits for a pause in typing`() = runTest {
        val viewModel = createViewModel()

        viewModel.onCodeChanged("9f8c")
        advanceTimeBy(JoinViewModel.CODE_DEBOUNCE_MILLIS - 1)

        assertNull(viewModel.state.value.codeError)
    }

    @Test
    fun `typing again clears the inline error`() = runTest {
        val viewModel = createViewModel()
        typeCode(viewModel, "hello")

        viewModel.onCodeChanged("hello ")

        assertNull(viewModel.state.value.codeError)
    }

    @Test
    fun `a blank field shows no error and makes no request`() = runTest {
        val viewModel = createViewModel()

        typeCode(viewModel, "   ")

        assertNull(viewModel.state.value.codeError)
        verifySuspend(VerifyMode.not) { joinRepository.previewInvite(any()) }
    }

    @Test
    fun `only the last code typed is previewed`() = runTest {
        everySuspend { joinRepository.previewInvite(otherCode) } returns Result.success(testPreview)
        val viewModel = createViewModel()

        viewModel.onCodeChanged(code)
        viewModel.onCodeChanged(otherCode)
        advanceUntilIdle()

        verifySuspend(VerifyMode.not) { joinRepository.previewInvite(code) }
        verifySuspend { joinRepository.previewInvite(otherCode) }
    }

    @Test
    fun `a stale preview is dropped when the code changes mid-request`() = runTest {
        val stale = CompletableDeferred<Result<InvitePreview>>()
        everySuspend { joinRepository.previewInvite(code) } calls { stale.await() }
        val viewModel = createViewModel()
        typeCode(viewModel)

        viewModel.onCodeChanged("hello")
        stale.complete(Result.success(testPreview))
        advanceUntilIdle()

        assertEquals(InvitationStatus.Idle, viewModel.state.value.invitation)
        assertEquals(JoinViewModel.NOT_A_CODE, viewModel.state.value.codeError)
    }

    // Opened from a link

    @Test
    fun `opened from a link skips phase 1 and has no code line`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.success(testPreview)
        val viewModel = createViewModel()

        viewModel.onStart(code)

        val state = viewModel.state.value
        assertTrue(state.openedFromLink)
        assertEquals(JoinPhase.INVITATION, state.phase)
        assertFalse(state.showsCodeField)
        assertFalse(state.showsCodeLine)
        assertIs<InvitationStatus.Loaded>(state.invitation)
    }

    @Test
    fun `onStart counts only once`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.success(testPreview)
        val viewModel = createViewModel()

        viewModel.onStart(code)
        viewModel.onStart(code)

        verifySuspend(VerifyMode.exactly(1)) { joinRepository.previewInvite(code) }
    }

    // Failures

    @Test
    fun `an invite that doesn't work shows the invalid state`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.failure(AppError.NotFound("Invalid or expired invite"))
        val viewModel = createViewModel()

        typeCode(viewModel)

        val state = viewModel.state.value
        assertEquals(InvitationStatus.Invalid, state.invitation)
        assertFalse(state.showsCodeField)
        assertFalse(state.showsCodeLine)
        assertFalse(state.showsJoin)
    }

    @Test
    fun `a connection failure shows couldn't load with the code line`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.failure(AppError.NoConnection)
        val viewModel = createViewModel()

        typeCode(viewModel)

        val state = viewModel.state.value
        assertEquals(InvitationStatus.CouldNotLoad, state.invitation)
        assertEquals(JoinPhase.INVITATION, state.phase)
        assertTrue(state.showsCodeLine)
        assertTrue(state.showsJoin)
        assertFalse(state.canJoin)
    }

    @Test
    fun `a server error also shows couldn't load`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.failure(AppError.ServerError)
        val viewModel = createViewModel()

        typeCode(viewModel)

        assertEquals(InvitationStatus.CouldNotLoad, viewModel.state.value.invitation)
    }

    @Test
    fun `retry loads the same token again`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.failure(AppError.NoConnection)
        val viewModel = createViewModel()
        typeCode(viewModel)

        everySuspend { joinRepository.previewInvite(code) } returns Result.success(testPreview)
        viewModel.onRetry()

        verifySuspend(VerifyMode.exactly(2)) { joinRepository.previewInvite(code) }
        assertIs<InvitationStatus.Loaded>(viewModel.state.value.invitation)
    }

    @Test
    fun `retry does nothing once the preview loaded`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onRetry()

        verifySuspend(VerifyMode.exactly(1)) { joinRepository.previewInvite(code) }
    }

    // Change and Try another code

    @Test
    fun `change code goes back to phase 1 with the code in the field`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onChangeCode()

        val state = viewModel.state.value
        assertEquals(JoinPhase.CODE_ENTRY, state.phase)
        assertEquals(code, state.codeInput)
        assertEquals(InvitationStatus.Idle, state.invitation)
        assertTrue(state.showsCodeField)
        assertFalse(state.canJoin)
    }

    @Test
    fun `change code fills in the code even when a link was pasted`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.success(testPreview)
        val viewModel = createViewModel()
        typeCode(viewModel, "https://app.kluvs.com/join/$code")

        viewModel.onChangeCode()

        assertEquals(code, viewModel.state.value.codeInput)
    }

    @Test
    fun `try another code goes back to phase 1 with the field cleared`() = runTest {
        everySuspend { joinRepository.previewInvite(code) } returns Result.failure(AppError.NotFound())
        val viewModel = createViewModel()
        viewModel.onStart(code)

        viewModel.onTryAnotherCode()

        val state = viewModel.state.value
        assertEquals(JoinPhase.CODE_ENTRY, state.phase)
        assertEquals("", state.codeInput)
        assertFalse(state.openedFromLink)
        assertNull(state.token)
        assertEquals(InvitationStatus.Idle, state.invitation)
        assertTrue(state.showsCodeField)
    }

    // Joining

    @Test
    fun `join while signed in opens the club with a welcome snackbar`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = true
        everySuspend { joinRepository.joinClub(code) } returns Result.success("club-1")
        val viewModel = loadedViewModel()
        val effects = collectScreenEffects(viewModel)

        viewModel.onJoinClicked()

        assertFalse(viewModel.state.value.isJoining)
        assertEquals(listOf<ScreenEffect>(ScreenEffect.ShowSnackbar.success("Welcome to Sci-Fi Club")), effects)
        assertEquals(listOf<NavCommand>(NavCommand.Open(Destination.ClubDetails("club-1"))), commands)
    }

    @Test
    fun `joining disables Join and hides the code line`() = runTest {
        isAuthenticatedFlow.value = true
        val response = CompletableDeferred<Result<String>>()
        everySuspend { joinRepository.joinClub(code) } calls { response.await() }
        val viewModel = loadedViewModel()

        viewModel.onJoinClicked()

        val state = viewModel.state.value
        assertTrue(state.isJoining)
        assertFalse(state.canJoin)
        assertFalse(state.showsCodeLine)
        assertEquals("Joining…", state.joinLabel)
        response.complete(Result.success("club-1"))
    }

    @Test
    fun `change code does nothing while joining`() = runTest {
        isAuthenticatedFlow.value = true
        val response = CompletableDeferred<Result<String>>()
        everySuspend { joinRepository.joinClub(code) } calls { response.await() }
        val viewModel = loadedViewModel()
        viewModel.onJoinClicked()

        viewModel.onChangeCode()

        assertEquals(JoinPhase.INVITATION, viewModel.state.value.phase)
        response.complete(Result.success("club-1"))
    }

    @Test
    fun `join as an existing member says so in an error snackbar`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = true
        everySuspend { joinRepository.joinClub(code) } returns Result.failure(AppError.Conflict("Already a member"))
        val viewModel = loadedViewModel()
        val effects = collectScreenEffects(viewModel)

        viewModel.onJoinClicked()

        assertEquals(listOf<ScreenEffect>(ScreenEffect.ShowSnackbar.error("You're already in Sci-Fi Club.")), effects)
        assertFalse(viewModel.state.value.isJoining)
        assertTrue(viewModel.state.value.canJoin)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `any other join failure shows its display message`() = runTest {
        isAuthenticatedFlow.value = true
        everySuspend { joinRepository.joinClub(code) } returns Result.failure(AppError.NoConnection)
        val viewModel = loadedViewModel()
        val effects = collectScreenEffects(viewModel)

        viewModel.onJoinClicked()

        val snackbar = assertIs<ScreenEffect.ShowSnackbar>(effects.single())
        assertEquals(SnackbarTone.DANGER, snackbar.tone)
        assertEquals(SnackbarMessage.Text("Check your connection and try again."), snackbar.message)
    }

    @Test
    fun `join while signed out keeps the invite and pushes Login without joining`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = false
        every { joinRepository.setPendingInvite(code) } returns Unit
        val viewModel = loadedViewModel()

        viewModel.onJoinClicked()

        verify { joinRepository.setPendingInvite(code) }
        verifySuspend(VerifyMode.not) { joinRepository.joinClub(any()) }
        assertEquals(listOf<NavCommand>(NavCommand.Navigate(Destination.Login)), commands)
    }

    @Test
    fun `join does nothing before a preview loads`() = runTest {
        val commands = collectNavCommands()
        isAuthenticatedFlow.value = true
        val viewModel = createViewModel()

        typeCode(viewModel, "hello")
        viewModel.onJoinClicked()

        verifySuspend(VerifyMode.not) { joinRepository.joinClub(any()) }
        assertTrue(commands.isEmpty())
    }

    /** Collects every navigation command sent from here on. */
    private fun TestScope.collectNavCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }

    /** Collects every screen effect [viewModel] sends from here on. */
    private fun TestScope.collectScreenEffects(viewModel: JoinViewModel): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }
}
