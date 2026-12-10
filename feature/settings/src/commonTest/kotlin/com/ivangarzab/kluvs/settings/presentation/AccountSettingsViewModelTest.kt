package com.ivangarzab.kluvs.settings.presentation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivangarzab.kluvs.auth.domain.AuthError
import com.ivangarzab.kluvs.auth.domain.AuthRepository
import com.ivangarzab.kluvs.auth.domain.SignOutUseCase
import com.ivangarzab.kluvs.data.repositories.MemberRepository
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity
import com.ivangarzab.kluvs.model.Member
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.presentation.effect.NoticeKey
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.PlatformEffectHandler
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarMessage
import com.ivangarzab.kluvs.presentation.effect.SnackbarTone
import com.ivangarzab.kluvs.settings.domain.ChangePasswordUseCase
import com.ivangarzab.kluvs.settings.domain.CompleteIdentityLinkUseCase
import com.ivangarzab.kluvs.settings.domain.DeleteAccountUseCase
import com.ivangarzab.kluvs.settings.domain.GetAccountEmailUseCase
import com.ivangarzab.kluvs.settings.domain.GetIdentityLinkUrlUseCase
import com.ivangarzab.kluvs.settings.domain.GetSignInMethodsUseCase
import com.ivangarzab.kluvs.settings.domain.LinkAppleIdentityUseCase
import com.ivangarzab.kluvs.settings.domain.UnlinkIdentityUseCase
import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.CompletableDeferred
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
class AccountSettingsViewModelTest {

    private lateinit var memberRepository: MemberRepository
    private lateinit var authRepository: AuthRepository
    private lateinit var viewModel: AccountSettingsViewModel

    private val testDispatcher = UnconfinedTestDispatcher()
    private val platformEffectHandler = mock<PlatformEffectHandler>(MockMode.autoUnit)

    private val memberId = "member-123"
    private val userId = "user-456"
    private val email = "alice@example.com"
    private val testMember = Member(id = memberId, name = "Alice", userId = userId)

    private val emailIdentity = LinkedIdentity("id-email", AuthProvider.EMAIL, email)
    private val googleIdentity = LinkedIdentity("id-google", AuthProvider.GOOGLE, email)
    private val discordIdentity = LinkedIdentity("id-discord", AuthProvider.DISCORD, "alice")

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        // BaseViewModel gets its PlatformEffectHandler from Koin
        startKoin { modules(module { single<PlatformEffectHandler> { platformEffectHandler } }) }
        memberRepository = mock<MemberRepository>()
        authRepository = mock<AuthRepository>()

