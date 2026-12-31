package com.ivangarzab.kluvs.data.repositories

import com.ivangarzab.kluvs.data.local.cache.CachePolicy
import com.ivangarzab.kluvs.data.local.source.BookLocalDataSource
import com.ivangarzab.kluvs.data.remote.source.BookRemoteDataSource
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.BookSearchResult
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class BookRepositoryTest {

    private lateinit var remoteDataSource: BookRemoteDataSource
    private lateinit var localDataSource: BookLocalDataSource
    private lateinit var repository: BookRepository

    private val testBook = Book(
        id = "42",
        title = "The Hobbit",
        author = "J.R.R. Tolkien",
        isbn = "978-0-395-07122-1",
        externalGoogleId = "goog-hobbit"
    )

    @BeforeTest
    fun setup() {
        remoteDataSource = mock<BookRemoteDataSource>()
        localDataSource = mock<BookLocalDataSource>()
        repository = BookRepositoryImpl(remoteDataSource, localDataSource, CachePolicy())

        everySuspend { localDataSource.insertBook(any()) } returns Unit
        everySuspend { localDataSource.getBookDetail(any()) } returns null
        everySuspend { localDataSource.getDetailLastFetchedAt(any()) } returns null
        everySuspend { localDataSource.insertBookDetail(any(), any()) } returns Unit
        everySuspend { localDataSource.deleteBookDetail(any()) } returns Unit
    }

    // ========================================
    // SEARCH BOOKS
    // ========================================

    @Test
    fun `searchBooks success returns list of books`() = runTest {
        everySuspend { remoteDataSource.searchBooks(any(), any()) } returns
            Result.success(BookSearchResult(books = listOf(testBook), total = 1))

        val result = repository.searchBooks("hobbit")

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull()?.books?.size)
        assertEquals("The Hobbit", result.getOrNull()?.books?.first()?.title)
        assertEquals(1, result.getOrNull()?.total)
        verifySuspend { remoteDataSource.searchBooks("hobbit", 0) }
    }

    @Test
    fun `searchBooks returns empty list when no results`() = runTest {
        everySuspend { remoteDataSource.searchBooks(any(), any()) } returns
            Result.success(BookSearchResult(books = emptyList(), total = 0))

        val result = repository.searchBooks("xyzzy")

        assertTrue(result.isSuccess)
        assertEquals(0, result.getOrNull()?.books?.size)
    }

    @Test
    fun `searchBooks passes offset through to the remote data source`() = runTest {
        everySuspend { remoteDataSource.searchBooks(any(), any()) } returns
            Result.success(BookSearchResult(books = listOf(testBook), total = 25))

        repository.searchBooks("hobbit", offset = 10)

        verifySuspend { remoteDataSource.searchBooks("hobbit", 10) }
    }

    @Test
    fun `searchBooks failure returns Result failure`() = runTest {
        val exception = Exception("Network error")
        everySuspend { remoteDataSource.searchBooks(any(), any()) } returns Result.failure(exception)

        val result = repository.searchBooks("hobbit")

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
    }

    @Test
    fun `searchBooks does not cache results`() = runTest {
        everySuspend { remoteDataSource.searchBooks(any(), any()) } returns
            Result.success(BookSearchResult(books = listOf(testBook), total = 1))

        repository.searchBooks("hobbit")

        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { localDataSource.insertBook(any()) }
    }

    // ========================================
    // REGISTER BOOK
    // ========================================

    @Test
    fun `registerBook success caches and returns book`() = runTest {
        everySuspend { remoteDataSource.registerBook(any()) } returns Result.success(testBook)

        val result = repository.registerBook(testBook)

        assertTrue(result.isSuccess)
        assertEquals("42", result.getOrNull()?.id)
        assertEquals("The Hobbit", result.getOrNull()?.title)
        verifySuspend { remoteDataSource.registerBook(testBook) }
        verifySuspend { localDataSource.insertBook(testBook) }
    }

    @Test
    fun `registerBook failure returns Result failure and does not cache`() = runTest {
        val exception = Exception("Server error")
        everySuspend { remoteDataSource.registerBook(any()) } returns Result.failure(exception)

        val result = repository.registerBook(testBook)

        assertTrue(result.isFailure)
        assertEquals(exception, result.exceptionOrNull())
        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { localDataSource.insertBook(any()) }
    }

    // ========================================
    // BOOK DETAIL
    // ========================================

    private val cachedDetail = BookDetail(book = testBook, description = "Cached")
    private val fetchedDetail = BookDetail(book = testBook, description = "Fetched")

    /** Caches [cachedDetail] as fetched at [lastFetchedAt]: 0 is stale, [Long.MAX_VALUE] is fresh. */
    private fun cacheDetail(lastFetchedAt: Long) {
        everySuspend { localDataSource.getBookDetail("42") } returns cachedDetail
        everySuspend { localDataSource.getDetailLastFetchedAt("42") } returns lastFetchedAt
    }

    @Test
    fun `getBookDetail serves a fresh cached detail without a request`() = runTest {
        cacheDetail(lastFetchedAt = Long.MAX_VALUE)

        assertEquals(cachedDetail, repository.getBookDetail("42").getOrNull())
        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { remoteDataSource.getBookDetail(any()) }
    }

    @Test
    fun `getBookDetail refetches a stale detail and caches it`() = runTest {
        cacheDetail(lastFetchedAt = 0)
        everySuspend { remoteDataSource.getBookDetail(42) } returns Result.success(fetchedDetail)

        assertEquals(fetchedDetail, repository.getBookDetail("42").getOrNull())
        verifySuspend { localDataSource.insertBookDetail("42", fetchedDetail) }
    }

    @Test
    fun `getBookDetail serves the stale detail when the fetch fails`() = runTest {
        cacheDetail(lastFetchedAt = 0)
        everySuspend { remoteDataSource.getBookDetail(42) } returns Result.failure(AppError.NoConnection)

        assertEquals(cachedDetail, repository.getBookDetail("42").getOrNull())
    }

    @Test
    fun `getBookDetail serves the stale detail offline without a request`() = runTest {
        repository = BookRepositoryImpl(remoteDataSource, localDataSource, CachePolicy(isOffline = { true }))
        cacheDetail(lastFetchedAt = 0)

        assertEquals(cachedDetail, repository.getBookDetail("42").getOrNull())
        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { remoteDataSource.getBookDetail(any()) }
    }

    @Test
    fun `getBookDetail fails with nothing cached`() = runTest {
        everySuspend { remoteDataSource.getBookDetail(42) } returns Result.failure(AppError.NoConnection)

        assertEquals(AppError.NoConnection, repository.getBookDetail("42").exceptionOrNull())
    }

    @Test
    fun `getBookDetail deletes the cached detail on a 404 and fails`() = runTest {
        cacheDetail(lastFetchedAt = 0)
        everySuspend { remoteDataSource.getBookDetail(42) } returns Result.failure(AppError.NotFound())

        assertTrue(repository.getBookDetail("42").isFailure)
        verifySuspend { localDataSource.deleteBookDetail("42") }
    }

    @Test
    fun `getBookDetail caches a merged book under the requested ID`() = runTest {
        everySuspend { remoteDataSource.getBookDetail(7) } returns Result.success(fetchedDetail)

        assertEquals("42", repository.getBookDetail("7").getOrNull()?.book?.id)
        verifySuspend { localDataSource.insertBookDetail("7", fetchedDetail) }
    }

    @Test
    fun `getBookDetail returns failure for an ID that is not a Kluvs one`() = runTest {
        assertTrue(repository.getBookDetail("zyTCAlFPjgYC").exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun `getCachedBookDetail returns null when the cached row is unreadable`() = runTest {
        everySuspend { localDataSource.getBookDetail("42") } throws RuntimeException("bad JSON")

        assertEquals(null, repository.getCachedBookDetail("42"))
    }

    @Test
    fun `importBook caches the imported detail`() = runTest {
        everySuspend { remoteDataSource.importBook(100, null) } returns Result.success(fetchedDetail)

        assertEquals(fetchedDetail, repository.importBook(100, null).getOrNull())
        verifySuspend { localDataSource.insertBookDetail("42", fetchedDetail) }
    }

    @Test
    fun `importBook failure caches nothing`() = runTest {
        everySuspend { remoteDataSource.importBook(any(), any()) } returns Result.failure(AppError.ServerError)

        assertTrue(repository.importBook(100, null).isFailure)
        verifySuspend(mode = dev.mokkery.verify.VerifyMode.not) { localDataSource.insertBookDetail(any(), any()) }
    }
}
