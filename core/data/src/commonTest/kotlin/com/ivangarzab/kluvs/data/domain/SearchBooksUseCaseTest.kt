package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.BookSearchPage
import com.ivangarzab.kluvs.model.BookSearchResult
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchBooksUseCaseTest {

    private val bookRepository = mock<BookRepository>()
    private val searchBooks = SearchBooksUseCase(bookRepository)

    private val dune = BookSearchResult(hardcoverBookId = 1, title = "Dune")
    private val emma = BookSearchResult(googleVolumeId = "emma", title = "Emma")

    private fun page(cursor: String?, vararg results: BookSearchResult, next: String?) {
        everySuspend { bookRepository.searchBooks("dune", 10, cursor) } returns
            Result.success(BookSearchPage(results.toList(), next))
    }

    @Test
    fun `returns a page with its cursor`() = runTest {
        page(null, dune, next = "2")

        assertEquals(BookSearchPage(listOf(dune), "2"), searchBooks("dune", 10).getOrNull())
    }

    @Test
    fun `skips empty pages until one has results`() = runTest {
        page(null, next = "2")
        page("2", next = "3")
        page("3", dune, next = "4")

        assertEquals(BookSearchPage(listOf(dune), "4"), searchBooks("dune", 10).getOrNull())
    }

    @Test
    fun `gives up after three empty pages in a row`() = runTest {
        page(null, next = "2")
        page("2", next = "3")
        page("3", next = "4")

        assertEquals(BookSearchPage(emptyList(), null), searchBooks("dune", 10).getOrNull())
        verifySuspend(VerifyMode.exactly(3)) { bookRepository.searchBooks(any(), any(), any()) }
    }

    @Test
    fun `an empty page without a cursor is the end`() = runTest {
        page(null, next = null)

        assertEquals(BookSearchPage(emptyList(), null), searchBooks("dune", 10).getOrNull())
        verifySuspend(VerifyMode.exactly(1)) { bookRepository.searchBooks(any(), any(), any()) }
    }

    @Test
    fun `leaves out repeated books and skips a page with nothing new`() = runTest {
        page("2", dune, next = "3")
        page("3", dune, emma, emma, next = null)

        val result = searchBooks("dune", 10, cursor = "2", listedKeys = setOf(dune.key))

        assertEquals(BookSearchPage(listOf(emma), null), result.getOrNull())
    }

    @Test
    fun `a failure on a later page fails the search`() = runTest {
        page(null, next = "2")
        everySuspend { bookRepository.searchBooks("dune", 10, "2") } returns Result.failure(AppError.NoConnection)

        assertEquals(AppError.NoConnection, searchBooks("dune", 10).exceptionOrNull())
    }
}
