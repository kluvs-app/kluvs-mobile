package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.repositories.ConfigRepository
import com.ivangarzab.kluvs.data.repositories.JoinRepository
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.ClientConfig
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests for [PendingJoinCoordinator].
 *
 * Verifies auto-join only fires on the transition to [NavigationState.Authenticated]
 * while a pending invite token is set, and never on an unrelated auth-state emission,
 * plus the invite deep-link intake that feeds the Join screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PendingJoinCoordinatorTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var joinRepository: JoinRepository
    private lateinit var appCoordinator: AppCoordinator
    private lateinit var navigator: Navigator
    private lateinit var currentUserFlow: MutableStateFlow<User?>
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
        joinRepository = mock<JoinRepository>()
        navigator = Navigator()

        currentUserFlow = MutableStateFlow(null)
        every { authRepository.currentUser } returns currentUserFlow
        everySuspend { authRepository.initialize() } returns Result.success(null)

        // No minimum supported version, so no update is required
        val configRepository = mock<ConfigRepository>()
        everySuspend { configRepository.getConfig() } returns
            Result.success(ClientConfig(flags = emptyMap(), minSupportedVersion = null))

        appCoordinator = AppCoordinator(
            authRepository,
            CheckUpdateRequiredUseCase(configRepository, "1.0.0"),
            mock<PlatformEffectHandler>(MockMode.autoUnit)
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `auto-joins and opens the club when a pending token exists and user becomes authenticated`() = runTest {
        everySuspend { joinRepository.joinClub("token-1") } returns Result.success("club-1")
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)
        val results = mutableListOf<Any?>()
        val job = launch(testDispatcher) { coordinator.autoJoinFailures.collect { results.add(it) } }
        val navJob = launch(testDispatcher) { navigator.commands.collect { results.add(it) } }

        coordinator.setPendingToken("token-1")
        currentUserFlow.value = testUser
        testScheduler.advanceUntilIdle()

        assertEquals(listOf<Any?>(NavCommand.Navigate(Destination.ClubDetails("club-1"))), results)
        job.cancel()
        navJob.cancel()
    }

    @Test
    fun `does not auto-join when already authenticated with no pending token`() = runTest {
        // Simulates app launch with an already-restored session and no pending invite
        currentUserFlow.value = testUser
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)
        val results = mutableListOf<Any?>()
        val job = launch(testDispatcher) { coordinator.autoJoinFailures.collect { results.add(it) } }
        val navJob = launch(testDispatcher) { navigator.commands.collect { results.add(it) } }

        assertTrue(results.isEmpty())
        verifySuspend(mode = VerifyMode.not) { joinRepository.joinClub(any()) }
        job.cancel()
        navJob.cancel()
    }

    @Test
    fun `does not auto-join without a pending token even on a real auth transition`() = runTest {
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)
        val results = mutableListOf<Any?>()
        val job = launch(testDispatcher) { coordinator.autoJoinFailures.collect { results.add(it) } }
        val navJob = launch(testDispatcher) { navigator.commands.collect { results.add(it) } }

        currentUserFlow.value = testUser

        assertTrue(results.isEmpty())
        verifySuspend(mode = VerifyMode.not) { joinRepository.joinClub(any()) }
        job.cancel()
        navJob.cancel()
    }

    @Test
    fun `reports the failure when auto-join fails`() = runTest {
        val error = Exception("boom")
        everySuspend { joinRepository.joinClub("token-1") } returns Result.failure(error)
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)
        val results = mutableListOf<Any?>()
        val job = launch(testDispatcher) { coordinator.autoJoinFailures.collect { results.add(it) } }
        val navJob = launch(testDispatcher) { navigator.commands.collect { results.add(it) } }

        coordinator.setPendingToken("token-1")
        currentUserFlow.value = testUser
        testScheduler.advanceUntilIdle()

        assertEquals(listOf<Any?>(error.toDisplayMessage()), results)
        job.cancel()
        navJob.cancel()
    }

    @Test
    fun `pending token is consumed once and does not rejoin on a later auth transition`() = runTest {
        everySuspend { joinRepository.joinClub("token-1") } returns Result.success("club-1")
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)
        val results = mutableListOf<Any?>()
        val job = launch(testDispatcher) { coordinator.autoJoinFailures.collect { results.add(it) } }
        val navJob = launch(testDispatcher) { navigator.commands.collect { results.add(it) } }

        coordinator.setPendingToken("token-1")
        currentUserFlow.value = testUser
        testScheduler.advanceUntilIdle()
        currentUserFlow.value = null
        currentUserFlow.value = otherUser
        testScheduler.advanceUntilIdle()

        assertEquals(1, results.size)
        job.cancel()
        navJob.cancel()
    }

    @Test
    fun `invite deep link surfaces its token for navigation`() = runTest {
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)

        val handled = coordinator.onInviteLinkOpened("https://app.kluvs.com/join/token-1")

        assertTrue(handled)
        assertEquals("token-1", coordinator.incomingInviteToken.value)
    }

    @Test
    fun `unrecognized deep link is reported unhandled and sets no token`() = runTest {
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)

        val handled = coordinator.onInviteLinkOpened("kluvs://auth/callback")

        assertFalse(handled)
        assertNull(coordinator.incomingInviteToken.value)
    }

    @Test
    fun `an invite deep link does not auto-join on its own`() = runTest {
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)
        val results = mutableListOf<Any?>()
        val job = launch(testDispatcher) { coordinator.autoJoinFailures.collect { results.add(it) } }
        val navJob = launch(testDispatcher) { navigator.commands.collect { results.add(it) } }

        // The recipient must see the club preview and tap Join themselves — opening a link is
        // not consent to join, so this must not short-circuit into the pending-token flow.
        coordinator.onInviteLinkOpened("https://app.kluvs.com/join/token-1")
        currentUserFlow.value = testUser
        testScheduler.advanceUntilIdle()

        assertTrue(results.isEmpty())
        verifySuspend(mode = VerifyMode.not) { joinRepository.joinClub(any()) }
        job.cancel()
        navJob.cancel()
    }

    @Test
    fun `consuming the incoming token clears it`() = runTest {
        val coordinator = PendingJoinCoordinator(appCoordinator, joinRepository, navigator)
        coordinator.onInviteLinkOpened("https://app.kluvs.com/join/token-1")

        coordinator.onConsumeIncomingInviteToken()

        assertNull(coordinator.incomingInviteToken.value)
    }
}
