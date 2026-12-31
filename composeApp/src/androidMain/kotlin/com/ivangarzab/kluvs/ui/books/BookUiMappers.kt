package com.ivangarzab.kluvs.ui.books

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.model.Author
import com.ivangarzab.kluvs.model.AuthorBioSource
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.ShelfStatus
import java.util.Locale

@StringRes
internal fun ShelfStatus.labelRes(): Int = when (this) {
    ShelfStatus.CURRENTLY_READING -> R.string.shelf_currently_reading
    ShelfStatus.READ -> R.string.shelf_read
    ShelfStatus.WANT_TO_READ -> R.string.shelf_want_to_read
    ShelfStatus.NOT_FINISHED -> R.string.shelf_not_finished
}

/** "1937", or "380 BCE" for a negative year. Never grouped ("1,937"). */
@Composable
internal fun Int.toBookYearText(): String =
    if (this < 0) stringResource(R.string.book_year_bce_x, (-this).toString()) else toString()

/** "George Orwell · 1949 · 328 pages · Secker & Warburg", without the parts the book doesn't have. */
@Composable
internal fun Book.metaLine(publisher: String?): String = listOfNotNull(
    author,
    year?.toBookYearText(),
    pageCount?.let { pluralStringResource(R.plurals.pages_x, it, it) },
    publisher
).joinToString(" · ")

/** Each detail the book has: its label's string resource and its value. */
@Composable
internal fun BookDetail.detailRows(): List<Pair<Int, String>> = listOfNotNull(
    book.year?.let { R.string.book_field_published to it.toBookYearText() },
    book.pageCount?.let { R.string.book_field_pages to it.toString() },
    publisher?.let { R.string.book_field_publisher to it },
    isbn?.let { R.string.book_field_isbn to it },
    language?.let { R.string.book_field_language to displayLanguage(it) },
    book.edition?.let { R.string.book_field_edition to it }
)

/** Where the book's data comes from: the credit's string resource and the link it takes, if any. */
internal fun BookDetail.dataCredit(): Pair<Int, String?> =
    hardcoverUrl?.let { R.string.book_credit_hardcover_x to it } ?: (R.string.book_credit_google_books to null)

/** Where the author's bio comes from, or null when there's no bio to credit. See [dataCredit]. */
internal fun Author.bioCredit(): Pair<Int, String?>? = when {
    bio == null -> null
    bioSource == AuthorBioSource.HARDCOVER -> R.string.author_credit_hardcover to null
    bioSource == AuthorBioSource.WIKIPEDIA ->
        R.string.author_credit_wikipedia_x to (wikipediaUrl ?: "https://www.wikipedia.org")
    bioSource == AuthorBioSource.KNOWLEDGE_GRAPH ->
        wikipediaUrl?.let { R.string.author_credit_knowledge_graph_x to it }
            ?: (R.string.author_credit_knowledge_graph to null)
    else -> null
}

/** The language's name in the device's language, or [code] itself when it has none. */
private fun displayLanguage(code: String): String =
    Locale.forLanguageTag(code).displayLanguage.ifEmpty { code }
