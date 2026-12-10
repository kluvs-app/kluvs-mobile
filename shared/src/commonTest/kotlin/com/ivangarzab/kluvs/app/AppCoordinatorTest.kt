package com.ivangarzab.kluvs.app

import com.ivangarzab.kluvs.data.domain.ObserveThemePreferenceUseCase
import com.ivangarzab.kluvs.data.repositories.ThemeRepository
import com.ivangarzab.kluvs.model.ThemePreference
import kotlinx.coroutines.flow.flowOf
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.data.domain.CheckUpdateRequiredUseCase
import com.ivangarzab.kluvs.data.repositories.ConfigRepository
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.ClientConfig
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.mock
import dev.mokkery.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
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
import kotlin.test.assertNull

/**
 * Tests for [AppCoordinator]: which app root child it switches to, and the user ID it keeps as state.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppCoordinatorTest {

    private lateinit var authRepository: AuthRepository
    private lateinit var configRepository: ConfigRepository
    private lateinit var currentUserFlow: MutableStateFlow<User?>
    private lateinit var navigator: Navigator
    private lateinit var appCoordinator: AppCoordinator
    private val platformEffectHandler = mock<PlatformEffectHandler>(MockMode.autoUnit)
    private val testDispatcher = UnconfinedTestDispatcher()

    private val user1 = user("user-1")
    private val user2 = user("user-2")

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        navigator = Navigator()
        authRepository = mock<AuthRepository>()
        currentUserFlow = MutableStateFlow(null)
        every { authRepository.currentUser } returns currentUserFlow
        everySuspend { authRepository.initialize() } returns Result.success(null)
        // No minimum supported version by default, so no update is required
        configRepository = mock<ConfigRepository>()
        everySuspend { configRepository.getConfig() } returns
            Result.success(ClientConfig(flags = emptyMap(), minSupportedVersion = null))
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `switches to Login when no user exists`() = runTest {
        val commands = collectCommands()

        createCoordinator()

        assertEquals(listOf<NavCommand>(NavCommand.SwitchTo(Destination.Login)), commands)
        assertEquals(Destination.Login, appCoordinator.currentRoot.value)
        assertNull(appCoordinator.userId.value)
    }

    @Test
    fun `switches to Home when a session is restored`() = runTest {
        currentUserFlow.value = user1
        val commands = collectCommands()

        createCoordinator()

        assertEquals(listOf<NavCommand>(NavCommand.SwitchTo(Destination.Home)), commands)
        assertEquals("user-1", appCoordinator.userId.value)
    }

    @Test
    fun `stays on the splash until the session is restored`() = runTest {
        // Session restore never finishes
        everySuspend { authRepository.initialize() } calls { awaitCancellation() }
        val commands = collectCommands()

        createCoordinator()

        assertEquals(emptyList(), commands)
        assertEquals(Destination.Splash, appCoordinator.currentRoot.value)
    }

    @Test
    fun `signing in and out switches between Login and Home`() = runTest {
        val commands = collectCommands()
        createCoordinator()

        currentUserFlow.value = user1
        currentUserFlow.value = null

        assertEquals(
            listOf<NavCommand>(
                NavCommand.SwitchTo(Destination.Login),
                NavCommand.SwitchTo(Destination.Home),
                NavCommand.SwitchTo(Destination.Login),
            ),
            commands
        )
        assertNull(appCoordinator.userId.value)
    }

    @Test
    fun `a different user keeps Home and updates the user ID`() = runTest {
        currentUserFlow.value = user1
        val commands = collectCommands()
        createCoordinator()

        currentUserFlow.value = user2

        assertEquals(listOf<NavCommand>(NavCommand.SwitchTo(Destination.Home)), commands)
        assertEquals("user-2", appCoordinator.userId.value)
    }

    @Test
    fun `switches to Update when the installed version is below the minimum`() = runTest {
        requireVersion("2.0.0")
        val commands = collectCommands()

        createCoordinator()

        assertEquals(Destination.Update, appCoordinator.currentRoot.value)
        assertEquals(NavCommand.SwitchTo(Destination.Update), commands.last())
    }

    @Test
    fun `Update is kept when the auth state changes`() = runTest {
        requireVersion("2.0.0")
        val commands = collectCommands()
        createCoordinator()

        currentUserFlow.value = user1

        assertEquals(listOf<NavCommand>(NavCommand.SwitchTo(Destination.Update)), commands)
        assertEquals(Destination.Update, appCoordinator.currentRoot.value)
    }

    @Test
    fun `starts normally when the config request fails`() = runTest {
        everySuspend { configRepository.getConfig() } returns Result.failure(Exception("Offline"))

        createCoordinator()

        assertEquals(Destination.Login, appCoordinator.currentRoot.value)
    }

    @Test
    fun `currentRoot changes only after the switch is sent`() = runTest {
        val seen = mutableListOf<String>()
        createCoordinator()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            navigator.commands.collect { seen += "command $it" }
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            appCoordinator.currentRoot.collect { seen += "root $it" }
        }
        seen.clear()

        currentUserFlow.value = user1

        assertEquals(listOf("command ${NavCommand.SwitchTo(Destination.Home)}", "root Home"), seen)
    }

    @Test
    fun `onUpdateApp opens the store listing`() = runTest {
        createCoordinator()

        appCoordinator.onUpdateApp()

        verify { platformEffectHandler.handle(PlatformEffect.OpenStoreListing) }
    }

    private fun createCoordinator() {
        appCoordinator = AppCoordinator(
            authRepository,
            CheckUpdateRequiredUseCase(configRepository, INSTALLED_VERSION),
            ObserveThemePreferenceUseCase(systemTheme),
            navigator,
            platformEffectHandler
        )
    }

    private fun requireVersion(version: String) {
        everySuspend { configRepository.getConfig() } returns
            Result.success(ClientConfig(flags = emptyMap(), minSupportedVersion = version))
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
    }

    // The app root's theme isn't under test here
    private val systemTheme = object : ThemeRepository {
        override val themePreference = flowOf(ThemePreference.SYSTEM)
        override suspend fun setThemePreference(preference: ThemePreference) = Unit
    }
}
