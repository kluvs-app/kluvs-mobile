package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.BookSearchPageDto
import com.ivangarzab.kluvs.api.models.BookSearchResultDto
import com.ivangarzab.kluvs.model.BookSearchPage
import com.ivangarzab.kluvs.model.BookSearchResult
import kotlin.test.Test
import kotlin.test.assertEquals

class BookSearchMappersTest {

    private val dto = BookSearchResultDto(
        source = BookSearchResultDto.Source.hardcover,
        bookId = 42,
        hardcoverBookId = 7,
        googleVolumeId = null,
        title = "Good Omens",
        subtitle = null,
        authors = listOf("Terry Pratchett", "Neil Gaiman"),
        releaseYear = 1990,
        pages = 288,
        coverUrl = "https://example.com/omens.jpg"
    )

    @Test
    fun `maps a page of results`() {
        val expected = BookSearchResult(
            bookId = "42",
            hardcoverBookId = 7,
            title = "Good Omens",
            authors = listOf("Terry Pratchett", "Neil Gaiman"),
            releaseYear = 1990,
            coverUrl = "https://example.com/omens.jpg"
        )

        assertEquals(BookSearchPage(listOf(expected), "next"), BookSearchPageDto(listOf(dto), "next").toDomain())
        assertEquals("Terry Pratchett, Neil Gaiman", expected.author)
    }

    @Test
    fun `the key stays the same once the book is in Kluvs`() {
        val hardcover = dto.copy(bookId = null).toDomain()
        val google = dto.copy(bookId = null, hardcoverBookId = null, googleVolumeId = "goog").toDomain()

        assertEquals("hardcover-7", hardcover.key)
        assertEquals(hardcover.key, hardcover.copy(bookId = "42").key)
        assertEquals("google-goog", google.key)
        assertEquals(google.key, google.copy(bookId = "42").key)
    }
}
