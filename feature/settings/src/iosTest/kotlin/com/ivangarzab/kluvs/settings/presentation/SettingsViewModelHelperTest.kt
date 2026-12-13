package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.data.domain.GetAvatarUrlUseCase
import com.ivangarzab.kluvs.data.domain.GetMemberProfileUseCase
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.auth.domain.SignOutUseCase
import com.ivangarzab.kluvs.data.domain.ObserveThemePreferenceUseCase
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.data.repositories.ThemeRepository
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import com.ivangarzab.kluvs.notifications.data.NotificationPreferencesRepository
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.notifications.domain.UnregisterPushTokenUseCase
import com.ivangarzab.kluvs.settings.domain.GetAccountEmailUseCase
import com.ivangarzab.kluvs.settings.domain.GetSignInMethodsUseCase
import com.ivangarzab.kluvs.settings.domain.ManagesAnyClubUseCase
import com.ivangarzab.kluvs.settings.domain.SetThemePreferenceUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateAvatarUseCase
import com.ivangarzab.kluvs.settings.domain.UpdateUserProfileUseCase
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelHelperTest {

    private lateinit var testScope: CoroutineScope
    private lateinit var helper: SettingsViewModelHelper
    private val testDispatcher = UnconfinedTestDispatcher()
    private val theme = MutableStateFlow(ThemePreference.SYSTEM)

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val memberRepository = mock<MemberRepository>()
        val avatarRepository = mock<AvatarRepository>()
        val authRepository = mock<AuthRepository>()
        val themeRepository = mock<ThemeRepository>()
        val notificationPreferencesRepository = mock<NotificationPreferencesRepository>()
        val pushNotificationManager = mock<PushNotificationManager>(MockMode.autoUnit)
        every { themeRepository.themePreference } returns theme
        everySuspend { themeRepository.setThemePreference(any()) } calls { (preference: ThemePreference) -> theme.value = preference }
        testScope = CoroutineScope(testDispatcher + Job())
        val viewModel = SettingsViewModel(
            GetMemberProfileUseCase(memberRepository),
            GetAvatarUrlUseCase(avatarRepository),
            UpdateUserProfileUseCase(memberRepository),
            UpdateAvatarUseCase(avatarRepository, memberRepository),
            ObserveThemePreferenceUseCase(themeRepository),
            SetThemePreferenceUseCase(themeRepository),
            GetNotificationPreferencesUseCase(notificationPreferencesRepository),
            GetNotificationPermissionUseCase(pushNotificationManager),
            ManagesAnyClubUseCase(memberRepository),
            GetSignInMethodsUseCase(authRepository),
            GetAccountEmailUseCase(authRepository),
            UnregisterPushTokenUseCase(pushNotificationManager),
            SignOutUseCase(authRepository, mock<KluvsDatabase>())
        )
        startKoin {
            modules(
                module {
                    single<SettingsViewModel> { viewModel }
                    single<CoroutineScope> { testScope }
                }
            )
        }
        helper = SettingsViewModelHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun observeStateCallsBackWithTheCurrentState() {
        var received: SettingsState? = null

        val closeable = helper.observeState { received = it }

        assertEquals(SettingsState(), received)
        closeable.close()
    }

    @Test
    fun onThemeSelectedUpdatesTheTheme() {
        val states = mutableListOf<SettingsState>()
        val closeable = helper.observeState { states.add(it) }

        helper.onThemeSelected(ThemePreference.DARK)

        assertEquals(ThemePreference.DARK, states.last().theme)
        closeable.close()
    }

    @Test
    fun theCreditsSheetOpensAndCloses() {
        var modal: SettingsModal? = null
        val closeable = helper.observeModal { modal = it }

        helper.onOpenModal(SettingsSheet.Credits)
        assertEquals(SettingsSheet.Credits, modal)

        helper.onDismissModal()
        assertNull(modal)
        closeable.close()
    }
}
