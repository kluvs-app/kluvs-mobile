package com.ivangarzab.kluvs.settings.domain

import com.ivangarzab.kluvs.data.repositories.NotificationPreferencesRepository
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
