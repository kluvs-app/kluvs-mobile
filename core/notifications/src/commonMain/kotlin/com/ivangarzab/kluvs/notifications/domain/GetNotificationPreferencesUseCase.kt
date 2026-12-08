package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.notifications.data.NotificationPreferencesRepository
import com.ivangarzab.kluvs.model.NotificationPreferences

/**
 * UseCase that loads the signed-in member's push notification preferences.
 *
 * @param notificationPreferencesRepository Repository for the preferences
 */
class GetNotificationPreferencesUseCase(
    private val notificationPreferencesRepository: NotificationPreferencesRepository
) {
    suspend operator fun invoke(forceRefresh: Boolean = false): Result<NotificationPreferences> =
        notificationPreferencesRepository.get(forceRefresh)
}
