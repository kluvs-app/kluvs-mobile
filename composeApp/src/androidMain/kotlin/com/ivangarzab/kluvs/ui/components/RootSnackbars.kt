package com.ivangarzab.kluvs.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The app's one snackbar host state. Snackbars are shown in the root's scope, not the screen's,
 * so one sent just before its screen closes (a delete that pops back) stays up on the screen
 * below until it times out.
 *
 * A new snackbar replaces the one showing instead of queuing behind it
 * (design-system/docs/states.md § Snackbar): cancelling `showSnackbar` takes it off screen.
 */
class RootSnackbars(private val scope: CoroutineScope) {
    val hostState = SnackbarHostState()
    private var showing: Job? = null

    fun show(visuals: SnackbarVisuals) {
        showing?.cancel()
        showing = scope.launch { hostState.showSnackbar(visuals) }
    }
}

@Composable
fun rememberRootSnackbars(): RootSnackbars {
    val scope = rememberCoroutineScope()
    return remember(scope) { RootSnackbars(scope) }
}

/** Provided by the app's root (`MainNavHost`). */
val LocalRootSnackbars = staticCompositionLocalOf<RootSnackbars> {
    error("No RootSnackbars provided: the app's root provides them")
}
