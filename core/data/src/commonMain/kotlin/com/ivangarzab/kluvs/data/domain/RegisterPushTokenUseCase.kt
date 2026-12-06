package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import com.ivangarzab.kluvs.model.NotificationPermission
import kotlin.coroutines.cancellation.CancellationException

/**
 * UseCase that registers this device's push token for the signed-in member, when the system
 * notification permission is granted.
 *
 * Never fails and never throws: push registration must not get in the way of signing in or of
 * the app starting. A failure is logged, and the next app start or sign-in tries again.
 *
 * @param pushTokenRepository Repository for the device's push token
 */
class RegisterPushTokenUseCase(
    private val pushTokenRepository: PushTokenRepository
) {
    /**
     * @param token The token to register, when the platform just issued it; otherwise the
     *        device's current token is read from the platform
     */
    suspend operator fun invoke(token: String? = null) {
        try {
            val permission = pushTokenRepository.getNotificationPermission()
            if (permission != NotificationPermission.GRANTED) {
                Bark.d("Skipping push token registration (Permission: $permission)")
                return
            }
            val deviceToken = token ?: pushTokenRepository.getDeviceToken()
            if (deviceToken == null) {
                Bark.d("Skipping push token registration: the device has no push token")
                return
            }
            pushTokenRepository.register(deviceToken, pushTokenRepository.devicePlatform)
                .onFailure { error -> Bark.w("Push token registration failed. Will retry on next app start.", error) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Bark.w("Push token registration failed unexpectedly. Will retry on next app start.", e)
        }
    }
}
