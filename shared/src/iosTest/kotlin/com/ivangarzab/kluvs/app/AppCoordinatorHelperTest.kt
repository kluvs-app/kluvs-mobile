package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.data.domain.ObserveThemePreferenceUseCase
import com.ivangarzab.kluvs.data.repositories.ThemeRepository
import com.ivangarzab.kluvs.model.ThemePreference
import kotlinx.coroutines.flow.flowOf
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.repositories.ConfigRepository
import com.ivangarzab.kluvs.model.ClientConfig
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.mock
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
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class AppCoordinatorHelperTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var configRepository: ConfigRepository
    private lateinit var currentUserFlow: MutableStateFlow<User?>
    private lateinit var appCoordinator: AppCoordinator
    private val platformEffectHandler = mock<PlatformEffectHandler>(MockMode.autoUnit)
    private lateinit var testScope: CoroutineScope
    private lateinit var helper: AppCoordinatorHelper
    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        // Create mocked repository
        authRepository = mock<AuthRepository>()
        // No minimum supported version by default, so no update is required
        configRepository = mock<ConfigRepository>()
        everySuspend { configRepository.getConfig() } returns
            Result.success(ClientConfig(flags = emptyMap(), minSupportedVersion = null))

        // Setup repository state flows - start with no user
        currentUserFlow = MutableStateFlow<User?>(null)
        every { authRepository.currentUser } returns currentUserFlow
        everySuspend { authRepository.initialize() } returns Result.success(null)

        // Create test scope
        testScope = CoroutineScope(testDispatcher + Job())

        // Create real AppCoordinator with mocked repository
        appCoordinator = AppCoordinator(
            authRepository,
            CheckUpdateRequiredUseCase(configRepository, INSTALLED_VERSION),
            ObserveThemePreferenceUseCase(systemTheme),
            Navigator(),
            platformEffectHandler
        )

        // Start Koin with test module
        startKoin {
            modules(
                module {
                    single<AppCoordinator> { appCoordinator }
                    single<CoroutineScope> { testScope }
                }
            )
        }

        helper = AppCoordinatorHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `observeUserId immediately calls back with null when signed out`() = runTest {
        val received = mutableListOf<String?>()

        val closeable = helper.observeUserId { received.add(it) }

        assertEquals(listOf<String?>(null), received)
        closeable.close()
    }

    @Test
    fun `observeUserId calls back with the ID when the user signs in`() = runTest {
        val received = mutableListOf<String?>()
        val closeable = helper.observeUserId { received.add(it) }

        currentUserFlow.value = testUser("user-123")

        assertEquals("user-123", received.last())
        closeable.close()
    }

    @Test
    fun `closeable stops receiving user ID updates when closed`() = runTest {
        val received = mutableListOf<String?>()
        val closeable = helper.observeUserId { received.add(it) }

        closeable.close()
        currentUserFlow.value = testUser("user-456")

        assertEquals(listOf<String?>(null), received)
        assertNull(received.last())
    }

    private fun testUser(id: String) = User(
        id = id,
        email = "$id@example.com",
        displayName = "Test User",
        avatarUrl = null,
        provider = AuthProvider.EMAIL
    )

    private companion object {
        const val INSTALLED_VERSION = "1.0.0"
    }

    // The app root's theme isn't under test here
    private val systemTheme = object : ThemeRepository {
        override val themePreference = flowOf(ThemePreference.SYSTEM)
        override suspend fun setThemePreference(preference: ThemePreference) = Unit
    }
}
