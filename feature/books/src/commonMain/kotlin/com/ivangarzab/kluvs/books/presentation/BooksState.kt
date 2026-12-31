package com.ivangarzab.kluvs.books.presentation

import com.ivangarzab.kluvs.model.BookSearchResult
import com.ivangarzab.kluvs.model.ShelfEntry
import com.ivangarzab.kluvs.presentation.error.DisplayError

/**
 * UI state for the Books tab (shelf + search).
 */
data class BooksState(
    val isLoadingShelf: Boolean = true,
    val shelfError: DisplayError? = null,
    val shelfEntries: List<ShelfEntry> = emptyList(),
    val likedBookIds: Set<String> = emptySet(),
    val query: String = "",
    /** The last query searched for, which [searchResults] and [nextSearchCursor] belong to. */
    val searchedQuery: String = "",
    val isSearching: Boolean = false,
    val searchError: DisplayError? = null,
    val searchResults: List<BookSearchResult> = emptyList(),
    /** Gets the next page of [searchResults]; null when there are no more. */
    val nextSearchCursor: String? = null,
    val isLoadingMore: Boolean = false,
    val isMutationInProgress: Boolean = false,
    /** Key of the search result being added to Kluvs, to open it afterwards. */
    val importingBookKey: String? = null
) {
        val hasMoreSearchResults: Boolean get() = nextSearchCursor != null

    /** Whether [query] has no answer yet: it's being searched for, or about to be. */
    val isSearchPending: Boolean get() = isSearching || query != searchedQuery
}
