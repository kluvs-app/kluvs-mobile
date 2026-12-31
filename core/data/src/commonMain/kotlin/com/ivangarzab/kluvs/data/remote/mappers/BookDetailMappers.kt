package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.bark.Bark
import com.ivangarzab.kluvs.api.models.AuthorDetailDto
import com.ivangarzab.kluvs.api.models.AuthorTopBookDto
import com.ivangarzab.kluvs.api.models.BookDetailDto
import com.ivangarzab.kluvs.model.Author
import com.ivangarzab.kluvs.model.AuthorBioSource
import com.ivangarzab.kluvs.model.AuthorTopBook
import com.ivangarzab.kluvs.model.BookDetail

/**
 * Maps a [BookDetailDto] from the API to a [BookDetail] domain model. The publisher, language and
 * ISBN are the default edition's; a book with no edition ISBN falls back to its own.
 */
fun BookDetailDto.toDomain(): BookDetail {
    return BookDetail(
        book = book.toDomain(),
        subtitle = book.subtitle,
        description = book.description,
        genres = genres,
        publisher = defaultEdition?.publisher,
        language = defaultEdition?.language,
        isbn = defaultEdition?.isbn13 ?: defaultEdition?.isbn10 ?: book.isbn,
        hardcoverUrl = hardcoverUrl,
        author = authors.firstOrNull()?.toDomain()
    )
}

fun AuthorDetailDto.toDomain(): Author {
    return Author(
        name = name,
        description = description,
        imageUrl = imageUrl,
        bio = bio,
        bioSource = when (bioSource) {
            AuthorDetailDto.BioSource.hardcover -> AuthorBioSource.HARDCOVER
            AuthorDetailDto.BioSource.wikipedia -> AuthorBioSource.WIKIPEDIA
            AuthorDetailDto.BioSource.knowledge_graph -> AuthorBioSource.KNOWLEDGE_GRAPH
            AuthorDetailDto.BioSource.unknown_default_open_api -> {
                Bark.w("Unknown author bio source from API; showing the bio without a source")
                null
            }
            null -> null
        },
        wikipediaUrl = wikipediaUrl,
        // Lists use the key as their item key, where a repeated one crashes
        topBooks = topBooks.map { it.toDomain() }.distinctBy { it.key }
    )
}

fun AuthorTopBookDto.toDomain(): AuthorTopBook {
    return AuthorTopBook(
        bookId = bookId?.toString(),
        hardcoverBookId = hardcoverBookId,
        googleVolumeId = googleVolumeId,
        title = title,
        releaseYear = releaseYear,
        coverUrl = coverUrl
    )
}
