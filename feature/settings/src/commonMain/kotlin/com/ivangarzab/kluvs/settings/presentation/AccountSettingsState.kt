package com.ivangarzab.kluvs.settings.presentation

import com.ivangarzab.kluvs.auth.domain.AuthError
import com.ivangarzab.kluvs.model.AuthProvider
import com.ivangarzab.kluvs.model.LinkedIdentity
import com.ivangarzab.kluvs.presentation.text.UiText
import com.ivangarzab.kluvs.settings.domain.UnlinkIdentityUseCase

/** State of the Account page of Settings. */
data class AccountSettingsState(
    val isLoading: Boolean = true,
    val error: UiText? = null,
    val email: String? = null,
    /** The linked sign-in methods, in their fixed order. */
    val identities: List<LinkedIdentity> = emptyList(),
    /** A Link, Unlink or Add Password is running for this method: its row's action is off. */
    val busyProvider: AuthProvider? = null,
    val password: PasswordForm = PasswordForm(),
    val isDeletingAccount: Boolean = false,
) {
    /** An account has a password once Email is one of its sign-in methods. */
    val hasPassword: Boolean get() = identities.any { it.provider == AuthProvider.EMAIL }

    /** The linked [provider], or null. */
    fun identity(provider: AuthProvider): LinkedIdentity? = identities.firstOrNull { it.provider == provider }

    /** Whether [identity] shows "Unlink": never for Email, nor for the last method left. */
    fun canUnlink(identity: LinkedIdentity): Boolean = UnlinkIdentityUseCase.canUnlink(identity, identities)
}

/** The Add Password / Change Password sheet's form. Closing the sheet clears it. */
data class PasswordForm(
    val newPassword: String = "",
    val confirmPassword: String = "",
    val newPasswordError: UiText? = null,
    val confirmPasswordError: UiText? = null,
    val isSaving: Boolean = false,
    val generalError: AuthError? = null,
)

/** The Account page's modals: a bottom sheet or a confirmation dialog. At most one is open at a time. */
sealed class AccountSettingsModal

/** Bottom sheets on the Account page. */
sealed class AccountSettingsSheet : AccountSettingsModal() {
    /** "Add Password" when the account has none, "Change Password" otherwise. */
    data object Password : AccountSettingsSheet()
}

/** Confirmation dialogs on the Account page. */
sealed class AccountSettingsDialog : AccountSettingsModal() {
    data class Unlink(val provider: AuthProvider) : AccountSettingsDialog()
    data object DeleteAccount : AccountSettingsDialog()
}
