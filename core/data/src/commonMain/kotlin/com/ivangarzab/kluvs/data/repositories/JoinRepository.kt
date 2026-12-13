package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.JoinRequestDto
import com.ivangarzab.kluvs.data.remote.source.JoinRemoteDataSource
import com.ivangarzab.kluvs.model.InvitePreview

/**
 * Repository for the club invite-link join flow.
 *
 * All operations are member-scoped: the backend resolves the member from the
 * caller's auth token, so a signed-in user session is required.
 */
interface JoinRepository {

    /**
     * Previews the club behind an invite token, without joining it.
     *
     * @param token The invite token from the shared link
     * @return Result containing the [InvitePreview] if the token is valid. An invite that
     *         doesn't work (wrong, expired or used up) fails with
     *         [com.ivangarzab.kluvs.model.AppError.NotFound]; anything else (no connection,
     *         server error) with its own `AppError`.
     */
    suspend fun previewInvite(token: String): Result<InvitePreview>

    /**
     * Joins the club behind an invite token.
     *
     * @param token The invite token from the shared link
     * @return Result containing the joined club's ID if successful. Fails with
     *         [com.ivangarzab.kluvs.model.AppError.Conflict] when the caller is already a member.
     */
    suspend fun joinClub(token: String): Result<String>

    /**
     * Keeps [token] in memory, to be joined once the user signs in. Replaces any token kept
     * before. Not persisted: an invite left pending when the app is killed is dropped.
     */
    fun setPendingInvite(token: String)

    /** Returns the token kept by [setPendingInvite] and forgets it, or null when there's none. */
    fun takePendingInvite(): String?
}

internal class JoinRepositoryImpl(
    private val joinRemoteDataSource: JoinRemoteDataSource
) : JoinRepository {

    override suspend fun previewInvite(token: String): Result<InvitePreview> {
        return joinRemoteDataSource.previewInvite(token)
    }

    override suspend fun joinClub(token: String): Result<String> {
        Bark.d("Joining club via invite token")
        return joinRemoteDataSource.joinClub(JoinRequestDto(token = token))
    }

    private var pendingInvite: String? = null

    override fun setPendingInvite(token: String) {
        pendingInvite = token
    }

    override fun takePendingInvite(): String? = pendingInvite.also { pendingInvite = null }
}
