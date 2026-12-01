package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.DiscussionRepository
import com.ivangarzab.kluvs.model.DiscussionDetail

/**
 * UseCase for reading a discussion's full detail from the local cache, whatever its age, so its
 * screen can show it at once while [GetDiscussionDetailUseCase] refreshes it.
 *
 * @param discussionRepository Repository for discussion data
 */
class GetCachedDiscussionDetailUseCase(
    private val discussionRepository: DiscussionRepository
) {
    suspend operator fun invoke(discussionId: String): DiscussionDetail? {
        return discussionRepository.getCachedDiscussionDetail(discussionId).also {
            Bark.d("Cached discussion detail lookup (Discussion ID: $discussionId, Found: ${it != null})")
        }
    }
}
