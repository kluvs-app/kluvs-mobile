package com.ivangarzab.kluvs.notifications

import com.ivangarzab.kluvs.model.NotificationPermission

/**
 * The one door to push notifications: everything that depends on the push provider (the device's
 * token, the system permission, tapped notifications) goes through it. Switching providers changes
 * what is behind it, not its callers.
 *
 * Two kinds of caller:
 * - The UseCases in `notifications.domain`, which ViewModels call (never this directly).
 * - Each platform's push entry points, which hand it what the OS reports: [onPushTokenChanged]
 *   and [onNotificationOpened] (Android: `KluvsMessagingService` and `MainActivity`; iOS:
 *   `PushNotificationDelegate`, through `PushNotificationManagerHelper`).
 *
 * A singleton created at app start, so it registers the device's token after every sign-in,
 * a session restored at launch included.
 */
interface PushNotificationManager {

    /**
     * The system notification permission, or [NotificationPermission.NOT_DETERMINED] when it
     * couldn't be read.
     */
    suspend fun getPermission(): NotificationPermission

    /**
     * The user answered the system permission prompt. Records it, and on a grant registers this
     * device's token right away. Never fails.
     */
    suspend fun onPermissionAnswered(granted: Boolean)

    /**
     * Unregisters this device's token, so the signed-in member stops getting notifications on it.
     * Call it before signing out, while the session is still valid. Never fails, and gives up
     * after a few seconds so sign-out isn't held up.
     */
    suspend fun unregisterDevice()

    /**
     * The platform issued a new push token. Registered when a user is signed in; otherwise the
     * next sign-in registers the device's token.
     */
    fun onPushTokenChanged(token: String)

    /**
     * The user tapped a push notification; [data] is its data, as the platform delivers it. Its
     * screen opens once the app shows Home. Data that names no known screen leaves the app opening
     * normally.
     */
    fun onNotificationOpened(data: Map<String, String>)
}
