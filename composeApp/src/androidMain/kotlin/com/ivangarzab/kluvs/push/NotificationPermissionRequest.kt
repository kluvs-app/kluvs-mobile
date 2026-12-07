package com.ivangarzab.kluvs.push

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.app.AppCoordinator
import com.ivangarzab.kluvs.data.local.source.AndroidPushDeviceDataSource
import org.koin.compose.koinInject

/**
 * Returns a function that shows the system notification permission prompt (Android 13+; older
 * versions have no runtime prompt), for after the user said "Yes" to the app's pre-prompt. A grant
 * registers this device's push token through [AppCoordinator.onNotificationPermissionGranted].
 *
 * Call it from a composable that stays on screen while the system prompt shows (the screen, not
 * the pre-prompt dialog, which closes as soon as it's answered), so the answer still arrives.
 */
@Composable
fun rememberNotificationPermissionRequest(): () -> Unit {
    val appCoordinator: AppCoordinator = koinInject()
    val pushDevice: AndroidPushDeviceDataSource = koinInject()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pushDevice.onPermissionRequested()
        if (granted) {
            Bark.i("User granted the notification permission")
            appCoordinator.onNotificationPermissionGranted()
        } else {
            Bark.i("User denied the notification permission")
        }
    }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            appCoordinator.onNotificationPermissionGranted()
        }
    }
}
