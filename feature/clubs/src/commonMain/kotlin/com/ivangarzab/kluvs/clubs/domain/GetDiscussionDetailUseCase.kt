package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.DiscussionRepository
import com.ivangarzab.kluvs.model.DiscussionDetail

/**
 * UseCase for fetching everything the Discussion screen shows about one discussion: the
 * discussion itself, its club and book, the caller's role, attendance and private note.
 *
 * Cache-first: see [DiscussionRepository.getDiscussionDetail]. Any club member may read it; the backend answers 403 to non-members and 404 to a
 * discussion that doesn't exist.
 *
 * @param discussionRepository Repository for discussion data
 */
class GetDiscussionDetailUseCase(
    private val discussionRepository: DiscussionRepository
) {
    suspend operator fun invoke(discussionId: String, forceRefresh: Boolean = false): Result<DiscussionDetail> {
        Bark.d("Fetching discussion detail (Discussion ID: $discussionId, Force refresh: $forceRefresh)")
        return discussionRepository.getDiscussionDetail(discussionId, forceRefresh)
            .onSuccess { Bark.i("Loaded discussion detail (Discussion ID: $discussionId, Responses: ${it.attendance.responses.size})") }
            .onFailure { Bark.e("Failed to fetch discussion detail (Discussion ID: $discussionId).", it) }
    }
}
