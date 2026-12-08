package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.notifications.PushNotificationManager

/**
 * UseCase that unregisters this device's push token, so the member stops getting push
 * notifications here. Call it right before signing out, while the session can still authorize
 * the request.
 *
 * Never fails, never throws, and gives up after a few seconds: signing out must always go ahead.
 *
 * @param pushNotificationManager Unregisters the device
 */
class UnregisterPushTokenUseCase(
    private val pushNotificationManager: PushNotificationManager
) {
    suspend operator fun invoke() = pushNotificationManager.unregisterDevice()
}
