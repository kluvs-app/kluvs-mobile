package com.ivangarzab.kluvs.books.presentation

import androidx.lifecycle.viewModelScope
import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.books.domain.AssignShelfUseCase
import com.ivangarzab.kluvs.books.domain.GetBookDetailUseCase
import com.ivangarzab.kluvs.books.domain.GetLikeStatusUseCase
import com.ivangarzab.kluvs.books.domain.GetShelfUseCase
import com.ivangarzab.kluvs.books.domain.RemoveFromShelfUseCase
import com.ivangarzab.kluvs.books.domain.ToggleLikeUseCase
import com.ivangarzab.kluvs.data.domain.ImportBookUseCase
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Author
import com.ivangarzab.kluvs.model.AuthorTopBook
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.ShelfSource
import com.ivangarzab.kluvs.model.ShelfStatus
import com.ivangarzab.kluvs.navigation.Destination
import com.ivangarzab.kluvs.presentation.effect.ScreenEffect
import com.ivangarzab.kluvs.presentation.error.toDisplayError
import com.ivangarzab.kluvs.presentation.error.toDisplayMessage
import com.ivangarzab.kluvs.presentation.viewmodel.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * The purpose of this ViewModel is to serve the book detail screen: the book's details, its
 * author, "more by this author", and shelf/like controls.
 *
 * Dedicated from [BooksViewModel] since detail can be entered from the shelf, search, or
 * recursively from another detail screen's "more by this author" row, and its state doesn't
 * overlap with the shelf/search list.
 */
