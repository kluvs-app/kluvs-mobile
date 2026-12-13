package com.ivangarzab.kluvs.notifications.provider

import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform

/**
 * What only the platform knows about push notifications on this device: its push token and the
 * system notification permission. One implementation per platform, bound by the platform's
 * `notificationsPlatformModule` (Android: Firebase Messaging and `NotificationManagerCompat`; iOS:
 * FCM over APNs and `UNUserNotificationCenter`). It is the provider-specific end of the module:
 * switching push providers means new implementations of this, and of the platforms' entry points.
 *
 * The permission comes from the OS, not the provider. It lives here because both are read from
 * the same platform APIs; if the app ever centralizes permissions, it should move out.
 *
 * Implementations must not throw: return null or [NotificationPermission.NOT_DETERMINED] when
 * the answer isn't available.
 */
internal interface PushProvider {

    /** The push service this device's tokens belong to. */
    val platform: PushPlatform

    /** The device's current push token, or null when there's none (yet). */
    suspend fun getToken(): String?

    /** The system notification permission for this app. */
    suspend fun getPermission(): NotificationPermission

    /**
     * The system permission prompt was shown and answered. Only Android needs this: it can't tell
     * a permission never asked for from a denied one, so it keeps a flag. Does nothing by default.
     */
    suspend fun onPermissionAnswered() = Unit
}

