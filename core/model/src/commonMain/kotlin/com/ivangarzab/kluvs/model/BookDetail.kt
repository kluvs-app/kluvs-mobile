package com.ivangarzab.kluvs.model

/**
 * Everything the book page shows about a book in the Kluvs library: the [book] itself, its
 * default edition's data, its genres and its author.
 */
data class BookDetail(

    val book: Book,

    val subtitle: String? = null,

    val description: String? = null,

    /** Most relevant first. When [hardcoverUrl] is set they're Hardcover's, which must be credited. */
    val genres: List<String> = emptyList(),

    val publisher: String? = null,

    /** Language code, e.g. "en". */
    val language: String? = null,

    val isbn: String? = null,

    /** The book's page on Hardcover; null when its data comes from Google Books. */
    val hardcoverUrl: String? = null,

    /** The book's first author. */
    val author: Author? = null
)
