package com.ivangarzab.kluvs.books.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.books.domain.AssignShelfUseCase
import com.ivangarzab.kluvs.books.domain.GetShelfUseCase
import com.ivangarzab.kluvs.books.domain.RemoveFromShelfUseCase
import com.ivangarzab.kluvs.data.domain.ImportBookUseCase
import com.ivangarzab.kluvs.data.domain.SearchBooksUseCase
import com.ivangarzab.kluvs.books.domain.ToggleLikeUseCase
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.model.ShelfEntry
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookSearchResult
import com.ivangarzab.kluvs.model.ShelfStatus
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * The purpose of this ViewModel is to serve the Books tab (shelf + search).
 */
class BooksViewModel(
    private val getShelf: GetShelfUseCase,
    private val assignShelf: AssignShelfUseCase,
    private val removeFromShelf: RemoveFromShelfUseCase,
    private val toggleLike: ToggleLikeUseCase,
    private val searchBooks: SearchBooksUseCase,
    private val importBook: ImportBookUseCase
) : BaseViewModel<BooksState, Nothing>(BooksState()) {

    /** The first page of a search or the next one. Only the latest may update the results. */
    private var searchJob: Job? = null
    private var importJob: Job? = null

    /** Opens a book from the shelf. */
    fun onBookClicked(book: Book) {
        cancelImport()
        navigate(Destination.BookDetails(book.id))
    }

    /**
     * Opens a search result. One that isn't in Kluvs yet is imported first; only the last book
     * tapped opens.
     */
    fun onSearchResultClicked(result: BookSearchResult) {
        if (currentState.importingBookKey == result.key) return
        cancelImport()
        val bookId = result.bookId
        if (bookId != null) {
            navigate(Destination.BookDetails(bookId))
            return
        }
        updateState { it.copy(importingBookKey = result.key) }
        importJob = viewModelScope.launch {
            val import = importBook(result.hardcoverBookId, result.googleVolumeId)
            ensureActive()
            updateState { it.copy(importingBookKey = null) }
            import
                .onSuccess { imported ->
                    // Opening it again won't import it again
                    updateState { it.copy(searchResults = it.searchResults.withImported(result.key, imported.book.id)) }
                    navigate(Destination.BookDetails(imported.book.id))
                }
                .onFailure { error ->
                    Bark.e("Failed to import book (title: \"${result.title}\"). Tapping it again retries.", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    /** The screen isn't visible anymore: a book still being imported won't open over another one. */
    fun onScreenHidden() = cancelImport()

    private fun cancelImport() {
        importJob?.cancel()
        updateState { it.copy(importingBookKey = null) }
    }

    fun loadShelf(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            updateState { it.copy(isLoadingShelf = true, shelfError = null) }

            getShelf(forceRefresh)
                .onSuccess { entries ->
                    Bark.i("Loaded shelf (${entries.size} entries)")
                    updateState { it.copy(isLoadingShelf = false, shelfEntries = entries) }
                }
                .onFailure { error ->
                    Bark.e("Failed to load shelf. Please retry.", error)
                    updateState {
                        it.copy(
                            isLoadingShelf = false,
                            shelfError = error.toDisplayError()
                        )
                    }
                }
        }
    }

    fun onQueryChange(query: String) {
        val newQuery = query.take(SearchBooksUseCase.MAX_QUERY_LENGTH)
        if (newQuery == currentState.query) return
        cancelImport()
        updateState { it.copy(query = newQuery) }
        if (newQuery.isBlank()) search(newQuery)
    }

    fun search(query: String) {
        searchJob?.cancel()
        updateState {
            it.copy(
                searchedQuery = query,
                isSearching = query.isNotBlank(),
                isLoadingMore = false,
                searchError = null,
                nextSearchCursor = null,
                searchResults = if (query.isBlank()) emptyList() else it.searchResults
            )
        }
        if (query.isBlank()) return
        searchJob = viewModelScope.launch {
            val result = searchBooks(query, SEARCH_PAGE_SIZE)
            ensureActive()
            result
                .onSuccess { page ->
                    updateState {
                        it.copy(isSearching = false, searchResults = page.results, nextSearchCursor = page.nextCursor)
                    }
                }
                .onFailure { error ->
                    Bark.e("Book search failed. Please retry.", error)
                    updateState {
                        it.copy(isSearching = false, searchResults = emptyList(), searchError = error.toDisplayError())
                    }
                }
        }
    }

    fun loadMoreSearchResults() {
        val current = currentState
        val cursor = current.nextSearchCursor
        if (cursor == null || current.isSearching || current.isLoadingMore) return
        updateState { it.copy(isLoadingMore = true) }
        searchJob = viewModelScope.launch {
            val listedKeys = current.searchResults.mapTo(mutableSetOf()) { it.key }
            val result = searchBooks(current.searchedQuery, SEARCH_PAGE_SIZE, cursor, listedKeys)
            ensureActive()
            result
                .onSuccess { page ->
                    updateState {
                        it.copy(
                            isLoadingMore = false,
                            searchResults = it.searchResults + page.results,
                            nextSearchCursor = page.nextCursor
                        )
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to load more book search results. Scrolling to the end again retries.", error)
                    updateState { it.copy(isLoadingMore = false) }
                }
        }
    }

    fun onAssignShelf(bookId: String, shelf: ShelfStatus) {
        viewModelScope.launch {
            updateState { it.copy(isMutationInProgress = true) }

            assignShelf(bookId, shelf)
                .onSuccess { newShelf ->
                    Bark.i("Assigned book (ID: $bookId) to shelf: $newShelf")
                    updateState { current ->
                        val book = current.shelfEntries.find { it.book.id == bookId }?.book
                        val updatedEntries = if (book == null) {
                            current.shelfEntries
                        } else {
                            val idx = current.shelfEntries.indexOfFirst { it.book.id == bookId }
                            val entry = ShelfEntry(shelf = newShelf, book = book)
                            if (idx >= 0) {
                                current.shelfEntries.toMutableList().apply { set(idx, entry) }
                            } else {
                                current.shelfEntries + entry
                            }
                        }
                        current.copy(isMutationInProgress = false, shelfEntries = updatedEntries)
                    }
                    loadShelf(forceRefresh = true)
                }
                .onFailure { error ->
                    Bark.e("Failed to assign shelf (book ID: $bookId). ${error.message}", error)
                    updateState { it.copy(isMutationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    fun onRemoveFromShelf(bookId: String) {
        viewModelScope.launch {
            updateState { it.copy(isMutationInProgress = true) }

            removeFromShelf(bookId)
                .onSuccess {
                    Bark.i("Removed book (ID: $bookId) from shelf")
                    updateState { current ->
                        current.copy(
                            isMutationInProgress = false,
                            shelfEntries = current.shelfEntries.filterNot { it.book.id == bookId }
                        )
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to remove book from shelf (book ID: $bookId). ${error.message}", error)
                    updateState { it.copy(isMutationInProgress = false) }
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                }
        }
    }

    fun onToggleLike(bookId: String) {
        viewModelScope.launch {
            toggleLike(bookId)
                .onSuccess { liked ->
                    Bark.i("Toggled like (book ID: $bookId, liked: $liked)")
                    updateState { current ->
                        current.copy(
                            likedBookIds = if (liked) {
                                current.likedBookIds + bookId
                            } else {
                                current.likedBookIds - bookId
                            }
                        )
                    }
                }
                .onFailure { error ->
                    Bark.e("Failed to toggle like (book ID: $bookId). Leaving state unchanged.", error)
                }
        }
    }
}

/** The results with the book under [key] in Kluvs, as [bookId]. */
private fun List<BookSearchResult>.withImported(key: String, bookId: String): List<BookSearchResult> =
    map { if (it.key == key) it.copy(bookId = bookId) else it }

private const val SEARCH_PAGE_SIZE = 24
