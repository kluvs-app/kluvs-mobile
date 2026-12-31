package com.ivangarzab.kluvs.model

/**
 * Domain model for a book's author, as shown on the book page.
 */
data class Author(

    val name: String,

    /** One-line descriptor, e.g. "American novelist". */
    val description: String? = null,

    val imageUrl: String? = null,

    val bio: String? = null,

    /** Where [bio] comes from, to credit it. Null when there's no bio, or its source is unknown. */
    val bioSource: AuthorBioSource? = null,

    val wikipediaUrl: String? = null,

    /** The author's other books. They may not be in the Kluvs library yet. */
    val topBooks: List<AuthorTopBook> = emptyList()
)

/**
 * Who wrote an author's bio.
 */
enum class AuthorBioSource {
    HARDCOVER,
    WIKIPEDIA,
    KNOWLEDGE_GRAPH
}
