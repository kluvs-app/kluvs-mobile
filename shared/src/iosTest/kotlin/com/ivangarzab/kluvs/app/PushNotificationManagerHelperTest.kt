package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.domain.RegisterPushTokenUseCase
import com.ivangarzab.kluvs.data.repositories.ConfigRepository
import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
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
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class PushNotificationManagerHelperTest {

    private lateinit var pushTokenRepository: PushTokenRepository
    private lateinit var navigator: Navigator
    private lateinit var testScope: CoroutineScope
    private lateinit var helper: PushNotificationManagerHelper
    private val commands = mutableListOf<NavCommand>()
    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        testScope = CoroutineScope(testDispatcher + Job())

        // Signed in, with notifications allowed
        val authRepository = mock<AuthRepository>()
        every { authRepository.currentUser } returns MutableStateFlow(
            User(id = "user-1", email = null, displayName = null, avatarUrl = null, provider = AuthProvider.EMAIL)
        )
        everySuspend { authRepository.initialize() } returns Result.success(null)
        val configRepository = mock<ConfigRepository>()
        everySuspend { configRepository.getConfig() } returns
            Result.success(ClientConfig(flags = emptyMap(), minSupportedVersion = null))
        pushTokenRepository = mock<PushTokenRepository>()
        every { pushTokenRepository.devicePlatform } returns PushPlatform.IOS
        everySuspend { pushTokenRepository.getNotificationPermission() } returns NotificationPermission.GRANTED
        everySuspend { pushTokenRepository.getDeviceToken() } returns "device-token"
        everySuspend { pushTokenRepository.register(any(), any()) } returns Result.success(Unit)

        navigator = Navigator()
        testScope.launch { navigator.commands.toList(commands) }
        val appCoordinator = AppCoordinator(
            authRepository,
            CheckUpdateRequiredUseCase(configRepository, "1.0.0"),
            navigator,
            mock<PlatformEffectHandler>(MockMode.autoUnit)
        )
        val manager = PushNotificationManager(
            appCoordinator,
            navigator,
            RegisterPushTokenUseCase(pushTokenRepository),
            ResolveNotificationDestinationUseCase(),
            testScope
        )

        startKoin {
            modules(module { single<PushNotificationManager> { manager } })
        }

        helper = PushNotificationManagerHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `onPushTokenChanged registers the new token`() {
        helper.onPushTokenChanged("new-token")

        verifySuspend { pushTokenRepository.register("new-token", PushPlatform.IOS) }
    }

    @Test
    fun `onNotificationOpened opens the notification's screen`() {
        helper.onNotificationOpened(mapOf("type" to "member_joined", "club_id" to "club-1"))

        assertEquals(NavCommand.Open(Destination.ClubDetails("club-1")), commands.last())
    }
}
