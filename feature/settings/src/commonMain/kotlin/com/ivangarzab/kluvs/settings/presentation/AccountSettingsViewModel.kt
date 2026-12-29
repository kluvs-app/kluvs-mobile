package com.ivangarzab.kluvs.settings.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.auth.domain.AuthError
import com.ivangarzab.kluvs.auth.domain.SignOutUseCase
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.presentation.effect.PlatformEffect
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import com.ivangarzab.kluvs.settings.domain.ChangePasswordUseCase
import com.ivangarzab.kluvs.settings.domain.CompleteIdentityLinkUseCase
import com.ivangarzab.kluvs.settings.domain.DeleteAccountUseCase
import com.ivangarzab.kluvs.settings.domain.GetAccountEmailUseCase
import com.ivangarzab.kluvs.settings.domain.GetIdentityLinkUrlUseCase
import com.ivangarzab.kluvs.settings.domain.GetSignInMethodsUseCase
import com.ivangarzab.kluvs.settings.domain.LinkAppleIdentityUseCase
import com.ivangarzab.kluvs.settings.domain.UnlinkIdentityUseCase
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for the Account page of Settings: the sign-in methods (link, unlink, add a password),
 * Change Password, and Delete Account.
 *
 * Linking Google or Discord opens the provider in the browser, which comes back through the
 * app's OAuth callback ([onOAuthCallback]). Linking Apple is native on iOS: the platform signs
 * in with Apple and hands over the ID token ([onAppleIdTokenReceived]).
 */
