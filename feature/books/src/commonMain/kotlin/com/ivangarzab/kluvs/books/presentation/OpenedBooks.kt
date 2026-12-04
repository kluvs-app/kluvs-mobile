package com.ivangarzab.kluvs.books.presentation

import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.ShelfSource
import com.ivangarzab.kluvs.model.ShelfStatus

/**
 * Temporary: the books opened on the book detail screen, kept in memory by ID until that screen
 * can load a book from its ID alone. [BooksViewModel] and [BookDetailsViewModel] put a book here
 * before navigating to it; the detail screen reads it back. Lost when the process dies, so a
 * restored detail screen finds nothing and closes.
 *
 * Replaced by a load from the book's ID in the follow-up ticket
 * (https://app.notion.com/p/42bef3554623819198ccdb4ee2e03dfd).
 */
class OpenedBooks {

    /** A book as it was when opened, with its shelf placement if the caller knew it. */
    data class Entry(
        val book: Book,
        val shelfStatus: ShelfStatus? = null,
        val shelfSource: ShelfSource? = null
    )

    private val entries = mutableMapOf<String, Entry>()

    fun put(entry: Entry) {
        entries[entry.book.id] = entry
    }

    operator fun get(bookId: String): Entry? = entries[bookId]
}
