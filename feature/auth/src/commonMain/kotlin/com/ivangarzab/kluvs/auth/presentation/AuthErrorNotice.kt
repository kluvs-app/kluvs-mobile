package com.ivangarzab.kluvs.auth.presentation

import com.ivangarzab.kluvs.auth.domain.AuthError
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.text.TextKey

/**
 * The danger snackbar for an auth failure. Its text stays in platform string resources: each
 * platform's `resolve()` maps the [TextKey] to its `error_*` string.
 */
internal fun Throwable.toAuthErrorSnackbar(): ScreenEffect.ShowSnackbar =
    ScreenEffect.ShowSnackbar.error(toAuthTextKey())

private fun Throwable.toAuthTextKey(): TextKey = when (this as? AuthError ?: AuthError.UnexpectedError) {
    AuthError.InvalidCredentials -> TextKey.AuthInvalidCredentials
    AuthError.EmailNotConfirmed -> TextKey.AuthEmailNotConfirmed
    AuthError.NoConnection -> TextKey.AuthNoConnection
    AuthError.RateLimitExceeded -> TextKey.AuthRateLimitExceeded
    AuthError.UserNotFound -> TextKey.AuthUserNotFound
    AuthError.WeakPassword -> TextKey.AuthWeakPassword
    AuthError.UserAlreadyExists -> TextKey.AuthUserAlreadyExists
    AuthError.AuthenticationFailed -> TextKey.AuthAuthenticationFailed
    // Sign up handles EmailConfirmationRequired as a success, so it never reaches a snackbar
    AuthError.EmailConfirmationRequired,
    AuthError.UnexpectedError -> TextKey.AuthUnexpectedError
}
