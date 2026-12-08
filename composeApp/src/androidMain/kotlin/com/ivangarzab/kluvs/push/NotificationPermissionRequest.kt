package com.ivangarzab.kluvs.push

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import com.ivangarzab.bark.Bark

/**
 * Returns a function that shows the system notification permission prompt, for after the user
 * said "Yes" to the app's pre-prompt. [onAnswered] gets whether notifications were allowed; pass
 * it to the screen's ViewModel. Before Android 13 there's no runtime prompt and notifications are
 * on by default, so it answers `true` right away.
 *
 * Call it from a composable that stays on screen while the system prompt shows (the screen, not
 * the pre-prompt dialog, which closes as soon as it's answered), so the answer still arrives.
 */
@Composable
fun rememberNotificationPermissionRequest(onAnswered: (granted: Boolean) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        Bark.i("User answered the notification permission prompt (granted: $granted)")
        onAnswered(granted)
    }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onAnswered(true)
        }
    }
}
