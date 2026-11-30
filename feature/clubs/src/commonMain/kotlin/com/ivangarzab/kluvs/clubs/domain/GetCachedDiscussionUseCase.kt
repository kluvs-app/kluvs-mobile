package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.DiscussionRepository
import com.ivangarzab.kluvs.model.Discussion

/**
 * UseCase for reading a discussion from the local cache, so its screen can show the title,
 * date and location while [GetDiscussionDetailUseCase] runs.
 *
 * @param discussionRepository Repository for discussion data
 */
class GetCachedDiscussionUseCase(
    private val discussionRepository: DiscussionRepository
) {
    suspend operator fun invoke(discussionId: String): Discussion? {
        return discussionRepository.getCachedDiscussion(discussionId).also {
            Bark.d("Cached discussion lookup (Discussion ID: $discussionId, Found: ${it != null})")
        }
    }
}
