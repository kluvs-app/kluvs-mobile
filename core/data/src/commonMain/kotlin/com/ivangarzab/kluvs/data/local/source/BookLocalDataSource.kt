package com.ivangarzab.kluvs.data.local.source

import com.ivangarzab.kluvs.data.local.mappers.toDomain
import com.ivangarzab.kluvs.data.local.mappers.toEntity
import com.ivangarzab.kluvs.database.KluvsDatabase
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail

/**
 * Local data source for Book entities.
 * Handles CRUD operations with the local Room database.
 */
interface BookLocalDataSource {
    suspend fun getBook(bookId: String): Book?
    suspend fun getAllBooks(): List<Book>
    suspend fun insertBook(book: Book)
    suspend fun insertBooks(books: List<Book>)
    suspend fun deleteBook(bookId: String)
    suspend fun getLastFetchedAt(bookId: String): Long?
    suspend fun deleteAll()

    suspend fun getBookDetail(bookId: String): BookDetail?
    suspend fun getDetailLastFetchedAt(bookId: String): Long?

    /**
     * Caches [detail] and its book. A merged book's details come back under another ID than the
     * [requestedId]; they're stored under both, so opening either one finds them.
     */
    suspend fun insertBookDetail(requestedId: String, detail: BookDetail)
    suspend fun deleteBookDetail(bookId: String)
}

/**
 * Implementation of [BookLocalDataSource] using Room database.
 */
class BookLocalDataSourceImpl(
    private val database: KluvsDatabase
) : BookLocalDataSource {

    private val bookDao = database.bookDao()
    private val bookDetailDao = database.bookDetailDao()

    override suspend fun getBook(bookId: String): Book? {
        return bookDao.getBook(bookId)?.toDomain()
    }

    override suspend fun getAllBooks(): List<Book> {
        return bookDao.getAllBooks().map { it.toDomain() }
    }

    override suspend fun insertBook(book: Book) {
        bookDao.insertBook(book.toEntity())
    }

    override suspend fun insertBooks(books: List<Book>) {
        bookDao.insertBooks(books.map { it.toEntity() })
    }

    override suspend fun deleteBook(bookId: String) {
        val entity = bookDao.getBook(bookId)
        if (entity != null) {
            bookDao.deleteBook(entity)
        }
    }

    override suspend fun getLastFetchedAt(bookId: String): Long? {
        return bookDao.getLastFetchedAt(bookId)
    }

    override suspend fun deleteAll() {
        bookDao.deleteAll()
    }

    override suspend fun getBookDetail(bookId: String): BookDetail? {
        return bookDetailDao.getDetail(bookId)?.toDomain()
    }

    override suspend fun getDetailLastFetchedAt(bookId: String): Long? {
        return bookDetailDao.getDetail(bookId)?.lastFetchedAt
    }

    override suspend fun insertBookDetail(requestedId: String, detail: BookDetail) {
        database.withTransaction {
            bookDao.insertBook(detail.book.toEntity())
            bookDetailDao.insertDetails(setOf(requestedId, detail.book.id).map { detail.toEntity(bookId = it) })
        }
    }

    override suspend fun deleteBookDetail(bookId: String) {
        bookDetailDao.deleteDetail(bookId)
    }
}
