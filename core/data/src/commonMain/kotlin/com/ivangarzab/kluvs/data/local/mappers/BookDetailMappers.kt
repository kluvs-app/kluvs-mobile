package com.ivangarzab.kluvs.data.local.mappers

import com.ivangarzab.kluvs.database.entities.BookDetailEntity
import com.ivangarzab.kluvs.model.Author
import com.ivangarzab.kluvs.model.AuthorBioSource
import com.ivangarzab.kluvs.model.AuthorTopBook
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

// Domain models stay serialization-free; these private mirrors define the stored JSON shape.
// Defaults on every optional field keep older rows decodable if a field is added later.
private val json = Json { ignoreUnknownKeys = true }

@Serializable
private data class StoredBookDetail(
    val book: StoredBook,
    val subtitle: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val publisher: String? = null,
    val language: String? = null,
    val isbn: String? = null,
    val hardcoverUrl: String? = null,
    val author: StoredAuthor? = null
)

@Serializable
private data class StoredBook(
    val id: String,
    val title: String,
    val author: String,
    val edition: String? = null,
    val year: Int? = null,
    val isbn: String? = null,
    val pageCount: Int? = null,
    val imageUrl: String? = null,
    val externalGoogleId: String? = null
)

@Serializable
private data class StoredAuthor(
    val name: String,
    val description: String? = null,
    val imageUrl: String? = null,
    val bio: String? = null,
    val bioSource: String? = null, // AuthorBioSource enum name
    val wikipediaUrl: String? = null,
    val topBooks: List<StoredTopBook> = emptyList()
)

@Serializable
private data class StoredTopBook(
    val bookId: String? = null,
    val hardcoverBookId: Int? = null,
    val googleVolumeId: String? = null,
    val title: String,
    val releaseYear: Int? = null,
    val coverUrl: String? = null
)

/**
 * Maps a [BookDetailEntity] from the local database to a [BookDetail] domain model.
 */
fun BookDetailEntity.toDomain(): BookDetail {
    val stored = json.decodeFromString<StoredBookDetail>(detailJson)
    return BookDetail(
        book = with(stored.book) {
            Book(
                id = id,
                title = title,
                author = author,
                edition = edition,
                year = year,
                isbn = isbn,
                pageCount = pageCount,
                imageUrl = imageUrl,
                externalGoogleId = externalGoogleId
            )
        },
        subtitle = stored.subtitle,
        description = stored.description,
        genres = stored.genres,
        publisher = stored.publisher,
        language = stored.language,
        isbn = stored.isbn,
        hardcoverUrl = stored.hardcoverUrl,
        author = stored.author?.run {
            Author(
                name = name,
                description = description,
                imageUrl = imageUrl,
                bio = bio,
                bioSource = AuthorBioSource.entries.find { it.name == bioSource },
                wikipediaUrl = wikipediaUrl,
                topBooks = topBooks.map {
                    AuthorTopBook(
                        bookId = it.bookId,
                        hardcoverBookId = it.hardcoverBookId,
                        googleVolumeId = it.googleVolumeId,
                        title = it.title,
                        releaseYear = it.releaseYear,
                        coverUrl = it.coverUrl
                    )
                }
            )
        }
    )
}

/**
 * Maps a [BookDetail] to a [BookDetailEntity] stored under [bookId].
 * Sets lastFetchedAt to current time.
 */
@OptIn(ExperimentalTime::class)
fun BookDetail.toEntity(bookId: String): BookDetailEntity {
    val stored = StoredBookDetail(
        book = with(book) {
            StoredBook(
                id = id,
                title = title,
                author = author,
                edition = edition,
                year = year,
                isbn = isbn,
                pageCount = pageCount,
                imageUrl = imageUrl,
                externalGoogleId = externalGoogleId
            )
        },
        subtitle = subtitle,
        description = description,
        genres = genres,
        publisher = publisher,
        language = language,
        isbn = isbn,
        hardcoverUrl = hardcoverUrl,
        author = author?.run {
            StoredAuthor(
                name = name,
                description = description,
                imageUrl = imageUrl,
                bio = bio,
                bioSource = bioSource?.name,
                wikipediaUrl = wikipediaUrl,
                topBooks = topBooks.map {
                    StoredTopBook(
                        bookId = it.bookId,
                        hardcoverBookId = it.hardcoverBookId,
                        googleVolumeId = it.googleVolumeId,
                        title = it.title,
                        releaseYear = it.releaseYear,
                        coverUrl = it.coverUrl
                    )
                }
            )
        }
    )
    return BookDetailEntity(
        bookId = bookId,
        detailJson = json.encodeToString(StoredBookDetail.serializer(), stored),
        lastFetchedAt = Clock.System.now().toEpochMilliseconds()
    )
}
