package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.JoinRequestDto
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.data.remote.api.JoinService
import com.ivangarzab.kluvs.data.remote.mappers.toInvitePreview
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.InvitePreview

/**
 * Remote data source for the club invite-link join flow.
 *
 * Responsibilities:
 * - Calls [com.ivangarzab.kluvs.data.remote.api.JoinService] to preview and redeem invite tokens
 * - Maps DTOs to domain models using mappers
 * - Wraps results in [Result] for error handling
 */
interface JoinRemoteDataSource {

    /**
     * Previews the club behind an invite token.
     *
     * An invite that doesn't work (wrong, expired or used up: the backend responds 404) fails
     * with [AppError.NotFound]. Any other failure is classified by `toAppError()` as usual.
     */
    suspend fun previewInvite(token: String): Result<InvitePreview>

    /**
     * Joins the club behind an invite token, returning the joined club's ID.
     *
     * When the caller is already a member, fails with [AppError.Conflict] (the backend responds
     * 400 "Already a member", which would otherwise read as a validation error).
     */
    suspend fun joinClub(request: JoinRequestDto): Result<String>
}

class JoinRemoteDataSourceImpl(
    private val joinService: JoinService
) : JoinRemoteDataSource {

    override suspend fun previewInvite(token: String): Result<InvitePreview> {
        return try {
            val response = joinService.preview(token)
            if (!response.valid) {
                throw AppError.NotFound("Invalid or expired invite")
            }
            val preview = response.club.toInvitePreview()
            Bark.d("Previewed invite for club: ${preview.name}")
            Result.success(preview)
        } catch (e: Exception) {
            Bark.e("Failed to preview invite. The link may be invalid or expired.", e)
            Result.failure(e.toAppError())
        }
    }

    override suspend fun joinClub(request: JoinRequestDto): Result<String> {
        return try {
            val response = joinService.join(request)
            if (response.success == false) {
                throw Exception("Join request was rejected")
            }
            val clubId = response.clubId
            Bark.i("Joined club (ID: $clubId)")
            Result.success(clubId)
        } catch (e: Exception) {
            Bark.e("Failed to join club. The link may be invalid or expired.", e)
            Result.failure(e.toAppError().asAlreadyMemberConflict())
        }
    }

    /** The backend's 400 for a caller who's already in the club becomes [AppError.Conflict]. */
    private fun AppError.asAlreadyMemberConflict(): AppError =
        if (this is AppError.ValidationError && detail.equals(ALREADY_A_MEMBER, ignoreCase = true)) {
            AppError.Conflict(detail)
        } else {
            this
        }

    private companion object {
        /** The `error` the backend's `POST /join` returns with its 400 for an existing member. */
        const val ALREADY_A_MEMBER = "Already a member"
    }
}
