package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.domain.RegisterPushTokenUseCase
import com.ivangarzab.kluvs.data.repositories.ConfigRepository
import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.ClientConfig
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CoroutineScope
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
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests for [PushNotificationManager]: push token registration and opening tapped notifications,
 * driven by a real [AppCoordinator].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PushNotificationManagerTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var configRepository: ConfigRepository
    private lateinit var pushTokenRepository: PushTokenRepository
    private lateinit var currentUserFlow: MutableStateFlow<User?>
    private lateinit var navigator: Navigator
    private lateinit var appCoordinator: AppCoordinator
    private lateinit var manager: PushNotificationManager
    private val testDispatcher = UnconfinedTestDispatcher()

    private val user1 = user("user-1")

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        navigator = Navigator()
        authRepository = mock<AuthRepository>()
        currentUserFlow = MutableStateFlow(null)
        every { authRepository.currentUser } returns currentUserFlow
        everySuspend { authRepository.initialize() } returns Result.success(null)
        configRepository = mock<ConfigRepository>()
        everySuspend { configRepository.getConfig() } returns
            Result.success(ClientConfig(flags = emptyMap(), minSupportedVersion = null))
        // Notifications allowed and a token on the device by default
        pushTokenRepository = mock<PushTokenRepository>()
        every { pushTokenRepository.devicePlatform } returns PushPlatform.ANDROID
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.GRANTED
        everySuspend { pushTokenRepository.getDeviceToken() } returns DEVICE_TOKEN
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.success(Unit)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ========================================
    // PUSH TOKEN REGISTRATION
    // ========================================

    @Test
    fun `registers the push token when a session is restored`() = runTest {
        currentUserFlow.value = user1

        createManager()

        verifySuspend { pushTokenRepository.register(DEVICE_TOKEN, PushPlatform.ANDROID) }
    }

    @Test
    fun `registers the push token after signing in`() = runTest {
        createManager()
        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }

        currentUserFlow.value = user1

        verifySuspend(VerifyMode.exactly(1)) { pushTokenRepository.register(DEVICE_TOKEN, PushPlatform.ANDROID) }
    }

    @Test
    fun `does not register again when the same user is re-emitted`() = runTest {
        currentUserFlow.value = user1
        createManager()

        currentUserFlow.value = user1.copy(displayName = "Renamed")

        verifySuspend(VerifyMode.exactly(1)) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `registers again when the user signs out and back in`() = runTest {
        currentUserFlow.value = user1
        createManager()

        currentUserFlow.value = null
        currentUserFlow.value = user1

        verifySuspend(VerifyMode.exactly(2)) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `does not register without notification permission`() = runTest {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.DENIED
        currentUserFlow.value = user1

        createManager()

        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `a failed registration keeps the user signed in on Home`() = runTest {
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.failure(AppError.ServerError)
        currentUserFlow.value = user1
        val commands = collectCommands()

        createManager()

        assertEquals(listOf<NavCommand>(NavCommand.SwitchTo(Destination.Home)), commands)
        assertEquals("user-1", appCoordinator.userId.value)
    }

    @Test
    fun `a registration that throws keeps the user signed in on Home`() = runTest {
        everySuspend { pushTokenRepository.register(any(), any()) } throws IllegalStateException("boom")
        everySuspend { pushTokenRepository.getDeviceToken() } throws IllegalStateException("boom")
        currentUserFlow.value = user1
        val commands = collectCommands()

        createManager()

        assertEquals(listOf<NavCommand>(NavCommand.SwitchTo(Destination.Home)), commands)
        assertEquals(Destination.Home, appCoordinator.currentRoot.value)
    }

    @Test
    fun `onPushTokenChanged registers the new token when signed in`() = runTest {
        currentUserFlow.value = user1
        createManager()

        manager.onPushTokenChanged("new-token")

        verifySuspend { pushTokenRepository.register("new-token", PushPlatform.ANDROID) }
    }

    @Test
    fun `onPushTokenChanged does nothing when signed out`() = runTest {
        createManager()

        manager.onPushTokenChanged("new-token")

        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    // ========================================
    // NOTIFICATION TAPS
    // ========================================

    @Test
    fun `onNotificationOpened opens the destination on Home`() = runTest {
        currentUserFlow.value = user1
        val commands = collectCommands()
        createManager()

        manager.onNotificationOpened(mapOf("type" to "session_started", "club_id" to "club-1"))

        assertEquals(
            listOf(
                NavCommand.SwitchTo(Destination.Home),
                NavCommand.Open(Destination.ClubDetails("club-1"))
            ),
            commands
        )
    }

    @Test
    fun `onNotificationOpened waits for Home before opening`() = runTest {
        val commands = collectCommands()
        createManager()

        manager.onNotificationOpened(
            mapOf("type" to "new_discussion", "club_id" to "club-1", "discussion_id" to "disc-1")
        )
        assertEquals(listOf<NavCommand>(NavCommand.SwitchTo(Destination.Login)), commands)

        currentUserFlow.value = user1

        assertEquals(
            listOf(
                NavCommand.SwitchTo(Destination.Login),
                NavCommand.SwitchTo(Destination.Home),
                NavCommand.Open(Destination.Discussion(clubId = "club-1", discussionId = "disc-1"))
            ),
            commands
        )
    }

    @Test
    fun `onNotificationOpened ignores a payload with no destination`() = runTest {
        currentUserFlow.value = user1
        val commands = collectCommands()
        createManager()

        manager.onNotificationOpened(mapOf("type" to "unknown", "club_id" to "club-1"))

        assertEquals(listOf<NavCommand>(NavCommand.SwitchTo(Destination.Home)), commands)
    }

    private fun TestScope.createManager() {
        appCoordinator = AppCoordinator(
            authRepository,
            CheckUpdateRequiredUseCase(configRepository, INSTALLED_VERSION),
            navigator,
            mock<PlatformEffectHandler>(MockMode.autoUnit)
        )
        manager = PushNotificationManager(
            appCoordinator,
            navigator,
            RegisterPushTokenUseCase(pushTokenRepository),
            ResolveNotificationDestinationUseCase(),
            // Runs eagerly, and is cancelled with the test
            CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
        )
    }

    private fun TestScope.collectCommands(): List<NavCommand> {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }
        return commands
    }

    private fun user(id: String) = User(
        id = id,
        email = "$id@example.com",
        displayName = id,
        avatarUrl = null,
        provider = AuthProvider.EMAIL
    )

    private companion object {
        const val INSTALLED_VERSION = "1.0.0"
        const val DEVICE_TOKEN = "device-token"
    }
}
