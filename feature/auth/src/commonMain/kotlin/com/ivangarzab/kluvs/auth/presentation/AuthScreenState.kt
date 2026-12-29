package com.ivangarzab.kluvs.auth.presentation

import com.ivangarzab.kluvs.auth.domain.CredentialError
import com.ivangarzab.kluvs.auth.domain.ValidateCredentialsUseCase
import com.ivangarzab.kluvs.model.User
import com.ivangarzab.kluvs.presentation.text.TextKey
import com.ivangarzab.kluvs.presentation.text.UiText

/** State of the Sign in and Sign up screens. */
data class AuthScreenState(
    val authState: AuthState = AuthState.Unauthenticated,
    val emailField: String = "",
    val passwordField: String = "",
    val confirmPasswordField: String = "",
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val confirmPasswordError: UiText? = null,
)

/** Where the user is in signing in. Failures aren't a state: they're danger snackbars. */
sealed class AuthState {
    data object Unauthenticated : AuthState()
    data object Loading : AuthState()
    data class Authenticated(val user: User) : AuthState()
    /** Email sign up succeeded but requires email confirmation before a session is created */
    data class EmailConfirmationPending(val email: String) : AuthState()
}

enum class AuthMode { LOGIN, SIGNUP }

internal fun CredentialError.toUiText(): UiText = UiText.Res(
    when (this) {
        CredentialError.EMAIL_REQUIRED -> TextKey.EmailRequired
        CredentialError.EMAIL_INVALID -> TextKey.EmailInvalid
        CredentialError.PASSWORD_REQUIRED -> TextKey.PasswordRequired
        CredentialError.PASSWORD_TOO_SHORT ->
            TextKey.PasswordTooShort(ValidateCredentialsUseCase.MIN_PASSWORD_LENGTH)
        CredentialError.PASSWORDS_DO_NOT_MATCH -> TextKey.PasswordsDoNotMatch
    }
)
