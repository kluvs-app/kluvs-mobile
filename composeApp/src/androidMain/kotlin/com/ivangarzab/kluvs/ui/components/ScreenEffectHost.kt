package com.ivangarzab.kluvs.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalResources
import com.ivangarzab.kluvs.designsystem.components.Snackbar
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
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
                    snackbars.show(
                        Snackbar.Visuals(message = effect.message.resolve(resources), variant = effect.tone.variant)
                    )
                }
            }
        }
    }
}

private val SnackbarTone.variant: Snackbar.Variant
    get() = when (this) {
        SnackbarTone.SUCCESS -> Snackbar.Variant.SUCCESS
        SnackbarTone.DANGER -> Snackbar.Variant.DANGER
    }
