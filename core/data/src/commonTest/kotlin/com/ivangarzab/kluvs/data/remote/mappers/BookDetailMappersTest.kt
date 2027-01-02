package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.BookDetailDto
import com.ivangarzab.kluvs.model.AuthorBioSource
import com.ivangarzab.kluvs.network.utils.JsonHelper.getJsonForSupabaseService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BookDetailMappersTest {

    private fun edition(isbn13: String?, isbn10: String?) = """
        {"id": 9, "book_id": 42, "hardcover_edition_id": null, "google_volume_id": null, "title": null,
         "format": "physical", "format_detail": null, "pages": 310, "audio_seconds": null,
         "isbn_13": ${isbn13?.let { "\"$it\"" }}, "isbn_10": ${isbn10?.let { "\"$it\"" }}, "asin": null,
         "publisher": "Allen & Unwin", "release_date": null, "language": "en", "cover_url": null}
    """

    private fun author(bioSource: String) = """
        {"name": "J.R.R. Tolkien", "description": "English writer", "bio": "Born in 1892.", "bio_source": $bioSource,
         "image_url": null, "born_year": 1892, "death_year": 1973, "wikipedia_url": "https://en.wikipedia.org/wiki/T",
         "top_books": [
            {"book_id": 7, "hardcover_book_id": 70, "google_volume_id": null, "title": "The Silmarillion",
             "release_year": 1977, "cover_url": null},
            {"book_id": null, "hardcover_book_id": 70, "google_volume_id": null, "title": "The Silmarillion",
             "release_year": 1977, "cover_url": null},
            {"book_id": null, "hardcover_book_id": null, "google_volume_id": "goog", "title": "Roverandom",
             "release_year": null, "cover_url": null}
         ]}
    """

    private fun detail(edition: String? = null, authors: String = "") =
        getJsonForSupabaseService().decodeFromString<BookDetailDto>(
            """
            {"book": {"id": 42, "title": "The Hobbit", "subtitle": "There and Back Again", "author": "J.R.R. Tolkien",
                      "isbn": "book-isbn", "description": "In a hole in the ground"},
             "authors": [$authors], "genres": ["Fantasy"], "default_edition": $edition,
             "default_editions": {"physical": null, "audio": null, "ebook": null}, "editions_count": 0,
             "hardcover_url": "https://hardcover.app/books/the-hobbit"}
            """
        ).toDomain()

    @Test
    fun `book fields and default edition fields are mapped`() {
        val detail = detail(edition = edition(isbn13 = "13", isbn10 = "10"))

        assertEquals("42", detail.book.id)
        assertEquals("There and Back Again", detail.subtitle)
        assertEquals("In a hole in the ground", detail.description)
        assertEquals(listOf("Fantasy"), detail.genres)
        assertEquals("Allen & Unwin", detail.publisher)
        assertEquals("en", detail.language)
        assertEquals("https://hardcover.app/books/the-hobbit", detail.hardcoverUrl)
    }

    @Test
    fun `isbn prefers the edition 13 then its 10 then the book`() {
        assertEquals("13", detail(edition = edition(isbn13 = "13", isbn10 = "10")).isbn)
        assertEquals("10", detail(edition = edition(isbn13 = null, isbn10 = "10")).isbn)
        assertEquals("book-isbn", detail(edition = edition(isbn13 = null, isbn10 = null)).isbn)
        assertEquals("book-isbn", detail(edition = null).isbn)
    }

    @Test
    fun `the first author is mapped with its bio source`() {
        val author = detail(authors = author("\"knowledge_graph\"")).author!!

        assertEquals("J.R.R. Tolkien", author.name)
        assertEquals(AuthorBioSource.KNOWLEDGE_GRAPH, author.bioSource)
        assertEquals("https://en.wikipedia.org/wiki/T", author.wikipediaUrl)
    }

    @Test
    fun `an unknown bio source keeps the bio without a source`() {
        val author = detail(authors = author("\"something_new\"")).author!!

        assertEquals("Born in 1892.", author.bio)
        assertNull(author.bioSource)
    }

    @Test
    fun `repeated top books are dropped`() {
        val topBooks = detail(authors = author("null")).author!!.topBooks

        assertEquals(listOf("hardcover-70", "google-goog"), topBooks.map { it.key })
        assertEquals("7", topBooks.first().bookId)
    }

    @Test
    fun `a book without authors has none`() {
        assertNull(detail().author)
    }
}
