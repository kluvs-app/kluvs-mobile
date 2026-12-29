package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.data.domain.GetAvatarUrlUseCase
import com.ivangarzab.kluvs.data.domain.GetMemberProfileUseCase
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.auth.domain.SignOutUseCase
import com.ivangarzab.kluvs.data.domain.ObserveThemePreferenceUseCase
import com.ivangarzab.kluvs.data.repositories.AvatarRepository
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.data.repositories.ThemeRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.Club
import com.ivangarzab.kluvs.model.LinkedIdentity
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.NotificationPreferences
import com.ivangarzab.kluvs.model.Role
import com.ivangarzab.kluvs.model.ThemePreference
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.navigation.NavCommand
import com.ivangarzab.kluvs.navigation.Navigator
import com.ivangarzab.kluvs.notifications.PushNotificationManager
import com.ivangarzab.kluvs.notifications.data.NotificationPreferencesRepository
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPermissionUseCase
import com.ivangarzab.kluvs.notifications.domain.GetNotificationPreferencesUseCase
import com.ivangarzab.kluvs.notifications.domain.UnregisterPushTokenUseCase
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarTone
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText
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
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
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
class SettingsViewModelTest {

    private lateinit var memberRepository: MemberRepository
    private lateinit var avatarRepository: AvatarRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var themeRepository: ThemeRepository
    private lateinit var notificationPreferencesRepository: NotificationPreferencesRepository
    private lateinit var pushNotificationManager: PushNotificationManager
    private lateinit var viewModel: SettingsViewModel

    private val testDispatcher = UnconfinedTestDispatcher()
    private val navigator = Navigator()
    private val theme = MutableStateFlow(ThemePreference.SYSTEM)

    private val memberId = "member-123"
    private val userId = "user-456"
    private val name = "Alice"
    private val handle = "alice-reads"

    private val testMember = Member(
        id = memberId,
        name = name,
        handle = handle,
        userId = userId,
        booksRead = 5
    )

    private val testProfile = EditableProfile(
        memberId = memberId,
        name = name,
        handle = handle
    )

    private val email = "alice@example.com"
    private val emailIdentity = LinkedIdentity("id-email", AuthProvider.EMAIL, email)
    private val discordIdentity = LinkedIdentity("id-discord", AuthProvider.DISCORD, "alice")

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its PlatformEffectHandler and Navigator from Koin
        startKoin {
            modules(module {
                single<PlatformEffectHandler> { mock<PlatformEffectHandler>(MockMode.autoUnit) }
                single { navigator }
            })
        }
        memberRepository = mock<MemberRepository>()
        avatarRepository = mock<AvatarRepository>()
        authRepository = mock<AuthRepository>()
        themeRepository = mock<ThemeRepository>()
        notificationPreferencesRepository = mock<NotificationPreferencesRepository>()
        pushNotificationManager = mock<PushNotificationManager>(MockMode.autoUnit)

        every { themeRepository.themePreference } returns theme
        everySuspend { themeRepository.setThemePreference(any()) } calls { (preference: ThemePreference) -> theme.value = preference }
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.GRANTED
        everySuspend { notificationPreferencesRepository.get(false) } returns Result.success(NotificationPreferences())
        every { authRepository.currentUser } returns MutableStateFlow(User(userId, email, name, null, AuthProvider.EMAIL))
        everySuspend { authRepository.getLinkedIdentities(false) } returns Result.success(listOf(discordIdentity, emailIdentity))
        every { avatarRepository.getAvatarUrl(null) } returns null

        viewModel = SettingsViewModel(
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
            SignOutUseCase(authRepository, mockDatabaseForSignOut())
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        stopKoin()
    }

    // ========================================
    // LOAD PROFILE
    // ========================================

    @Test
    fun `loadProfile success populates the profile`() = runTest {
        // Given
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)

