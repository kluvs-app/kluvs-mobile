package com.ivangarzab.kluvs.clubs.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BoardRepository
import com.ivangarzab.kluvs.model.BoardFeedPage

/**
 * UseCase for fetching one page of a discussion's Board, newest first.
 *
 * Network only: the Board isn't cached. Any club member may read it.
 *
 * @param boardRepository Repository for Board data
 */
class GetBoardPageUseCase(
    private val boardRepository: BoardRepository
) {
    data class Params(
        val discussionId: String,
        /** The previous page's next cursor, or null for the first page. */
        val cursor: String? = null,
        val limit: Int = PAGE_SIZE
    )

    suspend operator fun invoke(params: Params): Result<BoardFeedPage> {
        Bark.d("Fetching Board page (Discussion ID: ${params.discussionId}, First page: ${params.cursor == null})")
        return boardRepository.getFeedPage(params.discussionId, params.limit, params.cursor)
            .onSuccess { Bark.i("Loaded Board page (Discussion ID: ${params.discussionId}, Entries: ${it.posts.size})") }
            .onFailure { Bark.e("Failed to fetch Board page (Discussion ID: ${params.discussionId}).", it) }
    }

    companion object {
        /** Entries per page. */
        const val PAGE_SIZE = 20
    }
}
