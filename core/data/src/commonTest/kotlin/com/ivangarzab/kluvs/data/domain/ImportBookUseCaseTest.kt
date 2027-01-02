package com.ivangarzab.kluvs.data.domain

import com.ivangarzab.kluvs.data.repositories.BookRepository
import com.ivangarzab.kluvs.model.AppError
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import dev.mokkery.answering.returns
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

class ImportBookUseCaseTest {

    private val repository = mock<BookRepository>()
    private val importBook = ImportBookUseCase(repository)
    private val detail = BookDetail(book = Book(id = "42", title = "Dune", author = "Frank Herbert", isbn = null))

    @Test
    fun `a book with both IDs sends only the Hardcover one`() = runTest {
        everySuspend { repository.importBook(any(), any()) } returns Result.success(detail)

        importBook(hardcoverBookId = 100, googleVolumeId = "goog")

        verifySuspend { repository.importBook(100, null) }
    }

    @Test
    fun `a book with only a Google ID sends it`() = runTest {
        everySuspend { repository.importBook(any(), any()) } returns Result.success(detail)

        importBook(hardcoverBookId = null, googleVolumeId = "goog")

        verifySuspend { repository.importBook(null, "goog") }
    }

    @Test
    fun `a book with neither ID fails without a request`() = runTest {
        assertTrue(importBook(null, null).exceptionOrNull() is AppError.ValidationError)
    }
}
