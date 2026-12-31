package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.error.toAppError
import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.cache.CacheTTL
import com.ivangarzab.kluvs.data.local.cache.recoverWithCache
import com.ivangarzab.kluvs.data.local.source.BookLocalDataSource
import com.ivangarzab.kluvs.data.remote.source.BookRemoteDataSource
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.BookSearchResult

/**
 * Repository for Book data.
 *
 * Provides:
 * - Book search via Google Books (remote only, not cached)
 * - Book registration — creates or retrieves a server-side Book record,
 *   then caches the result locally
 * - Book details (cache-first), and importing books from Hardcover or Google Books
 */
interface BookRepository {

    /**
     * Searches for books matching the given query string.
     *
     * Results come directly from the remote API and are not cached.
     *
     * @param query Free-text search query
     * @param offset 0-based index of the first result to return, for pagination
     * @return Result containing the page of matching [Book]s plus the backend's total count, or an error
     */
    suspend fun searchBooks(query: String, offset: Int = 0): Result<BookSearchResult>

    /**
     * Registers a book with the backend (creates if not exists, returns existing otherwise).
     *
     * The returned [Book] will have a server-assigned [Book.id] that can be used
     * as a `book_id` when creating sessions.
     *
     * @param book The book to register
     * @return Result containing the registered [Book], or an error
     */
    suspend fun registerBook(book: Book): Result<Book>

    /**
     * Reads everything the book page shows about a book in the Kluvs library.
     *
     * Cache-first: a cached detail within [CacheTTL.BOOK_DETAIL] is served as is, and so is any
     * cached detail while the app is offline. Otherwise it is fetched and written back, and a
     * failed fetch falls back to the cached detail, even past its TTL. The exception is a 404,
     * which deletes the cached detail and fails.
     *
     * A book that was merged into another comes back as the surviving book: use the returned
     * [Book.id] from then on.
     *
     * @param bookId The Kluvs ID of the book
     */
    suspend fun getBookDetail(bookId: String): Result<BookDetail>

    /**
     * Returns the cached detail whatever its age, or null if there is none. Lets the page show a
     * book at once while [getBookDetail] refreshes it.
     */
    suspend fun getCachedBookDetail(bookId: String): BookDetail?

    /** Returns the cached basic book (title, author, cover), or null if there is none. */
    suspend fun getCachedBook(bookId: String): Book?

    /**
     * Adds a book from Hardcover or Google Books to the Kluvs library, or returns the one already
     * there, and caches its detail. Takes exactly one of the two IDs.
     */
    suspend fun importBook(hardcoverBookId: Int?, googleVolumeId: String?): Result<BookDetail>
}

internal class BookRepositoryImpl(
    private val bookRemoteDataSource: BookRemoteDataSource,
    private val bookLocalDataSource: BookLocalDataSource,
    private val cachePolicy: CachePolicy
) : BookRepository {

    override suspend fun searchBooks(query: String, offset: Int): Result<BookSearchResult> {
        Bark.d("Searching books (query: \"$query\", offset: $offset)")
        return bookRemoteDataSource.searchBooks(query, offset)
            .onSuccess { result ->
                Bark.i("Book search complete (${result.books.size} results, total: ${result.total})")
            }.onFailure { error ->
                Bark.e("Book search failed. Check network and retry.", error)
            }
    }

    override suspend fun registerBook(book: Book): Result<Book> {
        Bark.d("Registering book: ${book.title}")
        val result = bookRemoteDataSource.registerBook(book)

        result.onSuccess { registered ->
            Bark.v("Caching registered book (ID: ${registered.id})")
            try {
                bookLocalDataSource.insertBook(registered)
                Bark.i("Book registered and cached (ID: ${registered.id})")
            } catch (e: Exception) {
                Bark.e("Book cache failed after registration. Remote data still valid.", e)
            }
        }.onFailure { error ->
            Bark.e("Book registration failed. Check input and retry.", error)
        }

        return result
    }

    override suspend fun getBookDetail(bookId: String): Result<BookDetail> {
        val bookIdInt = bookId.toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid book ID: $bookId"))
        val what = "book detail (ID: $bookId)"
        val cached = getCachedBookDetail(bookId)

        if (cached != null) {
            if (cachePolicy.isFresh(getDetailLastFetchedAt(bookId), CacheTTL.BOOK_DETAIL)) {
                Bark.d("Cache hit for $what")
                return Result.success(cached)
            }
            if (cachePolicy.shouldServeCacheOnly(hasServableCache = true, forceRefresh = false)) {
                Bark.d("Offline: serving cached $what without a network attempt")
                return Result.success(cached)
            }
        }
        Bark.d("Cache miss for $what")

        val result = timedRemote(what) { bookRemoteDataSource.getBookDetail(bookIdInt) }
        result.onSuccess { detail -> cacheBookDetail(bookId, detail) }

        if (result.exceptionOrNull()?.toAppError() is AppError.NotFound) {
            try {
                bookLocalDataSource.deleteBookDetail(bookId)
            } catch (e: Exception) {
                Bark.e("Failed to delete cached $what after a 404.", e)
            }
            return result
        }
        return result.recoverWithCache(what) { cached }
    }

    override suspend fun getCachedBookDetail(bookId: String): BookDetail? {
        return try {
            bookLocalDataSource.getBookDetail(bookId)
        } catch (e: Exception) {
            Bark.e("Failed to read cached book detail (ID: $bookId). Fetching it instead.", e)
            null
        }
    }

    override suspend fun getCachedBook(bookId: String): Book? {
        return try {
            bookLocalDataSource.getBook(bookId)
        } catch (e: Exception) {
            Bark.e("Failed to read cached book (ID: $bookId).", e)
            null
        }
    }

    override suspend fun importBook(hardcoverBookId: Int?, googleVolumeId: String?): Result<BookDetail> {
        Bark.d("Importing book (Hardcover ID: $hardcoverBookId, Google ID: $googleVolumeId)")
        return bookRemoteDataSource.importBook(hardcoverBookId, googleVolumeId)
            .onSuccess { detail -> cacheBookDetail(detail.book.id, detail) }
    }

    private suspend fun getDetailLastFetchedAt(bookId: String): Long? {
        return try {
            bookLocalDataSource.getDetailLastFetchedAt(bookId)
        } catch (e: Exception) {
            Bark.e("Failed to read the cache age of book detail (ID: $bookId). Fetching it again.", e)
            null
        }
    }

    private suspend fun cacheBookDetail(requestedId: String, detail: BookDetail) {
        try {
            bookLocalDataSource.insertBookDetail(requestedId, detail)
            Bark.d("Book detail cached (ID: ${detail.book.id})")
        } catch (e: Exception) {
            Bark.e("Failed to cache book detail (ID: ${detail.book.id}). It will be fetched again next time.", e)
        }
    }
}