class AccountSettingsViewModel(
    private val getAccountEmail: GetAccountEmailUseCase,
    private val getSignInMethods: GetSignInMethodsUseCase,
    private val getIdentityLinkUrl: GetIdentityLinkUrlUseCase,
    private val completeIdentityLink: CompleteIdentityLinkUseCase,
    private val linkAppleIdentity: LinkAppleIdentityUseCase,
    private val unlinkIdentity: UnlinkIdentityUseCase,
    private val changePasswordUseCase: ChangePasswordUseCase,
    private val deleteAccountUseCase: DeleteAccountUseCase,
    private val signOutUseCase: SignOutUseCase
) : BaseViewModel<AccountSettingsState, AccountSettingsModal>(AccountSettingsState()) {

    // The user the page was loaded for, whose account Delete Account deletes
    private var userId: String? = null

    /** Loads the sign-in methods fresh from the server, to catch changes made on the web. */
    fun load(userId: String) {
        this.userId = userId
        updateState { it.copy(email = getAccountEmail()) }
        viewModelScope.launch {
            updateState { it.copy(isLoading = true, error = null) }
            getSignInMethods(forceRefresh = true)
                .onSuccess { identities -> updateState { it.copy(isLoading = false, identities = identities) } }
                .onFailure { error ->
                    Bark.e("Failed to load sign-in methods for the Account page.", error)
                    updateState { it.copy(isLoading = false, error = error.toDisplayMessage()) }
                }
        }
    }

    /** "Link" on Google or Discord: opens the provider in the browser. */
    fun onLinkClicked(provider: AuthProvider) {
        if (provider == AuthProvider.EMAIL || provider == AuthProvider.APPLE) {
            Bark.w("Link tapped for $provider, which isn't linked through the browser; ignoring it")
            return
        }
        if (currentState.busyProvider != null) return
        viewModelScope.launch {
            updateState { it.copy(busyProvider = provider) }
            getIdentityLinkUrl(provider)
                .onSuccess { url ->
                    Bark.i("Opening the browser to link $provider")
                    send(PlatformEffect.OpenUrl(url))
                }
                .onFailure { error ->
                    Bark.e("Failed to start linking $provider.", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
            // The member may never come back from the browser, so the row doesn't wait for it
            updateState { it.copy(busyProvider = null) }
        }
    }

    /** The browser came back from linking a provider, with the OAuth callback [callbackUrl]. */
    fun onOAuthCallback(callbackUrl: String) {
        viewModelScope.launch {
            completeIdentityLink(callbackUrl)
                .onSuccess {
                    Bark.i("Identity link completed")
                    reloadIdentities()
                }
                .onFailure { error ->
                    // E.g. that account already belongs to another Kluvs member
                    Bark.e("Failed to complete the identity link.", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /** Native Apple Sign In (iOS) succeeded for linking, with [idToken]. */
    fun onAppleIdTokenReceived(idToken: String) {
        if (currentState.busyProvider != null) return
        viewModelScope.launch {
            updateState { it.copy(busyProvider = AuthProvider.APPLE) }
            linkAppleIdentity(idToken)
                .onSuccess {
                    Bark.i("Apple linked")
                    reloadIdentities()
                }
                .onFailure { error ->
                    Bark.e("Failed to link Apple.", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
            updateState { it.copy(busyProvider = null) }
        }
    }

    /** Native Apple Sign In (iOS) failed before there was a token. Cancelling isn't a failure. */
    fun onAppleSignInFailed(reason: String?) {
        Bark.e("Apple Sign In for linking failed. ${reason.orEmpty()}", null)
        send(ScreenEffect.ShowSnackbar.error(TextKey.AppleLinkFailed))
    }

    /** Confirms the Unlink dialog for [provider]. */
    fun onUnlinkConfirmed(provider: AuthProvider) {
        onDismissModal()
        val identity = currentState.identity(provider) ?: return
        if (currentState.busyProvider != null) return
        viewModelScope.launch {
            updateState { it.copy(busyProvider = provider) }
            unlinkIdentity(identity, currentState.identities)
                .onSuccess {
                    Bark.i("Unlinked $provider")
                    reloadIdentities()
                }
                .onFailure { error ->
                    Bark.e("Failed to unlink $provider.", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
            updateState { it.copy(busyProvider = null) }
        }
    }

    fun onNewPasswordChanged(value: String) {
        updateForm { it.copy(newPassword = value, newPasswordError = null) }
    }

    fun onConfirmPasswordChanged(value: String) {
        updateForm { it.copy(confirmPassword = value, confirmPasswordError = null) }
    }

    /** Update on the Add Password / Change Password sheet. */
    fun onSubmitPassword() {
        val form = currentState.password
        if (form.isSaving) return

        val newPasswordError = when {
            form.newPassword.isBlank() -> UiText.Res(TextKey.PasswordRequired)
            form.newPassword.length < MIN_PASSWORD_LENGTH ->
                UiText.Res(TextKey.PasswordTooShort(MIN_PASSWORD_LENGTH))
            else -> null
        }
        val confirmPasswordError = when {
            form.newPassword != form.confirmPassword -> UiText.Res(TextKey.PasswordsDoNotMatch)
            else -> null
        }

        if (newPasswordError != null || confirmPasswordError != null) {
            updateForm { it.copy(newPasswordError = newPasswordError, confirmPasswordError = confirmPasswordError) }
            return
        }

        viewModelScope.launch {
            updateForm { it.copy(isSaving = true, generalError = null) }

            changePasswordUseCase(form.newPassword)
                .onSuccess {
                    Bark.i("Password set successfully")
                    updateForm { it.copy(isSaving = false) }
                    closeModal(ifShowing = AccountSettingsSheet.Password)
                    send(ScreenEffect.ShowSnackbar.success(TextKey.PasswordUpdated))
                    // An added password makes Email a sign-in method
                    reloadIdentities(forceRefresh = true)
                }
                .onFailure { error ->
                    Bark.e("Failed to set password.", error)
                    updateForm {
                        it.copy(isSaving = false, generalError = (error as? AuthError) ?: AuthError.UnexpectedError)
                    }
                }
        }
    }

    /**
     * Deletes the signed-in member's account, then signs out and clears local data on success.
     * AppCoordinator observes auth state and navigates to the auth flow automatically — the same
     * path taken after a normal sign-out (see SettingsViewModel.onSignOutConfirmed).
     *
     * Runs [NonCancellable] so that if this ViewModel is cleared mid-request, the deletion and
     * the sign-out that follows still finish together. Otherwise the server could delete the
     * account while the client never signs out.
     */
    fun onDeleteAccountConfirmed() {
        if (currentState.isDeletingAccount) return
        val userId = userId ?: return

        viewModelScope.launch {
            // Close the dialog up front — on iOS the dialog's binding hides itself locally on
            // confirm, so leaving it open would re-present it.
            onDismissModal()
            updateState { it.copy(isDeletingAccount = true) }

            withContext(NonCancellable) { deleteAccountUseCase(userId) }
                .onSuccess {
                    Bark.i("Account deleted successfully")
                    // SignOutUseCase clears the local session and cache even if the server call
                    // fails, so the user always lands on the auth flow from here.
                    withContext(NonCancellable) { signOutUseCase() }.onFailure { error ->
                        Bark.w("Server sign-out after account deletion failed; local session cleared anyway.", error)
                    }
                    updateState { it.copy(isDeletingAccount = false) }
                }
                .onFailure { error ->
                    updateState { it.copy(isDeletingAccount = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /** Closing the password sheet clears it, so it opens empty next time. */
    override fun onModalClosed(modal: AccountSettingsModal) {
        if (modal == AccountSettingsSheet.Password) updateState { it.copy(password = PasswordForm()) }
    }

    private suspend fun reloadIdentities(forceRefresh: Boolean = false) {
        getSignInMethods(forceRefresh)
            .onSuccess { identities -> updateState { it.copy(identities = identities) } }
            .onFailure { error -> Bark.w("Failed to reload sign-in methods after a change.", error) }
    }

    private fun updateForm(transform: (PasswordForm) -> PasswordForm) {
        updateState { it.copy(password = transform(it.password)) }
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 8
    }
}