        // When
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // Then
        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(testProfile, state.profile)
    }

    @Test
    fun `loadProfile failure sets error state`() = runTest {
        // Given
        val exception = AppError.ServerError
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.failure(exception)

        // When
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // Then
        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(UiText.Res(TextKey.ServerError), state.error)
        assertNull(state.profile)
    }

    // ========================================
    // FIELD CHANGES
    // ========================================

    @Test
    fun `onNameChanged updates the form name`() = runTest {
        // Given: profile loaded
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // When
        viewModel.onNameChanged("Bob")

        // Then
        assertEquals("Bob", viewModel.state.value.editProfile.name)
    }

    @Test
    fun `onHandleChanged updates the form handle`() = runTest {
        // Given: profile loaded
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // When
        viewModel.onHandleChanged("bob-reads")

        // Then
        assertEquals("bob-reads", viewModel.state.value.editProfile.handle)
        assertNull(viewModel.state.value.editProfile.handleError)
    }

    @Test
    fun `onHandleChanged lowercases uppercase input silently`() = runTest {
        // Given: profile loaded — uppercase is a soft transform, not a rejected character.
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // When
        viewModel.onHandleChanged("BobReads")

        // Then
        assertEquals("bobreads", viewModel.state.value.editProfile.handle)
        assertNull(viewModel.state.value.editProfile.handleError)
    }

    @Test
    fun `onHandleChanged with underscore sets handleError without stripping it`() = runTest {
        // Given: profile loaded — out-of-charset characters are kept as typed and flagged with
        // an inline error, not silently transformed like case is.
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // When
        viewModel.onHandleChanged("bob_reads")

        // Then
        assertEquals("bob_reads", viewModel.state.value.editProfile.handle)
        assertTrue(viewModel.state.value.editProfile.handleError != null)
    }

    // ========================================
    // HAS CHANGES
    // ========================================

    @Test
    fun `hasChanges is false when fields match original`() = runTest {
        // Given: profile loaded
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // When: set fields back to original values
        viewModel.onNameChanged(name)
        viewModel.onHandleChanged(handle)

        // Then
        assertFalse(viewModel.state.value.editProfile.hasChanges)
    }

    @Test
    fun `hasChanges is true when name differs from original`() = runTest {
        // Given: profile loaded
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // When
        viewModel.onNameChanged("Bob")

        // Then
        assertTrue(viewModel.state.value.editProfile.hasChanges)
    }

    @Test
    fun `hasChanges is true when handle differs from original`() = runTest {
        // Given: profile loaded
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        // When
        viewModel.onHandleChanged("bob-reads")

        // Then
        assertTrue(viewModel.state.value.editProfile.hasChanges)
    }

    // ========================================
    // SAVE PROFILE
    // ========================================

    @Test
    fun `onSaveProfile with valid data succeeds and shows the save notice`() = runTest {
        val effects = collectScreenEffects()
        // Given: profile loaded and user makes a change
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        everySuspend { memberRepository.updateMember(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)
        viewModel.onNameChanged("Alice Updated")

        // When
        viewModel.onSaveProfile()

        // Then
        val state = viewModel.state.value.editProfile
        assertFalse(state.isSaving)
        assertEquals(listOf(saveSuccessNotice), effects)
        assertNull(state.saveError)
        assertFalse(state.hasChanges)
        assertEquals("Alice Updated", viewModel.state.value.profile?.name)
        assertNull(viewModel.activeModal.value, "A successful save closes the sheet")
    }

    @Test
    fun `onSaveProfile with handle that fails full format validation sets saveError`() = runTest {
        val effects = collectScreenEffects()
        // Given: profile loaded and user enters a handle that passes the inline charset check
        // (letters, digits, hyphens only) but fails the UseCase's full structural/length
        // validation — only the round trip through UpdateUserProfileUseCase catches this.
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)
        viewModel.onHandleChanged("a")

        // When
        viewModel.onSaveProfile()

        // Then
        val state = viewModel.state.value.editProfile
        assertFalse(state.isSaving)
        assertTrue(effects.isEmpty())
        assertTrue(state.saveError != null)
    }

    @Test
    fun `onSaveProfile is a no-op when handleError is set`() = runTest {
        val effects = collectScreenEffects()
        // Given: profile loaded and user enters a handle with an out-of-charset character —
        // the inline validation error should block the save round trip entirely.
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)
        viewModel.onHandleChanged("bob_reads")
        assertTrue(viewModel.state.value.editProfile.handleError != null)

        // When
        viewModel.onSaveProfile()

        // Then
        val state = viewModel.state.value.editProfile
        assertFalse(state.isSaving)
        assertTrue(effects.isEmpty())
        assertNull(state.saveError)
    }

    @Test
    fun `onSaveProfile surfaces a friendly message on 409 conflict`() = runTest {
        val effects = collectScreenEffects()
        // Given: profile loaded and the server rejects the save because the handle is taken
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        everySuspend {
            memberRepository.updateMember(any(), any(), any(), any(), any(), any(), any())
        } returns Result.failure(AppError.Conflict("That handle is already taken"))
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)
        viewModel.onHandleChanged("taken-handle")

        // When
        viewModel.onSaveProfile()

        // Then
        val state = viewModel.state.value.editProfile
        assertFalse(state.isSaving)
        assertTrue(effects.isEmpty())
        assertEquals(UiText.Raw("That handle is already taken"), state.saveError)
        assertEquals(SettingsSheet.EditProfile, viewModel.activeModal.value, "A failed save leaves the sheet open")
    }

    @Test
    fun `onSaveProfile does nothing without changes`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        viewModel.onSaveProfile()

        assertTrue(effects.isEmpty())
        verifySuspend(VerifyMode.not) { memberRepository.updateMember(any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `reopening Edit Profile drops a cancelled edit`() = runTest {
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)
        viewModel.onNameChanged("Bob")
        viewModel.onDismissModal()

        viewModel.onOpenModal(SettingsSheet.EditProfile)

        assertEquals(EditProfileForm(name = name, handle = handle), viewModel.state.value.editProfile)
    }

    // ========================================
    // AVATAR UPLOAD
    // ========================================

    @Test
    fun `uploadAvatar succeeds and updates avatar URL in state`() = runTest {
        val effects = collectScreenEffects()
        // Given: profile loaded (no avatar)
        val imageData = ByteArray(100) { it.toByte() }
        val storagePath = "$memberId/avatar.png"
        val avatarUrl = "https://storage.example.com/$storagePath"
        val memberWithAvatar = testMember.copy(avatarPath = storagePath)

        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        everySuspend { memberRepository.getMember(memberId) } returns Result.success(testMember)
        everySuspend { avatarRepository.uploadAvatar(memberId, imageData) } returns Result.success(storagePath)
        everySuspend { memberRepository.updateMember(memberId, avatarPath = storagePath) } returns Result.success(memberWithAvatar)
        every { avatarRepository.getAvatarUrl(storagePath) } returns avatarUrl
        // oldAvatarPath is null, so deleteAvatar is not called

        // When
        viewModel.uploadAvatar(imageData)

        // Then
        val state = viewModel.state.value
        assertFalse(state.isUploadingAvatar)
        assertTrue(effects.isEmpty())
        assertEquals(avatarUrl, state.profile?.avatarUrl)
    }

    @Test
    fun `uploadAvatar fails when no member ID available`() = runTest {
        val effects = collectScreenEffects()
        // Given: no profile loaded, so memberId is null
        val imageData = ByteArray(100)

        // When
        viewModel.uploadAvatar(imageData)

        // Then
        val state = viewModel.state.value
        assertFalse(state.isUploadingAvatar)
        assertEquals(SnackbarTone.DANGER, effects.singleSnackbar().tone)
    }

    @Test
    fun `uploadAvatar handles upload failure`() = runTest {
        val effects = collectScreenEffects()
        // Given: profile loaded
        val imageData = ByteArray(100)
        val exception = AppError.NoConnection

        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        viewModel.onOpenModal(SettingsSheet.EditProfile)

        everySuspend { memberRepository.getMember(memberId) } returns Result.success(testMember)
        everySuspend { avatarRepository.uploadAvatar(memberId, imageData) } returns Result.failure(exception)

        // When
        viewModel.uploadAvatar(imageData)

        // Then
        val state = viewModel.state.value
        assertFalse(state.isUploadingAvatar)
        assertEquals(ScreenEffect.ShowSnackbar.error(TextKey.NoConnection), effects.single())
    }

    // ========================================
    // THEME
    // ========================================

    @Test
    fun `the theme follows the saved choice`() = runTest {
        assertEquals(ThemePreference.SYSTEM, viewModel.state.value.theme)

        theme.value = ThemePreference.DARK

        assertEquals(ThemePreference.DARK, viewModel.state.value.theme)
    }

    @Test
    fun `onThemeSelected saves the choice`() = runTest {
        viewModel.onThemeSelected(ThemePreference.LIGHT)

        verifySuspend { themeRepository.setThemePreference(ThemePreference.LIGHT) }
        assertEquals(ThemePreference.LIGHT, viewModel.state.value.theme)
    }

    @Test
    fun `onThemeSelected does nothing for the theme already chosen`() = runTest {
        viewModel.onThemeSelected(ThemePreference.SYSTEM)

        verifySuspend(VerifyMode.not) { themeRepository.setThemePreference(any()) }
    }

    // ========================================
    // SUMMARIES
    // ========================================

    @Test
    fun `loadProfile fills the account row with the email and sign-in methods in order`() = runTest {
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)

        viewModel.loadProfile(userId)

        val state = viewModel.state.value
        assertEquals(email, state.accountEmail)
        assertEquals(listOf(AuthProvider.EMAIL, AuthProvider.DISCORD), state.signInMethods)
    }

    @Test
    fun `the notifications summary counts the toggles a plain member sees`() = runTest {
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        // memberJoined is off, but plain members don't see New members
        everySuspend { notificationPreferencesRepository.get(false) } returns
            Result.success(NotificationPreferences(memberJoined = false))

        viewModel.loadProfile(userId)

        assertEquals(NotificationSummary.AllOn, viewModel.state.value.notificationSummary)
    }

    @Test
    fun `the notifications summary counts New members for club admins`() = runTest {
        val admin = testMember.copy(clubs = listOf(Club(id = "c1", name = "Club", role = Role.ADMIN)))
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(admin)
        everySuspend { notificationPreferencesRepository.get(false) } returns
            Result.success(NotificationPreferences(memberJoined = false))

        viewModel.loadProfile(userId)

        assertEquals(NotificationSummary.SomeOn(4), viewModel.state.value.notificationSummary)
    }

    @Test
    fun `the notifications summary says when the system blocks them`() = runTest {
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.DENIED

        viewModel.loadProfile(userId)

        assertEquals(NotificationSummary.BlockedBySystem, viewModel.state.value.notificationSummary)
    }

    @Test
    fun `the notifications summary is off while the permission was never asked for`() = runTest {
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        everySuspend { pushNotificationManager.getPermission() } returns NotificationPermission.NOT_DETERMINED

        viewModel.loadProfile(userId)

        assertEquals(NotificationSummary.Off, viewModel.state.value.notificationSummary)
    }

    @Test
    fun `refreshSummaries picks up changes made on the sub-pages`() = runTest {
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.loadProfile(userId)
        everySuspend { notificationPreferencesRepository.get(false) } returns Result.success(
            NotificationPreferences(
                discussionReminders = false,
                newDiscussion = false,
                newDiscussionPost = false,
                sessionStarted = false
            )
        )
        everySuspend { authRepository.getLinkedIdentities(false) } returns Result.success(listOf(emailIdentity))

        viewModel.refreshSummaries()

        val state = viewModel.state.value
        assertEquals(NotificationSummary.Off, state.notificationSummary)
        assertEquals(listOf(AuthProvider.EMAIL), state.signInMethods)
    }

    // ========================================
    // NAVIGATION AND MODALS
    // ========================================

    @Test
    fun `the Notifications and Account rows open their pages`() = runTest {
        val commands = mutableListOf<NavCommand>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { navigator.commands.toList(commands) }

        viewModel.onNotificationsClicked()
        viewModel.onAccountClicked()

        assertEquals(
            listOf<NavCommand>(
                NavCommand.Navigate(Destination.NotificationSettings),
                NavCommand.Navigate(Destination.AccountSettings)
            ),
            commands
        )
    }

    @Test
    fun `the credits sheet opens and dismisses`() = runTest {
        viewModel.onOpenModal(SettingsSheet.Credits)
        assertEquals(SettingsSheet.Credits, viewModel.activeModal.value)

        viewModel.onDismissModal()
        assertNull(viewModel.activeModal.value)
    }

    // ========================================
    // SIGN OUT
    // ========================================

    @Test
    fun `signing out closes the dialog and unregisters the push token before signing out`() = runTest {
        val calls = mutableListOf<String>()
        everySuspend { pushNotificationManager.unregisterDevice() } calls { calls.add("unregister") }
        everySuspend { authRepository.signOut() } calls {
            calls.add("signOut")
            Result.success(Unit)
        }
        viewModel.onOpenModal(SettingsDialog.SignOut)

        viewModel.onSignOutConfirmed()

        assertNull(viewModel.activeModal.value)
        assertEquals(listOf("unregister", "signOut"), calls)
    }

    /** Collects every screen effect the ViewModel sends from here on. */
    private fun TestScope.collectScreenEffects(): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }

    private fun List<ScreenEffect>.singleSnackbar() = single() as ScreenEffect.ShowSnackbar

    private val saveSuccessNotice = ScreenEffect.ShowSnackbar.success(TextKey.ProfileUpdated)
}