class BookDetailsViewModel(
    private val getBookDetail: GetBookDetailUseCase,
    private val getShelf: GetShelfUseCase,
    private val getLikeStatus: GetLikeStatusUseCase,
    private val assignShelf: AssignShelfUseCase,
    private val removeFromShelf: RemoveFromShelfUseCase,
    private val toggleLike: ToggleLikeUseCase,
    private val importBook: ImportBookUseCase
) : BaseViewModel<BookDetailsState, Nothing>(BookDetailsState()) {

    /** The ID the screen was opened with. A merged book's [BookDetailsState.book] has another one. */
    private var requestedBookId: String? = null

    private var loadJob: Job? = null
    private var shelfJob: Job? = null
    private var likeJob: Job? = null
    private var importJob: Job? = null

    /**
     * Opens the book with this Kluvs ID. The screen calls this every time it appears; the book
     * already open isn't loaded again.
     */
    fun load(bookId: String) {
        if (bookId == requestedBookId) return
        requestedBookId = bookId
        listOf(shelfJob, likeJob, importJob).forEach { it?.cancel() }
        updateState { BookDetailsState() }
        fetch(bookId)
    }

    /** Retry on the error page. Starts over, so a shelf placement or like that failed loads again too. */
    fun onRetry() {
        val bookId = requestedBookId ?: return
        updateState { BookDetailsState() }
        fetch(bookId)
    }

    private fun fetch(bookId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            // Opened before: show it from the cache while the refresh below runs
            val cached = getBookDetail.cached(bookId)
            if (cached != null) {
                onDetailLoaded(cached)
            } else {
                getBookDetail.cachedBook(bookId)?.let(::showBook)
            }

            val result = getBookDetail(bookId)
            ensureActive()
            result
                .onSuccess { detail ->
                    Bark.i("Loaded book detail (ID: ${detail.book.id})")
                    onDetailLoaded(detail)
                }
                .onFailure { error ->
                    Bark.e("Failed to load book detail (ID: $bookId).", error)
                    when {
                        // Gone on the server: leave, with no confirmation
                        error.toAppError() is AppError.NotFound -> back()
                        currentState.detail != null -> Unit
                        else -> updateState { it.copy(isLoading = false, error = error.toDisplayError()) }
                    }
                }
        }
    }

    private fun onDetailLoaded(detail: BookDetail) {
        showBook(detail.book)
        updateState { it.copy(detail = detail, isLoading = false, error = null) }
    }

    /** Shows [book], and loads the member's shelf placement and like the first time its ID is known. */
    private fun showBook(book: Book) {
        val isSameBook = currentState.book?.id == book.id
        updateState { it.copy(book = book) }
        if (!isSameBook) {
            loadShelfPlacement(book.id)
            loadLikeStatus(book.id)
        }
    }

    private fun loadShelfPlacement(bookId: String) {
        shelfJob?.cancel()
        shelfJob = viewModelScope.launch {
            // The whole shelf, since only its entries say where a placement came from
            val result = getShelf()
            ensureActive()
            result
                .onSuccess { entries ->
                    val entry = entries.find { it.book.id == bookId }
                    updateState { it.copy(shelfStatus = entry?.shelf, shelfSource = entry?.source) }
                }
                .onFailure { error ->
                    Bark.e("Failed to load shelf placement (book ID: $bookId). Showing it as not shelved.", error)
                }
        }
    }

    private fun loadLikeStatus(bookId: String) {
        likeJob?.cancel()
        likeJob = viewModelScope.launch {
            val result = getLikeStatus(bookId)
            ensureActive()
            result
                .onSuccess { liked ->
                    Bark.i("Loaded like status (book ID: $bookId, liked: $liked)")
                    updateState { it.copy(isLiked = liked) }
                }
                .onFailure { error ->
                    Bark.e("Failed to load like status (book ID: $bookId). Defaulting to unliked.", error)
                }
        }
    }

    /**
     * Opens another book from the "More by this author" row. One that isn't in Kluvs yet is
     * imported first; only the last book tapped opens.
     */
    fun onBookClicked(book: AuthorTopBook) {
        if (currentState.importingBookKey == book.key) return
        cancelImport()
        val bookId = book.bookId
        if (bookId != null) {
            openBook(bookId)
            return
        }
        updateState { it.copy(importingBookKey = book.key) }
        importJob = viewModelScope.launch {
            val result = importBook(book.hardcoverBookId, book.googleVolumeId)
            ensureActive()
            updateState { it.copy(importingBookKey = null) }
            result
                .onSuccess { imported ->
                    // Opening it again won't import it again
                    updateState { it.copy(detail = it.detail?.withImported(book.key, imported.book.id)) }
                    openBook(imported.book.id)
                }
                .onFailure { error ->
                    Bark.e("Failed to import book (title: \"${book.title}\"). Tapping it again retries.", error)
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

    private fun openBook(bookId: String) {
        // A refresh that finds this book gone would close the one opening over it
        loadJob?.cancel()
        navigate(Destination.BookDetails(bookId))
    }

    fun onAssignShelf(shelf: ShelfStatus) {
        val bookId = currentState.book?.id ?: return
        shelfJob?.cancel() // Its older answer would replace the new shelf
        viewModelScope.launch {
            updateState { it.copy(isMutationInProgress = true) }

            assignShelf(bookId, shelf)
                .onSuccess { newShelf ->
                    Bark.i("Assigned book (ID: $bookId) to shelf: $newShelf")
                    updateState {
                        it.copy(
                            isMutationInProgress = false,
                            shelfStatus = newShelf,
                            shelfSource = ShelfSource.MANUAL
                        )
                    }
                }
                .onFailure { error -> onShelfChangeFailed(bookId, error) }
        }
    }

    fun onRemoveFromShelf() {
        val bookId = currentState.book?.id ?: return
        shelfJob?.cancel()
        viewModelScope.launch {
            updateState { it.copy(isMutationInProgress = true) }

            removeFromShelf(bookId)
                .onSuccess {
                    Bark.i("Removed book (ID: $bookId) from shelf")
                    updateState {
                        it.copy(isMutationInProgress = false, shelfStatus = null, shelfSource = null)
                    }
                }
                .onFailure { error -> onShelfChangeFailed(bookId, error) }
        }
    }

    private fun onShelfChangeFailed(bookId: String, error: Throwable) {
        Bark.e("Failed to change shelf (book ID: $bookId).", error)
        updateState { it.copy(isMutationInProgress = false) }
        send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
        // The change may have cancelled the first load
        loadShelfPlacement(bookId)
    }

    fun onToggleLike() {
        val bookId = currentState.book?.id ?: return
        likeJob?.cancel()
        viewModelScope.launch {
            toggleLike(bookId)
                .onSuccess { liked ->
                    Bark.i("Toggled like (book ID: $bookId, liked: $liked)")
                    updateState { it.copy(isLiked = liked) }
                }
                .onFailure { error ->
                    Bark.e("Failed to toggle like (book ID: $bookId).", error)
                    send(ScreenEffect.ShowSnackbar.error(error.toDisplayMessage()))
                    loadLikeStatus(bookId)
                }
        }
    }
}

/** The details with the author's book under [key] pointing to its new Kluvs ID. */
private fun BookDetail.withImported(key: String, bookId: String): BookDetail {
    val author: Author = author ?: return this
    return copy(
        author = author.copy(
            topBooks = author.topBooks.map { if (it.key == key) it.copy(bookId = bookId) else it }
        )
    )
}
