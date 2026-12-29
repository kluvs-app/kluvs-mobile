package com.ivangarzab.kluvs.auth.domain

/**
 * Per-field validation errors for the auth forms. A null field passed validation.
 */
data class CredentialErrors(
    val email: CredentialError? = null,
    val password: CredentialError? = null,
    val confirmPassword: CredentialError? = null,
) {
    val hasErrors: Boolean get() = email != null || password != null || confirmPassword != null
}

/** Why a field of an auth form was rejected. */
enum class CredentialError {
    EMAIL_REQUIRED,
    EMAIL_INVALID,
    PASSWORD_REQUIRED,
    PASSWORD_TOO_SHORT,
    PASSWORDS_DO_NOT_MATCH,
}

/**
 * Validates auth form input before any network call: sign in (email + password),
 * sign up (email + password + confirmation) and password reset (email only).
 *
 * Pass only the fields the form has; a null [password] or [confirmPassword] skips that check.
 * The minimum length applies only when a password is being set (sign up), so that sign in still
 * accepts an older, shorter password.
 */
class ValidateCredentialsUseCase {

    operator fun invoke(
        email: String,
        password: String? = null,
        confirmPassword: String? = null,
    ): CredentialErrors = CredentialErrors(
        email = when {
            email.isBlank() -> CredentialError.EMAIL_REQUIRED
            !EMAIL_REGEX.matches(email) -> CredentialError.EMAIL_INVALID
            else -> null
        },
        password = password?.let {
            when {
                it.isBlank() -> CredentialError.PASSWORD_REQUIRED
                confirmPassword != null && it.length < MIN_PASSWORD_LENGTH -> CredentialError.PASSWORD_TOO_SHORT
                else -> null
            }
        },
        confirmPassword = confirmPassword?.let {
            if (it != password) CredentialError.PASSWORDS_DO_NOT_MATCH else null
        },
    )

    companion object {
        private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
        internal const val MIN_PASSWORD_LENGTH = 8
    }
}
