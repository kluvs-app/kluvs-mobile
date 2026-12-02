package com.ivangarzab.kluvs.data.remote.api

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.BoardPostDto
import com.ivangarzab.kluvs.api.models.DiscussionReadyRequestDto
import com.ivangarzab.kluvs.network.utils.JsonHelper.getJsonForSupabaseService
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.ktor.client.call.body
import io.ktor.http.HttpMethod
import io.ktor.utils.io.InternalAPI

/**
 * Service for the caller's "I'm ready" entry on a discussion's Board.
 *
 * All operations are member-scoped: the backend resolves the member from the
 * caller's auth token, so a user session is required (bot callers are rejected).
 * Both answer 409 once the discussion has started.
 */
interface DiscussionReadyService {
    /** Adds the caller's Ready entry, or returns the one they already have. */
    suspend fun set(request: DiscussionReadyRequestDto): BoardPostDto
    /** Removes the caller's Ready entry; a no-op when they have none. */
    suspend fun clear(discussionId: String)
}

@OptIn(InternalAPI::class)
internal class DiscussionReadyServiceImpl(
    private val supabase: SupabaseClient,
) : DiscussionReadyService {

    override suspend fun set(request: DiscussionReadyRequestDto): BoardPostDto {
        Bark.d("Marking ready for discussion (ID: ${request.discussionId})")
        return try {
            val json = getJsonForSupabaseService()
            val jsonString = json.encodeToString(request)

            val response = supabase.functions.invoke("discussion-ready") {
                method = HttpMethod.Post
                body = jsonString
            }.body<BoardPostDto>()
            Bark.v("Marked ready successfully for discussion (ID: ${request.discussionId})")
            response
        } catch (error: Exception) {
            Bark.e("Failed to mark ready for discussion (ID: ${request.discussionId}). Check network/API status and retry.", error)
            throw error
        }
    }

    override suspend fun clear(discussionId: String) {
        Bark.d("Clearing ready for discussion (ID: $discussionId)")
        try {
            // Backend responds 204 No Content on success
            supabase.functions.invoke("discussion-ready") {
                method = HttpMethod.Delete
                url {
                    parameters.append("discussion_id", discussionId)
                }
            }
            Bark.v("Ready cleared successfully for discussion (ID: $discussionId)")
        } catch (error: Exception) {
            Bark.e("Failed to clear ready for discussion (ID: $discussionId). Check network/API status and retry.", error)
            throw error
        }
    }
}
