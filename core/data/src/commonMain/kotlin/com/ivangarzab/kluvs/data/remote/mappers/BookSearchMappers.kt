package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.BookSearchPageDto
import com.ivangarzab.kluvs.api.models.BookSearchResultDto
import com.ivangarzab.kluvs.model.BookSearchPage
import com.ivangarzab.kluvs.model.BookSearchResult

/**
 * Maps a [BookSearchPageDto] from the API to a [BookSearchPage] domain model.
 */
fun BookSearchPageDto.toDomain(): BookSearchPage {
    return BookSearchPage(
        results = results.map { it.toDomain() },
        nextCursor = nextCursor
    )
}

fun BookSearchResultDto.toDomain(): BookSearchResult {
    return BookSearchResult(
        bookId = bookId?.toString(),
        hardcoverBookId = hardcoverBookId,
        googleVolumeId = googleVolumeId,
        title = title,
        authors = authors,
        releaseYear = releaseYear,
        coverUrl = coverUrl
    )
}
