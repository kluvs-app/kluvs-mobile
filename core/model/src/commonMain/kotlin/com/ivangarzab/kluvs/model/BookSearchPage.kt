package com.ivangarzab.kluvs.model

/**
 * One page of book search results.
 *
 * @param nextCursor Gets the next page. Only a null cursor means the end: a page can be short, or
 * even empty, with more behind it.
 */
data class BookSearchPage(
    val results: List<BookSearchResult>,
    val nextCursor: String?
)
