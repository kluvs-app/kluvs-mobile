package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.PushTokenRepository

/**
 * UseCase for the member's answer to the system notification permission prompt: records that it
 * was answered, and on a grant registers this device's push token right away, instead of waiting
 * for the next sign-in or app start.
 *
 * Never fails and never throws, like [RegisterPushTokenUseCase].
 *
 * @param pushTokenRepository Repository for the device's push token and permission
 * @param registerPushToken Registers the device's token once the permission is granted
 */
class RecordNotificationPermissionAnswerUseCase(
    private val pushTokenRepository: PushTokenRepository,
    private val registerPushToken: RegisterPushTokenUseCase
) {
    /** @param granted Whether the member allowed notifications */
    suspend operator fun invoke(granted: Boolean) {
        Bark.i("Notification permission answered (granted: $granted)")
        pushTokenRepository.onNotificationPermissionAnswered()
        if (granted) registerPushToken()
    }
}
