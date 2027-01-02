package com.ivangarzab.kluvs.books.domain

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail

/**
 * UseCase for fetching everything the book page shows about a book in the Kluvs library.
 *
 * Cache-first: see [BookRepository.getBookDetail]. [cached] and [cachedBook] read only the cache,
 * whatever its age, so the page can show something at once while this refreshes it.
 *
 * @param bookRepository Repository for book data
 */
class GetBookDetailUseCase(
    private val bookRepository: BookRepository
) {
    suspend operator fun invoke(bookId: String): Result<BookDetail> {
        Bark.d("Fetching book detail via use case (book ID: $bookId)")
        return bookRepository.getBookDetail(bookId)
    }

    suspend fun cached(bookId: String): BookDetail? = bookRepository.getCachedBookDetail(bookId)

    /** The basic book (title, author, cover), known from the shelf or a club before its page is opened. */
    suspend fun cachedBook(bookId: String): Book? = bookRepository.getCachedBook(bookId)
}
