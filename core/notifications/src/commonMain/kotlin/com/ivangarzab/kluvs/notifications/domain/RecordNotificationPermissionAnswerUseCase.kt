package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.notifications.PushNotificationManager

/**
 * UseCase for the member's answer to the system notification permission prompt. On a grant, this
 * device's push token is registered right away, instead of waiting for the next sign-in or app
 * start. Never fails and never throws.
 *
 * @param pushNotificationManager Records the answer and registers the token
 */
class RecordNotificationPermissionAnswerUseCase(
    private val pushNotificationManager: PushNotificationManager
) {
    /** @param granted Whether the member allowed notifications */
    suspend operator fun invoke(granted: Boolean) = pushNotificationManager.onPermissionAnswered(granted)
}
