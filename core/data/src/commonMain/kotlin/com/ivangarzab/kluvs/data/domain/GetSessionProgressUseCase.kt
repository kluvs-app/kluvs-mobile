package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.ProgressRepository
import com.ivangarzab.kluvs.model.ReadingProgress

/**
 * UseCase for fetching the signed-in member's reading progress on a session.
 *
 * The `progress` endpoint is member-scoped (the backend resolves the member
 * from the auth token), so this returns at most one entry for the session.
 *
 * @param progressRepository Repository for the member's reading progress
 */
class GetSessionProgressUseCase(
    private val progressRepository: ProgressRepository
) {
    /**
     * Fetches the member's progress entry for the given session.
     *
     * @param sessionId The session to look up progress for
     * @return Result containing the [ReadingProgress], or null if the member has no entry yet
     */
    suspend operator fun invoke(sessionId: String): Result<ReadingProgress?> {
        Bark.d("Fetching own session progress (Session ID: $sessionId)")
        return progressRepository.getProgress(sessionId = sessionId).map { entries ->
            entries.firstOrNull().also { progress ->
                if (progress != null) {
                    Bark.i("Loaded own session progress (ID: ${progress.id}, Status: ${progress.status})")
                } else {
                    Bark.d("No progress entry for session yet (Session ID: $sessionId)")
                }
            }
        }.onFailure { error ->
            Bark.e("Failed to fetch own session progress (Session ID: $sessionId). Progress row will be empty.", error)
        }
    }
}
