package com.ivangarzab.kluvs.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.designsystem.components.KluvsSnackbarVisuals
import com.ivangarzab.kluvs.designsystem.components.SnackbarVariant
import com.ivangarzab.kluvs.presentation.effect.NoticeKey
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.effect.SnackbarMessage
import com.ivangarzab.kluvs.presentation.effect.SnackbarTone
import kotlinx.coroutines.flow.Flow

/**
 * The one Android listener for [ScreenEffect]s. A screen attaches it once and never handles screen
 * effects itself: `ScreenEffectHost(viewModel.screenEffects)`.
 *
 * It listens only while its screen is composed, so an effect sent with no screen listening is
 * dropped. Snackbars go to the app's one host ([RootSnackbars]), so one shown outlives its screen.
 */
@Composable
fun ScreenEffectHost(effects: Flow<ScreenEffect>) {
    val resources = LocalResources.current
    val snackbars = LocalRootSnackbars.current
    LaunchedEffect(effects, snackbars, resources) {
        effects.collect { effect ->
            when (effect) {
                is ScreenEffect.ShowSnackbar -> {
                    val message = when (val m = effect.message) {
                        is SnackbarMessage.Text -> m.text
                        is SnackbarMessage.Notice -> resources.getString(m.key.stringRes)
                    }
                    snackbars.show(
                        KluvsSnackbarVisuals(message = message, variant = effect.tone.variant)
                    )
                }
            }
        }
    }
}

private val NoticeKey.stringRes: Int
    get() = when (this) {
        NoticeKey.SAVE_SUCCESS -> R.string.save_success
        NoticeKey.PASSWORD_UPDATED -> R.string.password_updated
        NoticeKey.AUTH_INVALID_CREDENTIALS -> R.string.error_invalid_credentials
        NoticeKey.AUTH_EMAIL_NOT_CONFIRMED -> R.string.error_email_not_confirmed
        NoticeKey.AUTH_NO_CONNECTION -> R.string.error_no_connection
        NoticeKey.AUTH_RATE_LIMIT_EXCEEDED -> R.string.error_rate_limit_exceeded
        NoticeKey.AUTH_USER_NOT_FOUND -> R.string.error_user_not_found
        NoticeKey.AUTH_WEAK_PASSWORD -> R.string.error_weak_password
        NoticeKey.AUTH_USER_ALREADY_EXISTS -> R.string.error_user_already_exists
        NoticeKey.AUTH_AUTHENTICATION_FAILED -> R.string.error_authentication_failed
        NoticeKey.AUTH_UNEXPECTED_ERROR -> R.string.error_unexpected
    }

private val SnackbarTone.variant: SnackbarVariant
    get() = when (this) {
        SnackbarTone.SUCCESS -> SnackbarVariant.SUCCESS
        SnackbarTone.DANGER -> SnackbarVariant.DANGER
    }
