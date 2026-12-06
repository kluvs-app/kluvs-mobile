package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.DeviceTokenRequestDto
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.data.remote.api.DeviceTokenService

/**
 * Remote data source for this device's push notification token.
 *
 * Responsibilities:
 * - Calls [com.ivangarzab.kluvs.data.remote.api.DeviceTokenService] to register and unregister the token
 * - Wraps results in [Result], with failures classified by `toAppError()`
 */
interface DeviceTokenRemoteDataSource {

    /**
     * Registers the device token for the signed-in member.
     */
    suspend fun registerToken(request: DeviceTokenRequestDto): Result<Unit>

    /**
     * Unregisters the device token. A token that isn't registered is a no-op.
     */
    suspend fun unregisterToken(token: String): Result<Unit>
}

class DeviceTokenRemoteDataSourceImpl(
    private val deviceTokenService: DeviceTokenService
) : DeviceTokenRemoteDataSource {

    override suspend fun registerToken(request: DeviceTokenRequestDto): Result<Unit> {
        return try {
            val response = deviceTokenService.register(request)
            if (!response.success) {
                throw Exception("Push token registration was rejected")
            }
            Bark.i("Push token registered (Platform: ${request.platform.value})")
            Result.success(Unit)
        } catch (e: Exception) {
            Bark.e("Failed to register push token. Will retry on next app start.", e)
            Result.failure(e.toAppError())
        }
    }

    override suspend fun unregisterToken(token: String): Result<Unit> {
        return try {
            deviceTokenService.unregister(token)
            Bark.i("Push token unregistered")
            Result.success(Unit)
        } catch (e: Exception) {
            Bark.e("Failed to unregister push token.", e)
            Result.failure(e.toAppError())
        }
    }
}
