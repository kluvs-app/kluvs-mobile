package com.ivangarzab.kluvs.notifications.data

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.DeviceTokenRequestDto
import com.ivangarzab.kluvs.notifications.provider.PushProvider
import com.ivangarzab.kluvs.notifications.data.remote.DeviceTokenRemoteDataSource
import com.ivangarzab.kluvs.notifications.data.remote.toDto
import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.model.PushPlatform
import kotlin.coroutines.cancellation.CancellationException

/**
 * Repository for this device's push notification token: what the platform reports about it
 * ([PushProvider]) and its registration with the backend.
 *
 * [register] and [unregister] are member-scoped: the backend resolves the member from the
 * caller's auth token, so a signed-in user session is required.
 */
internal interface PushTokenRepository {

    /** The push service this device's tokens belong to. */
    val devicePlatform: PushPlatform

    /**
     * The device's current push token, or null when the platform has none (or it couldn't be read).
     */
    suspend fun getDeviceToken(): String?

    /**
     * The system notification permission, or [NotificationPermission.NOT_DETERMINED] when it
     * couldn't be read.
     */
    suspend fun getNotificationPermission(): NotificationPermission

    /** Records that the system permission prompt was shown and answered. */
    suspend fun onNotificationPermissionAnswered()

    /**
     * Registers [token] for the signed-in member, so the backend sends their push notifications
     * to this device.
     */
    suspend fun register(token: String, platform: PushPlatform): Result<Unit>

    /**
     * Unregisters [token], so this device stops receiving the member's push notifications.
     * A token that isn't registered is a no-op.
     */
    suspend fun unregister(token: String): Result<Unit>
}

internal class PushTokenRepositoryImpl(
    private val deviceTokenRemoteDataSource: DeviceTokenRemoteDataSource,
    private val pushProvider: PushProvider
) : PushTokenRepository {

    override val devicePlatform: PushPlatform get() = pushProvider.platform

    override suspend fun getDeviceToken(): String? =
        try {
            pushProvider.getToken()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.e("Failed to read the device's push token. Treating it as none.", e)
            null
        }

    override suspend fun getNotificationPermission(): NotificationPermission =
        try {
            pushProvider.getPermission()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.e("Failed to read the notification permission. Treating it as not determined.", e)
            NotificationPermission.NOT_DETERMINED
        }

    override suspend fun onNotificationPermissionAnswered() = pushProvider.onPermissionAnswered()

    override suspend fun register(token: String, platform: PushPlatform): Result<Unit> {
        Bark.d("Registering push token (Platform: $platform)")
        return deviceTokenRemoteDataSource.registerToken(
            DeviceTokenRequestDto(token = token, platform = platform.toDto())
        )
    }

    override suspend fun unregister(token: String): Result<Unit> {
        Bark.d("Unregistering push token")
        return deviceTokenRemoteDataSource.unregisterToken(token)
    }
}
