package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.model.NotificationPermission
import com.ivangarzab.kluvs.notifications.PushNotificationManager

/**
 * UseCase that reads the system notification permission for this app.
 *
 * @param pushNotificationManager Reads it from the platform
 */
class GetNotificationPermissionUseCase(
    private val pushNotificationManager: PushNotificationManager
) {
    suspend operator fun invoke(): NotificationPermission = pushNotificationManager.getPermission()
}
