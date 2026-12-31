package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.BookImportRequestDto
import com.ivangarzab.kluvs.data.remote.api.BookService
import com.ivangarzab.kluvs.data.remote.mappers.toDomain
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.BookSearchPage

/**
 * Remote data source for Book operations.
 *
 * Responsibilities:
 * - Calls [BookService] to search, fetch and import books from the API
 * - Maps DTOs to domain models using mappers
 * - Wraps results in [Result] for error handling
 */
interface BookRemoteDataSource {

    /**
     * Searches for books matching the given query.
     *
     * @param limit Max results for this page. Must stay the same from page to page.
     * @param cursor The previous page's [BookSearchPage.nextCursor], or null for the first page
     */
    suspend fun searchBooks(query: String, limit: Int, cursor: String? = null): Result<BookSearchPage>

    /**
     * Fetches everything the book page shows. The ID of a book that was merged into another
     * returns the surviving book, under its own ID.
     */
    suspend fun getBookDetail(bookId: Int): Result<BookDetail>

    /**
     * Adds a book to the Kluvs library, or returns the one already there. Takes exactly one of
     * the two IDs.
     */
    suspend fun importBook(hardcoverBookId: Int?, googleVolumeId: String?): Result<BookDetail>
}

class BookRemoteDataSourceImpl(
    private val bookService: BookService
) : BookRemoteDataSource {

    override suspend fun searchBooks(query: String, limit: Int, cursor: String?): Result<BookSearchPage> {
        return try {
            Result.success(bookService.search(query, limit, cursor).toDomain())
        } catch (e: Exception) {
            Bark.e("Failed to search books (query: \"$query\").", e)
            Result.failure(e)
        }
    }

    override suspend fun getBookDetail(bookId: Int): Result<BookDetail> {
        return try {
            Result.success(bookService.getDetail(bookId).toDomain())
        } catch (e: Exception) {
            Bark.e("Failed to fetch book detail (ID: $bookId).", e)
            Result.failure(e)
        }
    }

    override suspend fun importBook(hardcoverBookId: Int?, googleVolumeId: String?): Result<BookDetail> {
        return try {
            val detail = bookService.importBook(
                BookImportRequestDto(hardcoverBookId = hardcoverBookId, googleVolumeId = googleVolumeId)
            ).toDomain()
            Bark.i("Book imported (ID: ${detail.book.id})")
            Result.success(detail)
        } catch (e: Exception) {
            Bark.e("Failed to import book (Hardcover ID: $hardcoverBookId, Google ID: $googleVolumeId).", e)
            Result.failure(e)
        }
    }
}
