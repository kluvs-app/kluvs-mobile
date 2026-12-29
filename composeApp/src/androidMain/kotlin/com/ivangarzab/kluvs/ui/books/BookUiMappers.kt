package com.ivangarzab.kluvs.ui.books

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookVolumeInfo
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
internal fun Book.metaLine(volumeInfo: BookVolumeInfo?): String = listOfNotNull(
    author,
    year?.toBookYearText(),
    pageCount?.let { pluralStringResource(R.plurals.pages_x, it, it) },
    volumeInfo?.publisher
).joinToString(" · ")

/** Each detail the book has: its label's string resource and its value. */
@Composable
internal fun Book.detailRows(volumeInfo: BookVolumeInfo?): List<Pair<Int, String>> {
    val isbn = volumeInfo?.isbn13 ?: volumeInfo?.isbn10 ?: this.isbn
    return listOfNotNull(
        year?.let { R.string.book_field_published to it.toBookYearText() },
        pageCount?.let { R.string.book_field_pages to it.toString() },
        volumeInfo?.publisher?.let { R.string.book_field_publisher to it },
        isbn?.let { R.string.book_field_isbn to it },
        volumeInfo?.language?.let { R.string.book_field_language to displayLanguage(it) },
        edition?.let { R.string.book_field_edition to it }
    )
}

/** The language's name in the device's language, or [code] itself when it has none. */
private fun displayLanguage(code: String): String =
    Locale.forLanguageTag(code).displayLanguage.ifEmpty { code }
