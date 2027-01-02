package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.model.BookSearchPage

/**
 * UseCase for searching books by a free-text query, one page at a time.
 *
 * The backend drops junk results after paging, so a page can come back empty with more behind it.
 * This skips those, and ends the search after [MAX_EMPTY_PAGES] in a row: each page can cost a
 * request to Hardcover.
 *
 * @param bookRepository Repository for book data
 */
class SearchBooksUseCase(
    private val bookRepository: BookRepository
) {
    /**
     * @param query Free-text search query, of [MAX_QUERY_LENGTH] characters at most
     * @param limit How many results to ask for. Must stay the same from page to page.
     * @param cursor The previous page's [BookSearchPage.nextCursor], or null for the first page
     * @param listedKeys Keys of the results already listed. The same book can come back on a later
     * page; it's left out, and a page with nothing else counts as empty.
     * @return Result containing the next page with something new, or an empty last page
     */
    suspend operator fun invoke(
        query: String,
        limit: Int,
        cursor: String? = null,
        listedKeys: Set<String> = emptySet()
    ): Result<BookSearchPage> {
        var nextCursor = cursor
        repeat(MAX_EMPTY_PAGES) {
            val page = bookRepository.searchBooks(query, limit, nextCursor)
                .getOrElse { error -> return Result.failure(error) }
            val newResults = page.results.distinctBy { it.key }.filterNot { it.key in listedKeys }
            if (newResults.isNotEmpty() || page.nextCursor == null) {
                return Result.success(page.copy(results = newResults))
            }
            nextCursor = page.nextCursor
        }
        Bark.i("Ending book search after $MAX_EMPTY_PAGES empty pages (query: \"$query\")")
        return Result.success(BookSearchPage(results = emptyList(), nextCursor = null))
    }

    companion object {
        /** The longest query the backend accepts. */
        const val MAX_QUERY_LENGTH = 200

        private const val MAX_EMPTY_PAGES = 3
    }
}
