package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.NotificationPreferences
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import com.ivangarzab.kluvs.notifications.data.NotificationPreferencesRepository
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.notifications.domain.RecordNotificationPermissionAnswerUseCase
import com.ivangarzab.kluvs.notifications.domain.UpdateNotificationPreferencesUseCase
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText
import com.ivangarzab.kluvs.settings.domain.ManagesAnyClubUseCase
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSettingsViewModelTest {

    private lateinit var memberRepository: MemberRepository
    private lateinit var notificationPreferencesRepository: NotificationPreferencesRepository
    private lateinit var pushNotificationManager: PushNotificationManager
    private lateinit var viewModel: NotificationSettingsViewModel

    private val testDispatcher = UnconfinedTestDispatcher()
    private val platformEffectHandler = mock<PlatformEffectHandler>(MockMode.autoUnit)

    private val userId = "user-456"
    private val member = Member(id = "member-123", name = "Alice", userId = userId, clubs = emptyList())
    private val allOn = NotificationPreferences()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its PlatformEffectHandler from Koin
        startKoin { modules(module { single<PlatformEffectHandler> { platformEffectHandler } }) }
        memberRepository = mock<MemberRepository>()
        notificationPreferencesRepository = mock<NotificationPreferencesRepository>()
        pushNotificationManager = mock<PushNotificationManager>(MockMode.autoUnit)

        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.GRANTED
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(member)
        everySuspend { notificationPreferencesRepository.get(false) } returns Result.success(allOn)

        viewModel = NotificationSettingsViewModel(
            GetNotificationPreferencesUseCase(notificationPreferencesRepository),
            UpdateNotificationPreferencesUseCase(notificationPreferencesRepository),
            GetNotificationPermissionUseCase(pushNotificationManager),
            RecordNotificationPermissionAnswerUseCase(pushNotificationManager),
            ManagesAnyClubUseCase(memberRepository)
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        stopKoin()
    }

    // ========================================
    // LOAD
    // ========================================

    @Test
    fun `load fills the toggles`() = runTest {
        val preferences = NotificationPreferences(memberJoined = false)
        everySuspend { notificationPreferencesRepository.get(false) } returns Result.success(preferences)

        viewModel.load(userId)

        val state = viewModel.state.value
        assertEquals(preferences, state.preferences)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertNull(state.notice)
        assertTrue(state.areTogglesEnabled)
    }

    @Test
    fun `load shows a load error`() = runTest {
        everySuspend { notificationPreferencesRepository.get(false) } returns Result.failure(AppError.NoConnection)

        viewModel.load(userId)

        val state = viewModel.state.value
        assertNull(state.preferences)
        assertFalse(state.isLoading)
        assertEquals(UiText.Res(TextKey.NoConnection), state.error)
    }

    @Test
    fun `load shows loading while the request runs`() = runTest {
        val response = CompletableDeferred<Result<NotificationPreferences>>()
        everySuspend { notificationPreferencesRepository.get(false) } calls { response.await() }

        viewModel.load(userId)
        assertTrue(viewModel.state.value.isLoading)

        response.complete(Result.success(allOn))
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `New members shows only to members who own or run a club`() = runTest {
        viewModel.load(userId)
        assertFalse(viewModel.state.value.managesAnyClub)

        val owner = member.copy(clubs = listOf(Club(id = "c1", name = "Club", role = Role.OWNER)))
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(owner)
        viewModel.load(userId)

        assertTrue(viewModel.state.value.managesAnyClub)
    }

    @Test
    fun `visible toggles leave out New members unless the member manages a club`() {
        assertEquals(
            listOf(
                NotificationToggle.REMINDERS,
                NotificationToggle.NEW_DISCUSSIONS,
                NotificationToggle.NEW_POSTS,
                NotificationToggle.NEW_BOOK
            ),
            visibleNotificationToggles(managesAnyClub = false)
        )
        assertEquals(NotificationToggle.entries, visibleNotificationToggles(managesAnyClub = true))
    }

    // ========================================
    // PERMISSION AND NOTICE
    // ========================================

    @Test
    fun `a denied permission shows the blocked notice and disables the toggles`() = runTest {
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.DENIED

        viewModel.load(userId)

        val state = viewModel.state.value
        assertEquals(NotificationNotice.BLOCKED, state.notice)
        assertFalse(state.areTogglesEnabled)
        assertEquals(allOn, state.preferences, "The switches keep their values")
    }

    @Test
    fun `a permission never asked for shows the not-asked notice and disables the toggles`() = runTest {
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.NOT_DETERMINED

        viewModel.refreshPermission()

        assertEquals(NotificationNotice.NOT_ASKED, viewModel.state.value.notice)
        assertFalse(viewModel.state.value.areTogglesEnabled)
    }

    @Test
    fun `refreshPermission clears the notice once allowed in the phone's settings`() = runTest {
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.DENIED
        viewModel.refreshPermission()
        assertEquals(NotificationNotice.BLOCKED, viewModel.state.value.notice)

        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.GRANTED
        viewModel.refreshPermission()

        assertNull(viewModel.state.value.notice)
    }

    @Test
    fun `onOpenNotificationSettings opens the system notification settings`() = runTest {
        viewModel.onOpenNotificationSettings()

        verify { platformEffectHandler.handle(PlatformEffect.OpenNotificationSettings) }
    }

    @Test
    fun `answering the permission prompt records it and clears the notice on a grant`() = runTest {
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.NOT_DETERMINED
        viewModel.refreshPermission()
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.GRANTED

        viewModel.onNotificationPermissionAnswered(granted = true)

        verifySuspend { pushNotificationManager.onPermissionAnswered(true) }
        assertNull(viewModel.state.value.notice)
    }

    // ========================================
    // TOGGLES
    // ========================================

    @Test
    fun `onNotificationToggleChanged saves the changed preferences`() = runTest {
        val expected = allOn.copy(newDiscussion = false)
        everySuspend { notificationPreferencesRepository.update(expected) } returns Result.success(expected)
        viewModel.load(userId)

        viewModel.onNotificationToggleChanged(NotificationToggle.NEW_DISCUSSIONS, false)

        assertEquals(expected, viewModel.state.value.preferences)
        verifySuspend { notificationPreferencesRepository.update(expected) }
    }

    @Test
    fun `each toggle changes its own preference`() {
        assertEquals(NotificationPreferences(discussionReminders = false), allOn.withToggle(NotificationToggle.REMINDERS, false))
        assertEquals(NotificationPreferences(newDiscussion = false), allOn.withToggle(NotificationToggle.NEW_DISCUSSIONS, false))
        assertEquals(NotificationPreferences(newDiscussionPost = false), allOn.withToggle(NotificationToggle.NEW_POSTS, false))
        assertEquals(NotificationPreferences(sessionStarted = false), allOn.withToggle(NotificationToggle.NEW_BOOK, false))
        assertEquals(NotificationPreferences(memberJoined = false), allOn.withToggle(NotificationToggle.NEW_MEMBERS, false))
        NotificationToggle.entries.forEach { toggle ->
            assertTrue(allOn.isEnabled(toggle))
            assertFalse(allOn.withToggle(toggle, false).isEnabled(toggle))
        }
    }

    @Test
    fun `a failed toggle save reverts the toggle and shows a snackbar`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { notificationPreferencesRepository.update(any()) } returns Result.failure(AppError.NoConnection)
        viewModel.load(userId)

        viewModel.onNotificationToggleChanged(NotificationToggle.NEW_BOOK, false)

        assertEquals(allOn, viewModel.state.value.preferences)
        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())
    }

    @Test
    fun `onNotificationToggleChanged does nothing before the preferences load`() = runTest {
        viewModel.onNotificationToggleChanged(NotificationToggle.NEW_MEMBERS, false)

        assertNull(viewModel.state.value.preferences)
        verifySuspend(VerifyMode.not) { notificationPreferencesRepository.update(any()) }
    }

    @Test
    fun `onNotificationToggleChanged does nothing when the toggle is already in that state`() = runTest {
        viewModel.load(userId)

        viewModel.onNotificationToggleChanged(NotificationToggle.NEW_MEMBERS, true)

        verifySuspend(VerifyMode.not) { notificationPreferencesRepository.update(any()) }
    }

    @Test
    fun `onNotificationToggleChanged does nothing while the system blocks notifications`() = runTest {
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.DENIED
        viewModel.load(userId)

        viewModel.onNotificationToggleChanged(NotificationToggle.REMINDERS, false)

        assertEquals(allOn, viewModel.state.value.preferences)
        verifySuspend(VerifyMode.not) { notificationPreferencesRepository.update(any()) }
    }

    // ========================================
    // SUMMARY
    // ========================================

    @Test
    fun `the summary covers every case`() {
        val granted = NotificationPermission.GRANTED
        assertEquals(NotificationSummary.AllOn, notificationSummary(allOn, granted, managesAnyClub = true))
        assertEquals(
            NotificationSummary.SomeOn(3),
            notificationSummary(allOn.copy(newDiscussion = false, memberJoined = false), granted, managesAnyClub = true)
        )
        assertEquals(
            NotificationSummary.Off,
            notificationSummary(
                NotificationPreferences(false, false, false, false, memberJoined = true),
                granted,
                managesAnyClub = false
            )
        )
        assertEquals(
            NotificationSummary.BlockedBySystem,
            notificationSummary(allOn, NotificationPermission.DENIED, managesAnyClub = true)
        )
    }

    /** Collects every screen effect the ViewModel sends from here on. */
    private fun TestScope.collectScreenEffects(): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }
}
