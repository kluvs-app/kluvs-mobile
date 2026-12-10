package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.data.domain.ObserveThemePreferenceUseCase
import com.ivangarzab.kluvs.data.repositories.ThemeRepository
import com.ivangarzab.kluvs.model.ThemePreference
import kotlinx.coroutines.flow.flowOf
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.repositories.ConfigRepository
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.join.domain.ParseInviteLinkUseCase
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.ClientConfig
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests for [PendingJoinCoordinator].
 *
 * Verifies auto-join only fires on the switch to [Destination.Home] while an invite is pending, and
 * that invite links present the Join flow only once the app shows Login or Home.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PendingJoinCoordinatorTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var joinRepository: JoinRepository
    private lateinit var configRepository: ConfigRepository
    private lateinit var appCoordinator: AppCoordinator
    private lateinit var navigator: Navigator
    private lateinit var currentUserFlow: MutableStateFlow<User?>
    private var pendingInvite: String? = null
    private val testDispatcher = UnconfinedTestDispatcher()

    private val testUser = User(
        id = "user-1",
        email = "test@example.com",
        displayName = "Test User",
        avatarUrl = null,
        provider = AuthProvider.EMAIL
    )
    private val otherUser = User(
        id = "user-2",
        email = "other@example.com",
        displayName = "Other User",
        avatarUrl = null,
        provider = AuthProvider.EMAIL
    )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mock<AuthRepository>()
        navigator = Navigator()

        // The pending invite behaves like the real repository: taken once
        pendingInvite = null
        joinRepository = mock<JoinRepository>()
        every { joinRepository.takePendingInvite() } calls { pendingInvite.also { pendingInvite = null } }

        currentUserFlow = MutableStateFlow(null)
        every { authRepository.currentUser } returns currentUserFlow
        everySuspend { authRepository.initialize() } returns Result.success(null)

        // No minimum supported version, so no update is required
        configRepository = mock<ConfigRepository>()
        everySuspend { configRepository.getConfig() } returns
            Result.success(ClientConfig(flags = emptyMap(), minSupportedVersion = null))
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createAppCoordinator() {
        appCoordinator = AppCoordinator(
            authRepository,
            CheckUpdateRequiredUseCase(configRepository, "1.0.0"),
            ObserveThemePreferenceUseCase(systemTheme),
            navigator,
            mock<PlatformEffectHandler>(MockMode.autoUnit)
        )
    }

    private fun createCoordinator(): PendingJoinCoordinator {
        createAppCoordinator()
        return PendingJoinCoordinator(appCoordinator, joinRepository, ParseInviteLinkUseCase(), navigator)
    }

    /** Collects auto-join failures and every command but the app's own switches. */
    private fun TestScope.collectResults(coordinator: PendingJoinCoordinator): List<Any?> {
        val results = mutableListOf<Any?>()
        backgroundScope.launch(testDispatcher) { coordinator.autoJoinFailures.collect { results.add(it) } }
        backgroundScope.launch(testDispatcher) {
            navigator.commands.collect { if (it !is NavCommand.SwitchTo) results.add(it) }
        }
        return results
    }

    @Test
    fun `auto-joins and opens the club when an invite is pending and the user signs in`() = runTest {
        everySuspend { joinRepository.joinClub("token-1") } returns Result.success("club-1")
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        pendingInvite = "token-1"
        currentUserFlow.value = testUser
        testScheduler.advanceUntilIdle()

        assertEquals(listOf<Any?>(NavCommand.Open(Destination.ClubDetails("club-1"))), results)
    }

    @Test
    fun `does not auto-join when already signed in with no pending invite`() = runTest {
        // Simulates app launch with an already-restored session and no pending invite
        currentUserFlow.value = testUser
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        assertTrue(results.isEmpty())
        verifySuspend(mode = VerifyMode.not) { joinRepository.joinClub(any()) }
    }

    @Test
    fun `does not auto-join without a pending invite even when the user signs in`() = runTest {
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        currentUserFlow.value = testUser

        assertTrue(results.isEmpty())
        verifySuspend(mode = VerifyMode.not) { joinRepository.joinClub(any()) }
    }

    @Test
    fun `reports the failure when auto-join fails`() = runTest {
        val error = Exception("boom")
        everySuspend { joinRepository.joinClub("token-1") } returns Result.failure(error)
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        pendingInvite = "token-1"
        currentUserFlow.value = testUser
        testScheduler.advanceUntilIdle()

        assertEquals(listOf<Any?>(error.toDisplayMessage()), results)
    }

    @Test
    fun `a pending invite is joined once and not again on a later sign-in`() = runTest {
        everySuspend { joinRepository.joinClub("token-1") } returns Result.success("club-1")
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        pendingInvite = "token-1"
        currentUserFlow.value = testUser
        testScheduler.advanceUntilIdle()
        currentUserFlow.value = null
        currentUserFlow.value = otherUser
        testScheduler.advanceUntilIdle()

        assertEquals(1, results.size)
    }

    @Test
    fun `an invite link presents the Join flow`() = runTest {
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        val handled = coordinator.onInviteLinkOpened("https://app.kluvs.com/join/token-1")

        assertTrue(handled)
        assertEquals(listOf<Any?>(NavCommand.Present(Destination.Join("token-1"))), results)
    }

    @Test
    fun `an invite link waits for the splash to end`() = runTest {
        everySuspend { authRepository.initialize() } calls { awaitCancellation() }
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        coordinator.onInviteLinkOpened("https://app.kluvs.com/join/token-1")

        assertTrue(results.isEmpty())
    }

    @Test
    fun `an invite link is not presented over the update screen`() = runTest {
        everySuspend { configRepository.getConfig() } returns
            Result.success(ClientConfig(flags = emptyMap(), minSupportedVersion = "2.0.0"))
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        coordinator.onInviteLinkOpened("https://app.kluvs.com/join/token-1")

        assertTrue(results.isEmpty())
    }

    @Test
    fun `an invite link is presented once`() = runTest {
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        coordinator.onInviteLinkOpened("https://app.kluvs.com/join/token-1")
        currentUserFlow.value = testUser

        assertEquals(listOf<Any?>(NavCommand.Present(Destination.Join("token-1"))), results)
    }

    @Test
    fun `unrecognized deep link is reported unhandled and presents nothing`() = runTest {
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        val handled = coordinator.onInviteLinkOpened("kluvs://auth/callback")

        assertFalse(handled)
        assertTrue(results.isEmpty())
    }

    @Test
    fun `an invite link does not auto-join on its own`() = runTest {
        val coordinator = createCoordinator()
        val results = collectResults(coordinator)

        // The recipient must see the club preview and tap Join themselves: opening a link is
        // not consent to join, so this must not short-circuit into the pending-invite flow.
        coordinator.onInviteLinkOpened("https://app.kluvs.com/join/token-1")
        currentUserFlow.value = testUser
        testScheduler.advanceUntilIdle()

        assertEquals(listOf<Any?>(NavCommand.Present(Destination.Join("token-1"))), results)
        verifySuspend(mode = VerifyMode.not) { joinRepository.joinClub(any()) }
    }

    // The app root's theme isn't under test here
    private val systemTheme = object : ThemeRepository {
        override val themePreference = flowOf(ThemePreference.SYSTEM)
        override suspend fun setThemePreference(preference: ThemePreference) = Unit
    }
}
