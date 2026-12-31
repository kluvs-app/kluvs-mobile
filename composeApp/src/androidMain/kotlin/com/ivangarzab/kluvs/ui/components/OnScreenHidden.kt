package com.ivangarzab.kluvs.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * Calls [onHidden] when the screen stops being shown: closed, covered by another one, or its tab
 * switched away from. A rotation doesn't count, since the screen comes right back.
 */
@Composable
fun OnScreenHidden(onHidden: () -> Unit) {
    val activity = LocalActivity.current
    val currentOnHidden by rememberUpdatedState(onHidden)
    DisposableEffect(Unit) {
        onDispose {
            if (activity?.isChangingConfigurations != true) currentOnHidden()
        }
    }
}
