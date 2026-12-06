package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.data.repositories.PushTokenRepository
import com.ivangarzab.kluvs.model.NotificationPermission

/**
 * UseCase that reads the system notification permission for this app.
 *
 * @param pushTokenRepository Repository that reads it from the platform
 */
class GetNotificationPermissionUseCase(
    private val pushTokenRepository: PushTokenRepository
) {
    suspend operator fun invoke(): NotificationPermission = pushTokenRepository.getNotificationPermission()
}
