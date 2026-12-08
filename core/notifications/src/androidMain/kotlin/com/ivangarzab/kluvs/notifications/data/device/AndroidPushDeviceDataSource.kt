package com.ivangarzab.kluvs.notifications.data.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.google.firebase.messaging.FirebaseMessaging
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Android's [PushDeviceDataSource]: the FCM token from [FirebaseMessaging], and the notification
 * permission from `POST_NOTIFICATIONS` (Android 13+) and whether the app's notifications are on.
 *
 * Android has no "never asked" state of its own: a permission not granted reads the same before
 * the runtime request and after a denial. So this keeps a flag, set by [onPermissionAnswered],
 * to tell [NotificationPermission.NOT_DETERMINED] apart from [NotificationPermission.DENIED].
 */
internal class AndroidPushDeviceDataSource(private val context: Context) : PushDeviceDataSource {

    private val preferences by lazy { context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE) }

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
            preferences.getBoolean(KEY_PERMISSION_REQUESTED, false) -> NotificationPermission.DENIED
            else -> NotificationPermission.NOT_DETERMINED
        }
    }

    /**
     * The `POST_NOTIFICATIONS` runtime request was shown and answered: from now on, a permission
     * that isn't granted reads as [NotificationPermission.DENIED].
     */
    override fun onPermissionAnswered() {
        Bark.d("Notification permission was requested")
        preferences.edit { putBoolean(KEY_PERMISSION_REQUESTED, true) }
    }

    private companion object {
        const val PREFERENCES_NAME = "kluvs_push"
        const val KEY_PERMISSION_REQUESTED = "post_notifications_requested"
    }
}
