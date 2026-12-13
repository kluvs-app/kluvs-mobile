package com.ivangarzab.kluvs.notifications.provider

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import com.ivangarzab.kluvs.storage.LocalStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Android's [PushProvider]: the FCM token from [FirebaseMessaging], and the notification
 * permission from `POST_NOTIFICATIONS` (Android 13+) and whether the app's notifications are on.
 *
 * Android has no "never asked" state of its own: a permission not granted reads the same before
 * the runtime request and after a denial. So this keeps a flag, set by [onPermissionAnswered],
 * to tell [NotificationPermission.NOT_DETERMINED] apart from [NotificationPermission.DENIED],
 * in [LocalStorage] so a reinstall starts over like the permission does.
 */
internal class AndroidPushProvider(
    private val context: Context,
    private val localStorage: LocalStorage
) : PushProvider {

    override val platform: PushPlatform = PushPlatform.ANDROID

    override suspend fun getToken(): String? = suspendCancellableCoroutine { continuation ->
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    continuation.resume(task.result)
                } else {
                    Bark.w("Failed to read the FCM token. Registering no token for now.", task.exception)
                    continuation.resume(null)
                }
            }
        } catch (e: Exception) {
            Bark.w("Failed to request the FCM token. Registering no token for now.", e)
            continuation.resume(null)
        }
    }

    override suspend fun getPermission(): NotificationPermission {
        val notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            // No runtime permission before Android 13: notifications are on unless the user turned them off
            return if (notificationsEnabled) NotificationPermission.GRANTED else NotificationPermission.DENIED
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        return when {
            granted && notificationsEnabled -> NotificationPermission.GRANTED
            granted -> NotificationPermission.DENIED
            wasPermissionRequested() -> NotificationPermission.DENIED
            else -> NotificationPermission.NOT_DETERMINED
        }
    }

    /**
     * The `POST_NOTIFICATIONS` runtime request was shown and answered: from now on, a permission
     * that isn't granted reads as [NotificationPermission.DENIED].
     */
    override suspend fun onPermissionAnswered() {
        Bark.d("Notification permission was requested")
        try {
            localStorage.setBoolean(KEY_PERMISSION_REQUESTED, true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.e("Failed to save that the notification permission was requested.", e)
        }
    }

    private suspend fun wasPermissionRequested(): Boolean =
        try {
            localStorage.getBoolean(KEY_PERMISSION_REQUESTED) == true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.e("Failed to read whether the notification permission was requested. Treating it as not.", e)
            false
        }

    private companion object {
        const val KEY_PERMISSION_REQUESTED = "post_notifications_requested"
    }
}
