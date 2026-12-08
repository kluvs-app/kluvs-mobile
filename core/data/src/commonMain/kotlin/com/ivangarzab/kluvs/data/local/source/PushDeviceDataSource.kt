package com.ivangarzab.kluvs.data.local.source

import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform

/**
 * What only the platform knows about push notifications on this device: its push token and the
 * system notification permission. One implementation per platform, bound by `pushDeviceModule`
 * (Android: Firebase Messaging and `NotificationManagerCompat`; iOS: FCM over APNs and
 * `UNUserNotificationCenter`). Until a platform binds its own, [NoOpPushDeviceDataSource] is bound,
 * which has no token, so nothing is registered.
 *
 * Implementations must not throw: return null or [NotificationPermission.NOT_DETERMINED] when
 * the answer isn't available.
 */
interface PushDeviceDataSource {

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
    fun onPermissionAnswered() = Unit
}

/**
 * The [PushDeviceDataSource] bound while a platform has no push implementation: no token, and a
 * permission that was never asked for, so push registration is skipped and Settings shows no
 * "turn on in system settings" row.
 */
class NoOpPushDeviceDataSource(override val platform: PushPlatform) : PushDeviceDataSource {
    override suspend fun getToken(): String? = null
    override suspend fun getPermission(): NotificationPermission = NotificationPermission.NOT_DETERMINED
}
