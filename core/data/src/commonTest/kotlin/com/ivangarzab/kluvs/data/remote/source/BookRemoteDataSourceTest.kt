package com.ivangarzab.kluvs.data.remote.source

import com.ivangarzab.kluvs.api.models.BookSearchPageDto
import com.ivangarzab.kluvs.data.remote.api.BookService
import com.ivangarzab.kluvs.model.BookSearchPage
import dev.mokkery.answering.returns
import dev.mokkery.answering.throws
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BookRemoteDataSourceTest {

    private val bookService = mock<BookService>()
    private val dataSource = BookRemoteDataSourceImpl(bookService)

    @Test
    fun `searchBooks passes the limit and cursor on and maps the page`() = runTest {
        everySuspend { bookService.search("hobbit", 10, "2") } returns BookSearchPageDto(emptyList(), "3")

        val result = dataSource.searchBooks("hobbit", 10, "2")

        assertEquals(BookSearchPage(emptyList(), "3"), result.getOrNull())
    }

    @Test
    fun `searchBooks failure returns Result failure`() = runTest {
        val exception = Exception("Network error")
        everySuspend { bookService.search(any(), any(), any()) } throws exception

        assertEquals(exception, dataSource.searchBooks("hobbit", 10).exceptionOrNull())
    }
}
