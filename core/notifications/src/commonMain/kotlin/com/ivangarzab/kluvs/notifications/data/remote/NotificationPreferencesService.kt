package com.ivangarzab.kluvs.notifications.data.remote

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.NotificationPreferencesDto
import com.ivangarzab.kluvs.api.models.NotificationPreferencesUpdateDto
import com.ivangarzab.kluvs.network.utils.JsonHelper.getJsonForSupabaseService
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.ktor.client.call.body
import io.ktor.http.HttpMethod
import io.ktor.utils.io.InternalAPI

/**
 * Service for the caller's push notification preferences.
 *
 * All operations are member-scoped: the backend resolves the member from the caller's auth token,
 * so a user session is required (bot callers are rejected).
 */
internal interface NotificationPreferencesService {
    suspend fun get(): NotificationPreferencesDto
    /** Changes the fields that are set in [request] and returns the full preferences. */
    suspend fun update(request: NotificationPreferencesUpdateDto): NotificationPreferencesDto
}

@OptIn(InternalAPI::class)
internal class NotificationPreferencesServiceImpl(
    private val supabase: SupabaseClient,
) : NotificationPreferencesService {

    override suspend fun get(): NotificationPreferencesDto {
        Bark.d("Fetching notification preferences")
        return try {
            val response = supabase.functions.invoke("notification-preferences") {
                method = HttpMethod.Get
            }.body<NotificationPreferencesDto>()
            Bark.v("Notification preferences fetched: $response")
            response
        } catch (error: Exception) {
            Bark.e("Failed to fetch notification preferences. Check network/API status and retry.", error)
            throw error
        }
    }

    override suspend fun update(request: NotificationPreferencesUpdateDto): NotificationPreferencesDto {
        Bark.d("Updating notification preferences")
        return try {
            val json = getJsonForSupabaseService()
            val jsonString = json.encodeToString(request)

            val response = supabase.functions.invoke("notification-preferences") {
                method = HttpMethod.Put
                body = jsonString
            }.body<NotificationPreferencesDto>()
            Bark.v("Notification preferences updated: $response")
            response
        } catch (error: Exception) {
            Bark.e("Failed to update notification preferences. Check network/API status and retry.", error)
            throw error
        }
    }
}
