package com.ivangarzab.kluvs.model

/**
 * A book found by searching. Without a [bookId] it isn't in the Kluvs library yet, and has to be
 * imported with [hardcoverBookId] or [googleVolumeId] before it can be opened or read in a session.
 */
data class BookSearchResult(

    val bookId: String? = null,

    val hardcoverBookId: Int? = null,

    val googleVolumeId: String? = null,

    val title: String,

    val authors: List<String> = emptyList(),

    val releaseYear: Int? = null,

    val coverUrl: String? = null
) {
    /** Identifies the book in a list. Stays the same once an import gives it a [bookId]. */
    val key: String get() = bookListKey(hardcoverBookId, googleVolumeId, bookId)

    /** Every author, e.g. "Terry Pratchett, Neil Gaiman". */
    val author: String get() = authors.joinToString()
}

/** The key of a book that may not be in the Kluvs library, so it may have no Kluvs ID. */
internal fun bookListKey(hardcoverBookId: Int?, googleVolumeId: String?, bookId: String?): String =
    hardcoverBookId?.let { "hardcover-$it" }
        ?: googleVolumeId?.let { "google-$it" }
        ?: "kluvs-$bookId"
