package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BoardRepository
import com.ivangarzab.kluvs.model.BoardPost

/**
 * UseCase for the signed-in member marking themselves ready for a discussion, which adds their
 * Ready entry to its Board.
 *
 * Self-serve. Fails with [com.ivangarzab.kluvs.model.AppError.Conflict] (409) once the
 * discussion has started.
 *
 * @param boardRepository Repository for Board data
 */
class SetReadyUseCase(
    private val boardRepository: BoardRepository
) {
    suspend operator fun invoke(discussionId: String): Result<BoardPost> {
        Bark.d("Marking ready (Discussion ID: $discussionId)")
        return boardRepository.setReady(discussionId)
            .onSuccess { Bark.i("Marked ready (Discussion ID: $discussionId)") }
            .onFailure { Bark.e("Failed to mark ready (Discussion ID: $discussionId). Retry.", it) }
    }
}
