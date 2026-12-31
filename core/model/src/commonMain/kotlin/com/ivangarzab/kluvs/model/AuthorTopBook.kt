package com.ivangarzab.kluvs.model

/**
 * One of an author's other books. Without a [bookId] it isn't in the Kluvs library yet, and has
 * to be imported with [hardcoverBookId] or [googleVolumeId] before it can be opened.
 */
data class AuthorTopBook(

    val bookId: String? = null,

    val hardcoverBookId: Int? = null,

    val googleVolumeId: String? = null,

    val title: String,

    val releaseYear: Int? = null,

    val coverUrl: String? = null
) {
    /** Identifies the book in a list. Stays the same once an import gives it a [bookId]. */
    val key: String
        get() = hardcoverBookId?.let { "hardcover-$it" }
            ?: googleVolumeId?.let { "google-$it" }
            ?: "kluvs-$bookId"
}
