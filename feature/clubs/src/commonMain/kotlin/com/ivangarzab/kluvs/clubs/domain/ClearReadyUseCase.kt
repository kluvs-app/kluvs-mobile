package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BoardRepository

/**
 * UseCase for the signed-in member turning off "I'm ready", which removes their Ready entry
 * from the discussion's Board.
 *
 * Self-serve. Fails with [com.ivangarzab.kluvs.model.AppError.Conflict] (409) once the
 * discussion has started.
 *
 * @param boardRepository Repository for Board data
 */
class ClearReadyUseCase(
    private val boardRepository: BoardRepository
) {
    suspend operator fun invoke(discussionId: String): Result<Unit> {
        Bark.d("Clearing ready (Discussion ID: $discussionId)")
        return boardRepository.clearReady(discussionId)
            .onSuccess { Bark.i("Ready cleared (Discussion ID: $discussionId)") }
            .onFailure { Bark.e("Failed to clear ready (Discussion ID: $discussionId). Retry.", it) }
    }
}
