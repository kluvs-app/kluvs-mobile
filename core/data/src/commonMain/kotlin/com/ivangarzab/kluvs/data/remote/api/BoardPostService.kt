package com.ivangarzab.kluvs.data.remote.api

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.BoardFeedResponseDto
import com.ivangarzab.kluvs.api.models.BoardPostCreateRequestDto
import com.ivangarzab.kluvs.api.models.BoardPostDto
import com.ivangarzab.kluvs.api.models.BoardPostUpdateRequestDto
import com.ivangarzab.kluvs.network.utils.JsonHelper.getJsonForSupabaseService
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.ktor.client.call.body
import io.ktor.http.HttpMethod
import io.ktor.utils.io.InternalAPI

/**
 * Service for the posts on a discussion's Board.
 *
 * All operations are member-scoped: the backend resolves the member from the
 * caller's auth token, so a user session is required (bot callers are rejected).
 */
interface BoardPostService {
    /** One page of the Board, newest first. A null [cursor] starts from the newest entry. */
    suspend fun list(discussionId: String, limit: Int, cursor: String?): BoardFeedResponseDto
    suspend fun create(request: BoardPostCreateRequestDto): BoardPostDto
    suspend fun update(request: BoardPostUpdateRequestDto): BoardPostDto
    suspend fun delete(postId: String)
}

@OptIn(InternalAPI::class)
internal class BoardPostServiceImpl(private val supabase: SupabaseClient) : BoardPostService {

    override suspend fun list(discussionId: String, limit: Int, cursor: String?): BoardFeedResponseDto {
        Bark.d("Fetching Board page (Discussion ID: $discussionId, Limit: $limit, First page: ${cursor == null})")
        return try {
            val response = supabase.functions.invoke("board-post") {
                method = HttpMethod.Get
                url {
                    parameters.append("discussion_id", discussionId)
                    parameters.append("limit", limit.toString())
                    cursor?.let { parameters.append("cursor", it) }
                }
            }.body<BoardFeedResponseDto>()
            Bark.v("Board page fetched successfully (Discussion ID: $discussionId, Entries: ${response.posts.size})")
            response
        } catch (error: Exception) {
            Bark.e("Failed to fetch Board page (Discussion ID: $discussionId). Check network/API status and retry.", error)
            throw error
        }
    }

    override suspend fun create(request: BoardPostCreateRequestDto): BoardPostDto {
        Bark.d("Creating Board post (Discussion ID: ${request.discussionId})")
        return try {
            val json = getJsonForSupabaseService()
            val jsonString = json.encodeToString(request)

            val response = supabase.functions.invoke("board-post") {
                method = HttpMethod.Post
                body = jsonString
            }.body<BoardPostDto>()
            Bark.v("Board post created successfully (ID: ${response.id})")
            response
        } catch (error: Exception) {
            Bark.e("Failed to create Board post (Discussion ID: ${request.discussionId}). Check network/API status and retry.", error)
            throw error
        }
    }

    override suspend fun update(request: BoardPostUpdateRequestDto): BoardPostDto {
        Bark.d("Updating Board post (ID: ${request.id})")
        return try {
            val json = getJsonForSupabaseService()
            val jsonString = json.encodeToString(request)

            val response = supabase.functions.invoke("board-post") {
                method = HttpMethod.Put
                body = jsonString
            }.body<BoardPostDto>()
            Bark.v("Board post updated successfully (ID: ${request.id})")
            response
        } catch (error: Exception) {
            Bark.e("Failed to update Board post (ID: ${request.id}). Check network/API status and retry.", error)
            throw error
        }
    }

    override suspend fun delete(postId: String) {
        Bark.d("Deleting Board post (ID: $postId)")
        try {
            // Backend responds 204 No Content on success
            supabase.functions.invoke("board-post") {
                method = HttpMethod.Delete
                url {
                    parameters.append("id", postId)
                }
            }
            Bark.v("Board post deleted successfully (ID: $postId)")
        } catch (error: Exception) {
            Bark.e("Failed to delete Board post (ID: $postId). Check network/API status and retry.", error)
            throw error
        }
    }
}
