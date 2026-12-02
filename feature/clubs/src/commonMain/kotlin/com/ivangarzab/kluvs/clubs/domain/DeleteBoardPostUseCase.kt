package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BoardRepository

/**
 * UseCase for deleting a written Board post.
 *
 * Allowed for the post's author and for the club's owners and admins
 * ([BoardPostRules.actionsFor]); the backend enforces it too.
 *
 * @param boardRepository Repository for Board data
 */
class DeleteBoardPostUseCase(
    private val boardRepository: BoardRepository
) {
    suspend operator fun invoke(postId: String): Result<Unit> {
        Bark.d("Deleting Board post (ID: $postId)")
        return boardRepository.deletePost(postId)
            .onSuccess { Bark.i("Board post deleted (ID: $postId)") }
            .onFailure { Bark.e("Failed to delete Board post (ID: $postId). Retry.", it) }
    }
}
