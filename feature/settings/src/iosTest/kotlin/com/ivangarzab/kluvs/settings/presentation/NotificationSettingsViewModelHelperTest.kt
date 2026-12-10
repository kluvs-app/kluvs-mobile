package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.NotificationPreferences
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import com.ivangarzab.kluvs.notifications.data.NotificationPreferencesRepository
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.notifications.domain.RecordNotificationPermissionAnswerUseCase
import com.ivangarzab.kluvs.notifications.domain.UpdateNotificationPreferencesUseCase
import com.ivangarzab.kluvs.settings.domain.ManagesAnyClubUseCase
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.mock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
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
class NotificationSettingsViewModelHelperTest {

    private lateinit var testScope: CoroutineScope
    private lateinit var pushNotificationManager: PushNotificationManager
    private lateinit var helper: NotificationSettingsViewModelHelper
    private val testDispatcher = UnconfinedTestDispatcher()
    private val userId = "user-1"

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val memberRepository = mock<MemberRepository>()
        val preferencesRepository = mock<NotificationPreferencesRepository>()
        pushNotificationManager = mock<PushNotificationManager>(MockMode.autoUnit)
        everySuspend { memberRepository.getMemberByUserId(userId) } returns
            Result.success(Member(id = "m1", name = "Alice", userId = userId))
        everySuspend { preferencesRepository.get(false) } returns Result.success(NotificationPreferences())
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.GRANTED
        testScope = CoroutineScope(testDispatcher + Job())
        val viewModel = NotificationSettingsViewModel(
            GetNotificationPreferencesUseCase(preferencesRepository),
            UpdateNotificationPreferencesUseCase(preferencesRepository),
            GetNotificationPermissionUseCase(pushNotificationManager),
            RecordNotificationPermissionAnswerUseCase(pushNotificationManager),
            ManagesAnyClubUseCase(memberRepository)
        )
        startKoin {
            modules(
                module {
                    single<NotificationSettingsViewModel> { viewModel }
                    single<CoroutineScope> { testScope }
                }
            )
        }
        helper = NotificationSettingsViewModelHelper()
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun loadFillsTheToggles() {
        val states = mutableListOf<NotificationSettingsState>()
        val closeable = helper.observeState { states.add(it) }

        helper.load(userId)

        assertEquals(NotificationPreferences(), states.last().preferences)
        closeable.close()
    }

    @Test
    fun refreshPermissionShowsTheBlockedNotice() {
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.DENIED
        val states = mutableListOf<NotificationSettingsState>()
        val closeable = helper.observeState { states.add(it) }

        helper.refreshPermission()

        assertEquals(NotificationNotice.BLOCKED, states.last().notice)
        closeable.close()
    }
}
