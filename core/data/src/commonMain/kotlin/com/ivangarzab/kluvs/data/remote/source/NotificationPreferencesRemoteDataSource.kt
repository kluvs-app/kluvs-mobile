package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.data.remote.api.NotificationPreferencesService
import com.ivangarzab.kluvs.data.remote.mappers.toDomain
import com.ivangarzab.kluvs.data.remote.mappers.toUpdateDto
import com.ivangarzab.kluvs.model.NotificationPreferences

/**
 * Remote data source for the signed-in member's push notification preferences.
 *
 * Responsibilities:
 * - Calls [com.ivangarzab.kluvs.data.remote.api.NotificationPreferencesService] to read and change them
 * - Maps DTOs to domain models using mappers
 * - Wraps results in [Result], with failures classified by `toAppError()`
 */
interface NotificationPreferencesRemoteDataSource {

    suspend fun getPreferences(): Result<NotificationPreferences>

    /**
     * Saves [preferences] and returns them as the backend stored them.
     */
    suspend fun updatePreferences(preferences: NotificationPreferences): Result<NotificationPreferences>
}

class NotificationPreferencesRemoteDataSourceImpl(
    private val notificationPreferencesService: NotificationPreferencesService
) : NotificationPreferencesRemoteDataSource {

    override suspend fun getPreferences(): Result<NotificationPreferences> {
        return try {
            val preferences = notificationPreferencesService.get().toDomain()
            Bark.d("Fetched notification preferences")
            Result.success(preferences)
        } catch (e: Exception) {
            Bark.e("Failed to fetch notification preferences.", e)
            Result.failure(e.toAppError())
        }
    }

    override suspend fun updatePreferences(preferences: NotificationPreferences): Result<NotificationPreferences> {
        return try {
            val saved = notificationPreferencesService.update(preferences.toUpdateDto()).toDomain()
            Bark.i("Notification preferences saved")
            Result.success(saved)
        } catch (e: Exception) {
            Bark.e("Failed to save notification preferences. Please retry.", e)
            Result.failure(e.toAppError())
        }
    }
}
