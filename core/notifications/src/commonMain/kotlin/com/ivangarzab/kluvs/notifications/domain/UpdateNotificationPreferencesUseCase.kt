package com.ivangarzab.kluvs.notifications.domain

import com.ivangarzab.kluvs.notifications.data.NotificationPreferencesRepository
import com.ivangarzab.kluvs.model.NotificationPreferences

/**
 * UseCase that saves the signed-in member's push notification preferences.
 *
 * @param notificationPreferencesRepository Repository for the preferences
 */
class UpdateNotificationPreferencesUseCase(
    private val notificationPreferencesRepository: NotificationPreferencesRepository
) {
    /** @return Result containing the preferences as the backend stored them */
    suspend operator fun invoke(preferences: NotificationPreferences): Result<NotificationPreferences> =
        notificationPreferencesRepository.update(preferences)
}
