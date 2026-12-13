package com.ivangarzab.kluvs.notifications

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.HomeNavigation
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.notifications.data.PushTokenRepository
import com.ivangarzab.kluvs.notifications.domain.ResolveNotificationDestinationUseCase
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PushNotificationManagerImplTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var pushTokenRepository: PushTokenRepository
    private lateinit var currentUserFlow: MutableStateFlow<User?>
    private lateinit var homeShows: MutableStateFlow<Boolean>
    private lateinit var navigator: Navigator
    private lateinit var manager: PushNotificationManager

    private val user1 = user("user-1")

    @BeforeTest
    fun setup() {
        navigator = Navigator()
        authRepository = mock<AuthRepository>()
        currentUserFlow = MutableStateFlow(null)
        every { authRepository.currentUser } returns currentUserFlow
        homeShows = MutableStateFlow(false)
        // Notifications allowed and a token on the device by default
        pushTokenRepository = mock<PushTokenRepository>()
        every { pushTokenRepository.devicePlatform } returns PushPlatform.ANDROID
        everySuspend { pushTokenRepository.onNotificationPermissionAnswered() } returns Unit
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.GRANTED
        everySuspend { pushTokenRepository.getDeviceToken() } returns DEVICE_TOKEN
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.success(Unit)
        everySuspend { pushTokenRepository.unregister(any()) } returns Result.success(Unit)
    }

    // ========================================
    // REGISTRATION ON SIGN-IN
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
    fun `does not register when permission is denied`() = runTest {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.DENIED
        currentUserFlow.value = user1

        createManager()

        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `does not register when permission was never asked`() = runTest {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.NOT_DETERMINED
        currentUserFlow.value = user1

        createManager()

        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `does not register when the device has no token`() = runTest {
        everySuspend { pushTokenRepository.getDeviceToken() } returns null
        currentUserFlow.value = user1

        createManager()

        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `a failed registration is retried on the next sign-in`() = runTest {
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.failure(AppError.ServerError)
        currentUserFlow.value = user1
        createManager()

        currentUserFlow.value = null
        currentUserFlow.value = user1

        verifySuspend(VerifyMode.exactly(2)) { pushTokenRepository.register(any(), any()) }
    }

    @Test
    fun `a registration that throws does not stop later registrations`() = runTest {
        everySuspend { pushTokenRepository.register(any(), any()) } throws IllegalStateException("boom")
        currentUserFlow.value = user1
        createManager()

        manager.onPushTokenChanged("new-token")

        verifySuspend { pushTokenRepository.register("new-token", PushPlatform.ANDROID) }
    }

    // ========================================
    // TOKEN CHANGES
    // ========================================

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
    // PERMISSION
    // ========================================

    @Test
    fun `getPermission reads the device permission`() = runTest {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.DENIED
        createManager()

        assertEquals(NotificationPermission.DENIED, manager.getPermission())
    }

    @Test
    fun `onPermissionAnswered records the answer and registers on a grant`() = runTest {
        createManager()

        manager.onPermissionAnswered(granted = true)

        verifySuspend { pushTokenRepository.onNotificationPermissionAnswered() }
        verifySuspend { pushTokenRepository.register(DEVICE_TOKEN, PushPlatform.ANDROID) }
    }

    @Test
    fun `onPermissionAnswered records a denial without registering`() = runTest {
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.DENIED
        createManager()

        manager.onPermissionAnswered(granted = false)

        verifySuspend { pushTokenRepository.onNotificationPermissionAnswered() }
        verifySuspend(VerifyMode.not) { pushTokenRepository.register(any(), any()) }
    }

    // ========================================
    // UNREGISTRATION
    // ========================================

    @Test
    fun `unregisterDevice unregisters the device token`() = runTest {
        createManager()

        manager.unregisterDevice()

        verifySuspend { pushTokenRepository.unregister(DEVICE_TOKEN) }
    }

    @Test
    fun `unregisterDevice does nothing when the device has no token`() = runTest {
        everySuspend { pushTokenRepository.getDeviceToken() } returns null
        createManager()

        manager.unregisterDevice()

        verifySuspend(VerifyMode.not) { pushTokenRepository.unregister(any()) }
    }

    @Test
    fun `unregisterDevice does not throw when unregistration fails`() = runTest {
        everySuspend { pushTokenRepository.unregister(any()) } returns Result.failure(AppError.Unauthorized)
        createManager()

        manager.unregisterDevice()
    }

    @Test
    fun `unregisterDevice does not throw when unregistration throws`() = runTest {
        everySuspend { pushTokenRepository.unregister(any()) } throws IllegalStateException("boom")
        createManager()

        manager.unregisterDevice()
    }

    @Test
    fun `unregisterDevice gives up on a hung unregistration after the timeout`() = runTest {
        everySuspend { pushTokenRepository.unregister(any()) } calls { awaitCancellation() }
        createManager()

        manager.unregisterDevice()

        assertEquals(PushNotificationManagerImpl.UNREGISTER_TIMEOUT.inWholeMilliseconds, currentTime)
    }

    // ========================================
    // NOTIFICATION TAPS
    // ========================================

    @Test
    fun `onNotificationOpened opens the destination when Home shows`() = runTest {
        homeShows.value = true
        val commands = collectCommands()
        createManager()

        manager.onNotificationOpened(mapOf("type" to "session_started", "club_id" to "club-1"))

        assertEquals(listOf<NavCommand>(NavCommand.Open(Destination.ClubDetails("club-1"))), commands)
    }

    @Test
    fun `onNotificationOpened waits for Home before opening`() = runTest {
        val commands = collectCommands()
        createManager()

        manager.onNotificationOpened(
            mapOf("type" to "new_discussion", "club_id" to "club-1", "discussion_id" to "disc-1")
        )
        assertTrue(commands.isEmpty())

        homeShows.value = true

        assertEquals(
            listOf<NavCommand>(NavCommand.Open(Destination.Discussion(clubId = "club-1", discussionId = "disc-1"))),
            commands
        )
    }

    @Test
    fun `onNotificationOpened opens a destination only once`() = runTest {
        homeShows.value = true
        val commands = collectCommands()
        createManager()
        manager.onNotificationOpened(mapOf("type" to "session_started", "club_id" to "club-1"))

        homeShows.value = false
        homeShows.value = true

        assertEquals(1, commands.size)
    }

    @Test
    fun `onNotificationOpened ignores data that names no destination`() = runTest {
        homeShows.value = true
        val commands = collectCommands()
        createManager()

        manager.onNotificationOpened(mapOf("google.message_id" to "message-1", "from" to "sender"))

        assertTrue(commands.isEmpty())
    }

    private fun TestScope.createManager() {
        manager = PushNotificationManagerImpl(
            authRepository = authRepository,
            homeNavigation = object : HomeNavigation {
                override val isHomeShown = homeShows
            },
            navigator = navigator,
            pushTokenRepository = pushTokenRepository,
            resolveNotificationDestination = ResolveNotificationDestinationUseCase(),
            // Runs eagerly, and is cancelled with the test
            scope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler))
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
        const val DEVICE_TOKEN = "device-token"
    }
}
