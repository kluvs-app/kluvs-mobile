package com.ivangarzab.kluvs.data.remote.mappers

import com.ivangarzab.kluvs.api.models.BookDto
import com.ivangarzab.kluvs.model.Book

/**
 * Maps a [com.ivangarzab.kluvs.api.models.BookDto] from the API to a [Book] domain model.
 */
fun BookDto.toDomain(): Book {
    return Book(
        // Nullable in the spec, but every book the app reads is in the library and has one
        id = id?.toString().orEmpty(),
        title = title,
        author = author,
        edition = edition,
        year = year,
        isbn = isbn,
        pageCount = pageCount,
        imageUrl = imageUrl,
        externalGoogleId = externalGoogleId
    )
}
