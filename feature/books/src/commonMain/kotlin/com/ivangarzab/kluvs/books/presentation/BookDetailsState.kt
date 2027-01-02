package com.ivangarzab.kluvs.books.presentation

import com.ivangarzab.kluvs.model.Book
import com.ivangarzab.kluvs.model.BookDetail
import com.ivangarzab.kluvs.model.ShelfSource
import com.ivangarzab.kluvs.model.ShelfStatus
import com.ivangarzab.kluvs.presentation.error.DisplayError

/**
 * UI state for the book detail screen.
 */
data class BookDetailsState(
    /** Known before [detail] when the book is cached from elsewhere: its title and cover show while loading. */
    val book: Book? = null,
    val detail: BookDetail? = null,
    val isLoading: Boolean = true,
    /** Set only when there's nothing to show; a failed refresh keeps the content on screen. */
    val error: DisplayError? = null,
    val shelfStatus: ShelfStatus? = null,
    val shelfSource: ShelfSource? = null,
    val isLiked: Boolean = false,
    val isMutationInProgress: Boolean = false,
    /** Key of the "More by this author" book being added to Kluvs, to open it afterwards. */
    val importingBookKey: String? = null
)
