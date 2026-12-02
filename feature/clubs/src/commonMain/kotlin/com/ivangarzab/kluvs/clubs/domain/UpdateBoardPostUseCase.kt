package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BoardRepository
import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.UserFacingException

/**
 * UseCase for the signed-in member editing one of their own Board posts.
 *
 * Only the author may edit (the backend answers 403 otherwise). Content that breaks
 * [BoardPostRules] fails without a network call.
 *
 * @param boardRepository Repository for Board data
 */
class UpdateBoardPostUseCase(
    private val boardRepository: BoardRepository
) {
    data class Params(
        val postId: String,
        val content: String,
        val hasSpoilers: Boolean
    )

    suspend operator fun invoke(params: Params): Result<BoardPost> {
        if (!BoardPostRules.isValidContent(params.content)) {
            Bark.w("Rejected Board post edit: empty or over ${BoardPostRules.MAX_LENGTH} characters (ID: ${params.postId})")
            return Result.failure(UserFacingException(INVALID_CONTENT_MESSAGE))
        }
        Bark.d("Updating Board post (ID: ${params.postId}, Spoilers: ${params.hasSpoilers})")
        return boardRepository.updatePost(params.postId, params.content, params.hasSpoilers)
            .onSuccess { Bark.i("Board post updated (ID: ${it.id})") }
            .onFailure { Bark.e("Failed to update Board post (ID: ${params.postId}). Retry.", it) }
    }
}
