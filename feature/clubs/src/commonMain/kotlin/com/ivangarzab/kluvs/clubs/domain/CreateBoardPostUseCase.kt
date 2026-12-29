package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BoardRepository
import com.ivangarzab.kluvs.model.BoardPost
import com.ivangarzab.kluvs.model.ClubError

/**
 * UseCase for the signed-in member writing a post on a discussion's Board.
 *
 * Self-serve: any club member may post, including after the discussion has happened.
 * Content that breaks [BoardPostRules] fails without a network call.
 *
 * @param boardRepository Repository for Board data
 */
class CreateBoardPostUseCase(
    private val boardRepository: BoardRepository
) {
    data class Params(
        val discussionId: String,
        val content: String,
        val hasSpoilers: Boolean
    )

    suspend operator fun invoke(params: Params): Result<BoardPost> {
        if (!BoardPostRules.isValidContent(params.content)) {
            Bark.w("Rejected Board post: empty or over ${BoardPostRules.MAX_LENGTH} characters (Length: ${params.content.length})")
            return Result.failure(ClubError.InvalidPost)
        }
        Bark.d("Creating Board post (Discussion ID: ${params.discussionId}, Spoilers: ${params.hasSpoilers})")
        return boardRepository.createPost(params.discussionId, params.content, params.hasSpoilers)
            .onSuccess { Bark.i("Board post created (ID: ${it.id})") }
            .onFailure { Bark.e("Failed to create Board post (Discussion ID: ${params.discussionId}). Retry.", it) }
    }
}
