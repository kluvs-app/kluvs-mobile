package com.ivangarzab.kluvs.notifications.data.remote

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.DeviceTokenRequestDto
import com.ivangarzab.kluvs.api.models.DeviceTokenResponseDto
import com.ivangarzab.kluvs.network.utils.JsonHelper.getJsonForSupabaseService
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.ktor.client.call.body
import io.ktor.http.HttpMethod
import io.ktor.utils.io.InternalAPI

/**
 * Service for this device's push notification token.
 *
 * All operations are member-scoped: the backend resolves the member from the caller's auth token,
 * so a user session is required (bot callers are rejected). Tokens are never logged.
 */
internal interface DeviceTokenService {
    suspend fun register(request: DeviceTokenRequestDto): DeviceTokenResponseDto
    /** Removes the token from the caller's devices. A token that isn't registered is a no-op. */
    suspend fun unregister(token: String)
}

@OptIn(InternalAPI::class)
internal class DeviceTokenServiceImpl(
    private val supabase: SupabaseClient,
) : DeviceTokenService {

    override suspend fun register(request: DeviceTokenRequestDto): DeviceTokenResponseDto {
        Bark.d("Registering push token (Platform: ${request.platform.value})")
        return try {
            val json = getJsonForSupabaseService()
            val jsonString = json.encodeToString(request)

            val response = supabase.functions.invoke("device-token") {
                method = HttpMethod.Post
                body = jsonString
            }.body<DeviceTokenResponseDto>()
            Bark.v("Push token registered (success: ${response.success})")
            response
        } catch (error: Exception) {
            Bark.e("Failed to register push token. Check network/API status and retry.", error)
            throw error
        }
    }

    override suspend fun unregister(token: String) {
        Bark.d("Unregistering push token")
        try {
            // Backend responds 204 No Content on success
            supabase.functions.invoke("device-token") {
                method = HttpMethod.Delete
                url {
                    parameters.append("token", token)
                }
            }
            Bark.v("Push token unregistered")
        } catch (error: Exception) {
            Bark.e("Failed to unregister push token. Check network/API status and retry.", error)
            throw error
        }
    }
}