        every { authRepository.currentUser } returns MutableStateFlow(User(userId, email, "Alice", null, AuthProvider.EMAIL))
        everySuspend { authRepository.getLinkedIdentities(any()) } returns Result.success(listOf(emailIdentity, discordIdentity))
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)

        viewModel = AccountSettingsViewModel(
            GetAccountEmailUseCase(authRepository),
            GetSignInMethodsUseCase(authRepository),
            GetIdentityLinkUrlUseCase(authRepository),
            CompleteIdentityLinkUseCase(authRepository),
            LinkAppleIdentityUseCase(authRepository),
            UnlinkIdentityUseCase(authRepository),
            ChangePasswordUseCase(authRepository),
            DeleteAccountUseCase(memberRepository, authRepository),
            SignOutUseCase(authRepository, mockDatabaseForSignOut())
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
    fun `load reads the sign-in methods fresh from the server in their fixed order`() = runTest {
        everySuspend { authRepository.getLinkedIdentities(true) } returns
            Result.success(listOf(discordIdentity, googleIdentity, emailIdentity))

        viewModel.load(userId)

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(email, state.email)
        assertEquals(listOf(emailIdentity, googleIdentity, discordIdentity), state.identities)
        assertTrue(state.hasPassword)
        verifySuspend { authRepository.getLinkedIdentities(true) }
    }

    @Test
    fun `load failure shows an error`() = runTest {
        everySuspend { authRepository.getLinkedIdentities(true) } returns Result.failure(AuthError.NoConnection)

        viewModel.load(userId)

        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.error != null)
    }

    @Test
    fun `the last method left and Email can never be unlinked`() = runTest {
        everySuspend { authRepository.getLinkedIdentities(true) } returns Result.success(listOf(discordIdentity))
        viewModel.load(userId)
        assertFalse(viewModel.state.value.canUnlink(discordIdentity))
        assertFalse(viewModel.state.value.hasPassword)

        everySuspend { authRepository.getLinkedIdentities(true) } returns Result.success(listOf(emailIdentity, discordIdentity))
        viewModel.load(userId)
        assertTrue(viewModel.state.value.canUnlink(discordIdentity))
        assertFalse(viewModel.state.value.canUnlink(emailIdentity))
    }

    // ========================================
    // LINK
    // ========================================

    @Test
    fun `Link opens the provider in the browser`() = runTest {
        everySuspend { authRepository.getIdentityLinkUrl(AuthProvider.GOOGLE) } returns Result.success("https://link")

        viewModel.onLinkClicked(AuthProvider.GOOGLE)

        verify { platformEffectHandler.handle(PlatformEffect.OpenUrl("https://link")) }
        assertNull(viewModel.state.value.busyProvider)
    }

    @Test
    fun `a failed Link shows a snackbar`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { authRepository.getIdentityLinkUrl(AuthProvider.DISCORD) } returns Result.failure(AuthError.NoConnection)

        viewModel.onLinkClicked(AuthProvider.DISCORD)

        assertEquals(SnackbarTone.DANGER, effects.singleSnackbar().tone)
    }

    @Test
    fun `Link for Apple or Email never goes to the browser`() = runTest {
        viewModel.onLinkClicked(AuthProvider.APPLE)
        viewModel.onLinkClicked(AuthProvider.EMAIL)

        verifySuspend(VerifyMode.not) { authRepository.getIdentityLinkUrl(any()) }
    }

    @Test
    fun `coming back from the browser completes the link and shows the new method`() = runTest {
        viewModel.load(userId)
        everySuspend { authRepository.handleOAuthCallback("kluvs://auth/callback#tokens") } returns
            Result.success(User(userId, email, "Alice", null, AuthProvider.EMAIL))
        everySuspend { authRepository.getLinkedIdentities(false) } returns
            Result.success(listOf(emailIdentity, googleIdentity, discordIdentity))

        viewModel.onOAuthCallback("kluvs://auth/callback#tokens")

        assertEquals(listOf(emailIdentity, googleIdentity, discordIdentity), viewModel.state.value.identities)
    }

    @Test
    fun `a failed link callback shows a snackbar`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { authRepository.handleOAuthCallback(any()) } returns Result.failure(AuthError.AuthenticationFailed)

        viewModel.onOAuthCallback("kluvs://auth/callback#error")

        assertEquals(SnackbarTone.DANGER, effects.singleSnackbar().tone)
    }

    @Test
    fun `an Apple ID token links Apple`() = runTest {
        val appleIdentity = LinkedIdentity("id-apple", AuthProvider.APPLE, "relay@privaterelay.appleid.com")
        everySuspend { authRepository.linkAppleIdentity("token") } returns Result.success(Unit)
        everySuspend { authRepository.getLinkedIdentities(false) } returns Result.success(listOf(emailIdentity, appleIdentity))

        viewModel.onAppleIdTokenReceived("token")

        assertEquals(listOf(emailIdentity, appleIdentity), viewModel.state.value.identities)
        assertNull(viewModel.state.value.busyProvider)
    }

    // ========================================
    // UNLINK
    // ========================================

    @Test
    fun `confirming Unlink closes the dialog and unlinks`() = runTest {
        viewModel.load(userId)
        everySuspend { authRepository.unlinkIdentity(discordIdentity) } returns Result.success(Unit)
        everySuspend { authRepository.getLinkedIdentities(false) } returns Result.success(listOf(emailIdentity))
        viewModel.onOpenModal(AccountSettingsDialog.Unlink(AuthProvider.DISCORD))

        viewModel.onUnlinkConfirmed(AuthProvider.DISCORD)

        assertNull(viewModel.activeModal.value)
        verifySuspend { authRepository.unlinkIdentity(discordIdentity) }
        assertEquals(listOf(emailIdentity), viewModel.state.value.identities)
    }

    @Test
    fun `the last method left is never unlinked`() = runTest {
        val effects = collectScreenEffects()
        everySuspend { authRepository.getLinkedIdentities(true) } returns Result.success(listOf(discordIdentity))
        viewModel.load(userId)

        viewModel.onUnlinkConfirmed(AuthProvider.DISCORD)

        verifySuspend(VerifyMode.not) { authRepository.unlinkIdentity(any()) }
        assertEquals(SnackbarTone.DANGER, effects.singleSnackbar().tone)
    }

    @Test
    fun `a failed Unlink keeps the method and shows a snackbar`() = runTest {
        val effects = collectScreenEffects()
        viewModel.load(userId)
        everySuspend { authRepository.unlinkIdentity(discordIdentity) } returns Result.failure(AuthError.NoConnection)

        viewModel.onUnlinkConfirmed(AuthProvider.DISCORD)

        assertEquals(listOf(emailIdentity, discordIdentity), viewModel.state.value.identities)
        assertEquals(SnackbarTone.DANGER, effects.singleSnackbar().tone)
        assertNull(viewModel.state.value.busyProvider)
    }

    // ========================================
    // CHANGE PASSWORD
    // ========================================

    @Test
    fun `onSubmitPassword with valid matching passwords succeeds`() = runTest {
        val effects = collectScreenEffects()
        // Given
        everySuspend { authRepository.changePassword("newSecurePass123") } returns Result.success(Unit)
        viewModel.onOpenModal(AccountSettingsSheet.Password)
        viewModel.onNewPasswordChanged("newSecurePass123")
        viewModel.onConfirmPasswordChanged("newSecurePass123")

        // When
        viewModel.onSubmitPassword()

        // Then
        val state = viewModel.state.value
        assertFalse(state.password.isSaving)
        assertEquals(listOf(passwordUpdatedNotice), effects)
        assertNull(state.password.generalError)
        assertEquals("", state.password.newPassword)
        assertEquals("", state.password.confirmPassword)
        assertNull(viewModel.activeModal.value, "A successful change closes the sheet")
    }

    @Test
    fun `onSubmitPassword with blank password sets newPasswordError and does not call repository`() = runTest {
        val effects = collectScreenEffects()
        // Given
        viewModel.onNewPasswordChanged("")
        viewModel.onConfirmPasswordChanged("")

        // When
        viewModel.onSubmitPassword()

        // Then
        val state = viewModel.state.value
        assertTrue(state.password.newPasswordError != null)
        assertFalse(state.password.isSaving)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `onSubmitPassword with too-short password sets newPasswordError`() = runTest {
        // Given
        viewModel.onNewPasswordChanged("abc")
        viewModel.onConfirmPasswordChanged("abc")

        // When
        viewModel.onSubmitPassword()

        // Then
        assertTrue(viewModel.state.value.password.newPasswordError != null)
    }

    @Test
    fun `onSubmitPassword with mismatched confirmation sets confirmPasswordError`() = runTest {
        // Given
        viewModel.onNewPasswordChanged("newSecurePass123")
        viewModel.onConfirmPasswordChanged("somethingElse123")

        // When
        viewModel.onSubmitPassword()

        // Then
        assertTrue(viewModel.state.value.password.confirmPasswordError != null)
    }

    @Test
    fun `onSubmitPassword surfaces repository AuthError as changePasswordGeneralError`() = runTest {
        val effects = collectScreenEffects()
        // Given
        everySuspend { authRepository.changePassword("newSecurePass123") } returns Result.failure(AuthError.WeakPassword)
        viewModel.onNewPasswordChanged("newSecurePass123")
        viewModel.onConfirmPasswordChanged("newSecurePass123")

        viewModel.onOpenModal(AccountSettingsSheet.Password)

        // When
        viewModel.onSubmitPassword()

        // Then
        val state = viewModel.state.value
        assertFalse(state.password.isSaving)
        assertTrue(effects.isEmpty())
        assertEquals(AuthError.WeakPassword, state.password.generalError)
        assertEquals(AccountSettingsSheet.Password, viewModel.activeModal.value, "A failed change leaves the sheet open")
    }

    @Test
    fun `dismissing the password sheet resets its fields and errors`() = runTest {
        // Given
        viewModel.onOpenModal(AccountSettingsSheet.Password)
        viewModel.onNewPasswordChanged("abc")
        viewModel.onConfirmPasswordChanged("abc")
        viewModel.onSubmitPassword()
        assertTrue(viewModel.state.value.password.newPasswordError != null)

        // When
        viewModel.onDismissModal()

        // Then
        val state = viewModel.state.value
        assertNull(viewModel.activeModal.value)
        assertEquals("", state.password.newPassword)
        assertEquals("", state.password.confirmPassword)
        assertNull(state.password.newPasswordError)
        assertNull(state.password.confirmPasswordError)
        assertNull(state.password.generalError)
    }

    // ========================================
    // DELETE ACCOUNT
    // ========================================

    @Test
    fun `onOpenModal opens the delete account confirmation`() = runTest {
        // When
        viewModel.onOpenModal(AccountSettingsDialog.DeleteAccount)

        // Then
        assertEquals(AccountSettingsDialog.DeleteAccount, viewModel.activeModal.value)
    }

    @Test
    fun `onDismissModal closes the delete account confirmation`() = runTest {
        // Given
        viewModel.onOpenModal(AccountSettingsDialog.DeleteAccount)

        // When
        viewModel.onDismissModal()

        // Then
        assertNull(viewModel.activeModal.value)
    }

    @Test
    fun `onDeleteAccountConfirmed before the page loads is a no-op`() = runTest {
        // When: the page never loaded, so the user is unknown
        viewModel.onDeleteAccountConfirmed()

        // Then
        assertFalse(viewModel.state.value.isDeletingAccount)
        verifySuspend(mode = VerifyMode.not) { memberRepository.deleteMember(any()) }
    }

    @Test
    fun `onDeleteAccountConfirmed success signs out and clears dialog state`() = runTest {
        val effects = collectScreenEffects()
        // Given: profile loaded and deletion succeeds
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.load(userId)
        viewModel.onOpenModal(AccountSettingsDialog.DeleteAccount)
        everySuspend { memberRepository.deleteMember(memberId) } returns Result.success("Account deleted")
        everySuspend { authRepository.signOut() } returns Result.success(Unit)

        // When
        viewModel.onDeleteAccountConfirmed()

        // Then
        val state = viewModel.state.value
        assertFalse(state.isDeletingAccount)
        assertNull(viewModel.activeModal.value)
        assertTrue(effects.isEmpty())
        verifySuspend { memberRepository.deleteMember(memberId) }
        verifySuspend { authRepository.signOut() }
    }

    @Test
    fun `onDeleteAccountConfirmed failure surfaces inline error and closes dialog without signing out`() = runTest {
        val effects = collectScreenEffects()
        // Given: profile loaded, deletion fails, and the account still exists
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.load(userId)
        viewModel.onOpenModal(AccountSettingsDialog.DeleteAccount)
        everySuspend {
            memberRepository.deleteMember(memberId)
        } returns Result.failure(Exception("Deletion failed"))
        everySuspend { authRepository.currentUserExists() } returns Result.success(true)

        // When
        viewModel.onDeleteAccountConfirmed()

        // Then
        val state = viewModel.state.value
        assertFalse(state.isDeletingAccount)
        assertNull(viewModel.activeModal.value)
        assertEquals(SnackbarTone.DANGER, effects.singleSnackbar().tone)
        verifySuspend(mode = VerifyMode.not) { authRepository.signOut() }
    }

    @Test
    fun `onDeleteAccountConfirmed failure still signs out when the account no longer exists`() = runTest {
        val effects = collectScreenEffects()
        // Given: the backend deleted the account, but the delete response never made it back
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        viewModel.load(userId)
        everySuspend {
            memberRepository.deleteMember(memberId)
        } returns Result.failure(Exception("Request timed out"))
        everySuspend { authRepository.currentUserExists() } returns Result.success(false)
        everySuspend { authRepository.signOut() } returns Result.success(Unit)

        // When
        viewModel.onDeleteAccountConfirmed()

        // Then
        val state = viewModel.state.value
        assertFalse(state.isDeletingAccount)
        assertTrue(effects.isEmpty())
        verifySuspend { authRepository.signOut() }
    }

    @Test
    fun `onDeleteAccountConfirmed still signs out when the ViewModel is cleared mid-delete`() = runTest {
        // Given: the ViewModel lives in a store, like a screen's (cleared when the screen closes)
        val store = ViewModelStore()
        val factory = viewModelFactory { initializer { viewModel } }
        val scopedViewModel = ViewModelProvider.create(store, factory)[AccountSettingsViewModel::class]
        everySuspend { memberRepository.getMemberByUserId(userId) } returns Result.success(testMember)
        scopedViewModel.load(userId)
        val deleteResponse = CompletableDeferred<Result<String>>()
        everySuspend { memberRepository.deleteMember(memberId) } calls { deleteResponse.await() }
        everySuspend { authRepository.signOut() } returns Result.success(Unit)

        // When: the screen closes while the delete request is in flight
        scopedViewModel.onDeleteAccountConfirmed()
        store.clear()
        deleteResponse.complete(Result.success("Account deleted"))

        // Then: the account is gone server-side, so the client must still sign out
        verifySuspend { authRepository.signOut() }
    }

    /** Collects every screen effect the ViewModel sends from here on. */
    private fun TestScope.collectScreenEffects(): List<ScreenEffect> {
        val effects = mutableListOf<ScreenEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.screenEffects.toList(effects) }
        return effects
    }

    private fun List<ScreenEffect>.singleSnackbar() = single() as ScreenEffect.ShowSnackbar

    private val passwordUpdatedNotice = ScreenEffect.ShowSnackbar(SnackbarMessage.Notice(NoticeKey.PASSWORD_UPDATED))
}
