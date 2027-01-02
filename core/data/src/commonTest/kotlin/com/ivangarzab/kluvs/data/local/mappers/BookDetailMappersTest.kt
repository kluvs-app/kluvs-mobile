package com.ivangarzab.kluvs.data.local.mappers

import com.ivangarzab.kluvs.database.entities.BookDetailEntity
import com.ivangarzab.kluvs.model.Author
import com.ivangarzab.kluvs.model.AuthorBioSource
import com.ivangarzab.kluvs.model.AuthorTopBook
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BookDetailMappersTest {

    @Test
    fun `a full detail survives the round trip`() {
        val detail = BookDetail(
            book = Book("42", "The Hobbit", "J.R.R. Tolkien", "1st", 1937, "isbn", 310, "https://cover", "goog"),
            subtitle = "There and Back Again",
            description = "In a hole in the ground",
            genres = listOf("Fantasy", "Classics"),
            publisher = "Allen & Unwin",
            language = "en",
            isbn = "13",
            hardcoverUrl = "https://hardcover.app/books/the-hobbit",
            author = Author(
                name = "J.R.R. Tolkien",
                description = "English writer",
                imageUrl = "https://photo",
                bio = "Born in 1892.",
                bioSource = AuthorBioSource.WIKIPEDIA,
                wikipediaUrl = "https://en.wikipedia.org/wiki/T",
                topBooks = listOf(AuthorTopBook("7", 70, "goog-7", "The Silmarillion", 1977, "https://cover-7"))
            )
        )

        val entity = detail.toEntity(bookId = "1")

        assertEquals("1", entity.bookId)
        assertEquals(detail, entity.toDomain())
    }

    @Test
    fun `a minimal detail survives the round trip`() {
        val detail = BookDetail(book = Book(id = "42", title = "Dune", author = "Frank Herbert", isbn = null))

        assertEquals(detail, detail.toEntity(bookId = "42").toDomain())
    }

    @Test
    fun `unknown fields and values from another app version are ignored`() {
        val entity = BookDetailEntity(
            bookId = "42",
            detailJson = """{"book": {"id": "42", "title": "Dune", "author": "FH"}, "rating": 5,
                "author": {"name": "FH", "bio": "Bio", "bioSource": "SOMETHING_NEW"}}""",
            lastFetchedAt = 0
        )

        assertEquals("Bio", entity.toDomain().author?.bio)
        assertNull(entity.toDomain().author?.bioSource)
    }
}
